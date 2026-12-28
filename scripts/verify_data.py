#!/usr/bin/env python3
"""Consistency checks for the bundled 2026/27 dataset (Android + HarmonyOS when present).

Usage:  python scripts/verify_data.py
Exit code 0 = all checks passed. Stdlib only.
"""
from pathlib import Path
import json
import sys

REPO = Path(__file__).resolve().parents[1]
DATASETS = {
    "android": REPO / "app" / "src" / "main" / "assets" / "data",
    "harmony": REPO.parent / "harmony-app" / "entry" / "src" / "main" / "resources" / "rawfile" / "data",
}
EXPECT_TOTAL = 2448
EXPECT_FINISHED = 1126
EXPECT_UPCOMING = 1322
EXPECT_TIMELINE = 1125
EXPECT_MONTHS = 10
EXPECT_COMPS = {"laliga": 380, "epl": 380, "bundesliga": 306, "seriea": 380, "ligue1": 306, "eng2": 552, "ucl": 144}
EXPECT_STANDINGS_ROWS = {"laliga": 20, "epl": 20, "bundesliga": 18, "seriea": 20, "ligue1": 18, "eng2": 24, "ucl": 36}


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def check_dataset(label, root):
    errors = []
    if not root.exists():
        print(f"[{label}] SKIP (dataset folder not found: {root})")
        return None, errors

    meta = load(root / "meta.json")
    counts = meta.get("counts", {})
    months = sorted(meta.get("months", []))
    matches = []
    for mk in months:
        f = root / "matches" / f"{mk}.json"
        if not f.exists():
            errors.append(f"missing month file {f.name}")
            continue
        matches.extend(load(f))

    if len(months) != EXPECT_MONTHS:
        errors.append(f"months={len(months)} expected {EXPECT_MONTHS}")
    if meta.get("total_matches") != EXPECT_TOTAL or counts.get("total") != EXPECT_TOTAL:
        errors.append(f"total_matches={meta.get('total_matches')} counts.total={counts.get('total')} expected {EXPECT_TOTAL}")
    if len(matches) != EXPECT_TOTAL:
        errors.append(f"sum(month matches)={len(matches)} expected {EXPECT_TOTAL}")
    if counts.get("finished") != EXPECT_FINISHED or counts.get("upcoming") != EXPECT_UPCOMING:
        errors.append(f"counts finished/upcoming={counts.get('finished')}/{counts.get('upcoming')} expected {EXPECT_FINISHED}/{EXPECT_UPCOMING}")
    if len(matches) == EXPECT_TOTAL and (
        sum(1 for m in matches if m.get("match_status") == "final") != EXPECT_FINISHED
        or sum(1 for m in matches if m.get("match_status") != "final") != EXPECT_UPCOMING
    ):
        errors.append("match_status tallies do not match finished/upcoming counts")

    comp_counts = {}
    for m in matches:
        c = m.get("competition", "")
        comp_counts[c] = comp_counts.get(c, 0) + 1
    if comp_counts != EXPECT_COMPS:
        errors.append(f"competition counts={comp_counts} expected {EXPECT_COMPS}")

    standings = load(root / "standings.json")
    if set(standings.keys()) != set(EXPECT_COMPS.keys()):
        errors.append(f"standings keys={sorted(standings.keys())}")
    bad_rows = 0
    for comp, rows in standings.items():
        if len(rows) != EXPECT_STANDINGS_ROWS.get(comp):
            errors.append(f"{comp} standings rows={len(rows)} expected {EXPECT_STANDINGS_ROWS.get(comp)}")
        for r in rows:
            gp, w, d, l = r.get("gp", 0), r.get("w", 0), r.get("d", 0), r.get("l", 0)
            if gp != w + d + l or r.get("gd") != r.get("gf", 0) - r.get("ga", 0) or r.get("pts") != 3 * w + d:
                bad_rows += 1
    if bad_rows:
        errors.append(f"{bad_rows} standings rows violate gp=w+d+l / gd=gf-ga / pts=3w+d")

    timeline = load(root / "match_timeline.json").get("matches", {})
    if len(timeline) != EXPECT_TIMELINE:
        errors.append(f"timeline matches={len(timeline)} expected {EXPECT_TIMELINE}")

    print(f"[{label}] matches={len(matches)} months={len(months)} finished={counts.get('finished')} upcoming={counts.get('upcoming')} "
          f"comps={','.join(f'{k}:{v}' for k, v in comp_counts.items())} standings={ {k: len(v) for k, v in standings.items()} } "
          f"timeline={len(timeline)} bad_rows={bad_rows} -> {'OK' if not errors else 'FAIL'}")
    return {"matches": len(matches), "comp_counts": comp_counts, "standings_rows": {k: len(v) for k, v in standings.items()},
            "timeline": len(timeline), "months": len(months), "meta": meta}, errors


def main():
    all_errors = []
    results = {}
    for label, root in DATASETS.items():
        res, errs = check_dataset(label, root)
        results[label] = res
        for e in errs:
            all_errors.append(f"[{label}] {e}")
    # cross-check Android vs Harmony when both exist
    if results.get("android") and results.get("harmony"):
        a, h = results["android"], results["harmony"]
        for k in ("matches", "months", "timeline", "comp_counts", "standings_rows"):
            if a[k] != h[k]:
                all_errors.append(f"cross-check mismatch on {k}: android={a[k]} harmony={h[k]}")
        for k in ("total_matches", "counts"):
            if a["meta"].get(k) != h["meta"].get(k):
                all_errors.append(f"cross-check mismatch on meta.{k}")
        print("[cross-check] android vs harmony:", "OK" if not any("cross-check" in e for e in all_errors) else "FAIL")
    if all_errors:
        print("\nFAILED CHECKS:")
        for e in all_errors:
            print("  -", e)
        sys.exit(1)
    print("\nALL DATA CHECKS PASSED")


if __name__ == "__main__":
    main()
