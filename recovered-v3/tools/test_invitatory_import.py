"""The date and variant of an Invitatory come from its own Office file."""
import unittest
from build_daily_hours import extract_invitatory


class InvitatoryImportTest(unittest.TestCase):
    heading = 'Si el Oficio de Lectura es la primera oración del día:'
    invitation = (heading + '\n\nV. Señor abre mis labios\nR. Y mi boca proclamará tu alabanza'
                  '\n\nSe añade el Salmo del Invitatorio con la siguiente antífona:\n\nAnt. Texto de control.')
    continuation = 'Si antes del Oficio de lectura se ha rezado ya alguna otra Hora:\n\nV. Dios mío, ven en mi auxilio'

    def test_inline_single_verse_and_boundary(self):
        for separator in ('\n', '\n\n'):
            office = 'OFICIO DE LECTURA\n\n' + self.invitation + separator + self.continuation
            self.assertEqual(self.invitation, extract_invitatory(office))

    def test_dedicated_heading_is_preserved(self):
        standalone = self.invitation.replace(self.heading, 'INVITATORIO\n\nSi ésta es la primera oración del día:')
        self.assertEqual(standalone, extract_invitatory(standalone + '\n\nHimno: Prueba'))

    def test_does_not_infer_an_antiphon_from_psalmody_or_ambiguous_text(self):
        office = self.invitation + '\n' + self.continuation
        for text in (self.invitation, office + '\n' + office, office.replace('Señor abre mis labios', 'Otro'),
                     office.replace('Ant.', 'Salmo 94'), office.replace('Ant.', 'Ant. Uno\nAnt.'),
                     'INVITATORIO\nINVITATORIO\n' + office,
                     'OFICIO DE LECTURA\nLa Vigilia pascual reemplaza el Oficio.\nHimno: Prueba\nAnt. Texto'):
            self.assertIsNone(extract_invitatory(text))
