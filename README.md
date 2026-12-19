# Lunqio 🐧

Lunqio is a native Android messenger built with Kotlin and Jetpack Compose.

## Stack
- Kotlin + Jetpack Compose
- Firebase Authentication
- Cloud Firestore
- Firebase Cloud Messaging
- GitHub Actions for cloud APK builds

## Android
- Application ID: `com.vayboy.lunqio`
- Minimum Android: 8.0 (API 26)
- Compile SDK: 35

## Build
GitHub Actions builds a debug APK on pushes to `main` or when manually started.

Before the first build, add the repository Actions secret `GOOGLE_SERVICES_JSON_BASE64` containing the Base64-encoded contents of your Firebase `google-services.json` file. Do not commit the raw Firebase config file to this public repository.
