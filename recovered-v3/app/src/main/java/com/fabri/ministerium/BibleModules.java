package com.fabri.ministerium;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import java.io.*;
import java.util.*;

/** Personal semantic Bible modules; the original EPUB is never opened by this reader. */
public final class BibleModules {
    public static final String LEGACY = "jerusalem";
    private BibleModules() {}
    static synchronized File directory(Context c) {
        File d=new File(c.getFilesDir(),"bible-modules"); d.mkdirs();
        File[] backups=d.listFiles();
        if(backups!=null)for(File backup:backups)if(backup.getName().endsWith(".previous")) {
            String id=backup.getName().replaceFirst("\\.previous$","");
            if(id.matches("[a-z0-9][a-z0-9-]{1,63}")) {
                File target=new File(d,id+".sqlite");if(!target.exists())backup.renameTo(target);
            }
        }
        return d;
    }
    public static SQLiteDatabase open(Context c,String id) {
        if (!id.matches("[a-z0-9][a-z0-9-]{1,63}")) throw new IllegalArgumentException("Invalid edition ID");
        return SQLiteDatabase.openDatabase(new File(directory(c),id+".sqlite").getPath(),null,SQLiteDatabase.OPEN_READONLY);
    }
    static String meta(SQLiteDatabase db,String key) {
        try(Cursor c=db.rawQuery("SELECT value FROM metadata WHERE key=?",new String[]{key})) { return c.moveToFirst()?c.getString(0):""; }
    }
    public static Map<String,String> installed(Context c) {
        Map<String,String> editions=new LinkedHashMap<>(); editions.put(LEGACY,"Biblia de Jerusalén");
        File[] files=directory(c).listFiles(); if(files==null)return editions;
        Arrays.sort(files,(a,b)->a.getName().compareTo(b.getName()));
        for(File file:files) if(file.getName().endsWith(".sqlite")) {
            try(SQLiteDatabase db=SQLiteDatabase.openDatabase(file.getPath(),null,SQLiteDatabase.OPEN_READONLY)) {
                String id=meta(db,"edition_id"); if((id+".sqlite").equals(file.getName()))editions.put(id,meta(db,"title"));
            } catch(Exception ignored) { /* Do not expose personal document contents in diagnostics. */ }
        }
        return editions;
    }
    public static String defaultEdition(Context c) {
        String stored=c.getSharedPreferences("bible-editions",0).getString("default",LEGACY);
        return installed(c).containsKey(stored)?stored:LEGACY;
    }
    public static void setDefault(Context c,String id) {
        if(!installed(c).containsKey(id))throw new IllegalArgumentException("Edition not installed");
        c.getSharedPreferences("bible-editions",0).edit().putString("default",id).apply();
    }
    static Intent passageIntent(Context context,String sourceKey) {
        if(sourceKey==null||!sourceKey.matches("bible:[a-z0-9-]+:[A-Za-z0-9]+:[0-9]+:[0-9]+"))return null;
        String[] parts=sourceKey.split(":");
        try{return new Intent(context,BibleModuleReaderActivity.class)
            .putExtra(BibleModuleReaderActivity.EDITION,parts[1]).putExtra(BibleModuleReaderActivity.BOOK,parts[2])
            .putExtra(BibleModuleReaderActivity.CHAPTER,Integer.parseInt(parts[3])).putExtra("bible-verse",parts[4]);}
        catch(NumberFormatException invalid){return null;}
    }
    public static void choose(Activity activity) {
        Map<String,String> editions=installed(activity); String[] ids=editions.keySet().toArray(new String[0]);
        new android.app.AlertDialog.Builder(activity).setTitle("Biblia predeterminada")
            .setSingleChoiceItems(editions.values().toArray(new String[0]),Arrays.asList(ids).indexOf(defaultEdition(activity)),(dialog,index)->{
                setDefault(activity,ids[index]);dialog.dismiss();
                activity.startActivity(new Intent(activity,LEGACY.equals(ids[index])?BibleActivity.class:BibleModuleReaderActivity.class)
                    .putExtra(BibleModuleReaderActivity.EDITION,ids[index]));
                activity.finish();
            }).setNeutralButton("Instalar edición local",(d,w)->activity.startActivity(new Intent(activity,BibleModuleReaderActivity.class)
                    .putExtra("import",true)))
            .setNegativeButton("Cerrar",null).show();
    }
    public static boolean needsBundledPreparation(Context c) {
        return !BuildConfig.BUNDLED_NAVARRA_SHA256.isEmpty()
            && !new File(directory(c),"navarra-2017.sqlite").isFile();
    }
    public static void prepareBundled(Context c) throws Exception {
        if(needsBundledPreparation(c)) {
            String hash;
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(c.getAssets().open("bible-bundled/navarra-2017.sqlite.sha256"),java.nio.charset.StandardCharsets.US_ASCII))) {hash=reader.readLine();}
            if(hash==null||!hash.matches("[a-f0-9]{64}"))throw new IOException("Falta la huella de Navarra incluida");
            installBundled(c,new org.tukaani.xz.XZInputStream(c.getAssets().open("bible-bundled/navarra-2017.sqlite.xz"),65536),hash);
        }
    }
    static synchronized void installBundled(Context c,InputStream input,String sha256) throws Exception {
        // A packaged copy never overwrites an already installed personal edition or its anchors.
        if(new File(directory(c),"navarra-2017.sqlite").isFile()) {input.close();return;}
        installStream(c,input,sha256,"navarra-2017");
    }
    public static synchronized String install(Context context,Uri uri) throws Exception {
        return installStream(context,context.getContentResolver().openInputStream(uri),"","");
    }
    private static String installStream(Context context,InputStream input,String expectedHash,String expectedId) throws Exception {
        File staging=File.createTempFile("import-", ".part", directory(context));
        try {
            java.security.MessageDigest digest=java.security.MessageDigest.getInstance("SHA-256");
            try(InputStream source=input;OutputStream output=new FileOutputStream(staging)) {
                if(input==null)throw new IOException("No se pudo leer el archivo");
                byte[] buffer=new byte[65536];long bytes=0;int n;
                while((n=input.read(buffer))!=-1) {if(Thread.currentThread().isInterrupted())throw new IOException("Instalación cancelada");bytes+=n;if(bytes>128L*1024*1024)throw new IOException("Módulo demasiado grande");output.write(buffer,0,n);digest.update(buffer,0,n);}
            }
            if(!expectedHash.isEmpty()) {
                StringBuilder actual=new StringBuilder();for(byte b:digest.digest())actual.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
                if(!expectedHash.equals(actual.toString()))throw new IOException("La Biblia incluida no supera la comprobación de integridad");
            }
            if(!expectedId.isEmpty())try(SQLiteDatabase bootstrap=SQLiteDatabase.openDatabase(staging.getPath(),null,SQLiteDatabase.OPEN_READWRITE)) {
                if("native-runtime-v1".equals(meta(bootstrap,"storage_profile"))) {
                    bootstrap.beginTransaction();
                    try {
                        bootstrap.execSQL("CREATE VIRTUAL TABLE verse_search USING fts4(book,chapter,label,text)");
                        bootstrap.execSQL("INSERT INTO verse_search SELECT book,chapter,label,text FROM verses ORDER BY rowid");
                        bootstrap.setTransactionSuccessful();
                    } finally {bootstrap.endTransaction();}
                }
            }
            String id;
            try(SQLiteDatabase db=SQLiteDatabase.openDatabase(staging.getPath(),null,SQLiteDatabase.OPEN_READONLY)) {
                if(db.getVersion()!=1)throw new IOException("Esquema no compatible");
                try(Cursor check=db.rawQuery("PRAGMA quick_check",null)) {if(!check.moveToFirst()||!"ok".equals(check.getString(0)))throw new IOException("Módulo dañado");}
                id=meta(db,"edition_id");if(!expectedId.isEmpty()&&!expectedId.equals(id))throw new IOException("Edición incluida incorrecta");if(!id.matches("[a-z0-9][a-z0-9-]{1,63}")||LEGACY.equals(id))throw new IOException("Identificador inválido");
                if(!meta(db,"source_sha256").matches("[a-f0-9]{64}"))throw new IOException("Falta la huella de la fuente");
                if(meta(db,"title").isEmpty()||meta(db,"copyright").isEmpty()||meta(db,"versification").isEmpty())throw new IOException("Faltan metadatos");
                try(Cursor tables=db.rawQuery("SELECT name FROM sqlite_master WHERE type IN ('trigger','view')",null)) {
                    if(tables.moveToFirst())throw new IOException("Estructura no admitida");
                }
                try(Cursor count=db.rawQuery("SELECT COUNT(*) FROM books",null)) {count.moveToFirst();if(count.getInt(0)!=73)throw new IOException("Se requieren 73 libros");}
                try(Cursor verse=db.rawQuery("SELECT book,chapter,label,text FROM verses LIMIT 1",null)) {if(!verse.moveToFirst())throw new IOException("Sin versículos");}
                // Verify the remaining reader queries before replacing an installed module.
                db.rawQuery("SELECT id,path,fragment,body FROM notes LIMIT 1",null).close();
                db.rawQuery("SELECT book,chapter,label,note_id FROM verse_notes LIMIT 1",null).close();
                db.rawQuery("SELECT book,chapter,before_label,ordinal,text,source_path,source_id FROM headings LIMIT 1",null).close();
                db.rawQuery("SELECT book,chapter,label,text FROM verse_search LIMIT 1",null).close();
                db.rawQuery("SELECT book,chapter,label,alias FROM verse_alias LIMIT 1",null).close();
                db.rawQuery("SELECT path,target_book,target_chapter,target_verse,label FROM links LIMIT 1",null).close();
            }
            if(Thread.currentThread().isInterrupted())throw new IOException("Instalación cancelada");
            File target=new File(directory(context),id+".sqlite"), backup=new File(directory(context),id+".previous");
            if(target.exists())try(SQLiteDatabase previous=SQLiteDatabase.openDatabase(target.getPath(),null,SQLiteDatabase.OPEN_READONLY);
                    SQLiteDatabase next=SQLiteDatabase.openDatabase(staging.getPath(),null,SQLiteDatabase.OPEN_READONLY)) {
                if(!meta(previous,"source_sha256").equals(meta(next,"source_sha256"))||!meta(previous,"versification").equals(meta(next,"versification")))
                    throw new IOException("La fuente o versificación ha cambiado; se requiere otra edición o una migración verificada");
            }
            if(backup.exists()&&!backup.delete())throw new IOException("No se pudo preparar la actualización");
            boolean had=target.exists();if(had&&!target.renameTo(backup))throw new IOException("No se pudo conservar el módulo anterior");
            if(!staging.renameTo(target)) {if(had)backup.renameTo(target);throw new IOException("Instalación cancelada; se conserva el módulo anterior");}
            backup.delete();return id;
        } finally {staging.delete();}
    }
}
