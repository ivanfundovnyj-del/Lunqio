# Lunqio server setup

This project keeps Firebase on the Spark plan for authentication and Firestore. Media is uploaded to Cloudinary. Push delivery uses a Cloudflare Worker so no Firebase Cloud Functions deployment is required.

## 1. Firebase

1. Open Firebase Console and select the Lunqio project.
2. Authentication -> Sign-in method -> enable Email/Password.
3. Create Firestore Database. Choose a European location before creating it; the location cannot be changed later.
4. Open Firestore -> Rules and publish the root `firestore.rules` file from this repository.
5. In Google Cloud Console for the same project, enable **Firebase Cloud Messaging API** and **Cloud Firestore API**.
6. Confirm the Android app package is `com.vayboy.lunqio`, then download its `google-services.json`.

## 2. GitHub build secrets

Open GitHub -> Lunqio repository -> Settings -> Secrets and variables -> Actions -> New repository secret.

Required:
- `GOOGLE_SERVICES_JSON`: paste the entire contents of the Android app's `google-services.json`.

Optional media:
- `CLOUDINARY_CLOUD_NAME`
- `CLOUDINARY_UPLOAD_PRESET`

Push:
- `PUSH_WORKER_URL`: the deployed Cloudflare Worker URL. Leave empty until the Worker is deployed.

After adding or changing secrets, open Actions and run the latest **Build Lunqio APK** workflow.

## 3. Cloudinary media uploads (optional)

1. Create a free Cloudinary account.
2. Open Settings -> Upload -> Upload presets -> Add upload preset.
3. Set Signing Mode to **Unsigned**.
4. Restrict allowed formats and set an upload size limit no higher than 20 MB.
5. Copy the Cloud name and preset name into the two GitHub secrets above.
6. Rebuild the APK.

Unsigned presets are public upload endpoints. Do not allow arbitrary file types or upload private documents. The Android app limits each attachment to 20 MB.

## 4. Cloudflare push worker

The worker source is `server/cloudflare-worker.js`.

### Create a service account

1. In Google Cloud Console -> IAM & Admin -> Service Accounts, create a service account for Lunqio notifications.
2. Grant it **Cloud Datastore Viewer** and **Firebase Cloud Messaging API Admin** roles.
3. Create a JSON key and download it. Keep this key private; never commit it to GitHub.
4. In Firebase project settings / Google Cloud project, copy the project ID.
5. Copy the Firebase Web API key from `google-services.json` (the `api_key[0].current_key` value).

### Deploy on Cloudflare

1. Open Cloudflare Dashboard -> Workers & Pages -> Create -> Worker.
2. Name it `lunqio-push`.
3. Open Edit code and replace the sample with the contents of `server/cloudflare-worker.js`.
4. Deploy the Worker.
5. In Worker Settings -> Variables and Secrets, add these as **secrets**:
   - `FIREBASE_PROJECT_ID`: Firebase project ID.
   - `FIREBASE_WEB_API_KEY`: Firebase Web API key.
   - `FIREBASE_SERVICE_ACCOUNT_JSON`: the full contents of the service-account JSON file.
6. Save and redeploy if Cloudflare asks.
7. Copy the Worker HTTPS URL into GitHub secret `PUSH_WORKER_URL`.
8. Run the GitHub Actions build again and install that new APK.

The worker verifies the sender's Firebase ID token, checks that the sender belongs to the requested chat, and then sends FCM notifications to other members' registered devices. Never place service-account JSON or its private key in the Android app.

## 5. Test

1. Install the new APK on two Android devices.
2. Register two separate Lunqio accounts with different email addresses.
3. Publish Firestore rules before testing.
4. For phone lookup, the target user must have registered a number and enabled discovery.
5. To test a group, set usernames on both accounts and save each profile to the cloud, then create a group using the other account's `@username`.
6. To test attachments, configure Cloudinary first.
7. To test push, deploy the Cloudflare Worker and set `PUSH_WORKER_URL`.

## Current boundaries

The release supports direct/group text messaging and optional file uploads. Audio/video calls, channels, full-text message search, message editing/deletion and end-to-end encryption are not included yet. Push notifications work only after the Cloudflare Worker is deployed and configured.
