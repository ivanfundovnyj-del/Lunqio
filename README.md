# Lunqio 🐧

Native Android messenger built with Kotlin, Jetpack Compose and Firebase.

## Current application modules

- Firebase Authentication: email/password registration and login.
- Firestore: direct chats, realtime text messages, group chats and member lists.
- Phone discovery: international phone number lookup for users who enabled discovery.
- Username directory: exact username lookup for group invitations.
- Cloud profile: profile, bio and music metadata sync.
- Firebase Cloud Messaging client: device token registration and notification reception.
- Cloudinary media uploads: images and files up to 20 MB when configured.
- Light/dark themes, accent colors and privacy settings.

Audio/video calls, channels, full-text global message search and automatic server-side push dispatch are not enabled in this release. FCM receiving is implemented, but a trusted sender service is still required to send notifications when a new message is written.

## Android app

- Application ID: `com.vayboy.lunqio`
- Minimum Android: 8.0 (API 26)
- Target SDK: 35
- Build output: `app/build/outputs/apk/debug/app-debug.apk`

## Firebase setup

1. In Firebase Console, add an Android app with package name `com.vayboy.lunqio`.
2. Download `google-services.json` for that exact Android app.
3. Enable Authentication -> Sign-in method -> Email/Password.
4. Create a Cloud Firestore database.
5. In Firestore -> Rules, publish the contents of `firestore.rules`.
6. Enable Firebase Cloud Messaging / the FCM HTTP v1 API for the project.

Choose a European Firestore location when creating the database. Firestore's database location cannot be changed after creation.

### GitHub Actions secrets

In GitHub repository Settings -> Secrets and variables -> Actions, create:

- `GOOGLE_SERVICES_JSON`: the complete text contents of `google-services.json`.

Optional media upload secrets:

- `CLOUDINARY_CLOUD_NAME`: Cloudinary cloud name.
- `CLOUDINARY_UPLOAD_PRESET`: an unsigned upload preset configured with file-size and allowed-format restrictions.

After saving secrets, open Actions and run **Build Lunqio APK**, or push a commit to `main`.

## Media storage (Spark-friendly option)

Firebase Storage is not required by this project. Attachments use Cloudinary when the two optional secrets above are configured. Create an unsigned upload preset in Cloudinary, restrict allowed formats and maximum file size, and do not upload private or sensitive documents. The app rejects files larger than 20 MB.

Without Cloudinary configuration, text chats and groups still work; the attachment button reports that media storage has not been configured.

## Push notifications

The Android app registers its FCM device token in the signed-in user's Firestore profile and can display incoming FCM notifications. Automatic notification dispatch requires a trusted server using the Firebase Admin SDK / FCM HTTP v1. Do not put service-account private keys in the Android app or GitHub source. Firebase Cloud Functions deployment may require the Blaze billing plan.

## Security notes

- Never publish service-account private keys or Firebase Admin credentials.
- Keep Firestore rules enabled; do not use open test rules.
- Username and phone directories allow exact document reads only; collection listing is denied.
- Cloudinary unsigned presets are public upload endpoints, so restrict them in Cloudinary.
