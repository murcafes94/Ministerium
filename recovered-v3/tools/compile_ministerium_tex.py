#!/usr/bin/env python3
"""Convert MinisteriumTeX editorial commands into semantic JSON and SQLite."""
import argparse
import json
from pathlib import Path
import re
import sqlite3
import tempfile

COMMAND = re.compile(r"\\([a-z]+)((?:\{[^{}\\]*\})+)")
IDENTIFIER = re.compile(r"[a-z0-9][a-z0-9._-]{0,95}")
KINDS = {"biblia", "liturgia", "canon", "doctrina", "devocional", "rubrica", "saludo", "bendicion", "despedida", "notabiblica", "titulobiblico", "numeracionbiblica"}


def parse(source):
    commands = []
    position = 0
    for match in COMMAND.finditer(source):
        if source[position:match.start()].strip():
            raise ValueError("Sintaxis editorial no admitida")
        commands.append((match[1], re.findall(r"\{([^{}\\]*)\}", match[2])))
        position = match.end()
    if source[position:].strip() or not commands:
        raise ValueError("Sintaxis editorial no admitida")
    kind, metadata = commands[0]
    if kind != "documento" or len(metadata) != 6:
        raise ValueError("Faltan los seis datos de documento")
    doc_id, title, language, origin, edition, source_path = metadata
    if not IDENTIFIER.fullmatch(doc_id) or not all(metadata):
        raise ValueError("Metadatos inválidos")
    seen = set()
    units = []
    for kind, fields in commands[1:]:
        if kind not in KINDS or len(fields) != 3:
            raise ValueError(f"Comando semántico inválido: {kind}")
        unit_id, reference, body = fields
        if not IDENTIFIER.fullmatch(unit_id) or unit_id in seen or not body.strip():
            raise ValueError(f"Unidad inválida: {unit_id}")
        seen.add(unit_id)
        units.append({"id": unit_id, "kind": kind, "reference": reference, "body": body})
    if not units:
        raise ValueError("El documento no contiene unidades")
    return {"schema": 1, "id": doc_id, "title": title, "language": language,
            "source": origin, "edition": edition, "sourcePath": source_path, "units": units}


def write_database(document, output):
    output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=output.parent) as directory:
        temporary = Path(directory) / "content.sqlite"
        connection = sqlite3.connect(temporary)
        try:
            with connection:
                connection.executescript("""
                    PRAGMA user_version = 1;
                    CREATE TABLE document (id TEXT PRIMARY KEY, metadata TEXT NOT NULL);
                    CREATE TABLE unit (id TEXT PRIMARY KEY, position INTEGER NOT NULL,
                        kind TEXT NOT NULL, reference TEXT NOT NULL, body TEXT NOT NULL);
                    CREATE VIRTUAL TABLE unit_search USING fts4(id, reference, body, tokenize=unicode61);
                """)
                metadata = {k: v for k, v in document.items() if k != "units"}
                connection.execute("INSERT INTO document VALUES (?,?)",
                                   (document["id"], json.dumps(metadata, ensure_ascii=False)))
                for position, unit in enumerate(document["units"]):
                    values = (unit["id"], position, unit["kind"], unit["reference"], unit["body"])
                    connection.execute("INSERT INTO unit VALUES (?,?,?,?,?)", values)
                    connection.execute("INSERT INTO unit_search VALUES (?,?,?)",
                                       (unit["id"], unit["reference"], unit["body"]))
        finally:
            connection.close()
        temporary.replace(output)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("json", type=Path)
    parser.add_argument("sqlite", type=Path)
    parser.add_argument("--assets", type=Path, required=True)
    args = parser.parse_args()
    document = parse(args.source.read_text(encoding="utf-8"))
    root = args.assets.resolve()
    origin = (root / document["sourcePath"]).resolve()
    if root not in origin.parents:
        raise ValueError("La fuente debe pertenecer al corpus local")
    text = "\n\n".join(unit["body"] for unit in document["units"])
    if text != origin.read_text(encoding="utf-8").strip():
        raise ValueError("El texto editorial difiere de la fuente indicada")
    write_database(document, args.sqlite)
    args.json.parent.mkdir(parents=True, exist_ok=True)
    args.json.write_text(json.dumps(document, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
