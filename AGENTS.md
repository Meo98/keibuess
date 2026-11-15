# Anleitung für Coding-Assistenten

Diese Datei lesen Claude Code, Codex, Gemini CLI und andere Assistenten. Sie beschreibt den Aufbau von
KeiBuess und die Fallen, die beim Bau schon aufgetaucht sind. Der Ablauf für Nutzer steht in `PROMPT.md`.
Sprache im Code: Kommentare und UI auf Deutsch (Schweiz, «ss» statt Eszett).

## Aufbau

| Datei | Aufgabe |
|---|---|
| `core/IBeacon.kt` | Parst iBeacon-Herstellerdaten; enthält die gemeinsame ÖV-UUID `aea3e301-4bbc-4ecf-ad17-2573922a5f4f`. |
| `core/Detector.kt` | Reine Logik (ohne Android): wann erinnert wird. Haltestelle + Signal ≥ −80 dBm → sofort; sonst erst nach 90 s ≥ −75 dBm. Cooldowns nach Auslösung und Check-out. |
| `core/StopIndex.kt` | Nächste Haltestelle aus `assets/stops.csv`; Radius 80 m (Bus/Tram), 250 m (Bahnhof). |
| `core/EasyRide.kt` | Liest aus einer Benachrichtigung, ob eingecheckt ist (SBB und FAIRTIQ). |
| `core/Locator.kt` | Standort nur bei Bedarf (LocationManager, ohne Google-Dienste); Genauigkeit ≤ 50 m Pflicht. |
| `core/Brain.kt` | Steuerung: verbindet Beacons, Standort, EasyRide-Zustand, Modus und Eskalation. |
| `beacon/` | Hardware-gefilterter BLE-Scan mit `PendingIntent` (kein Dauerprozess). |
| `easyride/EasyRideListener.kt` | `NotificationListenerService`. |
| `access/SbbAccessibilityService.kt` | Öffnet EasyRide aus dem Hintergrund; wischt im Modus «Auto» den Schieber. |
| `alarm/` | Erinnerung, lauter Vollbild-Alarm über `USAGE_ALARM`. |
| `ui/Ui.kt`, `MainActivity.kt` | Oberfläche im Stil der OxygenOS-Einstellungen, ohne Compose. |
| `src/debug/…/DebugReceiver.kt` | Nur Debug-Build: Beacons, EasyRide-Zustand und Test-Alarm per adb einschleusen. |
| `tools/build_stops.py` | Erzeugt `assets/stops.csv` aus opentransportdata.swiss (nicht im Repo, Daten müssen aktuell sein). |

## Befehle

```bash
python3 tools/build_stops.py          # vor dem ersten Build
./gradlew test                        # Unit-Tests (Detector, StopIndex, EasyRide, IBeacon) – auf dem PC
./gradlew assembleDebug               # app/build/outputs/apk/debug/app-debug.apk
adb shell run-as ch.meo.keibuess cat files/keibuess.log
```

## Regeln

- Neue Logik gehört in `core/` als reiner Kotlin-Code mit Test in `app/src/test`. Ein Test muss rot
  werden können: nach einer Änderung einmal absichtlich brechen und prüfen.
- Nie einen echten EasyRide-Check-in auslösen ohne ausdrückliches Ja des Nutzers.
- Keine fertigen APKs ins Repo (`.gitignore`). Keine Schlüssel, keine persönlichen Orte in Tests oder Doku.
- Die App bekommt keine Internet-Berechtigung. Das ist ein Versprechen im README.

## Bekannte Fallen

- **`BLUETOOTH_SCAN` nie mit `neverForLocation`.** Sonst filtert Android Beacon-Signale aus den Ergebnissen.
  Dafür braucht es genauen Standort und «Immer zulassen».
- **Scan-Modus:** `SCAN_MODE_LOW_POWER` lauscht nur alle ~5 s kurz – zu langsam für einen einfahrenden Bus.
  Aktuell `BALANCED`. Android erlaubt höchstens 5 Scan-Starts pro 30 s, darum ist `ensure()` gedrosselt.
- **EasyRide-Benachrichtigung bleibt nach dem Check-out stehen**, mit «Ihre Reise wird im Moment noch
  verarbeitet». Das heisst *ausgecheckt* (`PROCESSING`), nicht eingecheckt. Kanal: `channelAutomaticTicketing_*`.
- **Deep-Link** `sbbmobile://easyride/` öffnet nur den Tab; einen externen Check-in gibt es nicht.
  Schieber: `ch.sbb.mobile.android.b2c:id/sliderBox` (Beschreibung «… ausgecheckt»), Kreis links;
  Starthaltestelle: `…:id/fromLabel` («Ab: …»). Erst wischen, wenn `fromLabel` gefüllt und der Schieber aktiv ist.
- **Apps aus dem Hintergrund öffnen** ist seit Android 10 verboten. Ausnahme: gebundene Bedienungshilfe.
  Ohne sie fällt die App auf eine Benachrichtigung bzw. den Vollbild-Alarm zurück.
- **Android 13+ «eingeschränkte Einstellungen»:** Bedienungshilfe ist bei selbst installierten Apps gesperrt.
  Auf Android 17 verweigert `appops set … ACCESS_RESTRICTED_SETTINGS` per adb (fehlt MANAGE_APP_OPS_MODES);
  `settings put secure enabled_accessibility_services ch.meo.keibuess/ch.meo.keibuess.access.SbbAccessibilityService`
  plus `accessibility_enabled 1` funktioniert und überlebt `adb install -r`.
- **`uiautomator dump` trennt fremde Bedienungshilfen kurz.** «Bedienungshilfe getrennt/verbunden» im
  Protokoll ist dann kein App-Fehler.
- **Standort ungenau in der Wohnung** (±100 m Netzwerkortung) liess anfangs eine Wohnung 184 m von der
  Haltestelle als «an der Haltestelle» gelten. Darum Genauigkeit ≤ 50 m Pflicht und kleine Radien.
- **Laut trotz lautlos:** Ton und Vibration mit `USAGE_ALARM`; Alarm-Lautstärke kurz auf Maximum und danach
  zurück. `setBypassDnd` auf dem Kanal wirkt nur mit DND-Zugriff.
- **OnePlus/OPPO** zeichnen ihre Schalter in eigenem Orange `#FF5629`, nicht in Material You. `Ui.accent` nimmt
  das auf diesen Herstellern, sonst `colorAccent`.
- **targetSdk 35 = randlos:** Insets selbst behandeln (siehe `MainActivity`, `AlarmActivity`).
- Eine leere `View` mit `WRAP_CONTENT` füllt in `LinearLayout` den ganzen Platz – feste Grösse übernehmen.
