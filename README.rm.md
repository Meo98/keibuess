<h1 align="center">KeiBuess</h1>

<p align="center">
  <b>Mai pli ir si senza bigliet.</b><br>
  Ina pitschna app Android che s'accorscha, cura che ti vas si en il tren, il tram u il bus,<br>
  e ta regorda d'EasyRide – ad aut, er sch'il telefonin è sin silenzius.
</p>

<p align="center">
  <a href="README.md">Deutsch</a> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · <b>Rumantsch</b> · <a href="README.en.md">English</a>
</p>

> [!NOTE]
> L'app sezza è per il mument mo per tudestg.
> Questa translaziun è vegnida fatga cun agid d'intelligenza artifiziala – correcturas èn fitg bainvegnidas.

> [!WARNING]
> **KeiBuess è en la fasa da test.** Ella funcziuna en il mintgadi sin in telefonin (OnePlus, Android 17),
> ma las valurs limitas per la renconuschientscha n'èn anc betg adattadas en il champ. Jau meglier
> l'app cuntinuadamain. Na ta fida anc betg a l'orba: **cumprar il bigliet resta tia responsabladad.**
> Ina versiun preliminara finida (APK) chattas ti sut [Releases](https://github.com/Meo98/keibuess/releases). Ti pos era construir l'app sez cun l'instrucziun sutvart.

<p align="center">
  <img src="docs/start.png" width="240" alt="Visur da partenza: status pront, EasyRide betg registrà, tscherna dal modus">
  <img src="docs/berechtigungen.png" width="240" alt="Autorisaziuns en il stil dals parameters da OnePlus">
  <img src="docs/alarm.png" width="240" alt="Alarm: cumprar in bigliet, buttun Avrir EasyRide">
</p>

## Cumenzar qua

| Ti has | Cuntinuescha tar |
|---|---|
| **In telefonin Android, in computer ed in assistent da programmaziun** (Claude Code, Codex, Gemini CLI …) | [Start svelt](#start-svelt): l'assistent construescha ed installescha tut, var 30 minutas. |
| **In telefonin Android ed in computer, nagin assistent** | [A maun](#a-maun): ils medems pass, ti als tippas sez. |
| **In iPhone** | Displaschaivlamain betg pussaivel: iOS na permetta ad ina app ni da leger communicaziuns ni d'avrir autras apps en il fund. |
| **Vul l'emprim chapir tge ch'ella fa** | [Co che quai funcziuna](#co-che-quai-funcziuna) e [Quai che l'app na po betg](#quai-che-lapp-na-po-betg). |

## Pertge

Tgi che dovra EasyRide, stritga avant ir si en l'app da las VFF (SBB) in cursur vers dretg. Tgi che
emblida quai en ses patratgs, viagia senza bigliet valaivel – e paja tar la controlla in supplement
da 90 francs u dapli. Cun ADHS capita quai svelt. L'app da las VFF regorda dal check-**out**, ma betg
dal check-**in**. KeiBuess emplenescha questa largia.

## Co che quai funcziuna

| Pass | Tge che capita |
|---|---|
| **Renconuscher** | Bunamain tut ils vehichels dal traffic public svizzer han emettiders Bluetooth («beacons») cun la medema identificaziun enconuschenta publicamain. Il chip Bluetooth da tes telefonin tschertga sez suenter els e dasda l'app mo, sch'el chatta in – quai custa strusch accu. |
| **Situar** | Sch'ella chatta in beacon, dumonda l'app **ina giada** la posiziun e la cumpareglia cun la glista da tut las 27 000 fermadas svizras (offline, en il telefonin). Sche ti es tar ina fermada ed il signal è ferm, arriva gist tes bus. In bus che passa sper tia abitaziun na declegna nagut. |
| **Controllar** | Has ti gia fatg il check-in? Per savair quai legia l'app la communicaziun permanenta dad EasyRide (u da FAIRTIQ). Sche ti es registrà, resta ella quieta. |
| **Regurdar** | Vibraziun, lura avra ella EasyRide directamain tar il cursur. Sch'i na vegn fatg nagin check-in suenter 60 secundas: alarm sin l'entir visur cun plain volumen sur il chanal dal sveglia – quel scalina er sin silenzius. |

Trais modus, da tscherner en l'app:

| Modus | Cumportament |
|---|---|
| **Nur beobachten** (mo observar) | Nota mo en il protocol, cura ch'ella avess declegnà. Per ils emprims dis. |
| **EasyRide öffnen** (avrir EasyRide, standard) | Avra il cursur, ti al stritgas sez. |
| **Automatisch einchecken** (far check-in automaticamain) | Stritga sezza il cursur, uschespert ch'il telefonin è debloccà. Activar pir suenter in'emna da test – qua custa in fauss alarm daners vairs. |

## Quai che l'app na po betg

- **Nagin bigliet cumprar.** Mo tgi ch'è collià cun il sistem da vendita central dal traffic public svizzer
  (NOVA) dastga emetter biglietts. KeiBuess ta gida mo da far il check-in a temp en l'app uffiziala da las VFF.
- **Nagin login SwissPass, naginas interfatschas zuppadas.** L'app smatga maximalmain là, nua che ti smatgassas sez.
- **Nagin iPhone**, guarda survart.
- **Nagina garanzia.** Vehichels senza beacons, in Bluetooth deactivà u in producent che terminescha apps en il
  fund pon impedir la renconuschientscha.

## Start svelt

Ti dovras: in telefonin Android cun Android 13 u pli nov cun l'app da las VFF ed EasyRide, in cabel USB, in computer
(Linux, macOS u Windows) cun Git ed in assistent da programmaziun cun access a la shell. Il rest (Java 17,
Android SDK) installescha l'assistent u ta di tge che manca.

| Nua | Tge far |
|---|---|
| **1. Sin il telefonin** | Einstellungen → Über das Telefon → smatgar 7× sin **Build-Nummer** → enavos → Entwickleroptionen → activar **USB-Debugging**. Colliar il telefonin cun USB. (Ils telefonins n'han nagina surfatscha rumantscha, perquai stattan ils noms qua per tudestg.) |
| **2. Sin il computer** | `git clone https://github.com/Meo98/keibuess`, avrir l'ordinatur en l'assistent ed encollar il text da [`PROMPT.md`](PROMPT.md). Il prompt è per tudestg – mintga assistent chapescha quel. Ti pos dumandar l'assistent da respunder per rumantsch. |
| **3. Collavurar** | Confermar «USB-Debugging zulassen?» (permetter USB-Debugging?) sin il telefonin, conceder las autorisaziuns, sche l'assistent dumonda. |

L'assistent construescha l'app, l'installescha, controllescha sin il telefonin, sche l'app da las VFF ha l'aspect spetgà,
e testa l'entira chadaina cun beacons artifizials – senza che ti stoppias ir en in tren.

## A maun

Premissas: JDK 17, Android SDK cun Platform 35 e Build-Tools 35, Python 3, `adb`.

```bash
git clone https://github.com/Meo98/keibuess && cd keibuess
echo "sdk.dir=$HOME/Android/Sdk" > local.properties    # Pfad zu deinem Android SDK
python3 tools/build_stops.py                            # aktuelle Haltestellenliste holen (~25 MB)
./gradlew test assembleDebug                            # Tests laufen lassen und App bauen
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Lura avrir l'app ed activar la glista **Berechtigungen** (autorisaziuns) da sura engiu. Sche Android blochescha
il servetsch d'accessibladad («eingeschränkte Einstellung», parameter restrenschì): App-Info → ⋮ → «Eingeschränkte Einstellungen zulassen» (permetter parameters restrenschids).
Sche quai na gida betg (p.ex. Android 17), va quai cun adb:

```bash
adb shell settings put secure enabled_accessibility_services ch.meo.keibuess/ch.meo.keibuess.access.SbbAccessibilityService
adb shell settings put secure accessibility_enabled 1
```

Testar senza tren (mo debug-build):

```bash
adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ei major 15001 --ei rssi -65   # Beacon einschleusen
adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ez alarm true                  # Test-Alarm (laut!)
adb shell run-as ch.meo.keibuess cat files/keibuess.log                                   # Protokoll lesen
```

## Protecziun da datas

- L'app n'ha **nagina autorisaziun per l'internet**. Posiziun, beacons e protocol na bandunan mai il telefonin.
- Il servetsch d'accessibladad è limità a l'app da las VFF e na legia nagut ord autras apps.
- L'access a las communicaziuns evaluescha mo messadis da las VFF e da FAIRTIQ.

## Fasa da test: tge ch'è anc avert

- Las valurs limitas per la ferma dal signal (−80 dBm tar la fermada, −75 dBm en il vehichel) èn stimadas.
  Ellas vegnan adattadas cun viadis vairs.
- Testà sin in sulet telefonin (OnePlus, OxygenOS 17, Android 17) cun SBB Mobile 12.60.
  Auters producents termineschan apps en il fund savens pli aggressivamain (guarda [dontkillmyapp.com](https://dontkillmyapp.com)).
- La renconuschientscha dal check-in enconuscha ils texts per tudestg, franzos, talian ed englais.
  Sche las VFF midan lur app, sto KeiBuess eventualmain vegnir adattada.
- Il consum d'accu durant in entir di n'è anc betg mesirà.

Resuns gidan fitg: [scriver in rapport dal champ](https://github.com/Meo98/keibuess/issues/new?template=feldbericht.yml).

## Dumondas

**È quai lubì?** Ils beacons emettan avertamain; las cundiziuns d'utilisaziun da las VFF permettan explicitamain
da retschaiver il signal. KeiBuess avra l'app da las VFF sur sia colliaziun uffiziala e smatga mo là, nua che ti
smatgassas sez – per tes viadi vair, al pretsch correct. Il modus «Automatisch einchecken» (far check-in automaticamain)
è in agid d'utilisaziun per tai sez; sche las VFF considereschan quai sco «utilisaziun confurma a las disposiziuns»,
n'è betg sclerì. Tgi che vul esser segir, dovra «EasyRide öffnen» (avrir EasyRide).

**Datti KeiBuess en il Play Store u sco APK?** Sco APK gea: versiuns preliminaras chattas ti sut [Releases](https://github.com/Meo98/keibuess/releases). En il Play Store betg.

**Funcziuna quai cun FAIRTIQ?** Per part: KeiBuess renconuscha in viadi FAIRTIQ en curs e resta lura quieta,
avra però l'app da las VFF per regurdar.

**Dovr jau ina clav API da las VFF?** Na. L'app legia mo l'identificaziun publica dals beacons.

## Collavurar

Rapports dal champ, sbagls e translaziuns èn bainvegnids: [CONTRIBUTING.md](CONTRIBUTING.md).
Per assistents da programmaziun datti [AGENTS.md](AGENTS.md) cun tut las trappas ch'èn gia cumparidas durant la construcziun.

## Aspects giuridics

KeiBuess è in project privat ed independent e n'ha nagina colliaziun cun las VFF, l'Alliance
SwissPass u FAIRTIQ. «SBB», «EasyRide» e «SwissPass» èn marcas da lur possessurs. Utilisaziun sin
agen ristg; ina multa pervia d'in bigliet mancant paja quel che ha viagià.

Datas da las fermadas: [opentransportdata.swiss](https://opentransportdata.swiss) (register da datas *service-point-v2*).
L'identificaziun dals beacons deriva dal [Beacon SDK da las VFF](https://github.com/SchweizerischeBundesbahnen/beacon-sdk-android) cun code avert.

Licenza: [MIT](LICENSE).
