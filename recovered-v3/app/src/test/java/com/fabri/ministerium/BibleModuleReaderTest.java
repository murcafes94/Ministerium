package com.fabri.ministerium;

import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.TextView;
import java.io.File;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=28)
public class BibleModuleReaderTest {
    private File fixture(String edition) {
        File out=new File(BibleModules.directory(RuntimeEnvironment.getApplication()),edition+".sqlite");
        try(SQLiteDatabase db=SQLiteDatabase.openOrCreateDatabase(out,null)) {
            db.execSQL("PRAGMA user_version=1");
            db.execSQL("CREATE TABLE metadata(key TEXT PRIMARY KEY,value TEXT)");
            String[][] values={{"edition_id",edition},{"title","Edición sintética"},{"copyright","Fuente sintética de prueba"},{"versification","synthetic"},{"source_sha256","aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"}};
            for(String[] row:values)db.execSQL("INSERT INTO metadata VALUES (?,?)",row);
            db.execSQL("CREATE TABLE books(book TEXT,title TEXT,ordinal INTEGER)");
            for(int i=0;i<73;i++)db.execSQL("INSERT INTO books VALUES (?,?,?)",new Object[]{i==0?"Gn":"B"+i,"Libro "+i,i});
            db.execSQL("CREATE TABLE verses(book TEXT,chapter INTEGER,label TEXT,ordinal INTEGER,text TEXT,source_path TEXT,source_id TEXT)");
            db.execSQL("INSERT INTO verses VALUES ('Gn',1,'1',0,'Texto sintético para comprobar lectura.','test','v1')");
            db.execSQL("CREATE TABLE verse_alias(book TEXT,chapter INTEGER,label TEXT,alias TEXT)");
            db.execSQL("CREATE TABLE headings(book TEXT,chapter INTEGER,before_label TEXT,ordinal INTEGER,text TEXT,source_path TEXT,source_id TEXT)");
            db.execSQL("CREATE TABLE notes(id TEXT,path TEXT,fragment TEXT,body TEXT)");
            db.execSQL("CREATE TABLE verse_notes(book TEXT,chapter INTEGER,label TEXT,note_id TEXT)");
            db.execSQL("CREATE TABLE links(path TEXT,target_book TEXT,target_chapter INTEGER,target_verse TEXT,label TEXT)");
            db.execSQL("CREATE VIRTUAL TABLE verse_search USING fts4(book,chapter,label,text)");
            db.execSQL("INSERT INTO verse_search VALUES ('Gn',1,'1','Texto sintético para comprobar lectura.')");
        }
        return out;
    }
    @Test public void defaultSelectionPersistsAndRoutesHomeWithoutTouchingLegacyKeys() throws Exception {
        fixture("synthetic-one");
        android.content.Context context=RuntimeEnvironment.getApplication();
        StudyEntry original=new StudyEntry();original.id="legacy-edition-preserved";original.sourceKey="bible:0:1";
        original.type=StudyEntry.HIGHLIGHT;original.quote="texto anterior";StudyStore.save(context,original);
        BibleModules.setDefault(context,"synthetic-one");
        assertEquals("synthetic-one",BibleModules.defaultEdition(context));
        BibleModules.prepareBundled(context);
        BibleActivity home=Robolectric.buildActivity(BibleActivity.class).setup().get();
        assertEquals(BibleModuleReaderActivity.class.getName(),Shadows.shadowOf(home).getNextStartedActivity().getComponent().getClassName());
        assertEquals("legacy-edition-preserved",StudyStore.forSource(context,"bible:0:1").get(0).id);
        assertEquals("texto anterior",StudyStore.forSource(context,"bible:0:1").get(0).quote);
        BibleModules.setDefault(context,BibleModules.LEGACY);
        assertEquals(BibleModules.LEGACY,BibleModules.defaultEdition(context));
    }
    @Test public void nativeReaderHasStudySelectionAndRestoresTheSameHighlight() throws Exception {
        fixture("synthetic-two");
        Intent intent=new Intent().putExtra(BibleModuleReaderActivity.EDITION,"synthetic-two");
        org.robolectric.android.controller.ActivityController<BibleModuleReaderActivity> first=
            Robolectric.buildActivity(BibleModuleReaderActivity.class,intent).setup();
        TextView verse=awaitVerse(first.get());
        assertNotNull(verse.getCustomSelectionActionModeCallback());
        android.text.Selection.setSelection((android.text.Spannable)verse.getText(),3,8);
        android.view.Menu menu=new android.widget.PopupMenu(first.get(),verse).getMenu();
        android.view.ActionMode.Callback callback=verse.getCustomSelectionActionModeCallback();callback.onCreateActionMode(null,menu);
        assertNotNull(menu.findItem(9408));
        android.view.ActionMode mode=new android.view.ActionMode(){
            public void setTitle(CharSequence t){} public void setTitle(int id){} public void setSubtitle(CharSequence t){} public void setSubtitle(int id){}
            public void setCustomView(View v){}public void invalidate(){}public void finish(){}public android.view.Menu getMenu(){return menu;}
            public CharSequence getTitle(){return "";}public CharSequence getSubtitle(){return "";}public View getCustomView(){return null;}
            public android.view.MenuInflater getMenuInflater(){return new android.view.MenuInflater(first.get());}
        };
        assertTrue(callback.onActionItemClicked(mode,menu.findItem(9408)));
        Intent lectio=Shadows.shadowOf(first.get()).getNextStartedActivity();
        assertEquals(LectioActivity.class.getName(),lectio.getComponent().getClassName());
        assertEquals("Texto",lectio.getStringExtra("lectio-passage"));
        assertEquals("Edición sintética",lectio.getStringExtra("lectio-edition"));
        assertEquals("bible:synthetic-two:Gn:1:1",lectio.getStringExtra("lectio-anchor"));
        assertFalse(hasWebView(first.get().getWindow().getDecorView()));
        StudyEntry note=new StudyEntry();note.id="semantic-verse-highlight";note.type=StudyEntry.HIGHLIGHT;
        note.sourceKey="bible:synthetic-two:Gn:1:1";note.quote="Texto sintético";note.anchorText=note.quote;note.startOffset=3;
        StudyStore.save(first.get(),note);
        first.pause().stop().destroy();
        org.robolectric.android.controller.ActivityController<BibleModuleReaderActivity> second=
            Robolectric.buildActivity(BibleModuleReaderActivity.class,intent).setup();
        TextView restored=awaitVerse(second.get());
        assertTrue(TextViewReaderChrome.highlightIdsAt(restored.getText(),4).contains(note.id));
        second.pause().stop().destroy();
    }
    @Test public void rejectedImportKeepsTheInstalledModule() throws Exception {
        File target=fixture("synthetic-three");long size=target.length();
        File invalid=new File(target.getParentFile(),"bad.sqlite");
        try(java.io.FileWriter out=new java.io.FileWriter(invalid)){out.write("not a database");}
        try {BibleModules.install(RuntimeEnvironment.getApplication(),android.net.Uri.fromFile(invalid));fail();}
        catch(Exception expected){assertEquals(size,target.length());}
        try(SQLiteDatabase db=BibleModules.open(RuntimeEnvironment.getApplication(),"synthetic-three")) {
            assertEquals("Edición sintética",BibleModules.meta(db,"title"));
        }
    }
    @Test public void interruptedReplacementRestoresItsPreviousModule() throws Exception {
        File target=fixture("synthetic-four");
        BibleModules.setDefault(RuntimeEnvironment.getApplication(),"synthetic-four");
        File backup=new File(target.getParentFile(),"synthetic-four.previous");
        assertTrue(target.renameTo(backup));
        assertEquals("synthetic-four",BibleModules.defaultEdition(RuntimeEnvironment.getApplication()));
        assertTrue(target.isFile());
        assertFalse(backup.exists());
    }

    @Test public void replacementWithAnotherSourceCannotRebindExistingAnnotations() throws Exception {
        File target=fixture("synthetic-five"),other=fixture("synthetic-other");
        try(SQLiteDatabase db=SQLiteDatabase.openDatabase(other.getPath(),null,SQLiteDatabase.OPEN_READWRITE)) {
            db.execSQL("UPDATE metadata SET value='synthetic-five' WHERE key='edition_id'");
            db.execSQL("UPDATE metadata SET value='bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb' WHERE key='source_sha256'");
        }
        try {BibleModules.install(RuntimeEnvironment.getApplication(),android.net.Uri.fromFile(other));fail();}
        catch(Exception expected) {
            assertTrue(expected.getMessage().contains("versificación"));
            try(SQLiteDatabase db=BibleModules.open(RuntimeEnvironment.getApplication(),"synthetic-five")) {
                assertTrue(BibleModules.meta(db,"source_sha256").startsWith("aaaa"));assertTrue(target.isFile());
            }
        }
    }

    @Test public void suppliedModuleInstallsAndRendersOfflineOnAndroidSQLite() throws Exception {
        String path=System.getenv("MINISTERIUM_NAVARRA_MODULE");
        org.junit.Assume.assumeTrue("Private user corpus is not distributed with the test suite",path!=null&&new File(path).isFile());
        android.content.Context context=RuntimeEnvironment.getApplication();
        String id=BibleModules.install(context,android.net.Uri.fromFile(new File(path)));
        assertEquals("navarra-2017",id);
        BibleModules.setDefault(context,id);
        String expected;
        try(SQLiteDatabase db=BibleModules.open(context,id);android.database.Cursor c=db.rawQuery("SELECT text FROM verses WHERE book='Gn' AND chapter=1 AND label='1'",null)) {
            assertTrue(c.moveToFirst());expected=c.getString(0);
        }
        org.robolectric.android.controller.ActivityController<BibleModuleReaderActivity> controller=
                Robolectric.buildActivity(BibleModuleReaderActivity.class,new Intent().putExtra(BibleModuleReaderActivity.EDITION,id)).setup();
        long deadline=System.nanoTime()+15_000_000_000L;TextView rendered=null;
        while(System.nanoTime()<deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();rendered=findExact(controller.get().getWindow().getDecorView(),"1  "+expected);
            if(rendered!=null)break;Thread.sleep(10);
        }
        assertNotNull("The imported verse must reach the native reader",rendered);
        assertFalse(hasWebView(controller.get().getWindow().getDecorView()));
        assertNotNull(rendered.getCustomSelectionActionModeCallback());
        controller.pause().stop().destroy();
    }
    private TextView findExact(View view,String text) {
        if(view instanceof TextView&&((TextView)view).getText().toString().equals(text))return (TextView)view;
        if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++){TextView found=findExact(((ViewGroup)view).getChildAt(i),text);if(found!=null)return found;}
        return null;
    }

    @Test public void markerReopensTheExactSemanticEditionAndVerse() throws Exception {
        MarkersActivity activity=Robolectric.buildActivity(MarkersActivity.class).setup().get();
        StudyEntry entry=new StudyEntry();entry.sourceKey="bible:navarra-2017:Gn:2:7";entry.quote="fragmento";
        java.lang.reflect.Method open=MarkersActivity.class.getDeclaredMethod("open",StudyEntry.class);
        open.setAccessible(true);open.invoke(activity,entry);
        Intent intent=Shadows.shadowOf(activity).getNextStartedActivity();
        assertEquals(BibleModuleReaderActivity.class.getName(),intent.getComponent().getClassName());
        assertEquals("navarra-2017",intent.getStringExtra(BibleModuleReaderActivity.EDITION));
        assertEquals("Gn",intent.getStringExtra(BibleModuleReaderActivity.BOOK));
        assertEquals(2,intent.getIntExtra(BibleModuleReaderActivity.CHAPTER,-1));
        assertEquals("7",intent.getStringExtra("bible-verse"));
        assertNull(BibleModules.passageIntent(activity,"bible:0:1"));
    }


    @Test public void packagedModuleInstallsWithoutImportAndNeverOverwritesPersonalCopy() throws Exception {
        android.content.Context c=RuntimeEnvironment.getApplication();
        File source=fixture("navarra-2017");byte[] bytes=java.nio.file.Files.readAllBytes(source.toPath());
        assertTrue(source.delete());
        StringBuilder hash=new StringBuilder();for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest(bytes))hash.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
        try {BibleModules.installBundled(c,new java.io.ByteArrayInputStream(bytes),"invalid");fail("Must reject changed packaged bytes");}
        catch(java.io.IOException expected){assertFalse(source.exists());}
        BibleModules.installBundled(c,new java.io.ByteArrayInputStream(bytes),hash.toString());
        assertEquals("Edición sintética",BibleModules.installed(c).get("navarra-2017"));
        BibleModules.setDefault(c,"navarra-2017");
        BibleModules.installBundled(c,new java.io.ByteArrayInputStream(new byte[]{0}),"invalid");
        assertEquals("navarra-2017",BibleModules.defaultEdition(c));
        assertArrayEquals(bytes,java.nio.file.Files.readAllBytes(source.toPath()));
    }
    @Test public void packagedRealBibleIsAvailableFromHomeWithoutAFilePicker() throws Exception {
        org.junit.Assume.assumeFalse("Private bundled build only",BuildConfig.BUNDLED_NAVARRA_SHA256.isEmpty());
        android.content.Context c=RuntimeEnvironment.getApplication();
        org.robolectric.android.controller.ActivityController<BibleActivity> home=Robolectric.buildActivity(BibleActivity.class).setup();
        long deadline=System.nanoTime()+30_000_000_000L;
        while(System.nanoTime()<deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            if(findExact(home.get().getWindow().getDecorView(),"Edición: Biblia de Jerusalén · cambiar o instalar")!=null)break;
            Thread.sleep(10);
        }
        assertNotNull(findExact(home.get().getWindow().getDecorView(),"Edición: Biblia de Jerusalén · cambiar o instalar"));
        assertTrue(BibleModules.installed(c).containsKey("navarra-2017"));
        assertFalse(BibleModules.needsBundledPreparation(c));
        try(SQLiteDatabase db=BibleModules.open(c,"navarra-2017")) {
            try(android.database.Cursor rows=db.rawQuery("SELECT COUNT(*) FROM verse_search",null)){assertTrue(rows.moveToFirst());assertEquals(35569,rows.getInt(0));}
            try(android.database.Cursor rows=db.rawQuery("SELECT COUNT(*) FROM notes",null)){assertTrue(rows.moveToFirst());assertEquals(4761,rows.getInt(0));}
            try(android.database.Cursor rows=db.rawQuery("SELECT COUNT(*) FROM verse_search WHERE verse_search MATCH 'Dios'",null)){assertTrue(rows.moveToFirst());assertTrue(rows.getInt(0)>0);}
        }
        BibleModules.setDefault(c,"navarra-2017");
        home.pause().stop().destroy();
        BibleActivity reopened=Robolectric.buildActivity(BibleActivity.class).setup().get();
        assertEquals("navarra-2017",Shadows.shadowOf(reopened).getNextStartedActivity().getStringExtra(BibleModuleReaderActivity.EDITION));
    }

    private TextView awaitVerse(BibleModuleReaderActivity activity) throws Exception {
        long deadline=System.nanoTime()+10_000_000_000L;
        while(System.nanoTime()<deadline){Shadows.shadowOf(Looper.getMainLooper()).idle();TextView found=findText(activity.getWindow().getDecorView());if(found!=null)return found;Thread.sleep(10);}
        throw new AssertionError("Native chapter was not rendered");
    }
    private TextView findText(View view) {
        if(view instanceof TextView&&((TextView)view).getText().toString().contains("Texto sintético"))return (TextView)view;
        if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++){TextView found=findText(((ViewGroup)view).getChildAt(i));if(found!=null)return found;}
        return null;
    }
    private boolean hasWebView(View view){if(view instanceof WebView)return true;if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++)if(hasWebView(((ViewGroup)view).getChildAt(i)))return true;return false;}
}
