# HereI'am

A mobile-first, installable React + TypeScript PWA for location sharing between people who have deliberately connected. Authentication and realtime data use Firebase Auth and Cloud Firestore; the map uses Leaflet and OpenStreetMap tiles.

## Run locally

1. Check that Node.js is installed. Open the VS Code terminal (**Terminal → New Terminal**) and run:

   ```sh
   node --version
   ```

   If the result is `v20.19.0` or newer, or `v22.12.0` or newer, continue. Otherwise install a current Node.js LTS release from [nodejs.org](https://nodejs.org/). npm is included with Node.js.

2. In the VS Code terminal, make sure you are in this project folder, then install the app's packages:

   ```sh
   npm install
   ```

3. Create a Firebase project:
   - Open [Firebase Console](https://console.firebase.google.com/) and sign in with your Google account.
   - Select **Create a project** and follow the prompts. You can leave Google Analytics off for now.
   - In the new project, select the **web icon** (`</>`) to register a web app. Give it a name and select **Register app**. You do not need to set up Firebase Hosting yet.
   - Firebase will show a web app configuration containing `apiKey`, `authDomain`, `projectId`, `appId`, and other values. Keep that page open; you will copy these values in Step 6.

4. Turn on sign-in methods:
   - In Firebase Console, open **Build → Authentication** and select **Get started** if prompted.
   - Open **Sign-in method** (sometimes shown as **Sign-in providers**).
   - Enable **Email/Password** and save.
   - Enable **Google**, choose a support email if asked, and save.
   - In **Authentication → Settings → Authorized domains**, make sure `localhost` is listed for local testing.

5. Create the database:
   - Open **Build → Firestore Database** and select **Create database**.
   - Choose **Production mode**. Do not select test mode; the app's security rules will be deployed in Step 7.
   - Choose a region near you and create the database.

6. Connect this app to your Firebase project:
   - In VS Code Explorer, copy `.env.example` and paste it in the same folder. Rename the copy to `.env.local` (make sure it is not named `.env.local.txt`).
   - Open `.env.local`. Replace each example value with the matching value from the Firebase web app configuration:

     | Firebase config field | `.env.local` setting |
     | --- | --- |
     | `apiKey` | `VITE_FIREBASE_API_KEY` |
     | `authDomain` | `VITE_FIREBASE_AUTH_DOMAIN` |
     | `projectId` | `VITE_FIREBASE_PROJECT_ID` |
     | `appId` | `VITE_FIREBASE_APP_ID` |
     | `messagingSenderId` | `VITE_FIREBASE_MESSAGING_SENDER_ID` |
     | `storageBucket` | `VITE_FIREBASE_STORAGE_BUCKET` |

   - Leave `VITE_USE_FIREBASE_EMULATOR=false`. Do not paste a service-account key into this file. Firebase web app settings are intended for the browser; never share a service-account key.
   - `VITE_PUBLIC_APP_URL` is optional. For native invite links, leave it empty to use `https://<your-project-id>.web.app`, or set it to your deployed web app URL if you use a custom domain.

7. Deploy this app's Firestore security rules. In the VS Code terminal, run these commands one at a time:

   ```sh
   npx firebase-tools login
   npx firebase-tools use --add
   npx firebase-tools deploy --only firestore:rules,firestore:indexes
   ```

   Sign in with the same Google account that has access to the Firebase project. When asked, select the project you created in Step 3. The first command opens a browser for sign-in; the next two connect this folder to your project and deploy the rules.

8. Start the app:

   ```sh
   npm run dev
   ```

   Open the `http://localhost:...` address printed in the terminal. The app should show its welcome/sign-in page instead of the Firebase setup message. Location permission is requested only after you choose to share your location. Browser location works on localhost during development and requires HTTPS after deployment.

## Firebase setup and deployment

- The Firebase config is read from `VITE_FIREBASE_*` environment variables. Keep `.env.local` out of source control. Restart Vite after changing it.
- If Firebase settings are missing, the app shows a setup screen and does not request location or attempt sign-in.
- To deploy the web app, build and deploy Hosting:

  ```sh
  npm run build
  npx firebase-tools deploy --only hosting
  ```

- To test the Auth/Firestore emulators, start them with `npx firebase-tools emulators:start --only auth,firestore`, then set `VITE_USE_FIREBASE_EMULATOR=true` in `.env.local`. Emulator connections are limited to local development.
- In Firestore Console, configure TTL policies for `invites.expiresAt`, `pings.expiresAt`, and `locations.expiresAt`. Firestore TTL cleanup is eventual, not immediate; the rules deny expired reads at the exact expiry and the app deletes its location while it is open or when sharing is stopped. `locations.expiresAt` is null for an unbounded share.
- Before a public launch, configure Firebase App Check, restrict API-key usage to your domains, review Firebase quotas/billing, and get legal/privacy review for your jurisdiction. Invite codes are high-entropy, single-use, and not listable, but a production service should add abuse/rate limiting (for example with a callable function).

## Android and iOS apps

The web app is wrapped with Capacitor. Android builds are **APK** files; iOS builds are **IPA** files. The app ID is currently `com.hereiam.location` in `capacitor.config.ts`. Choose a unique ID before publishing, then use that same ID when registering the Android and iOS apps in Firebase.

### Register native apps in Firebase

The existing Firebase **Web app** settings in `.env.local` are still required. Native Google sign-in also needs a Firebase app registration for each platform:

1. In Firebase Console, open **Project settings → General → Your apps → Add app**.
2. Add an **Android** app with package name `com.hereiam.location`. Download `google-services.json` and put it at `android/app/google-services.json`.
3. In Android Studio, open the Android project and run Gradle's `signingReport` task. Add the debug certificate's **SHA-1** fingerprint to the Android app in Firebase Console, then download a fresh `google-services.json`. A release build also needs its release certificate fingerprint.
4. Add an **iOS** app with bundle ID `com.hereiam.location`. Download `GoogleService-Info.plist` and add it to the iOS app in Xcode.
5. In Xcode, add a URL Type using the `REVERSED_CLIENT_ID` value from `GoogleService-Info.plist`. The native Google provider must remain enabled in Firebase Authentication.

Do not use a Firebase service-account key in the app. The platform config files are Firebase client configuration, not service-account credentials.

### Build an Android APK (Windows or macOS)

1. Install Android Studio and an Android SDK using Android Studio's setup wizard. Android Studio provides the required JDK.
2. In the project folder, run:

   ```sh
   npm install
   npm run mobile:sync
   npm run android:open
   ```

3. In Android Studio, wait for Gradle sync to finish. Choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Android Studio's build notification links to the debug APK. Its usual path is `android/app/build/outputs/apk/debug/app-debug.apk`.

The debug APK is for testing. A Play Store release needs a signed release build and the matching release SHA-1 added to Firebase.

### Build an Android APK with GitHub Actions

This workspace is not linked to a GitHub repository yet. To build there:

1. Create a **private** GitHub repository and push this project to its `main` branch. The root `.gitignore` excludes `.env.local`, native Firebase config files, signing keys, and generated build output. Do not force-add those files.
2. In the repository, open **Settings → Secrets and variables → Actions → New repository secret**. Add these secrets using the matching values from your Firebase **Web app** config:
   - `VITE_FIREBASE_API_KEY`
   - `VITE_FIREBASE_AUTH_DOMAIN`
   - `VITE_FIREBASE_PROJECT_ID`
   - `VITE_FIREBASE_APP_ID`
   - `VITE_FIREBASE_MESSAGING_SENDER_ID`
   - `VITE_FIREBASE_STORAGE_BUCKET`
   - Optionally, `VITE_PUBLIC_APP_URL` if the web app uses a custom domain instead of the default Firebase Hosting URL.
3. Add `ANDROID_GOOGLE_SERVICES_JSON` with the full contents of the Android app's `google-services.json` file from Firebase Console. The Android app must be registered with package ID `com.hereiam.location`.
4. Open **Actions → Build Android APK** and select **Run workflow**, or push a change to `main`.
5. When the run succeeds, open it and download the `hereiam-android-debug-apk` artifact. Extract it and install `app-debug.apk` on an Android device.

The workflow builds a debug APK, not a Play Store release. Native Google sign-in also requires the APK's signing-certificate SHA-1 to be registered for the Android app in Firebase. For repeatable updates, use a stable signing key and keep it in GitHub Secrets; never commit the key to the repository. The web Firebase values and Android config must also stay in GitHub Secrets, not in source files.

### Build an iOS IPA (Mac only)

iOS apps cannot be built as APKs. Install Xcode on a Mac, open this project there, and run:

```sh
npm install
npm run mobile:sync
npm run ios:open
```

In Xcode, select the app's team and signing settings, then use **Product → Archive** to create a signed iOS build. Distributing to devices or the App Store requires Apple signing credentials. This project can be prepared on Windows, but the iOS archive must be built on macOS with Xcode.

## Consent and location behavior

- Connecting with an invite never enables sharing. Both people appear in each other's circle, with sharing off by default.
- Enabling a person's switch opens an explanation first. The browser asks for location only after the person confirms. The app uses `watchPosition` only while at least one per-contact share is active and global pause is off.
- The map's **Go to my location** button recenters on the live position while sharing. If sharing is off, it asks before getting a one-time position; that position is kept only in the open page's memory and is not uploaded or shared.
- A user may share until manually stopped, for one hour, or for eight hours. SOS requires a separate confirmation and turns on sharing to the current circle for one hour.
- Location writes overwrite one document per user. Writes happen after movement of about 10 metres or after five seconds, whichever happens first. No route history is written. The short marker trail is in memory only.
- Turning a share off deletes the latest location when no remaining share needs it. Global pause hides location immediately through the rules and deletes the location document. Expired sharing is unreadable immediately; TTL is eventual cleanup for finite sharing.
- “I'm here” is a separate, one-time location ping to one selected contact. It expires after five minutes and is stored separately from the live location.
- Saved geofences and notification preferences are local to the current device. Arrival checks run only while the app is open and a contact is sharing a live location.
- The app does not cache Firebase data or OpenStreetMap tiles in the service worker. OpenStreetMap tile servers receive map requests, including the viewed map area and the device's network address; attribution is shown on the map.

## Firestore data and rules

Collections:

- `users/{uid}`: display name, unique username, optional photo URL, global pause state.
- `usernames/{username}`: private uniqueness reservation for profile creation.
- `connections/{sortedUidPair}`: the two connected user IDs and the single-use invite code used.
- `sharing/{ownerUid__viewerUid}`: a single person's consent for one viewer, with optional expiry and SOS flag.
- `locations/{uid}`: only the latest coordinates, accuracy, speed, heading, battery level, update time, and optional TTL expiry.
- `invites/{8-character-code}`: inviter, expiry, and one-time redemption state.
- `blocks/{blockerUid__blockedUid}`: one-way block state.
- `pings/{ownerUid__viewerUid}`: latest one-time check-in for that contact pair, with a five-minute expiry.

`firestore.rules` restricts profile reads to self or connected, unblocked contacts; denies collection listing for locations and invite codes; and allows a viewer to read a location only while the connection exists, neither party has blocked the other, the owner has not globally paused, and the owner's matching share is enabled and unexpired. Location and ping writes are limited to the owner and validate coordinate and metadata ranges. Contact removal is atomic with both sharing directions and both pings.

The rules are the security boundary. Do not deploy the app with permissive rules, and do not use the Firebase Admin SDK or a service-account key in the browser.

## Validation

```sh
npm run build
```
