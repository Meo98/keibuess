# Mitmachen

Danke, dass du helfen willst! KeiBuess ist in der Testphase – am meisten hilft echte Erfahrung aus dem Alltag.

## Feldbericht (am wertvollsten)

Fahr ein paar Tage im Modus «Nur beobachten» und schreib dann einen
[Feldbericht](https://github.com/Meo98/keibuess/issues/new?template=feldbericht.yml):

- Handy, Android-Version, Version der SBB-App
- `rssi`-Werte aus dem Protokoll: beim Einfahren an der Haltestelle, im Fahrzeug, bei vorbeifahrenden Bussen
- Kam die `AUSLÖSUNG` im richtigen Moment? Zu früh, zu spät, gar nicht, fälschlich?
- Verkehrsmittel (Bus, Tram, S-Bahn, Fernverkehr) und Betreiber, falls bekannt

**Bitte keine genauen Orte, Adressen oder Namen von Haltestellen bei dir zu Hause posten.**
Das Protokoll enthält Haltestellennamen – kürze es vor dem Teilen.

## Code

- Logik gehört nach `app/src/main/kotlin/ch/meo/keibuess/core/` als reiner Kotlin-Code mit Test.
- `./gradlew test` muss grün sein. Lies [AGENTS.md](AGENTS.md) für die bekannten Fallen.
- Keine APKs, Schlüssel oder persönlichen Daten committen.
- Kleine Pull Requests mit einer Sache pro PR sind am einfachsten zu prüfen.

## Übersetzungen

Die App selbst ist noch auf Deutsch. Übersetzungen der Oberfläche (Französisch, Italienisch,
Rätoromanisch, Englisch) und Korrekturen der README-Übersetzungen sind sehr willkommen.
Besonders die rätoromanische Fassung wurde mit KI-Hilfe geschrieben.

## Ideen

Vorschläge gerne als Issue. Schon auf der Liste: Akkumessung über einen Tag, eigene Schwellenwerte in
den Einstellungen, Oberfläche in allen Landessprachen, Unterstützung für weitere Hersteller-Designs.
