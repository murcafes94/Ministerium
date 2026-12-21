import json
import unittest
from compile_late_advent import ROOT, ASSETS, compile_editorial

class LateAdventEditorialTest(unittest.TestCase):
    def setUp(self):
        self.source = (ROOT / 'editorial/temporal-adviento.tex').read_text()
    def test_generated_references_match_packaged_asset(self):
        self.assertEqual(compile_editorial(self.source),
                         json.loads((ASSETS / 'semantic/hours-late-advent.json').read_text()))
    def test_rejects_commands_paths_and_collisions(self):
        for bad in [self.source + '\\input{/etc/passwd}',
                    self.source + '\n' + self.source.splitlines()[0],
                    self.source.replace('OEBPS/Text/index_split_138.html', '../outside.html')]:
            with self.assertRaises(ValueError): compile_editorial(bad)

if __name__ == '__main__': unittest.main()
