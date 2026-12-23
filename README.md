<h1 align="center">KeiBuess</h1>

<p align="center">
  <b>Nie mehr ohne Billett eingestiegen.</b><br>
  Eine kleine Android-App, die merkt, wenn du in Zug, Tram oder Bus einsteigst,<br>
  und dich an EasyRide erinnert – laut, auch wenn das Handy auf lautlos ist.
</p>

<p align="center">
  <b>Deutsch</b> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · <a href="README.rm.md">Rumantsch</a> · <a href="README.en.md">English</a>
</p>

> [!WARNING]
> **KeiBuess ist in der Testphase.** Es läuft im Alltag auf einem Handy (OnePlus, Android 17),
> die Schwellenwerte für die Erkennung sind aber noch nicht im Feld eingestellt. Ich verbessere
> die App laufend. Verlass dich noch nicht blind darauf: **das Billett lösen bleibt deine Verantwortung.**
> Eine fertige Vorabversion (APK) gibt es unter [Releases](https://github.com/Meo98/keibuess/releases). Du kannst die App auch mit der Anleitung unten selbst bauen.

<p align="center">
  <img src="docs/start.png" width="240" alt="Startbildschirm: Status Bereit, EasyRide nicht eingecheckt, Modus-Auswahl">
  <img src="docs/berechtigungen.png" width="240" alt="Berechtigungen im Stil der OnePlus-Einstellungen">
  <img src="docs/alarm.png" width="240" alt="Alarm: Billett lösen, Knopf EasyRide öffnen">
</p>

## Hier starten

| Du hast | Weiter bei |
|---|---|
| **Ein Android-Handy, einen Computer und einen Coding-Assistenten** (Claude Code, Codex, Gemini CLI …) | [Schnellstart](#schnellstart): der Assistent baut und installiert alles, etwa 30 Minuten. |
| **Ein Android-Handy und einen Computer, keinen Assistenten** | [Von Hand](#von-hand): dieselben Schritte, du tippst sie selbst. |
| **Ein iPhone** | Leider nicht möglich: iOS erlaubt einer App weder das Mitlesen von Benachrichtigungen noch das Öffnen anderer Apps im Hintergrund. |
| **Willst erst verstehen, was es tut** | [So funktioniert's](#so-funktionierts) und [Was es nicht kann](#was-es-nicht-kann). |

## Warum

Wer EasyRide nutzt, wischt vor dem Einsteigen in der SBB-App einen Schieber nach rechts. Wer das
in Gedanken vergisst, fährt schwarz – und zahlt bei der Kontrolle 90 Franken oder mehr. Gerade mit
ADHS passiert das leicht. Die SBB-App erinnert ans **Aus**checken, aber nicht ans **Ein**checken.
Diese Lücke füllt KeiBuess.

## So funktioniert's

| Schritt | Was passiert |
|---|---|
| **Erkennen** | Fast alle Fahrzeuge im Schweizer ÖV tragen Bluetooth-Sender («Beacons») mit derselben öffentlich bekannten Kennung. Der Bluetooth-Chip deines Handys sucht selbst danach und weckt die App nur bei einem Treffer – das kostet kaum Akku. |
| **Einordnen** | Bei einem Treffer fragt die App **einmal** den Standort ab und vergleicht ihn mit der Liste aller 27 000 Schweizer Haltestellen (offline, im Handy). Stehst du an einer Haltestelle und das Signal ist stark, fährt gerade dein Bus ein. Ein Bus, der an deiner Wohnung vorbeifährt, löst nichts aus. |
| **Prüfen** | Ist schon eingecheckt? Die App liest dazu die Dauer-Benachrichtigung von EasyRide (oder FAIRTIQ) mit. Bist du eingecheckt, bleibt sie still. |
| **Erinnern** | Vibration, dann öffnet sie EasyRide direkt beim Schieber. Wird nach 60 Sekunden nicht eingecheckt: Vollbild-Alarm mit voller Lautstärke über den Wecker-Kanal – der klingelt auch bei lautlos. |

Drei Modi, wählbar in der App:

| Modus | Verhalten |
|---|---|
| **Nur beobachten** | Notiert nur ins Protokoll, wann sie ausgelöst hätte. Für die ersten Tage. |
| **EasyRide öffnen** (Standard) | Öffnet den Schieber, du wischst selbst. |
| **Automatisch einchecken** | Wischt den Schieber selbst, sobald das Handy entsperrt ist. Erst nach einer Testwoche einschalten – ein Fehlalarm kostet hier echtes Geld. |

## Was es nicht kann

- **Kein Billett kaufen.** Billette darf nur ausstellen, wer an das zentrale Verkaufssystem des Schweizer ÖV
  (NOVA) angeschlossen ist. KeiBuess hilft dir nur, in der offiziellen SBB-App rechtzeitig einzuchecken.
- **Kein SwissPass-Login, keine versteckten Schnittstellen.** Die App tippt höchstens dort, wo du selbst tippen würdest.
- **Kein iPhone**, siehe oben.
- **Keine Garantie.** Fahrzeuge ohne Beacons, ein ausgeschaltetes Bluetooth oder ein Hersteller, der Apps im
  Hintergrund beendet, können die Erkennung verhindern.

## Schnellstart

Du brauchst: ein Android-Handy ab Android 13 mit der SBB-App und EasyRide, ein USB-Kabel, einen Computer
(Linux, macOS oder Windows) mit Git und einen Coding-Assistenten mit Shell-Zugriff. Den Rest (Java 17,
Android SDK) richtet der Assistent ein oder sagt dir, was fehlt.

| Wo | Was tun |
|---|---|
| **1. Am Handy** | Einstellungen → Über das Telefon → 7× auf **Build-Nummer** tippen → zurück → Entwickleroptionen → **USB-Debugging** an. Handy per USB anschliessen. |
| **2. Am Computer** | `git clone https://github.com/Meo98/keibuess`, den Ordner im Assistenten öffnen und den Text aus [`PROMPT.md`](PROMPT.md) einfügen. |
| **3. Mitmachen** | «USB-Debugging zulassen?» am Handy bestätigen, Berechtigungen erteilen, wenn der Assistent darum bittet. |

Der Assistent baut die App, installiert sie, prüft am Handy, ob die SBB-App wie erwartet aussieht,
und testet die ganze Kette mit künstlichen Beacons – ohne dass du dafür in einen Zug musst.

## Von Hand

Voraussetzungen: JDK 17, Android SDK mit Platform 35 und Build-Tools 35, Python 3, `adb`.

```bash
git clone https://github.com/Meo98/keibuess && cd keibuess
echo "sdk.dir=$HOME/Android/Sdk" > local.properties    # Pfad zu deinem Android SDK
python3 tools/build_stops.py                            # aktuelle Haltestellenliste holen (~25 MB)
./gradlew test assembleDebug                            # Tests laufen lassen und App bauen
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Dann die App öffnen und die Liste **Berechtigungen** von oben nach unten einschalten. Blockiert Android
die Bedienungshilfe («eingeschränkte Einstellung»): App-Info → ⋮ → «Eingeschränkte Einstellungen zulassen».
Hilft das nicht (z. B. Android 17), geht es per adb:

```bash
adb shell settings put secure enabled_accessibility_services ch.meo.keibuess/ch.meo.keibuess.access.SbbAccessibilityService
adb shell settings put secure accessibility_enabled 1
```

Ohne Zug testen (nur Debug-Build):

```bash
adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ei major 15001 --ei rssi -65   # Beacon einschleusen
adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ez alarm true                  # Test-Alarm (laut!)
adb shell run-as ch.meo.keibuess cat files/keibuess.log                                   # Protokoll lesen
```

## Datenschutz

- Die App hat **keine Internet-Berechtigung**. Standort, Beacons und Protokoll verlassen das Handy nie.
- Die Bedienungshilfe ist auf die SBB-App beschränkt und liest nichts aus anderen Apps.
- Der Benachrichtigungszugriff wertet nur Meldungen von SBB und FAIRTIQ aus.

## Testphase: was noch offen ist

- Die Schwellen für die Signalstärke (−80 dBm an der Haltestelle, −75 dBm im Fahrzeug) sind geschätzt.
  Sie werden mit echten Fahrten eingestellt.
- Getestet auf einem einzigen Handy (OnePlus, OxygenOS 17, Android 17) mit SBB Mobile 12.60.
  Andere Hersteller beenden Hintergrund-Apps teils aggressiver (siehe [dontkillmyapp.com](https://dontkillmyapp.com)).
- Die Erkennung des Check-ins kennt die Texte auf Deutsch, Französisch, Italienisch und Englisch.
  Ändert die SBB ihre App, muss KeiBuess eventuell angepasst werden.
- Akkuverbrauch über einen ganzen Tag ist noch nicht gemessen.

Rückmeldungen helfen sehr: [Feldbericht schreiben](https://github.com/Meo98/keibuess/issues/new?template=feldbericht.yml).

## Fragen

**Ist das erlaubt?** Die Beacons senden offen; die Nutzungsbedingungen der SBB erlauben ausdrücklich,
das Signal zu empfangen. KeiBuess öffnet die SBB-App über ihren offiziellen Link und tippt nur, wo du
selbst tippen würdest – für deine echte Fahrt, zum richtigen Preis. Der Modus «Automatisch einchecken»
ist eine Bedienungshilfe für dich selbst; ob die SBB das als «bestimmungsgemässen Gebrauch» sieht,
ist nicht geklärt. Wer auf Nummer sicher gehen will, nutzt «EasyRide öffnen».

**Gibt es KeiBuess im Play Store oder als APK?** Als APK ja: Vorabversionen liegen unter [Releases](https://github.com/Meo98/keibuess/releases). Im Play Store nicht, andere Stores folgen vielleicht nach der Testphase.

**Geht das mit FAIRTIQ?** Teilweise: KeiBuess erkennt eine laufende FAIRTIQ-Fahrt und bleibt dann still,
öffnet zum Erinnern aber die SBB-App.

**Brauche ich einen API-Schlüssel der SBB?** Nein. Die App liest nur die öffentliche Kennung der Beacons.

## Mitmachen

Feldberichte, Fehler und Übersetzungen sind willkommen: [CONTRIBUTING.md](CONTRIBUTING.md).
Für Coding-Assistenten gibt es [AGENTS.md](AGENTS.md) mit allen Fallen, die beim Bau schon aufgetaucht sind.

## Rechtliches

KeiBuess ist ein privates, unabhängiges Projekt und steht in keiner Verbindung zur SBB, zur Alliance
SwissPass oder zu FAIRTIQ. «SBB», «EasyRide» und «SwissPass» sind Marken ihrer Inhaber. Nutzung auf
eigenes Risiko; eine Busse wegen eines fehlenden Billetts zahlt, wer gefahren ist.

Haltestellendaten: [opentransportdata.swiss](https://opentransportdata.swiss) (Datensatz *service-point-v2*).
Die Beacon-Kennung stammt aus dem quelloffenen [Beacon SDK der SBB](https://github.com/SchweizerischeBundesbahnen/beacon-sdk-android).

Lizenz: [MIT](LICENSE).
