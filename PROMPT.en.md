# The prompt

[Deutsch](PROMPT.md) · [Français](PROMPT.fr.md) · [Italiano](PROMPT.it.md) · **English**

Paste the text below into Claude Code, Codex, Gemini CLI or another coding assistant with
shell access – ideally in the cloned folder of this repo (`git clone https://github.com/Meo98/keibuess`),
so the assistant uses the existing code instead of writing its own.

**On the phone first:** Settings → About phone → tap "Build number" 7× → back →
Developer options → turn on **USB debugging**. Connect the phone to the computer via USB. The SBB app must
be installed and EasyRide set up in it once.

> KeiBuess is in its test phase. That's why the prompt first sets up the app in «Nur beobachten» (only observe) mode.

---

Answer me in English.

I want to set up the Android app KeiBuess from this repo on my phone. It reminds me to check
in with EasyRide when I get on a train, tram or bus. My phone: <MANUFACTURER, MODEL>.
Work on the real device, step by step, and verify each step (adb output, screenshots from the
phone, the app's log). Briefly explain what you're doing, and ask me before you do anything that depends on
my preferences. Read `AGENTS.md` first: it lists all known pitfalls.
If you're not working in the repo folder: clone it first with `git clone https://github.com/Meo98/keibuess`
and work there instead of writing your own code.

The app itself is in German. When you quote text from the app (e.g. «Berechtigungen», «Bereit»), also give me
its translation.

Rules that always apply
- **Never** trigger a real check-in in the SBB app and never swipe the EasyRide slider unless I
  explicitly say yes. A check-in costs money.
- Never set the mode to «Automatisch einchecken» (check in automatically). I'll decide that myself, after the field test.
- Don't touch my SBB account, my SwissPass or my payment methods. No logins, no
  private interfaces, no faked locations.
- Don't download a ready-made APK from the internet; the app is built from this repo.
- When you show screenshots or the log: make sure my name and where I live don't
  end up anywhere public.

Prepare the computer
- Check JDK 17, Android SDK (Platform 35, Build-Tools 35), `adb` and Python 3. If something is missing, tell me
  how to install it on my operating system, or install it with my consent.
- Write `local.properties` with `sdk.dir=<Pfad zum SDK>`.
- Generate the list of stops: `python3 tools/build_stops.py` (downloads the current list from
  opentransportdata.swiss, about 25 MB).
- Build and test: `./gradlew test assembleDebug`. All tests must be green.

Connect the phone and check the SBB app
- `adb devices`: tell me when the "Allow USB debugging?" dialog appears. If the device is
  `unauthorized`, I should confirm on the phone.
- Read out the Android version and the SBB app version (`dumpsys package ch.sbb.mobile.android.b2c`).
- Test the link to EasyRide: `adb shell am start -a android.intent.action.VIEW -d 'sbbmobile://easyride/' ch.sbb.mobile.android.b2c`.
  Ask me to unlock the phone, and check with a screenshot that the EasyRide slider is visible.
- Check with `uiautomator dump` whether the slider still has the ID `ch.sbb.mobile.android.b2c:id/sliderBox`
  and the field `fromLabel`. Careful: `uiautomator` briefly disconnects running accessibility services – do this
  **before** KeiBuess is installed. If the elements are named differently, adapt
  `access/SbbAccessibilityService.kt` and tell me what has changed.

Install and set up
- `adb install -r app/build/outputs/apk/debug/app-debug.apk`, start the app.
- Walk me through the «Berechtigungen» (permissions) list in the app, from top to bottom. For "Location" it needs
  "Precise" and then "Allow all the time".
- If Android blocks the accessibility service as a "restricted setting": first try App info → ⋮ →
  "Allow restricted settings"; if that's missing or doesn't work, with my
  consent via `settings put secure enabled_accessibility_services …` (see AGENTS.md).
- On phones with aggressive battery management (OnePlus, Xiaomi, Samsung, Huawei …): tell me where to
  additionally allow background activity for KeiBuess (dontkillmyapp.com).
- At the end, check with a screenshot that all switches are on and that «Bereit» (ready) is shown at the top.

Test without a train
- Set the mode to «Nur beobachten» (only observe).
- Inject a beacon: `adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ei major 15001 --ei rssi -65`.
  Read the log (`adb shell run-as ch.meo.keibuess cat files/keibuess.log`) and explain the lines to me:
  `Beacon …`, `Standort … → (nicht) an Haltestelle` (location … → (not) at a stop). At home there must be **no** `AUSLÖSUNG` (trigger)
  (unless I live right next to a stop – then tell me so).
- Ask me whether I want to hear the loud test alarm (it rings at full volume). If yes:
  `adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ez alarm true` and show me how to stop it.

Wrap-up
- Explain the field test to me: ride buses and trains for a few days in «Nur beobachten» mode, then check in the
  log whether `AUSLÖSUNG` appeared as the vehicle pulled in and which `rssi` values showed up – indoors,
  at the stop and with buses driving past. Then switch to «EasyRide öffnen» (open EasyRide).
- Suggest that I write a field report as an issue on github.com/Meo98/keibuess (without
  location details), so the thresholds get better for everyone.
- Remind me to turn USB debugging off again when I no longer need it.
