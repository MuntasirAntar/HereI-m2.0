# HereI'am (Android)

**Find. Connect. Stay Close.** — Consent-based private location sharing built in native Kotlin and Jetpack Compose with Firebase Authentication (Google Sign-In via Credential Manager), Cloud Firestore, and OsmDroid (OpenStreetMap).

## Privacy & Core Features

- **Consent-First Architecture**: Connecting via a single-use 8-character invite code (valid for 24 hours) does not enable location sharing. Sharing defaults to off for every contact and is controlled per person.
- **Google Sign-In & Profile**: Uses Android Credential Manager (`GetSignInWithGoogleOption` / `GetGoogleIdOption`) with Firebase Auth and atomic username reservation (`users/{uid}` and `usernames/{username}`).
- **Live Map (`OsmMapView`)**: OpenStreetMap tiles with custom live status markers, 10-point breadcrumb trails, pulsing "You" marker, 5-minute orange "I'm here" check-in pings, SOS badges, Fit All, Locate Me, and a collapsible "My Loved Ones" bottom sheet.
- **Granular Controls**: Choose share duration (`Until I turn it off`, `1 hour`, `8 hours`), trigger 1-hour SOS sharing to your circle, pause all sharing globally (which deletes `locations/{uid}`), remove or block contacts, or permanently delete your account after Google re-authentication.
- **Local Arrival Alerts**: Configure saved places and arrival notifications locally on-device using DataStore Preferences.

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, Material Design 3, Plus Jakarta Sans
- **Backend & Auth**: Firebase Auth (Google Sign-In), Cloud Firestore (multi-database config via `R.string.firestore_database_id`)
- **Maps & Location**: OsmDroid (`org.osmdroid:osmdroid-android`), Google Play Services Location (`FusedLocationProviderClient`)
- **Local Storage**: Jetpack DataStore Preferences
