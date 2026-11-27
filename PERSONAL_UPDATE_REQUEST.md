# MediaShield v11.6 playback recovery

The user reports a visible player stuck at 00:00 in the WebView screen. The precise site/network cause is not established.

- Stop injecting native video controls into custom players.
- Add a visible playback-help action below the address bar and in the menu.
- An explicit retry allows playback for the current WebView document; navigating to another URL restores the gesture requirement.
- Control the largest visible video, including accessible same-origin frames; report promise failures and actual time progression instead of unconditional success.
- Keep cross-origin frame boundaries; offer the existing internal Gecko engine for inaccessible embeds.
- Respect server-side redirects without weakening scripted popup locks. Replace repeated blocking toasts with a quiet status.
- Handle Gecko muted autoplay permissions; retain standard audible autoplay policy and deny unrelated permissions.
- Distinguish Gecko page loading from media playback events.
- Validate H264/AAC video time progression and pause in actual WebView, same-origin iframe playback, malformed-source failure UI, policy reset, and user-tapped Gecko playback on Android 35.
- Preserve app ID and existing personal signing key; versionCode 24, versionName 11.6.0-personal, release arm64-v8a.
- Site-specific playback on the user's S23 and Google Play Protect approval remain unverified.

Validation follow-up: use Gecko Loader for the test fixture, handle launcher-only emulator ANRs, and run both device suites independently. The original signing-key artifact is no longer present; check whether an existing private keystore is configured without revealing its content.
