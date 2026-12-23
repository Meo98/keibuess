<h1 align="center">KeiBuess</h1>

<p align="center">
  <b>Mai più salire senza biglietto.</b><br>
  Una piccola app Android che si accorge quando sali su un treno, un tram o un bus,<br>
  e ti ricorda EasyRide – ad alto volume, anche se il telefono è in modalità silenziosa.
</p>

<p align="center">
  <a href="README.md">Deutsch</a> · <a href="README.fr.md">Français</a> · <b>Italiano</b> · <a href="README.rm.md">Rumantsch</a> · <a href="README.en.md">English</a>
</p>

> [!NOTE]
> Per ora l'app stessa è disponibile solo in tedesco.

> [!WARNING]
> **KeiBuess è in fase di test.** Funziona nella vita di tutti i giorni su un telefono (OnePlus, Android 17),
> ma le soglie di rilevamento non sono ancora state tarate sul campo. Miglioro l'app
> continuamente. Non fidarti ancora ciecamente: **acquistare il titolo di trasporto resta una tua responsabilità.**
> Una versione preliminare pronta (APK) si trova sotto [Releases](https://github.com/Meo98/keibuess/releases). Puoi anche compilare l'app tu stesso seguendo le istruzioni qui sotto.

<p align="center">
  <img src="docs/start.png" width="240" alt="Schermata iniziale: stato pronto, EasyRide senza check-in, scelta della modalità">
  <img src="docs/berechtigungen.png" width="240" alt="Autorizzazioni nello stile delle impostazioni OnePlus">
  <img src="docs/alarm.png" width="240" alt="Allarme: acquistare il biglietto, pulsante Apri EasyRide">
</p>

## Da dove iniziare

| Hai | Prosegui da |
|---|---|
| **Un telefono Android, un computer e un assistente di programmazione** (Claude Code, Codex, Gemini CLI …) | [Avvio rapido](#avvio-rapido): l'assistente compila e installa tutto, circa 30 minuti. |
| **Un telefono Android e un computer, nessun assistente** | [A mano](#a-mano): gli stessi passi, li digiti tu. |
| **Un iPhone** | Purtroppo non è possibile: iOS non permette a un'app né di leggere le notifiche né di aprire altre app in background. |
| **Vuoi prima capire cosa fa** | [Come funziona](#come-funziona) e [Cosa non fa](#cosa-non-fa). |

## Perché

Chi usa EasyRide, prima di salire fa scorrere un cursore verso destra nell'app FFS (SBB). Chi se ne
dimentica, sovrappensiero, viaggia senza titolo di trasporto valido – e al controllo paga un supplemento
di 90 franchi o più. Con l'ADHD succede facilmente. L'app FFS ricorda di fare il check-**out**, ma non il
check-**in**. KeiBuess colma questa lacuna.

## Come funziona

| Passo | Cosa succede |
|---|---|
| **Rilevare** | Quasi tutti i veicoli dei trasporti pubblici svizzeri hanno trasmettitori Bluetooth («beacon») con lo stesso identificativo, noto pubblicamente. Il chip Bluetooth del tuo telefono li cerca da solo e sveglia l'app solo quando ne trova uno – consuma pochissima batteria. |
| **Collocare** | Quando trova un beacon, l'app chiede **una sola volta** la posizione e la confronta con l'elenco di tutte le 27 000 fermate svizzere (offline, nel telefono). Se sei a una fermata e il segnale è forte, sta arrivando il tuo bus. Un bus che passa davanti a casa tua non fa scattare nulla. |
| **Verificare** | Il check-in è già fatto? Per saperlo l'app legge la notifica permanente di EasyRide (o di FAIRTIQ). Se hai fatto il check-in, resta silenziosa. |
| **Ricordare** | Vibrazione, poi apre EasyRide direttamente sul cursore. Se dopo 60 secondi il check-in non è fatto: allarme a schermo intero al volume massimo tramite il canale della sveglia – che suona anche in modalità silenziosa. |

Tre modalità, selezionabili nell'app:

| Modalità | Comportamento |
|---|---|
| **Nur beobachten** (solo osservare) | Annota solo nel protocollo quando sarebbe scattata. Per i primi giorni. |
| **EasyRide öffnen** (apri EasyRide, predefinita) | Apre il cursore, lo fai scorrere tu. |
| **Automatisch einchecken** (check-in automatico) | Fa scorrere il cursore da sola appena il telefono è sbloccato. Da attivare solo dopo una settimana di test – qui un falso allarme costa denaro vero. |

## Cosa non fa

- **Non compra biglietti.** Può emettere biglietti solo chi è collegato al sistema di vendita centrale dei trasporti pubblici svizzeri
  (NOVA). KeiBuess ti aiuta soltanto a fare il check-in in tempo nell'app ufficiale delle FFS.
- **Nessun login SwissPass, nessuna interfaccia nascosta.** L'app tocca al massimo dove toccheresti tu.
- **Niente iPhone**, vedi sopra.
- **Nessuna garanzia.** Veicoli senza beacon, il Bluetooth spento o un produttore che chiude le app in
  background possono impedire il rilevamento.

## Avvio rapido

Ti serve: un telefono Android da Android 13 in su con l'app FFS ed EasyRide, un cavo USB, un computer
(Linux, macOS o Windows) con Git e un assistente di programmazione con accesso alla shell. Il resto (Java 17,
Android SDK) lo configura l'assistente o ti dice cosa manca.

| Dove | Cosa fare |
|---|---|
| **1. Sul telefono** | Impostazioni → Informazioni sul telefono → tocca 7× **Numero build** → indietro → Opzioni sviluppatore → attiva **Debug USB**. Collega il telefono via USB. |
| **2. Sul computer** | `git clone https://github.com/Meo98/keibuess`, apri la cartella nell'assistente e incolla il testo di [`PROMPT.it.md`](PROMPT.it.md). |
| **3. Partecipare** | Conferma «Consentire il debug USB?» sul telefono, concedi le autorizzazioni quando l'assistente lo chiede. |

L'assistente compila l'app, la installa, verifica sul telefono che l'app FFS abbia l'aspetto previsto
e testa l'intera catena con beacon simulati – senza che tu debba salire su un treno.

## A mano

Requisiti: JDK 17, Android SDK con Platform 35 e Build-Tools 35, Python 3, `adb`.

```bash
git clone https://github.com/Meo98/keibuess && cd keibuess
echo "sdk.dir=$HOME/Android/Sdk" > local.properties    # Pfad zu deinem Android SDK
python3 tools/build_stops.py                            # aktuelle Haltestellenliste holen (~25 MB)
./gradlew test assembleDebug                            # Tests laufen lassen und App bauen
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Poi apri l'app e attiva l'elenco **Berechtigungen** (autorizzazioni) dall'alto verso il basso. Se Android blocca
il servizio di accessibilità («impostazione con limitazioni»): Informazioni app → ⋮ → «Consenti impostazioni con limitazioni».
Se non basta (p. es. Android 17), si passa da adb:

```bash
adb shell settings put secure enabled_accessibility_services ch.meo.keibuess/ch.meo.keibuess.access.SbbAccessibilityService
adb shell settings put secure accessibility_enabled 1
```

Testare senza treno (solo build di debug):

```bash
adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ei major 15001 --ei rssi -65   # Beacon einschleusen
adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ez alarm true                  # Test-Alarm (laut!)
adb shell run-as ch.meo.keibuess cat files/keibuess.log                                   # Protokoll lesen
```

## Protezione dei dati

- L'app **non ha l'autorizzazione di accesso a Internet**. Posizione, beacon e protocollo non lasciano mai il telefono.
- Il servizio di accessibilità è limitato all'app FFS e non legge nulla dalle altre app.
- L'accesso alle notifiche valuta solo i messaggi delle FFS e di FAIRTIQ.

## Fase di test: cosa resta da fare

- Le soglie per l'intensità del segnale (−80 dBm alla fermata, −75 dBm nel veicolo) sono stimate.
  Verranno tarate con viaggi reali.
- Testata su un solo telefono (OnePlus, OxygenOS 17, Android 17) con SBB Mobile 12.60.
  Altri produttori chiudono le app in background a volte in modo più aggressivo (vedi [dontkillmyapp.com](https://dontkillmyapp.com)).
- Il rilevamento del check-in conosce i testi in tedesco, francese, italiano e inglese.
  Se le FFS cambiano la loro app, KeiBuess potrebbe dover essere adattata.
- Il consumo di batteria su un'intera giornata non è ancora stato misurato.

I riscontri aiutano molto: [scrivi un rapporto dal campo](https://github.com/Meo98/keibuess/issues/new?template=feldbericht.yml).

## Domande

**È consentito?** I beacon trasmettono apertamente; le condizioni d'uso delle FFS permettono espressamente
di ricevere il segnale. KeiBuess apre l'app FFS tramite il suo link ufficiale e tocca solo dove
toccheresti tu – per il tuo viaggio reale, al prezzo giusto. La modalità «Automatisch einchecken» (check-in automatico)
è un ausilio d'uso per te stesso; se le FFS la considerino un «uso conforme alle disposizioni»
non è chiarito. Chi vuole andare sul sicuro usa «EasyRide öffnen» (apri EasyRide).

**KeiBuess è disponibile nel Play Store o come APK?** Come APK sì: le versioni preliminari si trovano sotto [Releases](https://github.com/Meo98/keibuess/releases). Nel Play Store no; altri store seguiranno forse dopo la fase di test.

**Funziona con FAIRTIQ?** In parte: KeiBuess riconosce un viaggio FAIRTIQ in corso e resta silenziosa,
ma per il promemoria apre l'app FFS.

**Mi serve una chiave API delle FFS?** No. L'app legge solo l'identificativo pubblico dei beacon.

## Partecipare

Rapporti dal campo, errori e traduzioni sono benvenuti: [CONTRIBUTING.md](CONTRIBUTING.md).
Per gli assistenti di programmazione c'è [AGENTS.md](AGENTS.md) con tutte le trappole già emerse durante la compilazione.

## Note legali

KeiBuess è un progetto privato e indipendente, senza alcun legame con le FFS, l'Alliance
SwissPass o FAIRTIQ. «SBB», «EasyRide» e «SwissPass» sono marchi dei rispettivi titolari. Uso a
proprio rischio; la multa per un biglietto mancante la paga chi ha viaggiato.

Dati delle fermate: [opentransportdata.swiss](https://opentransportdata.swiss) (set di dati *service-point-v2*).
L'identificativo dei beacon proviene dal [Beacon SDK delle FFS](https://github.com/SchweizerischeBundesbahnen/beacon-sdk-android), open source.

Licenza: [MIT](LICENSE).
