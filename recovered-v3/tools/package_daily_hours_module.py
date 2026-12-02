#!/usr/bin/env python3
"""Package an existing dated Hours corpus for publication as a signed catalog module."""
import argparse
import datetime
import hashlib
import json
import re
import tempfile
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile

PATH_PATTERN = re.compile(r"[0-9]{4}-[0-9]{2}-[0-9]{2}/(?:day|[0-9]+)/[a-z]+\.json")
MAX_ENTRY_BYTES = 512 * 1024


def build(source: Path, month: str, output: Path) -> None:
    if not re.fullmatch(r"[0-9]{4}-[0-9]{2}", month):
        raise ValueError("El mes debe tener formato AAAA-MM.")
    datetime.date.fromisoformat(month + "-01")
    manifest = json.loads((source / "manifest.json").read_text(encoding="utf-8"))
    if manifest.get("schema") != 1:
        raise ValueError("El manifiesto de origen debe usar el esquema 1.")
    days = {date: day for date, day in manifest["days"].items() if date.startswith(month + "-")}
    if not days:
        raise ValueError("El corpus no tiene días publicados para ese mes.")

    files = {}
    for date, day in sorted(days.items()):
        datetime.date.fromisoformat(date)
        if day["date"] != date or not 1 <= len(day["options"]) <= 32:
            raise ValueError(f"Opciones inválidas para {date}.")
        for option in day["options"]:
            for hour, path in option["hours"].items():
                if not PATH_PATTERN.fullmatch(path) or not path.startswith(date + "/") or not path.endswith(f"/{hour}.json"):
                    raise ValueError(f"Ruta de oficio inválida: {path}")
                if path in files:
                    continue
                data = (source / path).read_bytes()
                if len(data) > MAX_ENTRY_BYTES or json.loads(data)["date"] != date:
                    raise ValueError(f"Oficio inválido: {path}")
                files[path] = data

    monthly = json.dumps({**manifest, "days": days, "firstDate": min(days),
                          "lastDate": max(days), "officeCount": len(files)},
                         ensure_ascii=False, separators=(",", ":")).encode()
    if len(monthly) > MAX_ENTRY_BYTES:
        raise ValueError("El manifiesto supera el límite del lector.")

    output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=output.parent) as directory:
        staging = Path(directory) / "module.zip"
        with ZipFile(staging, "w", ZIP_DEFLATED) as archive:
            archive.writestr("hours-daily/manifest.json", monthly)
            for path, data in files.items():
                archive.writestr(f"hours-daily/{path}", data)
        staging.replace(output)

    with output.open("rb") as archive:
        digest = hashlib.file_digest(archive, "sha256").hexdigest()
    print(json.dumps({"id": "hours-daily-" + month, "bytes": output.stat().st_size,
                      "sha256": digest, "days": len(days)}, ensure_ascii=False))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("month")
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    build(args.source, args.month, args.output)
