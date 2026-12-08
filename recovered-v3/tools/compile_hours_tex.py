#!/usr/bin/env python3
"""Compile explicit, ordered MinisteriumTeX Hours sections against the local corpus."""
import argparse
import hashlib
import json
from pathlib import Path
import re

from compile_ministerium_tex import COMMAND, IDENTIFIER

ROLES = {"HEADING", "HYMN", "PSALMODY", "READING", "FIRST_READING", "SECOND_READING",
         "RESPONSORY", "CANTICLE", "INTERCESSIONS", "PRAYER"}
SECTION_ORDER = {
    "office": ["HEADING", "HYMN", "PSALMODY", "FIRST_READING", "RESPONSORY",
               "SECOND_READING", "RESPONSORY", "PRAYER"],
    "lauds": ["HEADING", "HYMN", "PSALMODY", "READING", "RESPONSORY",
              "CANTICLE", "INTERCESSIONS", "PRAYER"],
}
SECTION_ORDER["vespers"] = SECTION_ORDER["lauds"]
ASSET = re.compile(r"\d{4}-\d{2}-\d{2}/(?:day|\d+(?:-\d+)*)/(?:office|lauds|vespers)\.json")


def compile_sections(editorial, corpus):
    offices = {}
    current = None
    position = 0
    ids = set()
    paragraphs = []
    for match in COMMAND.finditer(editorial):
        if editorial[position:match.start()].strip():
            raise ValueError("Sintaxis editorial inválida")
        position = match.end()
        command, arguments = match[1], re.findall(r"\{([^{}\\]*)\}", match[2])
        if command == "oficio" and len(arguments) == 2:
            identifier, asset = arguments
            if not ASSET.fullmatch(asset) or asset in offices or not IDENTIFIER.fullmatch(identifier):
                raise ValueError(f"Oficio inválido: {asset}")
            raw = (corpus / asset).read_bytes()
            source = json.loads(raw)
            if source["date"] != asset.split("/")[0] or source["hour"] != Path(asset).stem:
                raise ValueError(f"Fuente incompatible: {asset}")
            paragraphs = source["paragraphs"]
            current = {"id": identifier, "sha256": hashlib.sha256(raw).hexdigest(),
                       "count": len(source["paragraphs"]), "sections": []}
            offices[asset] = current
        elif command == "seccion" and len(arguments) == 4 and current is not None:
            name, role, start, end = arguments
            identifier = f"{current['id']}.{name}"
            if not IDENTIFIER.fullmatch(identifier) or identifier in ids or role not in ROLES:
                raise ValueError(f"Sección inválida: {identifier}")
            first, stop = int(start), int(end)
            previous = current["sections"][-1]["end"] if current["sections"] else 0
            if first != previous or not first < stop <= current["count"]:
                raise ValueError(f"Intervalo discontinuo: {identifier}")
            ids.add(identifier)
            current["sections"].append({"id": identifier, "role": role, "start": first, "end": stop})
        elif command == "unidadsalmodica" and len(arguments) == 5 and current is not None:
            name, start, heading, doxology, end = arguments
            identifier = f"{current['id']}.salmodia.{name}"
            first, title, gloria, stop = map(int, (start, heading, doxology, end))
            section = current["sections"][-1]
            if (identifier in ids or not IDENTIFIER.fullmatch(identifier)
                    or section["role"] != "PSALMODY"
                    or not section["start"] <= first < title < stop - 1 < section["end"]
                    or gloria != -1 and not title < gloria < stop - 1):
                raise ValueError(f"Unidad salmódica inválida: {identifier}")
            units = section.setdefault("psalmodyUnits", [])
            if units and first < units[-1]["end"]:
                raise ValueError(f"Unidades superpuestas: {identifier}")
            normalize_ant = lambda line: re.sub(r"^Ant(?: [123])?\.\s*", "", line, flags=re.I).strip()
            if (not paragraphs[first].startswith("Ant") or not paragraphs[stop - 1].startswith("Ant")
                    or normalize_ant(paragraphs[first]) != normalize_ant(paragraphs[stop - 1])
                    or not re.match(r"^(Salmo \d+|Cántico:)", paragraphs[title], re.I)
                    or gloria >= 0 and not paragraphs[gloria].startswith("Gloria al Padre")):
                raise ValueError(f"Texto incompatible con la unidad: {identifier}")
            ids.add(identifier)
            units.append({"id": identifier, "start": first, "heading": title, "doxology": gloria, "end": stop})
        else:
            raise ValueError(f"Comando inválido: {command}")
    if editorial[position:].strip() or not offices:
        raise ValueError("Documento editorial vacío o incompleto")
    for asset, office in offices.items():
        if not office["sections"] or office["sections"][-1]["end"] != office["count"]:
            raise ValueError(f"El oficio no abarca toda la fuente: {asset}")
        if [section["role"] for section in office["sections"]] != SECTION_ORDER[Path(asset).stem]:
            raise ValueError(f"Orden editorial inválido: {asset}")
    return {"schema": 1, "offices": offices}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("editorial", type=Path)
    parser.add_argument("corpus", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    bundle = compile_sections(args.editorial.read_text(encoding="utf-8"), args.corpus)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(bundle, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
