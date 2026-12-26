#!/usr/bin/env python3
"""Import dated offices without inventing dates or combining celebrations."""
import argparse, datetime, hashlib, json, re, subprocess
from urllib.parse import unquote, urlsplit
from html.parser import HTMLParser
from pathlib import Path
REPO='https://github.com/liturgiadelashoras/liturgiadelashoras.github.io.git'
COMMIT='45ea5e0c73c6df1b312f75c7f79cd5889e81d4cd'
MONTHS=dict(zip('ene feb mar abr may jun jul ago sep oct nov dic'.split(),range(1,13)))
HOURS={'office':'oficio','lauds':'laudes','terce':'tercia','sext':'sexta','none':'nona','vespers':'visperas','compline':'completas'}
class Text(HTMLParser):
 def __init__(self,index=False):
  super().__init__(convert_charrefs=True);self.active=False;self.skip=0;self.parts=[];self.index=index
 def handle_starttag(self,tag,attrs):
  attrs=dict(attrs)
  if tag=='div' and attrs.get('id')=='cuerpo':self.active=True
  if self.active and self.index and tag=='table':self.active=False
  if tag in ('a','script','style'):self.skip+=1
  if self.active and not self.skip and tag=='br':self.parts.append('\n')
 def handle_endtag(self,tag):
  if tag in ('a','script','style'):self.skip=max(0,self.skip-1)
  if tag=='body':self.active=False
 def handle_data(self,data):
  if self.active and not self.skip:self.parts.append(re.sub(r'\s+',' ',data))
 def text(self):
  s=''.join(self.parts).replace('\xa0',' ')
  s='\n'.join(re.sub(r'[ \t]+',' ',x).strip() for x in s.split('\n'))
  return re.sub(r'\n{3,}','\n\n',s).strip()
def extract(file,index=False):
 raw=file.read_bytes()
 try:s=raw.decode('utf-8')
 except UnicodeDecodeError:s=raw.decode('cp1252', errors='strict')
 p=Text(index);p.feed(s);return p.text()
class IndexLinks(HTMLParser):
 def __init__(self):
  super().__init__()
  self.links = []

 def handle_starttag(self, tag, attrs):
  href = dict(attrs).get('href')
  if tag != 'a' or not href:
   return
  url = urlsplit(href)
  if not url.scheme and not url.netloc and url.path:
   self.links.append(unquote(url.path))


def dated_folders(source):
 for year in (2026, 2027):
  for month in sorted((source / 'sync' / str(year)).glob('*')):
   if month.name not in MONTHS or not month.is_dir():
    continue
   for folder in sorted(month.iterdir()):
    if not folder.is_dir() or not folder.name.isdigit():
     continue
    try:
     date = datetime.date(year, MONTHS[month.name], int(folder.name)).isoformat()
    except ValueError:
     continue
    yield date, folder


def variant_folders(folder):
 yield folder
 for child in sorted(folder.iterdir()):
  if child.is_dir() and child.name.isascii() and child.name.isdigit():
   yield from variant_folders(child)


def source_indexes(choice):
 index = choice / 'index.htm'
 if not index.is_file():
  return '', []
 links = IndexLinks()
 links.feed(index.read_bytes().decode('cp1252', errors='replace'))
 return extract(index, True), sorted(set(links.links))


def extract_invitatory(text):
 """Accept only a single, delimited opening of the same Office of Readings."""
 markers = list(re.finditer(r'(?im)^INVITATORIO[ \t]*$', text))
 inline = list(re.finditer(
     r'(?im)^Si el Oficio de Lectura es la primera oración del día:[ \t]*$', text))
 if len(markers) > 1 or len(inline) > 1 or not (markers or inline):
  return None
 tail = text[(markers or inline)[0].start():]
 stop = re.search(r'(?im)^(?:Si antes (?:se ha rezado|del Oficio de lectura se ha rezado)|Himno\s*:)', tail)
 if not stop:
  return None
 invitation = tail[:stop.start()].strip()
 if not markers:
  # Without the heading, require the source's complete invocation and rubric.
  # A psalm antiphon or a different form is never a substitute.
  pattern = (r'(?i)Si el Oficio de Lectura es la primera oración del día:\s+'
             r'V\. Señor,? abre mis labios\.?\s+R\. Y mi boca proclamará tu alabanza\.?\s+'
             r'Se añade el Salmo del Invitatorio con la siguiente antífona:\s+'
             r'Ant\. [^\n]+')
  if not re.fullmatch(pattern, invitation):
   return None
 return invitation if len(invitation) > 70 else None


def build(source, output, audit=None):
 output.mkdir(parents=True, exist_ok=True)
 days, records, written = {}, [], set()
 commit = subprocess.check_output(['git', '-C', str(source), 'rev-parse', 'HEAD'],
                                  text=True).strip()
 def save(asset, payload):
  if asset in written:
   raise ValueError('Duplicate office identity: ' + asset)
  written.add(asset)
  target = output / asset
  target.parent.mkdir(parents=True, exist_ok=True)
  target.write_text(json.dumps(payload, ensure_ascii=False, separators=(',', ':')) + '\n',
                    encoding='utf-8')

 for date, folder in dated_folders(source):
  if date in days:
   raise ValueError('Duplicate date: ' + date)
  options = []
  for choice in variant_folders(folder):
   hours = {}
   variant = '-'.join(choice.relative_to(folder).parts) if choice != folder else 'day'
   identity = choice.relative_to(source).as_posix()
   title, index_links = source_indexes(choice)
   duplicate_invitatories = []
   for key, stem in HOURS.items():
    file = choice / (stem + '.htm')
    if not file.is_file():
     continue
    text = extract(file)
    if len(text) < 200:
     raise ValueError('Office body missing: ' + str(file))
    asset = f'{date}/{variant}/{key}.json'
    payload = {'date': date, 'hour': key,
               'sourcePath': file.relative_to(source).as_posix(),
               'sourceSha256': hashlib.sha256(file.read_bytes()).hexdigest(),
               'paragraphs': text.split('\n\n')}
    save(asset, payload)
    hours[key] = asset
    markers = list(re.finditer(r'(?im)^INVITATORIO\s*$', text))
    if len(markers) > 1:
     duplicate_invitatories.append(key)
    if key == 'office' and (invitation := extract_invitatory(text)):
     invasset = f'{date}/{variant}/invitatory.json'
     save(invasset, dict(payload, hour='invitatory', paragraphs=invitation.split('\n\n')))
     hours['invitatory'] = invasset
   records.append({
       'date': date, 'formId': identity, 'variant': variant,
       'title': '\n'.join(title.splitlines()[:7]), 'hours': hours,
       'indexPath': identity + '/index.htm' if title or index_links else None,
       'indexLinks': index_links,
       'missingIndexTargets': [link for link in index_links
                               if not link.startswith('/') and not (choice / link).exists()],
       'missingHours': sorted((set(HOURS) | {'invitatory'}) - hours.keys()),
       'duplicateInvitatoryHeadings': duplicate_invitatories,
   })
   if hours:
    options.append({'id': identity, 'title': title or 'Oficio publicado para ' + date,
                    'variant': variant, 'hours': hours})
  if options:
   days[date] = {'date': date, 'options': options}
 years = sorted({int(date[:4]) for date in days})
 manifest = {'schema': 1, 'repository': REPO, 'commit': commit, 'years': years,
             'firstDate': min(days), 'lastDate': max(days), 'officeCount': len(written),
             'days': days}
 if len(years) == 1:
  manifest['year'] = years[0]
 (output / 'manifest.json').write_text(json.dumps(manifest, ensure_ascii=False, separators=(',', ':')) + '\n',
                                       encoding='utf-8')
 if audit:
  audit.write_text(json.dumps({'commit': commit, 'forms': records}, ensure_ascii=False, indent=2) + '\n',
                   encoding='utf-8')
 print(f'Daily offices: {len(days)} dates, {len(written)} offices ({min(days)} — {max(days)})')
if __name__=='__main__':
 a=argparse.ArgumentParser();a.add_argument('--source',type=Path);a.add_argument('--audit',type=Path);a.add_argument('--output',type=Path,default=Path('app/src/main/assets/hours-daily'));args=a.parse_args()
 source=args.source or Path('tools/cache/daily-hours-source')
 if not args.source:
  if not (source/'.git').exists():subprocess.run(['git','clone','--no-checkout',REPO,str(source)],check=True)
  subprocess.run(['git','-C',str(source),'checkout','--detach',COMMIT],check=True)
 build(source,args.output,args.audit)
