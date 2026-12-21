"""Personal Navarra EPUB -> Ministerium semantic SQLite. No EPUB/WebView at reading time.
Original and derived content must stay outside the public repository without a licence.
"""
import argparse, hashlib, json, posixpath, re, sqlite3, zipfile
from pathlib import Path
from urllib.parse import unquote, urlsplit
import xml.etree.ElementTree as ET
NS = '{http://www.idpf.org/2007/opf}'
X = '{http://www.w3.org/1999/xhtml}'
VERSE = re.compile(r'tx-([^-]+)-(\d+)-(\d+)([a-z]?)$')
CHAPTER = re.compile(r'tx-Cap-([^-]+)-(\d+)m?$')
SCHEMA = '''PRAGMA user_version=1;
CREATE TABLE metadata(key TEXT PRIMARY KEY,value TEXT NOT NULL);
CREATE TABLE books(book TEXT PRIMARY KEY,title TEXT NOT NULL,ordinal INTEGER NOT NULL);
CREATE TABLE verses(book TEXT,chapter INTEGER,label TEXT,ordinal INTEGER,text TEXT NOT NULL,source_path TEXT,source_id TEXT,PRIMARY KEY(book,chapter,label));
CREATE TABLE verse_alias(book TEXT,chapter INTEGER,label TEXT,alias TEXT,source_path TEXT,source_id TEXT);
CREATE TABLE headings(book TEXT,chapter INTEGER,before_label TEXT,ordinal INTEGER,text TEXT,source_path TEXT,source_id TEXT);
CREATE TABLE documents(path TEXT PRIMARY KEY,title TEXT,body TEXT,source_xml TEXT);
CREATE TABLE notes(id TEXT PRIMARY KEY,path TEXT,fragment TEXT,body TEXT);
CREATE TABLE verse_notes(book TEXT,chapter INTEGER,label TEXT,note_id TEXT,PRIMARY KEY(book,chapter,label,note_id));
CREATE TABLE links(path TEXT,fragment TEXT,target_path TEXT,target_fragment TEXT,label TEXT,target_book TEXT,target_chapter INTEGER,target_verse TEXT);
CREATE INDEX links_path ON links(path);
CREATE INDEX verse_order ON verses(book,chapter,ordinal);
CREATE INDEX heading_order ON headings(book,chapter,ordinal);
CREATE VIRTUAL TABLE verse_search USING fts4(book,chapter,label,text);
'''
def tag(e): return e.tag.rsplit('}', 1)[-1]
def text(e): return ''.join(e.itertext()).replace('\ufeff', '').replace('\u00a0', ' ').strip()
def resolve(source, href):
    u = urlsplit(unquote(href))
    if u.scheme or u.netloc: return None
    p = posixpath.normpath(posixpath.join(posixpath.dirname(source), u.path)) if u.path else source
    if p.startswith(('../','/')): raise ValueError('Reference escapes the EPUB')
    return p, u.fragment

def import_epub(source, output):
    source, output = Path(source), Path(output)
    if output.exists(): raise ValueError('Refusing to overwrite output')
    digest = hashlib.sha256(source.read_bytes()).hexdigest()
    with zipfile.ZipFile(source) as z:
        if len(z.infolist()) > 15000 or sum(i.file_size for i in z.infolist()) > 100_000_000:
            raise ValueError('Source limits exceeded')
        if any(i.flag_bits & 1 for i in z.infolist()) or 'META-INF/encryption.xml' in z.namelist():
            raise ValueError('Encrypted sources are not supported')
        if any(n.startswith('/') or '..' in n.split('/') for n in z.namelist()): raise ValueError('Unsafe ZIP path')
        if z.testzip(): raise ValueError('Corrupt ZIP')
        container = ET.fromstring(z.read('META-INF/container.xml'))
        opf_path = next(e.get('full-path') for e in container.iter() if tag(e) == 'rootfile')
        opf = ET.fromstring(z.read(opf_path))
        items = {i.get('id'): resolve(opf_path, i.get('href'))[0] for i in opf.findall(NS+'manifest/'+NS+'item')}
        spine = [items[i.get('idref')] for i in opf.findall(NS+'spine/'+NS+'itemref')]
        roots = {n: ET.fromstring(z.read(n)) for n in spine if n.endswith(('.html','.xhtml'))}
        quick = next((n for n,r in roots.items() if len([a for a in r.iter() if '#tx-Lib-' in a.get('href','')]) >= 73), None)
        if not quick: raise ValueError('Unsupported Navarra quick index')
        books, book_sources = {}, {}
        for a in roots[quick].iter():
            href = a.get('href',''); m = re.search(r'#tx-Lib-([A-Za-z0-9]+)$', href)
            if not m or m[1] in books: continue
            path, _ = resolve(quick, href)
            title = next((text(e) for e in roots[path].iter() if tag(e) in ('h1','h2') and text(e)), text(a))
            books[m[1]] = title.title();book_sources[m[1]]=path
        if len(books) != 73: raise ValueError('Expected 73 books')
        verses, headings, documents, notes, links, associations = {}, [], [], [], [], set()
        current = None; verse_text = []; source_path = source_id = ''; order = 0; pending_headings = []; pending_aliases = []; aliases = []
        def flush():
            nonlocal current, verse_text
            if current is not None:
                value = ''.join(verse_text).replace('\ufeff','').replace('\u00a0',' ').strip()
                if value:
                    if current in verses: raise ValueError('Duplicate verse '+str(current))
                    verses[current] = (order, value, source_path, source_id)
            current = None; verse_text = []
        for path, root in roots.items():
            body = root.find(X+'body')
            if body is None: continue
            paragraphs = [e for e in body.iter() if tag(e) in ('p','h1','h2','h3','h4','h5','h6')]
            documents.append((path, next((text(e) for e in paragraphs if text(e)), path), '\n\n'.join(text(e) for e in paragraphs if text(e)), z.read(path).decode('utf-8')))
            for el in root.iter():
                ident = el.get('id','')
                if ident.startswith('nt-'): notes.append((path+'#'+ident,path,ident,documents[-1][2]))
                if tag(el) == 'a' and el.get('href'):
                    dest = resolve(path, el.get('href'))
                    if dest:
                        m = VERSE.fullmatch(dest[1]); cm = CHAPTER.fullmatch(dest[1]); canonical = (m or cm) and (m or cm)[1] in books
                        own = VERSE.fullmatch(ident)
                        if own and own[1] in books and dest[1].startswith('nt-'):
                            associations.add((own[1],int(own[2]),own[3],dest[0]+'#'+dest[1]))
                        links.append((path,ident,dest[0],dest[1],text(el),(m or cm)[1] if canonical else '',int((m or cm)[2]) if canonical else 0,m[3] if canonical and m else ''))
            page_notes=[e.get('id') for e in root.iter() if e.get('id','').startswith('nt-')]
            if len(page_notes)==1:
                citation=next((e for e in paragraphs if e.get('class')=='h36'),None)
                if citation is not None:
                    for link in citation.iter():
                        if not link.get('href'): continue
                        target=resolve(path,link.get('href'))
                        match=VERSE.fullmatch(target[1]) if target else None
                        if match and match[1] in books:
                            associations.add((match[1],int(match[2]),match[3],path+'#'+page_notes[0]))
            # Only files containing actual printed verse markers are biblical text.
            actual = [e for e in body.iter() if VERSE.fullmatch(e.get('id','')) and text(e).isdigit()]
            if not actual: flush(); pending_headings.clear(); pending_aliases.clear(); continue
            for p in paragraphs:
                cls = p.get('class','')
                has_marker = any(VERSE.fullmatch(e.get('id','')) and text(e).isdigit() for e in p.iter())
                if not has_marker and (cls == 'h5' or tag(p) in ('h1','h2','h3','h4','h5','h6')):
                    # Pericope headings are kept independently, never concatenated into a verse.
                    pending_headings.append((text(p),path,p.get('id','')))
                    # A pericope's comment may be linked beside an empty verse anchor.
                    anchors=[VERSE.fullmatch(e.get('id','')) for e in p.iter()]
                    anchor=next((a for a in anchors if a and a[1] in books),None)
                    if anchor:
                        for e in p.iter():
                            if e.get('href'):
                                dest=resolve(path,e.get('href'))
                                if dest and dest[1].startswith('nt-'):
                                    associations.add((anchor[1],int(anchor[2]),anchor[3],dest[0]+'#'+dest[1]))
                    continue
                # Preserve paragraphs continuing a verse, including poetry with publisher-specific classes.
                if not has_marker and current is None: continue
                def visit(e):
                    nonlocal current, verse_text, order, source_path, source_id
                    ident = e.get('id',''); match = VERSE.fullmatch(ident)
                    if tag(e)=='b' and e.get('class')=='si' and text(e).isdigit():
                        pending_aliases.append(text(e));return
                    if match and match[4]=='p' and re.fullmatch(r'\(\d+\)',text(e)):
                        if current: aliases.append((*current,text(e),path,ident))
                        return
                    if match and text(e).isdigit() and match[1] in books:
                        flush(); order += 1; current = (match[1],int(match[2]),match[3]); source_path=path;source_id=ident
                        for alias in pending_aliases: aliases.append((*current,alias,path,ident))
                        pending_aliases.clear()
                        for heading in pending_headings: headings.append((*current,order,*heading))
                        pending_headings.clear()
                        href=e.get('href')
                        if href:
                            dest=resolve(path,href)
                            if dest and dest[1].startswith('nt-'): associations.add((*current,dest[0]+'#'+dest[1]))
                        return
                    if ident.startswith('tx-Cap-') and text(e): return
                    if current is not None and e.text: verse_text.append(e.text)
                    for child in e:
                        visit(child)
                        if current is not None and child.tail: verse_text.append(child.tail)
                visit(p)
                if current is not None: verse_text.append('\n')
            # A verse may continue across a split file; flush only at a book index or at end.
        flush()
        if set(v[0] for v in verses) != set(books) or len(verses) < 30000: raise ValueError('Incomplete verse extraction')
        for b in books:
            chapters = sorted({c for book,c,v in verses if book == b})
            if chapters != list(range(min(chapters),max(chapters)+1)): raise ValueError('Missing chapter '+b)
        note_ids = {n[0] for n in notes}
        unresolved = sorted({a[3] for a in associations if a[3] not in note_ids})
        chapter_keys={(b,c) for b,c,v in verses}
        metadata = {'schema':'1','edition_id':'navarra-2017','title':'Biblia de Navarra','language':'es',
            'versification':'navarra-2017-source','source_sha256':digest,'source_format':'EPUB','editorial_format':'MinisteriumTeX-bible-v1',
            'copyright':'© 1997-2016 Facultad de Teología, Universidad de Navarra / EUNSA. ISBN 9788431355623',
            'use_scope':'personal-local-import','redistribution':'permission-not-provided',
            'book_sources':json.dumps(book_sources,ensure_ascii=False),'books':str(len(books)),'verse_aliases':str(len(aliases)),'verses':str(len(verses)),'notes':str(len(notes)),
            'notes_without_verse_link':str(len(note_ids-{a[3] for a in associations})),'unresolved_notes':json.dumps(unresolved,ensure_ascii=False),
            'unresolved_references':str(sum(1 for l in links if l[5] and ((l[5],l[6],l[7]) not in verses if l[7] else (l[5],l[6]) not in chapter_keys)))}
        try:
            with sqlite3.connect(output) as db:
                db.executescript(SCHEMA)
                db.executemany('INSERT INTO metadata VALUES (?,?)', metadata.items())
                db.executemany('INSERT INTO books VALUES (?,?,?)',[(b,t,i) for i,(b,t) in enumerate(books.items())])
                db.executemany('INSERT INTO verses VALUES (?,?,?,?,?,?,?)', [(*k,*v) for k,v in verses.items()])
                db.executemany('INSERT INTO verse_search VALUES (?,?,?,?)',[(b,c,v,data[1]) for (b,c,v),data in verses.items()])
                db.executemany('INSERT INTO headings VALUES (?,?,?,?,?,?,?)',headings)
                db.executemany('INSERT INTO verse_alias VALUES (?,?,?,?,?,?)',aliases)
                db.executemany('INSERT INTO documents VALUES (?,?,?,?)',documents)
                db.executemany('INSERT OR IGNORE INTO notes VALUES (?,?,?,?)',notes)
                db.executemany('INSERT INTO verse_notes VALUES (?,?,?,?)',sorted(associations))
                db.executemany('INSERT INTO links VALUES (?,?,?,?,?,?,?,?)',links)
                assert db.execute('PRAGMA integrity_check').fetchone()[0]=='ok'
        except Exception:
            output.unlink(missing_ok=True);raise
        return metadata
def export_tex(module, output):
    from compile_ministerium_tex import parse
    output=Path(output)
    if output.exists(): raise ValueError('Refusing to overwrite editorial output')
    with sqlite3.connect('file:'+str(Path(module).resolve())+'?mode=ro',uri=True) as db:
        meta=dict(db.execute('SELECT key,value FROM metadata'))
        def command(kind,*fields):
            if any(any(c in value for c in '{}\\') for value in fields):
                raise ValueError('Editorial text requires an explicit escaping profile')
            return '\\'+kind+''.join('{'+value+'}' for value in fields)+'\n'
        lines=[command('documento',meta['edition_id'],meta['title'],meta['language'],'EUNSA','2017',meta['source_sha256'])]
        for book,chapter,label,text in db.execute('SELECT book,chapter,label,text FROM verses ORDER BY ordinal'):
            lines.append(command('biblia',f"{meta['edition_id']}.{book.lower()}.{chapter}.{label}",f'{book} {chapter},{label}',text))
        for identifier,body in db.execute('SELECT id,body FROM notes ORDER BY id'):
            stable=hashlib.sha256(identifier.encode()).hexdigest()[:24]
            lines.append(command('notabiblica',meta['edition_id']+'.note.'+stable,identifier,body))
        for book,chapter,label,text,path,identifier in db.execute('SELECT book,chapter,before_label,text,source_path,source_id FROM headings ORDER BY ordinal'):
            stable=hashlib.sha256((book+str(chapter)+label+path+identifier+text).encode()).hexdigest()[:24]
            lines.append(command('titulobiblico',meta['edition_id']+'.heading.'+stable,f'{book} {chapter},{label}',text))
        if db.execute("SELECT 1 FROM sqlite_master WHERE name='verse_alias'").fetchone():
            for book,chapter,label,alias,path,identifier in db.execute('SELECT book,chapter,label,alias,source_path,source_id FROM verse_alias'):
                stable=hashlib.sha256((book+str(chapter)+label+path+identifier+alias).encode()).hexdigest()[:24]
                lines.append(command('numeracionbiblica',meta['edition_id']+'.numbering.'+stable,f'{book} {chapter},{label}',alias))
    editorial=''.join(lines)
    parsed=parse(editorial)
    output.write_text(editorial)
    return len(parsed['units'])

if __name__ == '__main__':
    parser=argparse.ArgumentParser();parser.add_argument('source');parser.add_argument('output');parser.add_argument('--tex-output');args=parser.parse_args()
    print(json.dumps(import_epub(args.source,args.output),ensure_ascii=False,indent=2))
    if args.tex_output: print('Editorial semantic units:',export_tex(args.output,args.tex_output))
