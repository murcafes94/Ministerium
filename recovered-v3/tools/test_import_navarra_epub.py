import os,sqlite3,tempfile,unittest,zipfile
from pathlib import Path
from import_navarra_epub import import_epub,resolve,export_tex

class NavarraImportTest(unittest.TestCase):
    def test_paths_cannot_escape_the_source(self):
        with self.assertRaises(ValueError):resolve('text/a.html','../../outside')
        self.assertIsNone(resolve('text/a.html','https://example.invalid/private'))
        self.assertEqual(('text/b.html','verse'),resolve('text/a.html','b.html#verse'))
    def test_ministeriumtex_roundtrip_uses_typed_bible_notes_and_headings(self):
        from compile_ministerium_tex import parse
        with tempfile.TemporaryDirectory() as directory:
            module=Path(directory)/'synthetic.sqlite';out=Path(directory)/'synthetic.tex'
            with sqlite3.connect(module) as db:
                db.executescript('CREATE TABLE metadata(key,value);CREATE TABLE verses(book,chapter,label,text,ordinal);CREATE TABLE notes(id,body);CREATE TABLE headings(book,chapter,before_label,text,source_path,source_id,ordinal);')
                db.executemany('INSERT INTO metadata VALUES (?,?)',[('edition_id','synthetic'),('title','Prueba'),('language','es'),('source_sha256','source')])
                db.execute("INSERT INTO verses VALUES ('Gn',1,'1','Texto sintético.',0)")
                db.execute("INSERT INTO notes VALUES ('n1','Comentario sintético.')")
                db.execute("INSERT INTO headings VALUES ('Gn',1,'1','Título','source','h1',0)")
            self.assertEqual(3,export_tex(module,out))
            self.assertEqual(['biblia','notabiblica','titulobiblico'],[u['kind'] for u in parse(out.read_text())['units']])
            with self.assertRaises(ValueError):export_tex(module,out)

    @unittest.skipUnless(os.environ.get('MINISTERIUM_NAVARRA_EPUB'),'Private source is supplied by its owner')
    def test_full_source_is_indexed_without_publishing_its_text(self):
        with tempfile.TemporaryDirectory() as directory:
            target=Path(directory)/'module.sqlite'
            meta=import_epub(os.environ['MINISTERIUM_NAVARRA_EPUB'],target)
            self.assertEqual(('73','35569','4761'),(meta['books'],meta['verses'],meta['notes']))
            self.assertEqual('[]',meta['unresolved_notes'])
            with sqlite3.connect(target) as db:
                self.assertEqual('ok',db.execute('PRAGMA integrity_check').fetchone()[0])
                self.assertGreater(db.execute("SELECT COUNT(*) FROM verses WHERE book='Si' AND chapter=0").fetchone()[0],0)
                self.assertEqual(0,db.execute('SELECT COUNT(*) FROM verse_notes v LEFT JOIN notes n ON n.id=v.note_id WHERE n.id IS NULL').fetchone()[0])
                original=zipfile.ZipFile(os.environ['MINISTERIUM_NAVARRA_EPUB'])
                path,xml=db.execute('SELECT path,source_xml FROM documents LIMIT 1').fetchone()
                self.assertEqual(original.read(path).decode('utf-8'),xml)
            with self.assertRaises(ValueError):import_epub(os.environ['MINISTERIUM_NAVARRA_EPUB'],target)

if __name__=='__main__':unittest.main()
