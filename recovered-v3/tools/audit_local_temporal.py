#!/usr/bin/env python3
"""Inventory local Temporal sections without equating files with complete offices."""
import argparse
import json
import unicodedata
from pathlib import Path

from bs4 import BeautifulSoup

HOURS = {"OFICIO DE LECTURA": "office", "OFICIO DE LECTURAS": "office",
         "LAUDES": "lauds", "HORA INTERMEDIA": "middle", "VISPERAS": "vespers",
         "I VISPERAS": "vespers1", "II VISPERAS": "vespers2"}
def normal(value):
    return "".join(c for c in unicodedata.normalize("NFD", value.upper())
                   if unicodedata.category(c) != "Mn").strip()

def inventory(root):
    result = {}
    for volume in ("advent", "christmas", "lent", "easter", "ordinary"):
        base = root / volume
        rows = [line.split("\t") for line in (base / "toc.tsv").read_text().splitlines()
                if line and not line.startswith("#")]
        for index, row in enumerate(rows):
            title, path, anchor, depth = row
            files = (base / "files.txt").read_text().splitlines()
            if path not in files:
                continue
            # These files.txt lists retain the generated reading-file order.
            begin = files.index(path)
            next_path = next((other[1] for other in rows[index + 1:]
                              if int(other[3]) <= int(depth) and other[1] != path), None)
            end = files.index(next_path) if next_path in files[begin + 1:] else begin + 1
            sections = []
            for source in files[begin:end]:
                file = base / source
                if not file.is_file():
                    continue
                soup = BeautifulSoup(file.read_text(), "html.parser")
                for heading in soup.find_all(["p", "h1", "h2", "h3"]):
                    text = normal(heading.get_text(" ", strip=True))
                    if text in HOURS:
                        sections.append({"hour": HOURS[text], "path": source,
                                         "anchor": heading.get("id", ""),
                                         "heading": heading.get_text(" ", strip=True)})
            result[f"{volume}:{path}#{anchor}"] = {"title": title, "sections": sections}
    return result

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--assets", type=Path, default=Path("app/src/main/assets/hours-clean"))
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    items = inventory(args.assets)
    args.output.write_text(json.dumps({"schema": 1, "purpose": "extraction-audit",
        "warning": "Headings establish source structure only. Completeness and precedence need runtime validation.",
        "entries": items}, ensure_ascii=False, indent=2) + "\n")
    print(f"{len(items)} TOC entries inventoried in {args.output}")

if __name__ == "__main__":
    main()
