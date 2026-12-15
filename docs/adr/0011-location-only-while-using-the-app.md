# 0011. Ask for location only while the app is in use

Date: 2026-11-28

Superseded in part by [0025](0025-say-plainly-what-location-is-for.md), for the user-facing copy and the dismissable banner, and by [0036](0036-ask-for-notifications-with-a-banner-on-the-map.md), for when notification permission is asked for.

## Context

Walks need location with the screen off and the phone in a pocket. Android offers "while using the app" location and a separate background ("all the time") permission. Google Play scrutinises background location heavily, and users distrust it.

## Decision

- Request only **"while using the app"** location. Never request background location.
- A walk runs as a **foreground service**, with a visible "walk in progress" notification, declared with the `location` and `mediaPlayback` foreground service types. Location keeps working during a walk with the screen off.
- Ask for location in context, on the map, behind an in-app banner explaining why, rather than on first launch. Dismissing the banner doesn't count as a refusal, so the system prompt isn't used up. Ask for notification permission when the user starts their first walk.
- User-facing copy says: *"Location is used only while you're using the app."* We do **not** claim that location never leaves the phone.
- Walks need **precise** location. If the user grants only approximate location, the map can still centre roughly, but starting a walk asks again for precise.

## Alternatives considered

- **Background location.** Not needed, given the foreground service, and costly in trust and Play review.
- **"Location is used only during a walk".** No longer true once the map uses location too.
- **"Only while the app is open".** Undersells use during a walk with the phone locked.

## Consequences

- Play's location review is simpler, and the privacy story is honest.
- Users need a clear way back to granting permission after dismissing or denying it. After two denials, Android sends them to Settings.
