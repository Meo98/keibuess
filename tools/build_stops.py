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
import csv, re, sys, pathlib, tempfile, urllib.request

# Die Adresse der Datei wechselt (die Kennung im Pfad ändert sich bei jeder neuen Ausgabe).
# Darum zuerst die Datensatz-Seite lesen und dort den aktuellen Link suchen.
PAGE = "https://data.opentransportdata.swiss/dataset/service-point-v2"
LINK = re.compile(r'href="(https://data\.opentransportdata\.swiss/[^"]+/download/actual-date-swiss-service-point\.csv)"')
# Der Server sperrt die Standard-Kennung von Python (403) – darum eine neutrale Kennung.
HEADERS = {"User-Agent": "keibuess-build-stops/1.0"}


def fetch(url):
    return urllib.request.urlopen(urllib.request.Request(url, headers=HEADERS))


if len(sys.argv) > 1:
    src = sys.argv[1]
else:
    src = str(pathlib.Path(tempfile.gettempdir()) / "keibuess-service-points.csv")
    with fetch(PAGE) as r:
        m = LINK.search(r.read().decode("utf-8", "replace"))
    if not m:
        sys.exit(f"Kein Link auf actual-date-swiss-service-point.csv auf {PAGE} gefunden. "
                 "Datei von Hand laden und als Argument übergeben.")
    print(f"Lade {m.group(1)} ...")
    with fetch(m.group(1)) as r, open(src, "wb") as f:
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
