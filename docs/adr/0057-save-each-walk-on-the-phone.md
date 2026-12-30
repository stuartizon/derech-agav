# 0057. Save each walk on the phone

Date: 2026-12-30

## Context

The app kept which streets have been walked ([0010](0010-no-accounts-progress-on-the-phone.md)), but forgot each walk once its summary was closed. My Tel Aviv may later list past walks, and walks that weren't saved can't be brought back.

## Decision

- As a walk ends, save the day it started, its minutes, the IDs of the streets it found you on and the IDs of its new stories. A walk with no story isn't saved.
- Keep them in a DataStore file of their own, `past-walks.json`, next to the walked streets. There's no need yet for the Room database that 0010 mentions for walk history, as walks are few and read as a whole.
- Save no route, location or time of day. As with all progress, nothing leaves the phone except in Android's own backup ([0015](0015-no-analytics-crash-data-from-android-vitals.md)).
- Reset progress clears them too.

## Consequences

- A list of walks can start with those from before it was built.
- Until then, the app saves something no screen shows.
- A walk is lost if Android stops the app before the walk ends.
