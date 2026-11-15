# Il prompt

[Deutsch](PROMPT.md) · [Français](PROMPT.fr.md) · **Italiano** · [English](PROMPT.en.md)

Incolla il testo qui sotto in Claude Code, Codex, Gemini CLI o un altro assistente di programmazione con
accesso alla shell – meglio se nella cartella clonata di questo repository (`git clone https://github.com/Meo98/keibuess`),
così l'assistente usa il codice esistente invece di scriverne di suo.

**Prima, sul telefono:** Impostazioni → Informazioni sul telefono → tocca 7× «Numero build» → indietro →
Opzioni sviluppatore → attiva il **Debug USB**. Collega il telefono al computer via USB. L'app FFS (SBB) deve
essere installata ed EasyRide deve esservi stato configurato una volta.

> KeiBuess è in fase di test. Per questo il prompt configura l'app prima nella modalità «Nur beobachten» (solo osservare).

---

Rispondimi in italiano.

Vorrei installare sul mio telefono l'app Android KeiBuess di questo repository. Mi ricorda di fare il
check-in con EasyRide quando salgo su un treno, un tram o un bus. Il mio telefono: <PRODUTTORE, MODELLO>.
Lavora sul dispositivo reale, passo per passo, e verifica ogni passo (output di adb, screenshot del
telefono, protocollo dell'app). Spiegami brevemente cosa fai, e chiedimi prima di fare qualcosa che dipende
dalle mie preferenze. Leggi prima `AGENTS.md`: lì sono descritte tutte le trappole note.
Se non lavori nella cartella del repository: clonalo prima con `git clone https://github.com/Meo98/keibuess`
e lavora lì, invece di scrivere codice tuo.

L'app stessa è in tedesco. Quando citi un testo dell'app (p. es. «Berechtigungen», «Bereit»), dammi
anche la traduzione.

Regole sempre valide
- **Non** attivare **mai** un vero check-in nell'app FFS e non far mai scorrere il cursore di EasyRide, a meno che io
  non dica espressamente di sì. Un check-in costa denaro.
- Non impostare mai la modalità su «Automatisch einchecken» (check-in automatico). Lo decido io, dopo il test sul campo.
- Non toccare il mio conto FFS, il mio SwissPass e i miei mezzi di pagamento. Niente login, niente
  interfacce private, niente posizioni falsificate.
- Non scaricare un APK già pronto da Internet; l'app viene compilata da questo repository.
- Quando mostri screenshot o il protocollo: fai attenzione che il mio nome e il mio luogo di residenza non
  finiscano da qualche parte in pubblico.

Preparare il computer
- Verifica JDK 17, Android SDK (Platform 35, Build-Tools 35), `adb` e Python 3. Se manca qualcosa, dimmi
  come installarlo sul mio sistema operativo, oppure installalo con il mio consenso.
- Scrivi `local.properties` con `sdk.dir=<Pfad zum SDK>`.
- Genera l'elenco delle fermate: `python3 tools/build_stops.py` (scarica l'elenco aggiornato da
  opentransportdata.swiss, circa 25 MB).
- Compila e testa: `./gradlew test assembleDebug`. Tutti i test devono essere verdi.

Collegare il telefono e verificare l'app FFS
- `adb devices`: dimmi quando compare la finestra «Consentire il debug USB?». Se il dispositivo è
  `unauthorized`, devo confermare sul telefono.
- Rileva la versione di Android e la versione dell'app FFS (`dumpsys package ch.sbb.mobile.android.b2c`).
- Testa il link a EasyRide: `adb shell am start -a android.intent.action.VIEW -d 'sbbmobile://easyride/' ch.sbb.mobile.android.b2c`.
  Chiedimi di sbloccare il telefono e verifica con uno screenshot che il cursore di EasyRide sia visibile.
- Verifica con `uiautomator dump` se il cursore ha ancora l'identificativo `ch.sbb.mobile.android.b2c:id/sliderBox`
  e il campo `fromLabel`. Attenzione: `uiautomator` disconnette brevemente i servizi di accessibilità attivi – fallo
  **prima** che KeiBuess sia installata. Se gli elementi hanno altri nomi, adatta
  `access/SbbAccessibilityService.kt` e dimmi cosa è cambiato.

Installare e configurare
- `adb install -r app/build/outputs/apk/debug/app-debug.apk`, avvia l'app.
- Guidami attraverso l'elenco «Berechtigungen» (autorizzazioni) nell'app, dall'alto verso il basso. Per la «Posizione» servono
  «Posizione esatta» e poi «Consenti sempre».
- Se Android blocca il servizio di accessibilità come «impostazione con limitazioni»: prova prima Informazioni app → ⋮ →
  «Consenti impostazioni con limitazioni»; se manca o non funziona, con il mio
  consenso tramite `settings put secure enabled_accessibility_services …` (vedi AGENTS.md).
- Sui telefoni con gestione aggressiva della batteria (OnePlus, Xiaomi, Samsung, Huawei …): dimmi dove
  consentire in più l'attività in background per KeiBuess (dontkillmyapp.com).
- Alla fine verifica con uno screenshot che tutti gli interruttori siano attivi e che in alto ci sia scritto «Bereit» (pronto).

Testare senza treno
- Imposta la modalità su «Nur beobachten» (solo osservare).
- Inietta un beacon: `adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ei major 15001 --ei rssi -65`.
  Leggi il protocollo (`adb shell run-as ch.meo.keibuess cat files/keibuess.log`) e spiegami le righe:
  `Beacon …`, `Standort … → (nicht) an Haltestelle` (posizione … → (non) alla fermata). A casa **non** deve comparire **nessun** `AUSLÖSUNG` (attivazione)
  (a meno che io abiti proprio accanto a una fermata – in tal caso dimmelo).
- Chiedimi se voglio sentire l'allarme di test ad alto volume (suona al volume massimo). Se sì:
  `adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ez alarm true` e mostrami come spegnerlo.

Conclusione
- Spiegami il test sul campo: per qualche giorno viaggiare in bus e treno nella modalità «Nur beobachten», poi controllare nel
  protocollo se `AUSLÖSUNG` è comparso all'arrivo del veicolo e quali valori `rssi` sono apparsi – in casa,
  alla fermata e con i bus che passano. Poi passare a «EasyRide öffnen» (apri EasyRide).
- Proponimi di scrivere un rapporto dal campo come issue su github.com/Meo98/keibuess (senza
  indicazioni di luogo), così le soglie migliorano per tutti.
- Ricordami di disattivare di nuovo il debug USB quando non mi serve più.
