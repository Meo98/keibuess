# Le prompt

[Deutsch](PROMPT.md) · **Français** · [Italiano](PROMPT.it.md) · [English](PROMPT.en.md)

Colle le texte ci-dessous dans Claude Code, Codex, Gemini CLI ou un autre assistant de code avec
accès au shell – idéalement dans le dossier cloné de ce dépôt (`git clone https://github.com/Meo98/keibuess`),
ainsi l'assistant utilise le code existant au lieu d'écrire le sien.

**Avant, sur le téléphone :** Paramètres → À propos du téléphone → taper 7× sur «Numéro de build» → retour →
Options pour les développeurs → activer le **Débogage USB**. Brancher le téléphone à l'ordinateur en USB. L'app CFF (SBB) doit
être installée et EasyRide doit y avoir été configuré une fois.

> KeiBuess est en phase de test. C'est pourquoi le prompt configure d'abord l'app en mode «Nur beobachten» (seulement observer).

---

Réponds-moi en français.

Je voudrais installer sur mon téléphone l'app Android KeiBuess de ce dépôt. Elle me rappelle de faire
le check-in avec EasyRide quand je monte dans un train, un tram ou un bus. Mon téléphone : <FABRICANT, MODÈLE>.
Travaille sur l'appareil réel, étape par étape, et vérifie chaque étape (sortie adb, captures d'écran du
téléphone, journal de l'app). Explique-moi brièvement ce que tu fais, et demande-moi avant de faire quelque chose qui dépend
de mes préférences. Lis d'abord `AGENTS.md` : tous les pièges connus y sont décrits.
Si tu ne travailles pas dans le dossier du dépôt : clone-le d'abord avec `git clone https://github.com/Meo98/keibuess`
et travaille là, au lieu d'écrire ton propre code.

L'app elle-même est en allemand. Quand tu cites un texte de l'app (p. ex. «Berechtigungen», «Bereit»), donne-moi
aussi sa traduction.

Règles qui s'appliquent toujours
- Ne déclenche **jamais** un vrai check-in dans l'app CFF et ne glisse jamais le curseur EasyRide, sauf si je
  dis expressément oui. Un check-in coûte de l'argent.
- Ne mets jamais le mode sur «Automatisch einchecken» (check-in automatique). C'est moi qui décide, après le test sur le terrain.
- Ne touche pas à mon compte CFF, à mon SwissPass ni à mes moyens de paiement. Pas de connexions, pas
  d'interfaces privées, pas de fausses positions.
- Ne télécharge pas d'APK toute faite depuis Internet ; l'app est compilée à partir de ce dépôt.
- Quand tu montres des captures d'écran ou le journal : veille à ce que mon nom et mon lieu de domicile ne
  se retrouvent pas quelque part en public.

Préparer l'ordinateur
- Vérifie JDK 17, Android SDK (Platform 35, Build-Tools 35), `adb` et Python 3. S'il manque quelque chose, dis-moi
  comment l'installer sur mon système d'exploitation, ou installe-le avec mon accord.
- Écris `local.properties` avec `sdk.dir=<Pfad zum SDK>`.
- Génère la liste des arrêts : `python3 tools/build_stops.py` (télécharge la liste actuelle depuis
  opentransportdata.swiss, environ 25 MB).
- Compile et teste : `./gradlew test assembleDebug`. Tous les tests doivent être verts.

Connecter le téléphone et vérifier l'app CFF
- `adb devices` : dis-moi quand la boîte de dialogue «Autoriser le débogage USB ?» apparaît. Si l'appareil est
  `unauthorized`, je dois confirmer sur le téléphone.
- Relève la version d'Android et la version de l'app CFF (`dumpsys package ch.sbb.mobile.android.b2c`).
- Teste le lien vers EasyRide : `adb shell am start -a android.intent.action.VIEW -d 'sbbmobile://easyride/' ch.sbb.mobile.android.b2c`.
  Demande-moi de déverrouiller le téléphone, et vérifie avec une capture d'écran que le curseur EasyRide est visible.
- Vérifie avec `uiautomator dump` si le curseur a toujours l'identifiant `ch.sbb.mobile.android.b2c:id/sliderBox`
  et le champ `fromLabel`. Attention : `uiautomator` déconnecte brièvement les services d'accessibilité actifs – fais-le
  **avant** que KeiBuess soit installée. Si les éléments ont d'autres noms, adapte
  `access/SbbAccessibilityService.kt` et dis-moi ce qui a changé.

Installer et configurer
- `adb install -r app/build/outputs/apk/debug/app-debug.apk`, lancer l'app.
- Guide-moi à travers la liste «Berechtigungen» (autorisations) de l'app, de haut en bas. Pour la «Position», il faut
  «Position exacte» puis «Toujours autoriser».
- Si Android bloque le service d'accessibilité comme «paramètre restreint» : essaie d'abord Infos sur l'appli → ⋮ →
  «Autoriser les paramètres restreints» ; si cette option manque ou ne marche pas, avec mon
  accord via `settings put secure enabled_accessibility_services …` (voir AGENTS.md).
- Sur les téléphones à gestion de batterie agressive (OnePlus, Xiaomi, Samsung, Huawei …) : dis-moi où
  autoriser en plus l'activité en arrière-plan pour KeiBuess (dontkillmyapp.com).
- À la fin, vérifie avec une capture d'écran que tous les interrupteurs sont activés et qu'en haut il est écrit «Bereit» (prêt).

Tester sans train
- Mets le mode sur «Nur beobachten» (seulement observer).
- Injecte un beacon : `adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ei major 15001 --ei rssi -65`.
  Lis le journal (`adb shell run-as ch.meo.keibuess cat files/keibuess.log`) et explique-moi les lignes :
  `Beacon …`, `Standort … → (nicht) an Haltestelle` (position … → (pas) à un arrêt). À la maison, il ne doit y avoir **aucun** `AUSLÖSUNG` (déclenchement)
  (sauf si j'habite juste à côté d'un arrêt – dans ce cas, dis-le-moi).
- Demande-moi si je veux entendre l'alarme de test bruyante (elle sonne à plein volume). Si oui :
  `adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ez alarm true` et montre-moi comment l'arrêter.

Conclusion
- Explique-moi le test sur le terrain : prendre le bus et le train quelques jours en mode «Nur beobachten», puis regarder dans le
  journal si `AUSLÖSUNG` est apparu à l'arrivée du véhicule et quelles valeurs `rssi` sont apparues – à l'intérieur,
  à l'arrêt et lors du passage de bus. Ensuite, passer à «EasyRide öffnen» (ouvrir EasyRide).
- Propose-moi d'écrire un rapport de terrain sous forme d'issue sur github.com/Meo98/keibuess (sans
  indication de lieu), pour que les seuils s'améliorent pour tout le monde.
- Rappelle-moi de désactiver le débogage USB quand je n'en ai plus besoin.
