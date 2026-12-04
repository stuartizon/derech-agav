# 0026. Android's own media session for lock screen and earbud controls

Date: 2026-12-04

## Context

During a walk the phone is locked in a pocket, so the story needs controls on the lock screen and on earbuds and headphones. Android shows media controls for a media session tied to a media notification, and sends earbud and headphone buttons to a media session. The walk already runs in its own foreground service, of the `location` and `mediaPlayback` types, which owns the walk's notification.

For now stories are read by the phone's text to speech, which plays its audio from the speech engine, not from the app. Android sends media buttons to the app that last played audio, so the buttons would go to another app.

## Decision

The walk service holds a media session from the Android framework (`android.media.session.MediaSession`), with no extra library, and makes its notification a framework `Notification.MediaStyle` tied to that session once the first story starts. The session shows the story that's playing, and takes play and pause. End walk stays in the app, where it asks first. Back and forward 10 seconds stay in the app too, as recorded stories will be scrubbed along the timeline instead.

While stories come from text to speech, the app plays half a second of silence of its own each time a story starts or carries on, so Android sends earbud and headphone buttons to it.

## Alternatives considered

- **Jetpack Media3 `MediaSession` with a `SimpleBasePlayer` around the playback.** It expects to drive a player and, through `MediaSessionService`, its own foreground notification, which clashes with the walk service that also runs location. More code than the framework session for what text to speech needs.
- **The legacy `androidx.media` `MediaSessionCompat`.** It only wraps the framework session, which the app can use directly since it needs Android 10 or later.

## Consequences

- Lock screen controls work even when notifications aren't allowed, as Android doesn't ask permission for media notifications.
- The silence is a workaround. Once stories are recorded audio files that the app plays itself, it can go, and Media3 with its player is worth weighing again then.
