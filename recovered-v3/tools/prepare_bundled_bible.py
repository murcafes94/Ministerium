"""Prepare a lossless native-reader projection; never modify the editorial master."""
import argparse, fnmatch, hashlib, json, lzma, re, shutil, sqlite3, tempfile
from pathlib import Path


def prepare(source, output):
    if output.exists():
        raise ValueError('Output already exists')
    output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=output.parent) as temp:
        runtime = Path(temp) / 'runtime.sqlite'
        shutil.copy2(source, runtime)
        db = sqlite3.connect(runtime)
        assert db.execute('pragma integrity_check').fetchone()[0] == 'ok'
        assert db.execute("select value from metadata where key='edition_id'").fetchone()[0] == 'navarra-2017'
        # Verses, notes, headings, links and all original anchors remain unchanged.
        # The native UI only reads document bodies for linked introductions.
        books = json.loads(db.execute("select value from metadata where key='book_sources'").fetchone()[0])
        keep = set()
        for index in set(books.values()):
            row = db.execute("select target_path from links where path=? and label like 'Introducc%' limit 1", (index,)).fetchone()
            if not row:
                raise ValueError('Missing introduction link')
            pattern = re.sub(r'_split_[0-9]+\.html$', '_split_*', row[0])
            keep.update(row[0] for row in db.execute('select path from documents where path glob ?', (pattern,)))
        for path, in db.execute('select path from documents').fetchall():
            if path not in keep:
                db.execute('delete from documents where path=?', (path,))
        # Exact source XML stays in the unmodified private editorial master/EPUB.
        db.execute("update documents set source_xml=''")
        db.execute('drop table verse_search')
        db.execute("insert or replace into metadata values ('storage_profile','native-runtime-v1')")
        db.commit()
        db.execute('vacuum')
        original = sqlite3.connect(f'file:{Path(source).resolve()}?mode=ro', uri=True)
        for table in ('books', 'verses', 'headings', 'notes', 'verse_notes', 'links', 'verse_alias'):
            a = original.execute('select * from ' + table + ' order by rowid')
            b = db.execute('select * from ' + table + ' order by rowid')
            while True:
                x, y = a.fetchmany(500), b.fetchmany(500)
                if x != y:
                    raise ValueError('Native text or anchor changed: ' + table)
                if not x:
                    break
        for path in keep:
            assert original.execute('select body from documents where path=?', (path,)).fetchone() == db.execute('select body from documents where path=?', (path,)).fetchone()
        assert db.execute('pragma integrity_check').fetchone()[0] == 'ok'
        original.close(); db.close()
        sha = hashlib.sha256()
        with runtime.open('rb') as stream, lzma.open(output, 'wb', preset=6) as compressed:
            for chunk in iter(lambda: stream.read(65536), b''):
                sha.update(chunk); compressed.write(chunk)
        output.with_suffix('.sha256').write_text(sha.hexdigest() + '\n', encoding='ascii')
        print('Native projection verified:', len(keep), 'introduction documents;', output.stat().st_size, 'compressed bytes')


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--source', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    prepare(args.source, args.output)
