#!/usr/bin/env python3
"""Baut app/src/main/assets/stops.csv aus der offiziellen Haltestellenliste.

Quelle: opentransportdata.swiss, Datensatz «service-point-v2»
(actual-date-swiss-service-point.csv, täglich aktualisiert). Aufruf:
    python3 tools/build_stops.py                 # lädt die aktuelle Liste herunter (~25 MB)
    python3 tools/build_stops.py <datei.csv>     # oder eine schon heruntergeladene Datei
Die Nutzungsbedingungen verlangen Quellenangabe und aktuelle Daten: darum liegt die
erzeugte Datei nicht im Repo, sondern wird vor dem Bauen frisch erzeugt.
Ausgabe pro Zeile: lat;lon;Art;Name  (Art T = Bahnhof mit Zug, S = sonstige Haltestelle)  (nur Schweizer Haltestellen mit Koordinaten)
"""
import csv, sys, pathlib, tempfile, urllib.request

URL = ("https://data.opentransportdata.swiss/dataset/39e5f264-257a-4f3f-bccc-5322c37058c5/"
       "resource/317d45ba-6ec6-442d-89e4-9999fe07ba6d/download/actual-date-swiss-service-point.csv")

if len(sys.argv) > 1:
    src = sys.argv[1]
else:
    src = str(pathlib.Path(tempfile.gettempdir()) / "keibuess-service-points.csv")
    print(f"Lade {URL} ...")
    # Der Server sperrt die Standard-Kennung von Python (403) – darum eine neutrale Kennung.
    req = urllib.request.Request(URL, headers={"User-Agent": "keibuess-build-stops/1.0"})
    with urllib.request.urlopen(req) as r, open(src, "wb") as f:
        while chunk := r.read(1 << 20):
            f.write(chunk)
out = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/stops.csv"
out.parent.mkdir(parents=True, exist_ok=True)
seen, rows = set(), []
with open(src, encoding="utf-8-sig", newline="") as f:
    for r in csv.DictReader(f, delimiter=";"):
        if r.get("isoCountryCode") != "CH" or r.get("stopPoint", "").lower() != "true":
            continue
        try:
            lat, lon = float(r["wgs84North"]), float(r["wgs84East"])
        except (ValueError, KeyError):
            continue
        key = (round(lat, 5), round(lon, 5))
        if key in seen:
            continue
        seen.add(key)
        kind = "T" if "TRAIN" in r.get("meansOfTransport", "") else "S"
        rows.append(f"{lat:.5f};{lon:.5f};{kind};{r['designationOfficial'].replace(';', ',')}")
out.write_text("\n".join(rows) + "\n", encoding="utf-8")
print(f"{len(rows)} Haltestellen -> {out} ({out.stat().st_size // 1024} KiB)")
