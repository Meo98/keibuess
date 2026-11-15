# Der Prompt

[Deutsch] · [Français](PROMPT.fr.md) · [Italiano](PROMPT.it.md) · [English](PROMPT.en.md)

Füge den Text unten in Claude Code, Codex, Gemini CLI oder einen anderen Coding-Assistenten mit
Shell-Zugriff ein – am besten im geklonten Ordner dieses Repos (`git clone https://github.com/Meo98/keibuess`),
dann nutzt der Assistent den vorhandenen Code statt eigenen zu schreiben.

**Vorher am Handy:** Einstellungen → Über das Telefon → 7× auf «Build-Nummer» tippen → zurück →
Entwickleroptionen → **USB-Debugging** einschalten. Handy per USB an den Computer. Die SBB-App muss
installiert und EasyRide darin einmal eingerichtet sein.

> KeiBuess ist in der Testphase. Der Prompt richtet die App deshalb zuerst im Modus «Nur beobachten» ein.

---

Ich möchte die Android-App KeiBuess aus diesem Repo auf meinem Handy einrichten. Sie erinnert mich ans
Einchecken mit EasyRide, wenn ich in Zug, Tram oder Bus einsteige. Mein Handy: <HERSTELLER, MODELL>.
Arbeite am echten Gerät, Schritt für Schritt, und prüfe jeden Schritt (adb-Ausgabe, Screenshots vom
Handy, Protokoll der App). Erkläre mir kurz, was du tust, und frag mich, bevor du etwas tust, das von
meinen Vorlieben abhängt. Lies zuerst `AGENTS.md`: dort stehen alle bekannten Fallen.
Falls du nicht im Repo-Ordner arbeitest: klone es zuerst mit `git clone https://github.com/Meo98/keibuess`
und arbeite dort, statt eigenen Code zu schreiben.

Regeln, die immer gelten
- Löse in der SBB-App **nie** einen echten Check-in aus und wische nie den EasyRide-Schieber, ausser ich
  sage ausdrücklich ja. Ein Check-in kostet Geld.
- Stelle den Modus nie auf «Automatisch einchecken». Das entscheide ich selbst, nach dem Feldtest.
- Fass mein SBB-Konto, meinen SwissPass und meine Zahlungsmittel nicht an. Keine Logins, keine
  privaten Schnittstellen, keine gefälschten Standorte.
- Lade keine fertige APK aus dem Internet; die App wird aus diesem Repo gebaut.
- Wenn du Screenshots oder das Protokoll zeigst: Achte darauf, dass mein Name und mein Wohnort nicht
  irgendwo öffentlich landen.

Computer vorbereiten
- Prüfe JDK 17, Android SDK (Platform 35, Build-Tools 35), `adb` und Python 3. Fehlt etwas, sag mir,
  wie ich es auf meinem Betriebssystem installiere, oder installiere es mit meiner Zustimmung.
- Schreibe `local.properties` mit `sdk.dir=<Pfad zum SDK>`.
- Erzeuge die Haltestellenliste: `python3 tools/build_stops.py` (lädt die aktuelle Liste von
  opentransportdata.swiss, etwa 25 MB).
- Baue und teste: `./gradlew test assembleDebug`. Alle Tests müssen grün sein.

Handy verbinden und SBB-App prüfen
- `adb devices`: sag mir, wann der Dialog «USB-Debugging zulassen?» erscheint. Ist das Gerät
  `unauthorized`, soll ich am Handy bestätigen.
- Lies Android-Version und SBB-App-Version aus (`dumpsys package ch.sbb.mobile.android.b2c`).
- Teste den Link zu EasyRide: `adb shell am start -a android.intent.action.VIEW -d 'sbbmobile://easyride/' ch.sbb.mobile.android.b2c`.
  Bitte mich, das Handy zu entsperren, und prüfe mit einem Screenshot, dass der EasyRide-Schieber zu sehen ist.
- Prüfe mit `uiautomator dump`, ob der Schieber noch die Kennung `ch.sbb.mobile.android.b2c:id/sliderBox`
  und das Feld `fromLabel` hat. Achtung: `uiautomator` trennt laufende Bedienungshilfen kurz – mach das
  **bevor** KeiBuess installiert ist. Heissen die Elemente anders, passe
  `access/SbbAccessibilityService.kt` an und sag mir, was sich geändert hat.

Installieren und einrichten
- `adb install -r app/build/outputs/apk/debug/app-debug.apk`, App starten.
- Führe mich durch die Liste «Berechtigungen» in der App, von oben nach unten. Bei «Standort» braucht es
  «Genau» und danach «Immer zulassen».
- Blockiert Android die Bedienungshilfe als «eingeschränkte Einstellung»: zuerst App-Info → ⋮ →
  «Eingeschränkte Einstellungen zulassen» versuchen; wenn das fehlt oder nicht geht, mit meiner
  Zustimmung per `settings put secure enabled_accessibility_services …` (siehe AGENTS.md).
- Auf Handys mit aggressivem Akku-Management (OnePlus, Xiaomi, Samsung, Huawei …): sag mir, wo ich
  KeiBuess zusätzlich Hintergrundaktivität erlaube (dontkillmyapp.com).
- Prüfe am Schluss mit einem Screenshot, dass alle Schalter an sind und oben «Bereit» steht.

Ohne Zug testen
- Stelle den Modus auf «Nur beobachten».
- Schleuse einen Beacon ein: `adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ei major 15001 --ei rssi -65`.
  Lies das Protokoll (`adb shell run-as ch.meo.keibuess cat files/keibuess.log`) und erkläre mir die Zeilen:
  `Beacon …`, `Standort … → (nicht) an Haltestelle`. Zu Hause darf **keine** `AUSLÖSUNG` kommen
  (ausser ich wohne direkt an einer Haltestelle – dann sag mir das).
- Frag mich, ob ich den lauten Test-Alarm hören will (er klingelt mit voller Lautstärke). Wenn ja:
  `adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ez alarm true` und zeig mir, wie ich ihn beende.

Abschluss
- Erkläre mir den Feldtest: ein paar Tage im Modus «Nur beobachten» Bus und Zug fahren, danach im
  Protokoll schauen, ob `AUSLÖSUNG` beim Einfahren kam und welche `rssi`-Werte auftauchten – drinnen,
  an der Haltestelle und bei vorbeifahrenden Bussen. Danach auf «EasyRide öffnen» wechseln.
- Schlage mir vor, einen Feldbericht als Issue auf github.com/Meo98/keibuess zu schreiben (ohne
  Ortsangaben), damit die Schwellenwerte für alle besser werden.
- Erinnere mich daran, USB-Debugging wieder auszuschalten, wenn ich es nicht mehr brauche.
