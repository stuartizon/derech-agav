# 0025. Say plainly what location is for, and that it never leaves the phone

Date: 2026-12-02

Supersedes the user-facing copy and the dismissable banner in [0011](0011-location-only-while-using-the-app.md). The rest of 0011 stands.

## Context

The map asks for location behind a banner. Its copy sold a feature ("Unlock stories as you walk") and added a privacy line ("Only while you're using the app"). But tapping **Allow** only lets the app know where the phone is, so the banner read as a promise rather than a request. The "while you're using the app" line also repeated what Android's own permission dialog says straight after.

The banner also had a **×** to dismiss it until the app next started, so the system prompt wasn't used up. But nothing in the app works without location, so a dismissed banner only left a map that does nothing.

0011 also ruled out saying that location never leaves the phone. That promise is true: the app reads location from the phone's GPS, works out the street on the phone ([0005](0005-detect-the-current-street-on-the-phone.md)), and sends nothing anywhere ([0010](0010-no-accounts-progress-on-the-phone.md), [0015](0015-no-analytics-crash-data-from-android-vitals.md)).

## Decision

- The location banner says plainly what allowing location does: **"Allow precise location"**, with the small print **"Show where you are on the map"**. It carries no privacy line. The title says "precise" because the app needs it, and someone who picks approximate in Android's dialog gets no dot and sees the banner again.
- The banner has only an **Allow** button, with no way to dismiss it, and stays until location is allowed. Declining the system prompt keeps it up. Once Android stops showing its prompt, after two refusals, **Allow** opens the app's settings page instead.
- The onboarding screen makes the privacy promise: **"Your location never leaves your phone"**.
- Keep that promise true: nothing in the app may send location, or anything that reveals it, off the phone.

## Alternatives considered

- **"See where you are on the map"** as the banner title. Also plain; "Allow precise location" names the action the button takes, and what the app needs.
- **"Show where you are and which street you're on"** as the small print. It said the same thing twice, and ran to two lines.
- **Keeping "Location is used only while you're using the app"** on onboarding. Android's permission dialog says this already, and it says less about what users worry about.

- **Two buttons, Allow and "Not now".** Clearer than a small ×, but it takes room from the text and draws the eye away from Allow, for a choice that leaves the app unusable.

## Consequences

- The banner copy no longer depends on which features use location, so it stays right as walks and stories arrive.
- Someone who doesn't want to share location sees the banner every time. That's honest about what the app needs, and a way back to granting it is always there.
- The never-leaves-the-phone promise binds any future feature, such as a crash reporter or a server, to keep location on the phone.
