#!/usr/bin/env python3
"""Count the hours bundled for the default dated office in each period."""
import argparse
from collections import Counter
from datetime import date, timedelta
import json
from pathlib import Path
import re

HOURS = ("invitatory", "office", "lauds", "terce", "sext", "none", "vespers", "compline")
PERIODS = {
    "civil_2026": (date(2026, 1, 1), date(2026, 12, 31)),
    "liturgico_2026_2027": (date(2026, 11, 29), date(2027, 11, 27)),
    "civil_2027": (date(2027, 1, 1), date(2027, 12, 31)),
}


def audit(corpus, first, last):
    days = json.loads((corpus / "manifest.json").read_text(encoding="utf-8"))["days"]
    coverage = Counter()
    missing = []
    while first <= last:
        day = first.isoformat()
        options = days.get(day, {}).get("options", [])
        references = options[0].get("hours", {}) if options else {}
        absent = []
        for hour in HOURS:
            ref = references.get(hour, "")
            if not re.fullmatch(rf"{day}/(?:day|[0-9]+)/{hour}\.json", ref):
                absent.append(hour)
                continue
            try:
                office = json.loads((corpus / ref).read_text(encoding="utf-8"))
                if (office.get("date") != day or office.get("hour", hour) != hour
                        or not any(isinstance(p, str) and p.strip() for p in office["paragraphs"])):
                    absent.append(hour)
            except (OSError, KeyError, ValueError, TypeError):
                absent.append(hour)
        coverage[len(HOURS) - len(absent)] += 1
        if absent:
            missing.append({"date": day, "hours": absent})
        first += timedelta(days=1)
    return {"by_hour_count": dict(sorted(coverage.items())), "missing": missing}


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--details", action="store_true", help="include the dates and missing hours")
    args = parser.parse_args()
    corpus = Path(__file__).resolve().parents[1] / "app/src/main/assets/hours-daily"
    result = {name: audit(corpus, *period) for name, period in PERIODS.items()}
    if not args.details:
        for period in result.values():
            del period["missing"]
    print(json.dumps(result, indent=2))
