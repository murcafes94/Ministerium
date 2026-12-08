#!/usr/bin/env python3
"""Stage caller-supplied OSIS as neutral JSON for review. Does not publish a module."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import xml.etree.ElementTree as ET

NS = "{http://www.bibletechnologies.net/2003/OSIS/namespace}"
ID = re.compile(r"[1-4]?[A-Za-z][A-Za-z0-9]*\.[1-9]\d*\.[1-9]\d*[a-z]?")


def import_osis(raw, metadata):
    fields = ("editionId", "title", "language", "versification", "rightsEvidence", "useScope")
    if not all(isinstance(metadata.get(field), str) and metadata[field].strip() for field in fields):
        raise ValueError("Faltan metadatos de edición, versificación o derechos")
    if metadata["useScope"] not in {"private-review", "licensed-review"}:
        raise ValueError("Ámbito de revisión desconocido")
    text = raw.decode("utf-8-sig")
    if re.search(r"<!\s*(?:DOCTYPE|ENTITY)\b", text, re.I):
        raise ValueError("Se rechazan declaraciones externas y entidades")
    root = ET.fromstring(text)
    if root.tag != NS + "osis":
        raise ValueError("Documento OSIS incompatible")
    osis = root.findall(NS + "osisText")
    if len(osis) != 1:
        raise ValueError("Se requiere exactamente una edición por archivo")
    entries, seen = [], set()
    for node in osis[0].iter(NS + "verse"):
        key = node.get("osisID", "")
        if node.get("sID") is not None or node.get("eID") is not None:
            raise ValueError("Los versículos por hitos requieren un adaptador")
        if not ID.fullmatch(key) or key in seen:
            raise ValueError(f"Versículo combinado, inválido o duplicado: {key}")
        seen.add(key)
        refs = [ref.get("osisRef") for ref in node.iter(NS + "reference") if ref.get("osisRef")]
        entries.append({"id": key, "osisXml": ET.tostring(node, encoding="unicode"), "references": refs})
    if not entries:
        raise ValueError("Documento sin versículos")
    return {"schema": 1, "metadata": {key: metadata[key] for key in fields},
            "sourceSha256": hashlib.sha256(raw).hexdigest(), "verses": entries}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("original", type=Path)
    parser.add_argument("metadata", type=Path)
    parser.add_argument("output", type=Path)
    options = parser.parse_args()
    if options.original.stat().st_size > 150 * 1024 * 1024:
        parser.error("El archivo excede el límite de este importador de revisión")
    try:
        result = import_osis(options.original.read_bytes(), json.loads(options.metadata.read_text(encoding="utf-8")))
        with options.output.open("x", encoding="utf-8") as file:
            json.dump(result, file, ensure_ascii=False, indent=2)
            file.write("\n")
    except (OSError, ValueError, ET.ParseError) as error:
        parser.error(str(error))


if __name__ == "__main__":
    main()
