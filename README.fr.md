<h1 align="center">KeiBuess</h1>

<p align="center">
  <b>Plus jamais monter sans billet.</b><br>
  Une petite app Android qui remarque quand tu montes dans un train, un tram ou un bus,<br>
  et te rappelle EasyRide – fort, même quand le téléphone est en mode silencieux.
</p>

<p align="center">
  <a href="README.md">Deutsch</a> · <b>Français</b> · <a href="README.it.md">Italiano</a> · <a href="README.rm.md">Rumantsch</a> · <a href="README.en.md">English</a>
</p>

> [!NOTE]
> L'app elle-même est pour l'instant uniquement en allemand.

> [!WARNING]
> **KeiBuess est en phase de test.** Elle tourne au quotidien sur un téléphone (OnePlus, Android 17),
> mais les seuils de détection ne sont pas encore réglés sur le terrain. J'améliore l'app
> en continu. Ne t'y fie pas encore aveuglément : **acheter ton titre de transport reste ta responsabilité.**
> Une préversion prête à l'emploi (APK) se trouve sous [Releases](https://github.com/Meo98/keibuess/releases). Tu peux aussi compiler l'app toi-même avec les instructions ci-dessous.

<p align="center">
  <img src="docs/start.png" width="240" alt="Écran d'accueil : statut prêt, EasyRide pas enregistré, choix du mode">
  <img src="docs/berechtigungen.png" width="240" alt="Autorisations dans le style des paramètres OnePlus">
  <img src="docs/alarm.png" width="240" alt="Alarme : acheter un billet, bouton Ouvrir EasyRide">
</p>

## Par où commencer

| Tu as | Continue ici |
|---|---|
| **Un téléphone Android, un ordinateur et un assistant de code** (Claude Code, Codex, Gemini CLI …) | [Démarrage rapide](#démarrage-rapide) : l'assistant compile et installe tout, environ 30 minutes. |
| **Un téléphone Android et un ordinateur, pas d'assistant** | [À la main](#à-la-main) : les mêmes étapes, tu les tapes toi-même. |
| **Un iPhone** | Malheureusement impossible : iOS n'autorise une app ni à lire les notifications ni à ouvrir d'autres apps en arrière-plan. |
| **Tu veux d'abord comprendre ce qu'elle fait** | [Comment ça marche](#comment-ça-marche) et [Ce qu'elle ne fait pas](#ce-quelle-ne-fait-pas). |

## Pourquoi

Avec EasyRide, on glisse un curseur vers la droite dans l'app CFF (SBB) avant de monter. Si on
l'oublie, perdu dans ses pensées, on voyage sans titre de transport valable – et au contrôle, on paie
un supplément de 90 francs ou plus. Avec un TDAH, ça arrive facilement. L'app CFF rappelle de faire le
check-**out**, mais pas le check-**in**. KeiBuess comble cette lacune.

## Comment ça marche

| Étape | Ce qui se passe |
|---|---|
| **Détecter** | Presque tous les véhicules des transports publics suisses sont équipés d'émetteurs Bluetooth («beacons») avec le même identifiant, connu publiquement. La puce Bluetooth de ton téléphone les cherche elle-même et ne réveille l'app qu'en cas de détection – cela ne consomme presque pas de batterie. |
| **Situer** | En cas de détection, l'app demande **une seule fois** la position et la compare à la liste des 27 000 arrêts de Suisse (hors ligne, dans le téléphone). Si tu es à un arrêt et que le signal est fort, c'est que ton bus arrive. Un bus qui passe devant chez toi ne déclenche rien. |
| **Vérifier** | Le check-in est-il déjà fait ? Pour le savoir, l'app lit la notification permanente d'EasyRide (ou de FAIRTIQ). Si tu es enregistré, elle reste silencieuse. |
| **Rappeler** | Vibration, puis elle ouvre EasyRide directement sur le curseur. Si aucun check-in n'est fait après 60 secondes : alarme plein écran à plein volume via le canal du réveil – qui sonne même en mode silencieux. |

Trois modes, à choisir dans l'app :

| Mode | Comportement |
|---|---|
| **Nur beobachten** (seulement observer) | Note uniquement dans le journal quand elle se serait déclenchée. Pour les premiers jours. |
| **EasyRide öffnen** (ouvrir EasyRide, par défaut) | Ouvre le curseur, tu le glisses toi-même. |
| **Automatisch einchecken** (check-in automatique) | Glisse le curseur elle-même dès que le téléphone est déverrouillé. À n'activer qu'après une semaine de test – ici, une fausse alerte coûte de l'argent réel. |

## Ce qu'elle ne fait pas

- **Pas d'achat de billet.** Seuls ceux qui sont raccordés au système de vente central des transports publics suisses
  (NOVA) peuvent émettre des billets. KeiBuess t'aide seulement à faire ton check-in à temps dans l'app officielle des CFF.
- **Pas de connexion SwissPass, pas d'interfaces cachées.** L'app tape tout au plus là où tu taperais toi-même.
- **Pas d'iPhone**, voir plus haut.
- **Aucune garantie.** Des véhicules sans beacons, un Bluetooth désactivé ou un fabricant qui ferme les apps en
  arrière-plan peuvent empêcher la détection.

## Démarrage rapide

Il te faut : un téléphone Android à partir d'Android 13 avec l'app CFF et EasyRide, un câble USB, un ordinateur
(Linux, macOS ou Windows) avec Git et un assistant de code avec accès au shell. Le reste (Java 17,
Android SDK), l'assistant l'installe ou te dit ce qui manque.

| Où | Que faire |
|---|---|
| **1. Sur le téléphone** | Paramètres → À propos du téléphone → taper 7× sur **Numéro de build** → retour → Options pour les développeurs → activer **Débogage USB**. Brancher le téléphone en USB. |
| **2. Sur l'ordinateur** | `git clone https://github.com/Meo98/keibuess`, ouvrir le dossier dans l'assistant et coller le texte de [`PROMPT.fr.md`](PROMPT.fr.md). |
| **3. Participer** | Confirmer «Autoriser le débogage USB ?» sur le téléphone, accorder les autorisations quand l'assistant le demande. |

L'assistant compile l'app, l'installe, vérifie sur le téléphone que l'app CFF a l'aspect attendu,
et teste toute la chaîne avec des beacons simulés – sans que tu doives monter dans un train.

## À la main

Prérequis : JDK 17, Android SDK avec Platform 35 et Build-Tools 35, Python 3, `adb`.

```bash
git clone https://github.com/Meo98/keibuess && cd keibuess
echo "sdk.dir=$HOME/Android/Sdk" > local.properties    # Pfad zu deinem Android SDK
python3 tools/build_stops.py                            # aktuelle Haltestellenliste holen (~25 MB)
./gradlew test assembleDebug                            # Tests laufen lassen und App bauen
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Ensuite, ouvrir l'app et activer la liste **Berechtigungen** (autorisations) de haut en bas. Si Android bloque
le service d'accessibilité («paramètre restreint») : Infos sur l'appli → ⋮ → «Autoriser les paramètres restreints».
Si ça ne suffit pas (p. ex. Android 17), on passe par adb :

```bash
adb shell settings put secure enabled_accessibility_services ch.meo.keibuess/ch.meo.keibuess.access.SbbAccessibilityService
adb shell settings put secure accessibility_enabled 1
```

Tester sans train (build debug uniquement) :

```bash
adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ei major 15001 --ei rssi -65   # Beacon einschleusen
adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ez alarm true                  # Test-Alarm (laut!)
adb shell run-as ch.meo.keibuess cat files/keibuess.log                                   # Protokoll lesen
```

## Protection des données

- L'app n'a **aucune autorisation d'accès à Internet**. La position, les beacons et le journal ne quittent jamais le téléphone.
- Le service d'accessibilité est limité à l'app CFF et ne lit rien dans les autres apps.
- L'accès aux notifications n'évalue que les messages des CFF et de FAIRTIQ.

## Phase de test : ce qui reste ouvert

- Les seuils d'intensité du signal (−80 dBm à l'arrêt, −75 dBm dans le véhicule) sont estimés.
  Ils seront réglés avec de vrais trajets.
- Testé sur un seul téléphone (OnePlus, OxygenOS 17, Android 17) avec SBB Mobile 12.60.
  D'autres fabricants ferment les apps en arrière-plan parfois plus agressivement (voir [dontkillmyapp.com](https://dontkillmyapp.com)).
- La détection du check-in connaît les textes en allemand, en français, en italien et en anglais.
  Si les CFF modifient leur app, KeiBuess devra peut-être être adaptée.
- La consommation de batterie sur une journée entière n'a pas encore été mesurée.

Les retours aident beaucoup : [rédiger un rapport de terrain](https://github.com/Meo98/keibuess/issues/new?template=feldbericht.yml).

## Questions

**Est-ce autorisé ?** Les beacons émettent ouvertement ; les conditions d'utilisation des CFF autorisent expressément
la réception du signal. KeiBuess ouvre l'app CFF via son lien officiel et ne tape que là où tu
taperais toi-même – pour ton vrai trajet, au bon prix. Le mode «Automatisch einchecken» (check-in automatique)
est une aide à l'utilisation pour toi-même ; la question de savoir si les CFF le considèrent comme une «utilisation conforme»
n'est pas tranchée. Pour jouer la sécurité, utilise «EasyRide öffnen» (ouvrir EasyRide).

**KeiBuess est-elle disponible sur le Play Store ou en APK ?** En APK oui : les préversions se trouvent sous [Releases](https://github.com/Meo98/keibuess/releases). Pas sur le Play Store ; d'autres stores suivront peut-être après la phase de test.

**Est-ce que ça marche avec FAIRTIQ ?** En partie : KeiBuess détecte un trajet FAIRTIQ en cours et reste alors silencieuse,
mais pour le rappel, elle ouvre l'app CFF.

**Ai-je besoin d'une clé API des CFF ?** Non. L'app lit seulement l'identifiant public des beacons.

## Participer

Rapports de terrain, bugs et traductions sont les bienvenus : [CONTRIBUTING.md](CONTRIBUTING.md).
Pour les assistants de code, il y a [AGENTS.md](AGENTS.md) avec tous les pièges déjà rencontrés lors de la compilation.

## Mentions légales

KeiBuess est un projet privé et indépendant, sans lien avec les CFF, l'Alliance
SwissPass ou FAIRTIQ. «SBB», «EasyRide» et «SwissPass» sont des marques de leurs propriétaires. Utilisation à
tes propres risques ; l'amende pour un billet manquant est payée par celui qui a voyagé.

Données des arrêts : [opentransportdata.swiss](https://opentransportdata.swiss) (jeu de données *service-point-v2*).
L'identifiant des beacons provient du [Beacon SDK des CFF](https://github.com/SchweizerischeBundesbahnen/beacon-sdk-android), en open source.

Licence : [MIT](LICENSE).
