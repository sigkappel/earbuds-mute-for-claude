# Claude Voice Mute for Headphones

<img src="docs/icon.png" width="96" align="right" alt="Headset Mute for Claude icon">

**Headset Mute for Claude** (formerly Mic Toggle) lets you mute and unmute a Claude voice mode conversation on Android from your Bluetooth headphones or earbuds.

In a Claude voice call, press **volume down and then volume up** (or up and then down) on your headphones within 1.5 seconds. The app presses **Mute** or **Unmute** on Claude's call notification. You hear "Mic off" or "Mic on" in your headphones, and the phone buzzes: two buzzes for muted, one for listening. The volume ends at the level where it started.

Outside a Claude call, the volume buttons work as normal.

> Headset Mute for Claude is an unofficial, independent app. It is not made by or affiliated with Anthropic.

## Why the volume buttons

In a voice call, Bluetooth headphones switch to call mode (the Hands-Free Profile). In call mode, most headphones keep the play/pause button press to themselves: the built-in "mute" of the headphones does not tell the phone, and Claude still hears you. The volume buttons are different. Headphones send each volume step to the phone as a standard command, so an app can see them.

This was checked with Bluetooth HCI snoop logs on Powerbeats Pro: in call mode, a single press sent no data at all, a double press sent "hang up", and the volume buttons sent volume commands.

## Tested with

- Pixel 8, Android 17, Powerbeats Pro.

Other headphones and earbuds (AirPods, Galaxy Buds and others) should work if their volume buttons work during phone calls. Please open an issue to report what works for you.

## Requirements

- Android 12 or later.
- The Claude app, with voice mode.
- Bluetooth headphones with volume buttons that work during phone calls.
- The phone language set to English. The app looks for notification buttons named "Mute" and "Unmute".

## Install

1. Download `HeadsetMuteForClaude.apk` from the [latest release](../../releases/latest).
2. Open the file on your phone and install it. If Android asks, allow installs from that app.
3. Open Headset Mute for Claude and tap **Open notification access settings**.
4. Tap **Headset Mute for Claude** and turn on **Allow notification access**.
5. Go back to the app. The screen says **Ready**.

If the switch in step 4 is grey, Android blocks the setting for apps installed from a downloaded file. Open **Settings > Apps > Headset Mute for Claude**, tap the **⋮** menu, and tap **Allow restricted settings**. Then do step 4 again.

You do not need to keep the app open. Android keeps the notification listener running.

## How it works

1. Android sends a "volume changed" broadcast for each volume step of the call stream.
2. The app watches these broadcasts. One step and then one step in the other direction within 1.5 seconds is the mute pattern.
3. With notification access, the app reads Claude's ongoing call notification and its buttons.
4. The app runs the PendingIntent of the **Mute** (or **Unmute**) button. Claude gets the same signal as for a tap on that button.

Claude mutes itself, so your headphone mic stays connected to the call.

## Privacy

- The app has no internet permission. It sends nothing off the phone.
- Notification access lets the app see all notifications. The app acts only on notifications from `com.anthropic.claude`, and it logs only the names of their buttons.
- The only other permission is vibration.

## Limits

- If a Claude update renames or removes the Mute button on its call notification, the pattern stops working.
- Some headphones change the volume on the headphones only and do not tell the phone. Those headphones do not work with the app.

## Build

You need JDK 17 or later and the Android SDK (platform 35).

```bash
./gradlew assembleRelease
```

The APK is at `app/build/outputs/apk/release/app-release.apk`. The release build is signed with your local debug key.

## License

MIT. See [LICENSE](LICENSE).
