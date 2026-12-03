import json
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from audit_hours_reference import audit, inspect_option


def write_hour(folder, file, text):
    folder.mkdir(parents=True, exist_ok=True)
    (folder / file).write_text(f'<body><div id="cuerpo">{text}</div></body>', encoding="utf-8")


class AuditHoursReferenceTest(unittest.TestCase):
    def test_does_not_count_an_invitatory_remission_as_a_separate_hour(self):
        with TemporaryDirectory() as working:
            folder = Path(working)
            write_hour(folder, "oficio.htm",
                       "Se añade el Salmo del Invitatorio.<br>Himno: " + "Texto. " * 40)
            available, _, reason = inspect_option(folder)
            self.assertEqual({"office"}, set(available))
            self.assertIn("mención sin encabezado", reason)

    def test_reports_named_invitatory_and_rejects_an_empty_other_hour(self):
        with TemporaryDirectory() as working:
            folder = Path(working)
            write_hour(folder, "oficio.htm",
                       "INVITATORIO<br><br>" + "Texto. " * 40 + "<br><br>Himno: Ejemplo")
            write_hour(folder, "laudes.htm", "Vacío")
            available, short, reason = inspect_option(folder)
            self.assertEqual({"office", "invitatory"}, set(available))
            self.assertEqual({"lauds"}, short)
            self.assertEqual("encabezado antes del himno", reason)

    def test_does_not_complete_a_formulary_with_hours_from_another_variant(self):
        with TemporaryDirectory() as working:
            root = Path(working)
            installed = root / "installed"
            installed.mkdir()
            (installed / "manifest.json").write_text(json.dumps({"days": {}}))
            day = root / "sync/2026/ene/01"
            write_hour(day / "1", "laudes.htm", "Texto. " * 40)
            write_hour(day / "2", "visperas.htm", "Texto. " * 40)
            rows, _, _ = audit(root, installed, 2026)
            self.assertEqual(365, len(rows))
            self.assertEqual(2, rows[0]["variantes_legibles_referencia"])
            self.assertEqual("sync/2026/ene/01/1", rows[0]["variante_referencia"])
            self.assertIn("vespers", rows[0]["faltan_referencia_con_regla_actual"].split("|"))


if __name__ == "__main__":
    unittest.main()
