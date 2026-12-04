#!/usr/bin/env python3
"""Compile the local invitatory into identified liturgical units."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import xml.etree.ElementTree as ET

from compile_ministerium_tex import COMMAND


def compile_document(editorial, assets):
    commands = []
    offset = 0
    for match in COMMAND.finditer(editorial):
        if editorial[offset:match.start()].strip():
            raise ValueError("Sintaxis inválida")
        commands.append((match[1], re.findall(r"\{([^{}]*)\}", match[2])))
        offset = match.end()
    if editorial[offset:].strip() or not commands or commands[0][0] != "invitatorio":
        raise ValueError("Falta la declaración del Invitatorio")
    identifier, language, source = commands[0][1]
    raw = (assets / source).read_bytes()
    root = ET.fromstring(raw)
    nodes = list(root.find("{*}body"))

    def text(node):
        for br in node.iter("{*}br"):
            br.tail = "\n" + (br.tail or "")
        return "\n".join(" ".join(line.split()) for line in "".join(node.itertext()).split("\n")).strip()

    texts = [text(node) for node in nodes]
    positions = {node.get("id"): i for i, node in enumerate(nodes) if node.get("id")}
    result = {"schema": 1, "id": identifier, "language": language, "sourcePath": source,
              "sha256": hashlib.sha256(raw).hexdigest(), "psalms": {}, "forms": {}}
    for kind, fields in commands[1:]:
        if kind == "salmo":
            number, anchor = fields
            index = positions[anchor]
            title, subtitle = texts[index].split("\n", 1)
            if title != f"Salmo {number}":
                raise ValueError(f"El ancla no corresponde a {title}")
            verses = []
            for node, paragraph in zip(nodes[index + 2:], texts[index + 2:]):
                if node.tag.endswith("}hr") or paragraph.startswith(("Salmo ", "Si para el Invitatorio")):
                    break
                if paragraph:
                    verses.append(paragraph)
            if not verses or not texts[index + 1]:
                raise ValueError(f"Salmo incompleto: {number}")
            result["psalms"][number] = {"id": f"{identifier}.salmo.{number}", "anchor": anchor,
                                         "title": title, "subtitle": subtitle,
                                         "reference": texts[index + 1], "stanzas": verses}
        elif kind == "formulario":
            name, anchor = fields
            index = positions[anchor]
            invocation, rubric, antiphon = texts[index + 1:index + 4]
            if "abre mis labios" not in invocation or "antífona" not in rubric:
                raise ValueError(f"Formulario inválido: {anchor}")
            result["forms"][name] = {"id": f"{identifier}.{name}", "anchor": anchor,
                                     "invocation": invocation, "antiphon": antiphon, "rubric": rubric}
        elif kind == "doxologia":
            result["doxology"] = (assets / fields[0]).read_text(encoding="utf-8").strip()
        else:
            raise ValueError(f"Comando no reconocido: {kind}")
    if set(result["psalms"]) != {"94", "99", "66", "23"} or len(result["forms"]) != 2 or not result.get("doxology"):
        raise ValueError("Faltan unidades editoriales")
    return result


if __name__ == "__main__":
    base = Path(__file__).resolve().parent.parent
    assets = base / "app/src/main/assets"
    document = compile_document((base / "editorial/invitatorio.tex").read_text(encoding="utf-8"), assets)
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    output = assets / "ministerium-tex/invitatorio.json"
    rendered = json.dumps(document, ensure_ascii=False, indent=2) + "\n"
    if parser.parse_args().check:
        if output.read_text(encoding="utf-8") != rendered:
            raise SystemExit("El Invitatorio generado difiere del índice publicado")
    else:
        output.write_text(rendered, encoding="utf-8")
