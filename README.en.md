<h1 align="center">KeiBuess</h1>

<p align="center">
  <b>Never board without a ticket again.</b><br>
  A small Android app that notices when you get on a train, tram or bus,<br>
  and reminds you about EasyRide – loudly, even when your phone is on silent.
</p>

<p align="center">
  <a href="README.md">Deutsch</a> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · <a href="README.rm.md">Rumantsch</a> · <b>English</b>
</p>

> [!NOTE]
> The app itself is currently in German.

> [!WARNING]
> **KeiBuess is in its test phase.** It runs in everyday use on one phone (OnePlus, Android 17),
> but the detection thresholds have not yet been tuned in the field. I keep improving
> the app. Don't rely on it blindly yet: **buying your ticket remains your responsibility.**
> A ready-made pre-release (APK) is available under [Releases](https://github.com/Meo98/keibuess/releases). You can also build the app yourself with the instructions below.

<p align="center">
  <img src="docs/start.png" width="240" alt="Home screen: status ready, EasyRide not checked in, mode selection">
  <img src="docs/berechtigungen.png" width="240" alt="Permissions in the style of the OnePlus settings">
  <img src="docs/alarm.png" width="240" alt="Alarm: buy a ticket, button Open EasyRide">
</p>

## Start here

| You have | Continue with |
|---|---|
| **An Android phone, a computer and a coding assistant** (Claude Code, Codex, Gemini CLI …) | [Quick start](#quick-start): the assistant builds and installs everything, about 30 minutes. |
| **An Android phone and a computer, no assistant** | [By hand](#by-hand): the same steps, you type them yourself. |
| **An iPhone** | Unfortunately not possible: iOS lets an app neither read notifications nor open other apps in the background. |
| **Want to understand what it does first** | [How it works](#how-it-works) and [What it can't do](#what-it-cant-do). |

## Why

With EasyRide, you swipe a slider to the right in the SBB app before boarding. If you forget,
lost in thought, you're travelling without a valid ticket – and at a ticket inspection you pay a
surcharge of 90 francs or more. With ADHD, that happens easily. The SBB app reminds you to check **out**,
but not to check **in**. KeiBuess fills that gap.

## How it works

| Step | What happens |
|---|---|
| **Detect** | Almost all vehicles in Swiss public transport carry Bluetooth transmitters ("beacons") with the same publicly known identifier. Your phone's Bluetooth chip looks for them on its own and only wakes the app on a match – that costs hardly any battery. |
| **Locate** | On a match, the app requests the location **once** and compares it with the list of all 27,000 Swiss stops (offline, on the phone). If you're at a stop and the signal is strong, your bus is pulling in. A bus driving past your home triggers nothing. |
| **Check** | Already checked in? To find out, the app reads the persistent notification of EasyRide (or FAIRTIQ). If you're checked in, it stays quiet. |
| **Remind** | Vibration, then it opens EasyRide right at the slider. If there's still no check-in after 60 seconds: full-screen alarm at full volume via the alarm-clock channel – which rings even on silent. |

Three modes, selectable in the app:

| Mode | Behaviour |
|---|---|
| **Nur beobachten** (only observe) | Only notes in the log when it would have triggered. For the first few days. |
| **EasyRide öffnen** (open EasyRide, default) | Opens the slider, you swipe it yourself. |
| **Automatisch einchecken** (check in automatically) | Swipes the slider itself as soon as the phone is unlocked. Only switch this on after a test week – here a false alarm costs real money. |

## What it can't do

- **It can't buy tickets.** Only those connected to the central sales system of Swiss public transport
  (NOVA) may issue tickets. KeiBuess just helps you check in on time in the official SBB app.
- **No SwissPass login, no hidden interfaces.** The app taps at most where you would tap yourself.
- **No iPhone**, see above.
- **No guarantee.** Vehicles without beacons, Bluetooth switched off or a manufacturer that kills apps in the
  background can prevent detection.

## Quick start

You need: an Android phone running Android 13 or later with the SBB app and EasyRide, a USB cable, a computer
(Linux, macOS or Windows) with Git, and a coding assistant with shell access. The rest (Java 17,
Android SDK) the assistant sets up or tells you what's missing.

| Where | What to do |
|---|---|
| **1. On the phone** | Settings → About phone → tap **Build number** 7× → back → Developer options → turn on **USB debugging**. Connect the phone via USB. |
| **2. On the computer** | `git clone https://github.com/Meo98/keibuess`, open the folder in the assistant and paste the text from [`PROMPT.en.md`](PROMPT.en.md). |
| **3. Join in** | Confirm "Allow USB debugging?" on the phone, grant permissions when the assistant asks. |

The assistant builds the app, installs it, checks on the phone that the SBB app looks as expected,
and tests the whole chain with simulated beacons – without you having to get on a train.

## By hand

Requirements: JDK 17, Android SDK with Platform 35 and Build-Tools 35, Python 3, `adb`.

```bash
git clone https://github.com/Meo98/keibuess && cd keibuess
echo "sdk.dir=$HOME/Android/Sdk" > local.properties    # Pfad zu deinem Android SDK
python3 tools/build_stops.py                            # aktuelle Haltestellenliste holen (~25 MB)
./gradlew test assembleDebug                            # Tests laufen lassen und App bauen
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then open the app and switch on the **Berechtigungen** (permissions) list from top to bottom. If Android blocks
the accessibility service ("restricted setting"): App info → ⋮ → "Allow restricted settings".
If that doesn't help (e.g. Android 17), use adb:

```bash
adb shell settings put secure enabled_accessibility_services ch.meo.keibuess/ch.meo.keibuess.access.SbbAccessibilityService
adb shell settings put secure accessibility_enabled 1
```

Testing without a train (debug build only):

```bash
adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ei major 15001 --ei rssi -65   # Beacon einschleusen
adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ez alarm true                  # Test-Alarm (laut!)
adb shell run-as ch.meo.keibuess cat files/keibuess.log                                   # Protokoll lesen
```

## Privacy

- The app has **no internet permission**. Location, beacons and log never leave the phone.
- The accessibility service is restricted to the SBB app and reads nothing from other apps.
- Notification access only evaluates messages from SBB and FAIRTIQ.

## Test phase: what's still open

- The signal strength thresholds (−80 dBm at the stop, −75 dBm in the vehicle) are estimates.
  They will be tuned with real journeys.
- Tested on a single phone (OnePlus, OxygenOS 17, Android 17) with SBB Mobile 12.60.
  Other manufacturers sometimes kill background apps more aggressively (see [dontkillmyapp.com](https://dontkillmyapp.com)).
- Check-in detection knows the texts in German, French, Italian and English.
  If SBB changes its app, KeiBuess may need to be adapted.
- Battery use over a whole day hasn't been measured yet.

Feedback helps a lot: [write a field report](https://github.com/Meo98/keibuess/issues/new?template=feldbericht.yml).

## Questions

**Is this allowed?** The beacons broadcast openly; SBB's terms of use expressly allow
receiving the signal. KeiBuess opens the SBB app via its official link and only taps where you
would tap yourself – for your real journey, at the correct fare. The «Automatisch einchecken» (check in automatically) mode
is an accessibility aid for yourself; whether SBB considers that "intended use"
has not been clarified. If you want to be on the safe side, use «EasyRide öffnen» (open EasyRide).

**Is KeiBuess on the Play Store or available as an APK?** As an APK, yes: pre-releases are under [Releases](https://github.com/Meo98/keibuess/releases). Not on the Play Store; other stores may follow after the test phase.

**Does it work with FAIRTIQ?** Partly: KeiBuess detects an ongoing FAIRTIQ journey and then stays quiet,
but it opens the SBB app for reminders.

**Do I need an SBB API key?** No. The app only reads the public identifier of the beacons.

## Contributing

Field reports, bugs and translations are welcome: [CONTRIBUTING.md](CONTRIBUTING.md).
For coding assistants there's [AGENTS.md](AGENTS.md) with all the pitfalls that have come up during the build so far.

## Legal

KeiBuess is a private, independent project and is not affiliated with SBB, the Alliance
SwissPass or FAIRTIQ. "SBB", "EasyRide" and "SwissPass" are trademarks of their owners. Use at
your own risk; a fare dodging penalty for a missing ticket is paid by whoever travelled.

Stop data: [opentransportdata.swiss](https://opentransportdata.swiss) (dataset *service-point-v2*).
The beacon identifier comes from SBB's open-source [Beacon SDK](https://github.com/SchweizerischeBundesbahnen/beacon-sdk-android).

Licence: [MIT](LICENSE).
