import unittest

from import_bible_osis import import_osis

META = {"editionId": "test", "title": "Prueba", "language": "es", "versification": "test",
        "rightsEvidence": "fixture sintética", "useScope": "private-review"}


def document(body):
    return f'<osis xmlns="http://www.bibletechnologies.net/2003/OSIS/namespace"><osisText>{body}</osisText></osis>'.encode()


class ImportTest(unittest.TestCase):
    def test_preserves_note_and_typed_reference(self):
        value = import_osis(document('<verse osisID="Gen.1.1">Texto de prueba<note>Nota <reference osisRef="Gen.1.2">otra unidad</reference></note></verse>'), META)
        self.assertEqual(value["verses"][0]["references"], ["Gen.1.2"])
        self.assertIn("Nota", value["verses"][0]["osisXml"])
        self.assertEqual(len(value["sourceSha256"]), 64)

    def test_rejects_duplicate_verses_and_milestones(self):
        for text in ('<verse osisID="Gen.1.1"/><verse osisID="Gen.1.1"/>',
                     '<verse osisID="Gen.1.1" sID="Gen.1.1"/>'):
            with self.assertRaises(ValueError):
                import_osis(document(text), META)

    def test_requires_rights_and_rejects_doctype(self):
        with self.assertRaises(ValueError):
            import_osis(document('<verse osisID="Gen.1.1"/>'), {})
        with self.assertRaises(ValueError):
            import_osis(b'<!DOCTYPE osis>' + document('<verse osisID="Gen.1.1"/>'), META)
