"""Compile source references, not replacement texts, for the Advent remissions.
Uses the installed corpus. PDF I pp. 164-211 is the structural comparison source.
"""
import json
import re
from html.parser import HTMLParser
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'app/src/main/assets'
class Paragraphs(HTMLParser):
    def __init__(self): super().__init__(); self.depth = 0; self.current = ''; self.items = []
    def handle_starttag(self, tag, attrs):
        if tag in ('p', 'h1', 'h2', 'h3', 'h4', 'h5', 'h6'): self.depth += 1; self.current = ''
        if tag == 'br' and self.depth: self.current += ' '
    def handle_data(self, text):
        if self.depth: self.current += text
    def handle_endtag(self, tag):
        if tag in ('p', 'h1', 'h2', 'h3', 'h4', 'h5', 'h6') and self.depth:
            self.items.append(re.sub(r'\s+', ' ', self.current).strip()); self.depth -= 1

def compile_plan():
    corpus = ASSETS / 'hours-clean/advent'
    days = {}
    for source in sorted((corpus / 'OEBPS/Text').glob('*.html')):
        p = Paragraphs(); p.feed(source.read_text())
        texts = p.items
        day = next((re.fullmatch(r'DÍA (1[7-9]|2[0-4]) DE DICIEMBRE', t) for t in texts[:3]
                    if re.fullmatch(r'DÍA (1[7-9]|2[0-4]) DE DICIEMBRE', t)), None)
        if not day: continue
        key = next((k for label, k in [('OFICIO DE LECTURA', 'office'), ('LAUDES', 'lauds'),
                    ('HORA INTERMEDIA', 'middle'), ('VÍSPERAS', 'vespers')] if label in texts[:4]), None)
        if key:
            target = days.setdefault(day[1], {})
            if key in target: raise ValueError(f'Duplicate {day[1]} {key}')
            target[key] = str(source.relative_to(corpus))
    assert set(days) == set(map(str, range(17, 25)))
    for day, hours in days.items():
        assert set(hours) == ({'office', 'lauds', 'middle'} if day == '24'
                              else {'office', 'lauds', 'middle', 'vespers'})
    weekdays = {}
    late = False
    for line in (corpus / 'toc.tsv').read_text().splitlines():
        if line.startswith('#'): continue
        title, path, fragment, depth = line.split('\t')
        if title == 'SEMANA III (desde 17/12)': late = True
        if late and title.endswith((' III', ' IV')) and title.split(' ')[0] in [
                'DOMINGO', 'LUNES', 'MARTES', 'MIÉRCOLES', 'JUEVES', 'VIERNES', 'SÁBADO']:
            weekdays[title] = path
    assert len(weekdays) == 14
    return {'schema': 1, 'id': 'hours:advent:december-17-24',
            'source': 'hours-clean/advent', 'comparison': 'PDF tomo I, pp. 164-211; edición 2011',
            'days': days, 'weekdays': weekdays}
def compile_editorial(text):
    days, weekdays = {}, {}
    for line in text.splitlines():
        if not line.strip():
            continue
        match = re.fullmatch(r'\\horatemporal\{(1[7-9]|2[0-4])\}\{(office|lauds|middle|vespers)\}\{(OEBPS/Text/[a-z0-9_]+\.html)\}', line)
        if match:
            day, hour, path = match.groups()
            if hour in days.setdefault(day, {}):
                raise ValueError('Repeated dated hour')
            days[day][hour] = path
            continue
        match = re.fullmatch(r'\\salteriotemporal\{([^{}\\]+)\}\{(OEBPS/Text/[a-z0-9_]+\.html)\}', line)
        if not match:
            raise ValueError('Unsupported editorial command')
        name, path = match.groups()
        if name in weekdays:
            raise ValueError('Repeated psalter reference')
        weekdays[name] = path
    inventory = compile_plan()
    if days != inventory['days'] or weekdays != inventory['weekdays']:
        raise ValueError('Editorial references disagree with installed source headings')
    inventory['editorial'] = 'editorial/temporal-adviento.tex'
    return inventory

if __name__ == '__main__':
    target = ASSETS / 'semantic/hours-late-advent.json'
    data = compile_editorial((ROOT / 'editorial/temporal-adviento.tex').read_text())
    target.write_text(json.dumps(data, ensure_ascii=False, indent=2) + '\n')
    print('Compiled 8 dates, 31 dated hour sources and 14 psalter/season entries')
