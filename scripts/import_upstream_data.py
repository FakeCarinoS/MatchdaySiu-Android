#!/usr/bin/env python3
"""Import upstream stats data from HyperPML/MatchdaySiuuu into bundled assets.

Usage:
    python scripts/import_upstream_data.py --upstream <dir>

<dir> must contain the upstream `data/` folder with:
    club_radar.json       (kept as-is)
    player_careers.json   (slimmed: club logos stripped)
    radar_single.html     (window.RADAR_DATA extracted and slimmed)

Outputs to app/src/main/assets/data/:
    club_radar.json, player_careers.json, player_radar.json
"""
from pathlib import Path
import argparse
import json
import re
import sys

REPO = Path(__file__).resolve().parents[1]
ASSETS = REPO / "app" / "src" / "main" / "assets" / "data"


def slim_careers(src: dict) -> dict:
    out = {k: src.get(k) for k in (
        "version", "generated_at_local", "current_season", "fx_eur_cny", "source", "note")}
    # club logo base64 is huge and unused; keep names only.
    out["clubs"] = {k: {"name": v.get("name"), "en": v.get("en")} for k, v in (src.get("clubs") or {}).items()}
    # `teams` duplicates the per-player data keyed by ESPN id (which matches our squads), so drop it.
    # values: keep raw EUR only (no CNY conversion, per product requirement).
    players = {}
    for pid, p in (src.get("players") or {}).items():
        seasons = [{k: s.get(k) for k in ("season", "year", "club_id", "apps", "goals", "assists", "yellow", "red", "current")}
                   for s in (p.get("seasons") or [])]
        values = [{k: v.get(k) for k in ("season", "year", "date", "value_eur", "club_id", "club_name", "current")}
                  for v in (p.get("values") or [])]
        players[pid] = {"tm_id": p.get("tm_id"), "seasons": seasons, "values": values, "totals": p.get("totals")}
    out["players"] = players
    out["_import"] = {"from": "HyperPML/MatchdaySiuuu", "file": "data/player_careers.json"}
    return out


def slim_radar(src: dict) -> dict:
    meta = src.get("meta") or {}
    out = {"meta": {k: meta.get(k) for k in (
        "title", "season", "snapshot", "retrieved", "generatedAt", "isFullSeason", "dataScope",
        "modelVersion", "modelLabel", "source", "sourceUrl", "sourceNote", "leagues", "counts",
        "basisLabel", "coverageWarning", "warningTitle", "warningText", "notes", "missingRules")}}
    out["meta"]["_import"] = {"from": "HyperPML/MatchdaySiuuu", "file": "data/radar_single.html (window.RADAR_DATA)"}
    players = []
    for p in src.get("players") or []:
        axes = {}
        for k, v in (p.get("axes") or {}).items():
            if isinstance(v, dict):
                axes[k] = {"value": v.get("value"), "defined": v.get("defined")}
        slim = {
            "id": p.get("id"), "isGoalkeeper": bool(p.get("isGoalkeeper")), "radarType": p.get("radarType"),
            "name": p.get("name"), "shortName": p.get("shortName"), "league": p.get("league"),
            "leagueName": p.get("leagueName"), "team": p.get("team"), "position": p.get("position"),
            "positionZh": p.get("positionZh"), "age": p.get("age"), "jersey": p.get("jersey"),
            "appearances": p.get("appearances"), "minutes": p.get("minutes"),
            "radarEligible": bool(p.get("radarEligible")), "eligible270": bool(p.get("eligible270")),
            "radarMean": p.get("radarMean"), "goals": p.get("goals"), "assists": p.get("assists"),
            "axes": axes,
        }
        gk = p.get("gkLayers") or {}
        if isinstance(gk, dict) and gk:
            layers = {}
            for lk in ("latest", "actions"):
                layer = gk.get(lk)
                if isinstance(layer, dict):
                    layers[lk] = {
                        "label": layer.get("label"), "subtitle": layer.get("subtitle"),
                        "cutoff": layer.get("cutoff"), "minutes": layer.get("minutes"),
                        "axes": {ak: {"percentile": av.get("percentile"), "defined": av.get("defined")}
                                 for ak, av in (layer.get("axes") or {}).items() if isinstance(av, dict)},
                    }
            if layers:
                slim["gkLayers"] = layers
        players.append(slim)
    out["players"] = players
    return out


def extract_radar_html(html: str) -> dict:
    i = html.find("window.RADAR_DATA=")
    if i < 0:
        raise SystemExit("window.RADAR_DATA not found in radar html")
    start = i + len("window.RADAR_DATA=")
    end = html.find("</script>", start)
    raw = html[start:end].strip()
    if raw.endswith(";"):
        raw = raw[:-1]
    return json.loads(raw)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--upstream", required=True, help="path to an upstream MatchdaySiuuu checkout")
    args = ap.parse_args()
    up = Path(args.upstream)
    data = up / "data"
    if not (data / "club_radar.json").exists():
        raise SystemExit("missing %s" % (data / "club_radar.json"))

    ASSETS.mkdir(parents=True, exist_ok=True)

    # club radar as-is
    cr = json.loads((data / "club_radar.json").read_text(encoding="utf-8"))
    (ASSETS / "club_radar.json").write_text(json.dumps(cr, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    print("club_radar.json teams=%d scopes=%s" % (len(cr.get("teams") or {}), list((cr.get("scopes") or {}).keys())))

    # careers
    pc = json.loads((data / "player_careers.json").read_text(encoding="utf-8"))
    slim_pc = slim_careers(pc)
    (ASSETS / "player_careers.json").write_text(json.dumps(slim_pc, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    print("player_careers.json players=%d clubs=%d" % (
        len(slim_pc["players"]), len(slim_pc["clubs"])))

    # player radar from embedded html
    html_path = data / "radar_single.html"
    if html_path.exists():
        radar = extract_radar_html(html_path.read_text(encoding="utf-8", errors="ignore"))
        slim_r = slim_radar(radar)
        (ASSETS / "player_radar.json").write_text(json.dumps(slim_r, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
        print("player_radar.json players=%d snapshot=%s" % (
            len(slim_r["players"]), slim_r["meta"].get("snapshot")))
    else:
        print("WARN: radar_single.html missing; player_radar.json not written")

    for name in ("club_radar.json", "player_careers.json", "player_radar.json"):
        p = ASSETS / name
        if p.exists():
            print("  %s: %.1f KB" % (name, p.stat().st_size / 1024))


if __name__ == "__main__":
    main()
