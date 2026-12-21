package com.fabri.ministerium;

import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

/** Native Ministerium semantic verse reader: no WebView, HTML or EPUB rendering. */
public class BibleModuleReaderActivity extends ThemedActivity {
    public static final String EDITION="bible-edition", BOOK="bible-book", CHAPTER="bible-chapter";
    private String edition,book="Gn";private int chapter=1,generation,restoreScroll;private boolean loaded;private String pendingVerse="";
    private LinearLayout content;private ScrollView scroll;private Button location;private TextView status;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    @Override protected void onCreate(Bundle state) {
        ThemeUtils.apply(this);super.onCreate(state);
        pendingVerse=getIntent().getStringExtra("bible-verse");if(pendingVerse==null)pendingVerse="";
        edition=getIntent().getStringExtra(EDITION);if(edition==null)edition=BibleModules.defaultEdition(this);
        android.content.SharedPreferences prefs=getSharedPreferences("bible-module-positions",0);
        book=getIntent().getStringExtra(BOOK);if(book==null)book=prefs.getString(edition+":book","Gn");
        chapter=getIntent().getIntExtra(CHAPTER,prefs.getInt(edition+":chapter",1));
        restoreScroll=getIntent().hasExtra(BOOK)||getIntent().hasExtra(CHAPTER)?0:prefs.getInt(edition+":scroll",0);
        if(state!=null){edition=state.getString(EDITION,edition);book=state.getString(BOOK,book);chapter=state.getInt(CHAPTER,chapter);restoreScroll=state.getInt("scroll",0);}
        scroll=new ScrollView(this);NativeUi.readerPage(scroll);LinearLayout root=column();
        root.setPadding(dp(20),dp(16),dp(20),dp(30));NativeUi.addCenteredRoot(scroll,root,820);
        root.addView(NativeUi.header(this,"Sagrada Escritura",true));
        Button editions=button("Edición predeterminada",()->BibleModules.choose(this));root.addView(editions);
        root.addView(button("Instalar edición local",this::importModule));
        location=button("Libro y capítulo",this::chooseBook);root.addView(location);
        LinearLayout navigation=new LinearLayout(this);
        navigation.addView(button("Anterior",()->move(-1)),new LinearLayout.LayoutParams(0,-2,1));
        navigation.addView(button("Siguiente",()->move(1)),new LinearLayout.LayoutParams(0,-2,1));root.addView(navigation);
        root.addView(button("Buscar en esta edición",this::search));
        root.addView(button("Introducción del libro",this::introduction));
        root.addView(button("Comentarios del libro",this::bookNotes));
        root.addView(button("Herramientas bíblicas",()->new AlertDialog.Builder(this)
            .setItems(new String[]{"Planes de lectura","Marcadores","Biblioteca e historial de Jerusalén","Mi estudio"},(d,w)->{
                Class<?> target=w==0?BiblePlansActivity.class:w==1?MarkersActivity.class:w==2?BibleActivity.class:MyStudyActivity.class;
                startActivity(new Intent(this,target).putExtra("legacy-bible-library",w==2));
            }).setNegativeButton("Cerrar",null).show()));
        status=new TextView(this);root.addView(status);content=column();root.addView(content);setContentView(scroll);
        if(getIntent().getBooleanExtra("import",false))importModule();else load();
    }
    private void importModule(){startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),74);}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);
        if(request!=74||result!=RESULT_OK||data==null)return;
        status.setText("Verificando e instalando el módulo local…");
        worker.submit(()->{try{String id=BibleModules.install(this,data.getData());ui(()->{edition=id;book="Gn";chapter=1;restoreScroll=0;load();});}
            catch(Exception error){ui(()->status.setText("No se pudo instalar el módulo: "+error.getMessage()));}});
    }
    private void load(){
        loaded=false;final int request=++generation;final String id=edition,b=book;final int c=chapter;
        content.removeAllViews();status.setText("Preparando texto local…");
        worker.submit(()->{try(SQLiteDatabase db=BibleModules.open(this,id)) {
            String title=BibleModules.meta(db,"title");List<com.fabri.ministerium.bible.semantic.BibleVerse> verses=new ArrayList<>();
            try(Cursor rows=db.rawQuery("SELECT label,text,ordinal FROM verses WHERE book=? AND chapter=? ORDER BY ordinal",new String[]{b,String.valueOf(c)})) {
                while(rows.moveToNext())verses.add(new com.fabri.ministerium.bible.semantic.BibleVerse(id,b,c,rows.getString(0),rows.getInt(2),rows.getString(1),false,true));
            }
            Map<String,List<String>> aliases=new HashMap<>();
            try(Cursor rows=db.rawQuery("SELECT label,alias FROM verse_alias WHERE book=? AND chapter=?",new String[]{b,String.valueOf(c)})) {
                while(rows.moveToNext()){String label=rows.getString(0);if(!aliases.containsKey(label))aliases.put(label,new ArrayList<>());aliases.get(label).add(rows.getString(1));}
            }
            Set<String> annotated=new HashSet<>();
            try(Cursor rows=db.rawQuery("SELECT DISTINCT label FROM verse_notes WHERE book=? AND chapter=?",new String[]{b,String.valueOf(c)})) {while(rows.moveToNext())annotated.add(rows.getString(0));}
            Map<String,List<String[]>> headings=new LinkedHashMap<>();
            try(Cursor rows=db.rawQuery("SELECT before_label,text,source_path,source_id FROM headings WHERE book=? AND chapter=? ORDER BY ordinal",new String[]{b,String.valueOf(c)})) {
                while(rows.moveToNext()) {String label=rows.getString(0);if(!headings.containsKey(label))headings.put(label,new ArrayList<>());
                    headings.get(label).add(new String[]{rows.getString(1),rows.getString(2)+"#"+rows.getString(3)});}
            }
            if(verses.isEmpty())throw new IllegalStateException("Capítulo no disponible en esta edición");
            ui(()->{if(request!=generation||isFinishing())return;loaded=true;
                location.setText(b+" "+c);status.setText(title+" · importación personal · sin conexión");
                View[] destination=new View[1];
                for(com.fabri.ministerium.bible.semantic.BibleVerse verse:verses){
                    if(headings.containsKey(verse.getVerseLabel()))for(String[] heading:headings.get(verse.getVerseLabel())) {
                        TextView label=new TextView(this);label.setText(heading[0]);NativeUi.readerBody(this,label);
                        label.setTypeface(label.getTypeface(),android.graphics.Typeface.BOLD);label.setPadding(0,dp(12),0,dp(6));
                        TextViewReaderChrome.attachStudy(this,label,new ReaderContext(title,"bible:"+id+":heading:"+heading[1],"bible:"+id+":heading:"+heading[1],heading[0],b+" "+c,"Biblia",false,true));content.addView(label);
                    }
                    TextView text=new TextView(this);text.setText(verse.getVerseLabel()+"  "+verse.getText());NativeUi.readerBody(this,text);
                    text.setPadding(0,dp(5),0,dp(9));String anchor="bible:"+id+":"+b+":"+c+":"+verse.getVerseLabel();
                    ReaderContext context=new ReaderContext(title,anchor,anchor,
                        b+" "+c+","+verse.getVerseLabel(),b+" "+c+","+verse.getVerseLabel(),"Biblia",false,true);
                    TextViewReaderChrome.attachStudy(this,text,context);content.addView(text);
                    if(verse.getVerseLabel().equals(pendingVerse))destination[0]=text;
                    if(aliases.containsKey(verse.getVerseLabel())) {
                        TextView numbering=new TextView(this);numbering.setText("Numeración secundaria de la fuente: "+android.text.TextUtils.join(", ",aliases.get(verse.getVerseLabel())));
                        numbering.setTextSize(12);numbering.setTextColor(android.graphics.Color.parseColor(ReaderVisualPalette.from(this).muted));content.addView(numbering);
                    }
                    if(annotated.contains(verse.getVerseLabel())) {
                        TextView notes=new TextView(this);notes.setText("Notas de la edición · "+verse.getVerseLabel());notes.setTextSize(13);
                        notes.setTextColor(android.graphics.Color.parseColor(ReaderVisualPalette.from(this).accent));notes.setPadding(0,dp(5),0,dp(12));
                        notes.setOnClickListener(v->notes(id,b,c,verse.getVerseLabel()));notes.setContentDescription("Consultar notas editoriales del versículo "+verse.getVerseLabel());content.addView(notes);
                    }
                }
                int y=restoreScroll;restoreScroll=0;pendingVerse="";
                scroll.post(()->{if(destination[0]!=null){scroll.scrollTo(0,content.getTop()+destination[0].getTop());
                    destination[0].setBackgroundColor(android.graphics.Color.parseColor(ReaderVisualPalette.from(this).highlight));
                    destination[0].postDelayed(()->destination[0].setBackgroundColor(android.graphics.Color.TRANSPARENT),5000);
                }else scroll.scrollTo(0,y);});
            });
        }catch(Exception error){ui(()->{if(request==generation&&!isFinishing())status.setText("Edición no disponible. Usa «Instalar edición local» o elige otra edición.");});}});
    }
    private void chooseBook(){worker.submit(()->{try(SQLiteDatabase db=BibleModules.open(this,edition)){
        List<String> ids=new ArrayList<>(),names=new ArrayList<>();try(Cursor c=db.rawQuery("SELECT book,title FROM books ORDER BY ordinal",null)){while(c.moveToNext()){ids.add(c.getString(0));names.add(c.getString(1));}}
        ui(()->new AlertDialog.Builder(this).setTitle("Libro").setItems(names.toArray(new String[0]),(d,w)->chooseChapter(ids.get(w))).show());
    }catch(Exception ignored){ui(()->status.setText("Instala una edición para navegar por sus libros."));}});}
    private void chooseChapter(String selected){worker.submit(()->{try(SQLiteDatabase db=BibleModules.open(this,edition)){
        List<Integer> chapters=new ArrayList<>();try(Cursor c=db.rawQuery("SELECT DISTINCT chapter FROM verses WHERE book=? ORDER BY chapter",new String[]{selected})){while(c.moveToNext())chapters.add(c.getInt(0));}
        String[] labels=new String[chapters.size()];for(int i=0;i<labels.length;i++)labels[i]=chapters.get(i)==0?"Prólogo":"Capítulo "+chapters.get(i);
        ui(()->new AlertDialog.Builder(this).setTitle(selected).setItems(labels,(d,w)->{book=selected;chapter=chapters.get(w);restoreScroll=0;load();}).show());
    }catch(Exception ignored){}});}
    private void move(int delta){if(!loaded)return;int next=chapter+delta;worker.submit(()->{try(SQLiteDatabase db=BibleModules.open(this,edition);Cursor c=db.rawQuery("SELECT 1 FROM verses WHERE book=? AND chapter=? LIMIT 1",new String[]{book,String.valueOf(next)})){
        if(c.moveToFirst())ui(()->{chapter=next;restoreScroll=0;load();});
    }catch(Exception ignored){}});}
    private void notes(String id,String b,int c,String verse){worker.submit(()->{try(SQLiteDatabase db=BibleModules.open(this,id)){
        List<String[]> list=new ArrayList<>();try(Cursor rows=db.rawQuery("SELECT n.id,n.body,n.path FROM notes n JOIN verse_notes v ON v.note_id=n.id WHERE v.book=? AND v.chapter=? AND v.label=?",new String[]{b,String.valueOf(c),verse})){while(rows.moveToNext())list.add(new String[]{rows.getString(0),rows.getString(1),rows.getString(2)});}
        ui(()->{if(list.isEmpty()){new AlertDialog.Builder(this).setMessage("Este versículo no tiene una nota editorial enlazada.").setPositiveButton("Cerrar",null).show();return;}
            String[] names=new String[list.size()];for(int i=0;i<names.length;i++)names[i]="Nota "+(i+1);
            new AlertDialog.Builder(this).setTitle("Notas · "+b+" "+c+","+verse).setItems(names,(d,w)->showNote(id,list.get(w))).show();});
    }catch(Exception ignored){}});}
    private void showNote(String id,String[] note){
        TextView text=new TextView(this);text.setText(note[1]);NativeUi.readerBody(this,text);text.setPadding(dp(18),dp(12),dp(18),dp(12));
        TextViewReaderChrome.attachStudy(this,text,new ReaderContext("Notas editoriales","bible:"+id+":note:"+note[0],"bible:"+id+":note:"+note[0],"Nota editorial",note[0],"Biblia",false,true));
        ScrollView view=new ScrollView(this);view.addView(text);
        new AlertDialog.Builder(this).setTitle("Nota de la edición").setView(view).setNeutralButton("Referencias",(d,w)->references(id,note[2])).setPositiveButton("Cerrar",null).show();
    }
    private void references(String id,String path){worker.submit(()->{try(SQLiteDatabase db=BibleModules.open(this,id)){
        List<String[]> refs=new ArrayList<>();try(Cursor rows=db.rawQuery("SELECT DISTINCT l.target_book,l.target_chapter,l.target_verse,l.label,EXISTS(SELECT 1 FROM verses v WHERE v.book=l.target_book AND v.chapter=l.target_chapter AND (l.target_verse='' OR v.label=l.target_verse)) FROM links l WHERE path GLOB ? AND target_book<>''",new String[]{path})){while(rows.moveToNext())refs.add(new String[]{rows.getString(0),rows.getString(1),rows.getString(2),rows.getString(3),rows.getString(4)});}
        String[] names=new String[refs.size()];for(int i=0;i<names.length;i++)names[i]=refs.get(i)[3]+" · "+refs.get(i)[0]+" "+refs.get(i)[1]+","+refs.get(i)[2]+("0".equals(refs.get(i)[4])?" · sin destino verificado":"");
        ui(()->new AlertDialog.Builder(this).setTitle("Referencias explícitas").setItems(names,(d,w)->{if("0".equals(refs.get(w)[4])) {
                new AlertDialog.Builder(this).setMessage("La referencia original se conserva, pero no tiene un destino verificado en esta edición.").setPositiveButton("Cerrar",null).show();
            } else startActivity(new Intent(this,BibleModuleReaderActivity.class).putExtra(EDITION,id).putExtra(BOOK,refs.get(w)[0]).putExtra(CHAPTER,Integer.parseInt(refs.get(w)[1])).putExtra("bible-verse",refs.get(w)[2]));}).setPositiveButton("Cerrar",null).show());
    }catch(Exception ignored){}});}
    private void bookNotes(){worker.submit(()->{try(SQLiteDatabase db=BibleModules.open(this,edition)) {
        List<String[]> notes=new ArrayList<>();try(Cursor rows=db.rawQuery("SELECT id,body,path,fragment FROM notes WHERE fragment LIKE ? OR fragment=? ORDER BY path",new String[]{"nt-"+book+"-%","nt-Lib-"+book})) {
            while(rows.moveToNext())notes.add(new String[]{rows.getString(0),rows.getString(1),rows.getString(2),rows.getString(3)});
        }
        String[] names=new String[notes.size()];for(int i=0;i<names.length;i++)names[i]=notes.get(i)[3].replaceFirst("^nt-","");
        ui(()->new AlertDialog.Builder(this).setTitle("Comentarios · "+book).setItems(names,(d,w)->showNote(edition,notes.get(w))).setNeutralButton("Todos los comentarios",(d,w)->allNotes()).setNegativeButton("Cerrar",null).show());
    }catch(Exception ignored){}});}
    private void allNotes(){worker.submit(()->{try(SQLiteDatabase db=BibleModules.open(this,edition)) {
        List<String[]> items=new ArrayList<>();try(Cursor rows=db.rawQuery("SELECT id,fragment FROM notes ORDER BY path",null)) {
            while(rows.moveToNext())items.add(new String[]{rows.getString(0),rows.getString(1).replaceFirst("^nt-","")});
        }
        String[] names=new String[items.size()];for(int i=0;i<names.length;i++)names[i]=items.get(i)[1];
        ui(()->new AlertDialog.Builder(this).setTitle("Índice completo de comentarios").setItems(names,(d,w)->readNote(items.get(w)[0])).setNegativeButton("Cerrar",null).show());
    }catch(Exception ignored){}});}
    private void readNote(String noteId){worker.submit(()->{try(SQLiteDatabase db=BibleModules.open(this,edition);Cursor rows=db.rawQuery("SELECT id,body,path FROM notes WHERE id=?",new String[]{noteId})) {
        if(rows.moveToFirst()){String[] note={rows.getString(0),rows.getString(1),rows.getString(2)};ui(()->showNote(edition,note));}
    }catch(Exception ignored){}});}
    private void introduction(){worker.submit(()->{try(SQLiteDatabase db=BibleModules.open(this,edition)) {
        String index=new org.json.JSONObject(BibleModules.meta(db,"book_sources")).optString(book);
        String source="";
        try(Cursor rows=db.rawQuery("SELECT target_path FROM links WHERE path=? AND label LIKE 'Introducc%' LIMIT 1",new String[]{index})) {if(rows.moveToFirst())source=rows.getString(0);}
        if(source.isEmpty())throw new IllegalStateException();
        String pattern=source.replaceFirst("_split_[0-9]+\\.html$","_split_*");
        StringBuilder text=new StringBuilder();try(Cursor rows=db.rawQuery("SELECT body FROM documents WHERE path GLOB ? ORDER BY path",new String[]{pattern})) {
            while(rows.moveToNext()){if(text.length()>0)text.append("\n\n");text.append(rows.getString(0));}
        }
        String[] note={"introduction:"+book,text.toString(),pattern};ui(()->showNote(edition,note));
    }catch(Exception ignored){ui(()->new AlertDialog.Builder(this).setMessage("Esta edición no proporciona una introducción enlazada para este libro.").setPositiveButton("Cerrar",null).show());}});}
    private void search(){EditText input=new EditText(this);new AlertDialog.Builder(this).setTitle("Buscar en esta edición instalada").setView(input).setPositiveButton("Buscar",(d,w)->{
        String query=input.getText().toString().trim();if(query.isEmpty())return;
        worker.submit(()->{try(SQLiteDatabase db=BibleModules.open(this,edition)){
            List<String[]> found=new ArrayList<>();try(Cursor rows=db.rawQuery("SELECT book,chapter,label,text FROM verse_search WHERE verse_search MATCH ? LIMIT 40",new String[]{"\""+query.replace("\"","\"\"")+"\""})){while(rows.moveToNext())found.add(new String[]{rows.getString(0),rows.getString(1),rows.getString(2),rows.getString(3)});}
            String[] labels=new String[found.size()];for(int i=0;i<labels.length;i++)labels[i]=found.get(i)[0]+" "+found.get(i)[1]+","+found.get(i)[2]+" · "+found.get(i)[3];
            ui(()->new AlertDialog.Builder(this).setTitle("Resultados locales").setItems(labels,(a,index)->startActivity(new Intent(this,BibleModuleReaderActivity.class).putExtra(EDITION,edition).putExtra(BOOK,found.get(index)[0]).putExtra(CHAPTER,Integer.parseInt(found.get(index)[1])).putExtra("bible-verse",found.get(index)[2]))).setPositiveButton("Cerrar",null).show());
        }catch(Exception ignored){ui(()->status.setText("La consulta no pudo resolverse en el índice local."));}});
    }).setNegativeButton("Cancelar",null).show();}
    private void ui(Runnable action){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())action.run();});}
    @Override protected void onResume(){super.onResume();if(scroll!=null){NativeUi.refreshReader(scroll);if(loaded){restoreScroll=scroll.getScrollY();load();}}}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private Button button(String title,Runnable action){Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setOnClickListener(v->action.run());return b;}
    private int dp(int n){return NativeUi.dp(this,n);}
    @Override protected void onPause(){if(loaded)getSharedPreferences("bible-module-positions",0).edit().putString(edition+":book",book).putInt(edition+":chapter",chapter).putInt(edition+":scroll",scroll.getScrollY()).apply();super.onPause();}
    @Override protected void onSaveInstanceState(Bundle state){state.putString(EDITION,edition);state.putString(BOOK,book);state.putInt(CHAPTER,chapter);state.putInt("scroll",scroll.getScrollY());super.onSaveInstanceState(state);}
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
}
