# GRIN Contact Manager

Hi, I'm Abhishek. I built this app for the Android Developer machine test at GRIN Technologies.

It's a contact manager. You log in, save your contacts or bring them in from your phone, and they're stored in Firebase. There are two kinds of accounts. A normal user only sees their own contacts, and an admin gets a different set of screens where they can manage the users.

I used Kotlin, Jetpack Compose and Firebase.

## Screenshots

<p>
  <img src="docs/screenshots/login.png" width="200" alt="Login">
  <img src="docs/screenshots/register.png" width="200" alt="Register">
  <img src="docs/screenshots/dashboard.png" width="200" alt="Dashboard">
  <img src="docs/screenshots/contact-list.png" width="200" alt="Contact list">
  <img src="docs/screenshots/contact-detail.png" width="200" alt="Contact details">
</p>
<p>
  <img src="docs/screenshots/contact-add.png" width="200" alt="Add contact">
  <img src="docs/screenshots/sync.png" width="200" alt="Sync">
  <img src="docs/screenshots/profile.png" width="200" alt="Profile">
</p>

### Admin panel

<p>
  <img src="docs/screenshots/admin-dashboard.png" width="200" alt="Admin dashboard">
  <img src="docs/screenshots/admin-users.png" width="200" alt="User management">
  <img src="docs/screenshots/admin-analytics.png" width="200" alt="Analytics">
</p>
<p>
  <img src="docs/screenshots/admin-activity-log.png" width="200" alt="Activity log">
  <img src="docs/screenshots/admin-settings.png" width="200" alt="Admin settings">
  <img src="docs/screenshots/admin-logout.png" width="200" alt="Admin logout confirmation">
</p>

## Try it

If you just want to run it, install [apk/GrinContactManager.apk](apk/GrinContactManager.apk) on an Android phone (debug build). To build from source, follow the setup steps below.

## What it does

**For users**
- Sign in with email or username and password (Google, phone OTP and guest login are also wired up)
- Home screen with total contacts, last sync date and time, and the current role
- Add, view, edit and delete contacts, with a confirmation before delete
- Search, filter, sort and mark favorites
- Pick contacts from the phone and import them
- Sync on demand or in the background every 6 hours. Uploading new phone contacts during sync is opt-in, from a switch on the Sync screen

**For admins**
- Overview of users, contacts and sync activity
- Promote or demote users, and disable or re-enable accounts
- Browse contacts across users (read only)
- Activity log of admin actions

## Tech stack

| | |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| Architecture | MVVM with a repository layer |
| DI | Hilt |
| Async | Coroutines, Flow |
| Backend | Firebase Auth, Cloud Firestore, Cloud Messaging |
| Google sign-in | Credential Manager, Google ID |
| Local storage | Room, DataStore |
| Background work | WorkManager |
| Testing | JUnit 4, kotlinx-coroutines-test |

Min SDK 24, target SDK 37. Versions are in `gradle/libs.versions.toml`.

## Architecture

```
com.grin.contactmanager
├── presentation   Compose screens + ViewModels, grouped by feature
├── domain         Models and repository interfaces
├── data           Repository implementations (Firestore, Room, DataStore)
├── sync           SyncWorker, scheduler, FCM service
├── di             Hilt modules
└── utils          Validation, phone number normalization
```

It's MVVM. A screen only talks to its ViewModel, the ViewModel talks to a repository interface, and the repository is the one that knows about Firebase. I like it this way because I can test a ViewModel by giving it a fake repository, without touching Firebase at all.

Some choices I made:

- **The phone number is the document ID.** That's how I stop duplicates. I create the contact in a transaction, so even two saves at the same moment won't give you the same number twice.
- **One sync for both cases.** The Sync button and the background worker call the same `SyncRepository`. I didn't want two versions of that logic to maintain.
- **Uploading phone contacts is off by default.** It's someone's whole address book, so I think they should turn that on themselves.
- **Roles are checked on the server.** Hiding the admin screens is easy, but it isn't security. The actual checks are in `firestore.rules`.
- **LazyColumn instead of RecyclerView.** The brief mentions RecyclerView, but my UI is fully Compose and LazyColumn does the same job there. I didn't see a good reason to mix in the View system just for lists.

## What I found tricky

**Phone numbers.** I thought duplicate checking would be the easy part. Then I realised `98765 43210` and `+91 98765 43210` are the same person but two different strings. I now convert Indian numbers to one format before saving, and I also had to check for contacts that were already saved the old way.

**Deleted contacts coming back.** Once sync could upload from the phone, deleting a contact in the app was pointless, because it was still in the address book and the next sync would add it again. I fixed it by remembering which numbers have already been uploaded.

**The FCM token on new accounts.** I save the token on the user's document. But right after registration Firebase Auth already says you're logged in while that document doesn't exist yet, so the save could fail without anyone noticing. Now I wait for the profile to load first.

## Firestore structure

```
users/{uid}                              profile, role, disabled, fcmToken
users/{uid}/contacts/{normalizedPhone}   contacts
users/{uid}/syncEvents/{id}              sync history
adminLogs/{id}                           admin actions
usernames/{username}                     username → email, for username login
```

## Project setup

Requirements: a recent Android Studio (the Gradle daemon is configured for JDK 25) and a device or emulator running Android 7.0 or later.

1. Clone the repository and open it in Android Studio
2. Add `google-services.json` to the `app/` folder (see below)
3. Sync Gradle and run the `app` configuration

Or from the terminal:

```bash
./gradlew assembleDebug        # build the APK
./gradlew testDebugUnitTest    # run unit tests
```

## Firebase configuration

`google-services.json` is not committed, so you'll need your own Firebase project.

1. Create a project in the [Firebase console](https://console.firebase.google.com) and add an Android app with the package name `com.grin.contactmanager`
2. Download `google-services.json` into `app/`
3. Under **Authentication → Sign-in method**, enable Email/Password and Anonymous
4. Create a Firestore database
5. Paste the contents of `firestore.rules` into **Firestore → Rules** and publish
6. Optional: for Google or phone sign-in, enable the provider and add your SHA-1 and SHA-256. Phone sign-in also needs your country allowed in the SMS region policy

**Creating the first admin:** register a normal account in the app, open its document under `users` in Firestore, and change `role` to `ADMIN`. From then on, admins can promote other users from inside the app.

## Testing

Unit tests cover input validation, phone number normalization, search and sorting, error mapping, the phone contact upload logic and the main ViewModels. I haven't written UI tests.

Google sign-in, SMS sign-in, importing a very large address book and receiving a push from Firebase haven't been fully tested.

## Known limitations

Things I'd fix with more time:

- Username login has to resolve the email before the user is authenticated, so someone who guesses an exact username can read the email behind it. This belongs in a Cloud Function.
- Disabling a user cuts off their data access through the security rules, but the Firebase Auth account stays active. Disabling that needs the Admin SDK on a backend.
- Matching local and international spellings of a number only works for Indian mobile numbers. Other regions would need libphonenumber.
- Search and admin stats are computed on the device. With a large dataset I'd move to pagination and server-side counts.
- A guest account can't be upgraded to a full account yet.

---

Font: Plus Jakarta Sans, under the SIL Open Font License 1.1.
