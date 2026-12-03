#!/usr/bin/env python3
"""Compare a read-only Hours source snapshot with packaged dated offices."""
import argparse
from collections import Counter
import csv
import datetime as dt
import hashlib
import json
from pathlib import Path
import re
import unicodedata

from build_daily_hours import HOURS, MONTHS, extract

ORDER = ("invitatory", *HOURS)
HYMN = re.compile(r"(?i)\bHimno\s*:")
INVITATORY_HEADING = re.compile(r"(?im)^\s*INVITATORIO\s*$")


def inspect_option(folder):
    available = {}
    short = set()
    for hour, name in HOURS.items():
        file = folder / f"{name}.htm"
        if not file.is_file():
            continue
        text = extract(file)
        if len(text) < 200:
            short.add(hour)
        else:
            available[hour] = (file, text)
    office = available.get("office")
    reason = "sin oficio de lectura"
    if office:
        text = office[1]
        heading, hymn = INVITATORY_HEADING.search(text), HYMN.search(text)
        if heading and hymn and heading.start() < hymn.start():
            reason = "encabezado antes del himno"
        elif re.search(r"(?i)invitatorio", text):
            reason = "mención sin encabezado independiente antes del himno"
        else:
            reason = "sin mención en el oficio de lectura"
        if "INVITATORIO" in text and hymn and len(text[:hymn.start()].strip()) > 200:
            available["invitatory"] = (office[0], text[:hymn.start()].strip())
            if reason != "encabezado antes del himno":
                reason = "prefijo aceptado por la regla anterior sin encabezado independiente"
        elif reason == "encabezado antes del himno":
            reason = "encabezado presente, pero la regla anterior no extrae el prefijo"
    return available, short, reason


def audit(source, installed, year):
    manifest = json.loads((installed / "manifest.json").read_text(encoding="utf-8"))
    months = {number: name for name, number in MONTHS.items()}
    date = dt.date(year, 1, 1)
    limit = dt.date(year + 1, 1, 1)
    rows, hashes, comparisons = [], {}, Counter()
    while date < limit:
        key = date.isoformat()
        folder = source / "sync" / str(year) / months[date.month] / f"{date.day:02d}"
        choices = ([folder] + sorted(path for path in folder.iterdir()
                    if path.is_dir() and path.name.isdigit())) if folder.is_dir() else []
        reference = []
        for choice in choices:
            available, short, reason = inspect_option(choice)
            if available or short:
                reference.append((choice, available, short, reason))
        first = next((option for option in reference if option[1]), None)
        old_options = manifest["days"].get(key, {}).get("options", [])
        bundled = old_options[0]["hours"] if old_options else {}
        left = set(bundled)
        right = set(first[1]) if first else set()
        comparisons[len(left), len(right)] += 1
        for option in old_options:
            for hour, path in option["hours"].items():
                shipped = json.loads((installed / path).read_text(encoding="utf-8"))
                original = source / shipped["sourcePath"]
                result = "no localizado"
                if original.is_file():
                    digest = hashlib.sha256(original.read_bytes()).hexdigest()
                    result = "igual" if digest == shipped["sourceSha256"] else "distinto"
                comparisons["origen", result] += 1
        if first:
            for hour, (_, body) in first[1].items():
                normalized = " ".join(unicodedata.normalize("NFC", body).split())
                digest = hashlib.sha256(normalized.encode()).hexdigest()
                hashes.setdefault((hour, digest), []).append(key)
        rows.append({
            "fecha": key,
            "variante_empaquetada": old_options[0]["id"] if old_options else "",
            "faltan_apk": "|".join(hour for hour in ORDER if hour not in left),
            "variante_referencia": first[0].relative_to(source).as_posix() if first else "",
            "faltan_referencia_con_regla_actual": "|".join(hour for hour in ORDER if hour not in right),
            "diagnostico_invitatorio": first[3] if first else "sin variante legible",
            "archivos_breves_referencia": "|".join(sorted(first[2])) if first else "",
            "variantes_legibles_referencia": sum(bool(option[1]) for option in reference),
        })
        date += dt.timedelta(days=1)
    return rows, hashes, comparisons


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("installed", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--year", type=int, default=2026)
    args = parser.parse_args()
    rows, hashes, comparisons = audit(args.source, args.installed, args.year)
    with args.output.open("w", encoding="utf-8", newline="") as output:
        writer = csv.DictWriter(output, fieldnames=list(rows[0]), lineterminator="\n")
        writer.writeheader()
        writer.writerows(rows)
    print("Comparación APK / referencia:", dict(comparisons))
    repeated = Counter(hour for (hour, _), dates in hashes.items() if len(dates) > 1)
    print("Grupos de texto idéntico entre fechas:", dict(sorted(repeated.items())))
    print("Casos de Invitatorio ausente en referencia:", dict(Counter(
        row["diagnostico_invitatorio"] for row in rows
        if "invitatory" in row["faltan_referencia_con_regla_actual"].split("|"))))


if __name__ == "__main__":
    main()
