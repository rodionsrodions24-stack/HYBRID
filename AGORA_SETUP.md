# HYBRIDZ Agora setup

## What changed
- Replaced local-only playback with 48 kHz PCM microphone capture and 10 ms processing frames.
- HYBRIDZ gain / vocal / bass / echo DSP now feeds Agora's custom audio track using `pushExternalAudioFrame`.
- Agora's default microphone publishing is disabled, so the unprocessed microphone is not published alongside the processed stream.
- Calls and voice rooms use Agora RTC channels. Use a unique channel ID for each call or room; both participants must join the exact same ID.

## Required configuration
1. Create an Agora RTC project in Agora Console and copy its App ID.
2. Put the App ID in `app/src/main/java/com/hybridz/app/rtc/AgoraConfig.kt`.
3. For a quick local test only, an Agora project with App Certificate disabled can use an empty token. For production, generate short-lived RTC tokens on a trusted backend and pass them to `AgoraVoiceClient`; never put an App Certificate or permanent token in the Android app.
4. Build and install on two Android devices. Grant microphone permission on both. Enter the exact same channel ID on both devices.
5. Tap Join on both. Speak on one device; the other should hear the processed custom audio stream.

## Important integration note
This is a client-side RTC integration and a basic test UI. The original sample room list, user accounts, seat/host permissions, call invitations, push notifications, and production token server are not implemented in this repository. For audience-only chatroom members, join with `publishCustomAudioTrack=false`; enable publishing only for approved speakers. A production app must enforce speaker permissions on its backend.

## Audio notes
The gain control is signal-processing gain, not a guaranteed acoustic loudness multiplier. A soft limiter is applied to reduce clipping. Keep playback volume comfortable.
