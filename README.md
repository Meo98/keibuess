# KeiBuess

**Kei Buess** (Berndeutsch: "Keine Busse") - Deine Ticket-Erinnerung im oeffentlichen Verkehr der Schweiz.

KeiBuess erkennt automatisch, wann du in einen Zug einsteigst und erinnert dich rechtzeitig an dein Ticket. Nie mehr eine Busse wegen vergessenem Ticket!

## Features

- **Automatische Haltestellenerkennung** via GPS und der Swiss Open Transport API
- **Zug-Erkennung** via SBB Alliance SwissPass Bluetooth Beacons
- **Flexible Benachrichtigungen**: Lauter Alarm, Push, Vibration, oder automatisches Oeffnen der SBB/Fairtiq App
- **Konfigurierbarer Erkennungsradius** (100m - 2000m)
- **Hintergrund-Tracking** als Foreground Service
- **Modernes Material3 Design** mit Dark Mode Support

## Wie funktioniert es?

```
IDLE  -->  AT_STATION  -->  IN_TRAIN  -->  LEFT_TRAIN  -->  IDLE
 |           |                |               |
 GPS         Bluetooth        Alert!          Check-out
 check       Beacon Scan      (dein Typ)      Erinnerung
```

1. **IDLE**: GPS-Standort wird alle 60 Sekunden geprueft. Die Swiss Open Transport API sucht nach Haltestellen in deiner Naehe.
2. **AT_STATION**: Du bist an einer Haltestelle! Bluetooth Beacon Scanner wird aktiviert und sucht nach SBB-Beacons in Zuegen.
3. **IN_TRAIN**: Zug-Beacon erkannt! Dein eingestellter Alarm wird ausgeloest (Ton, Vibration, Push, oder App-Start).
4. **LEFT_TRAIN**: Kein Beacon mehr erkannt. Du wirst ans Auschecken erinnert.

## Voraussetzungen

- Android 8.0+ (API 26)
- Google Play Services (fuer FusedLocationProvider)
- Bluetooth LE faehiges Geraet
- SBB Beacon SDK API Keys (siehe Setup)

## Setup & Build

### 1. Repository klonen

```bash
git clone https://github.com/Meo98/keibuess.git
cd keibuess
```

### 2. API Keys konfigurieren

Erstelle `local.properties` im Projektroot:

```properties
sdk.dir=/path/to/android/sdk
sbb.clientId=DEIN_SBB_CLIENT_ID
sbb.secretKey=DEIN_SBB_SECRET_KEY
```

> Die SBB Beacon SDK Keys erhaeltst du von der [Alliance SwissPass](https://www.allianceswisspass.ch/).

### 3. Build

```bash
# Mit Gradle Wrapper
./gradlew assembleDebug

# Oder fuer Release
./gradlew assembleRelease
```

### 4. NixOS (optional)

```bash
nix-shell shell.nix
gradle assembleDebug
```

## Berechtigungen

| Berechtigung | Verwendung |
|---|---|
| `ACCESS_FINE_LOCATION` | GPS-Standort fuer Haltestellenerkennung |
| `ACCESS_BACKGROUND_LOCATION` | Tracking im Hintergrund |
| `BLUETOOTH_SCAN` | SBB Beacon Erkennung |
| `BLUETOOTH_CONNECT` | Beacon SDK Verbindung |
| `POST_NOTIFICATIONS` | Ticket-Erinnerungen |
| `VIBRATE` | Vibrations-Alarm |
| `FOREGROUND_SERVICE` | Hintergrund-Tracking |
| `INTERNET` | Swiss Open Transport API |

## Architektur

```
ch.tickets.reminder/
├── MainActivity.kt              # Entry Point, Navigation, Permissions
├── bluetooth/
│   └── SbbBeaconScanner.kt      # SBB Beacon SDK Integration
├── data/
│   └── NotificationPreferences.kt # DataStore Einstellungen
├── location/
│   └── LocationHelper.kt        # FusedLocationProvider Wrapper
├── service/
│   ├── AlertManager.kt          # Alarm/Vibration/Notification/App-Start
│   ├── TrackerService.kt        # Foreground Service & State Machine
│   └── TravelStateMachine.kt    # State Machine (IDLE/AT_STATION/IN_TRAIN/LEFT_TRAIN)
├── ui/
│   ├── MainDashboard.kt         # Haupt-UI mit Status & Standort
│   ├── SettingsScreen.kt        # Einstellungen (Alarm-Typ, Radius)
│   └── theme/
│       └── Theme.kt             # Material3 Theme mit KeiBuess Farben
└── util/
    └── DebugLogger.kt           # In-Memory Debug Log
```

## Tech Stack

- **Kotlin** + **Jetpack Compose** (Material3)
- **SBB Alliance SwissPass Beacon SDK** 0.4.0
- **Google Play Services Location** (FusedLocationProvider)
- **Swiss Open Transport API** (transport.opendata.ch)
- **OkHttp** fuer HTTP Requests
- **Jetpack DataStore** fuer Einstellungen
- **Kotlin Coroutines** fuer async Operations

## Bekannte Einschraenkungen

- Die SBB Beacon SDK funktioniert nur mit offiziellen SBB API Keys
- Bluetooth Beacons sind nur in SBB-Zuegen verfuegbar, nicht in allen oeV-Fahrzeugen
- GPS-Genauigkeit kann in Gebaeuden eingeschraenkt sein
- Hintergrund-Standortzugriff muss explizit in den Android-Einstellungen erlaubt werden

## Lizenz

MIT License - siehe [LICENSE](LICENSE)
