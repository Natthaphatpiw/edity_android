# Edity for Android

The native app (Kotlin, Jetpack Compose, Android 8 and up). How it is put together: [ARCHITECTURE.md](ARCHITECTURE.md). What it has to do: `docs/APPS.md` and `DESIGN.md` in the web repo.

## Run it

Needs JDK 17 and the Android SDK (platform 37). Create `local.properties` with `sdk.dir=…`, or open the folder in Android Studio.

```sh
./gradlew installDebug        # debug build on the one connected emulator or phone
```

Add `--offline` when everything is in Gradle's cache already; the build is made to work that way.

A debug build talks to the servers on your machine. Start them first:

| Server | Address on the machine | In the emulator |
|---|---|---|
| API, `npm run dev` in `edity_backend` | `localhost:8787` | `10.0.2.2:8787` |
| Web and sign-in, `npm run dev` in `etidy` | `localhost:3000` | `10.0.2.2:3000` |
| File store, `node scripts/fake-blob.mjs` in `edity_backend` | `localhost:8798` | `10.0.2.2:8798` |

On a real phone:

```sh
adb reverse tcp:8787 tcp:8787; adb reverse tcp:3000 tcp:3000; adb reverse tcp:8798 tcp:8798
./gradlew installDebug -Pedity.host=localhost
```

Use the same commands on an Android 17 (API 37) emulator. An app that targets 37 may not reach local addresses such as `10.0.2.2` without `ACCESS_LOCAL_NETWORK`, which Edity does not ask for: only development needs it.

## Build the apk

```sh
./gradlew assembleRelease                  # app/build/outputs/apk/release/app-release.apk, talks to production
./gradlew assembleRelease -Pedity.local    # the same shrunk app on your local servers, for testing
```

Never give out a build made with `-Pedity.local`.

Without a store key the release apk is signed with the debug key: fine for passing around, not for the store. To sign it properly put `keystore.properties` next to this file (git ignores it):

```
storeFile=/path/to/edity.jks
storePassword=…
keyAlias=…
keyPassword=…
```

Raise `versionCode` and `versionName` in `app/build.gradle.kts` for each release.

## Change the hosts

All addresses are in `app/src/main/java/com/edity/app/core/Hosts.kt`. `GET /v1/app/config` can move the two web addresses of a released app without an update. Links from the website open the app once it serves `/.well-known/assetlinks.json` (set `ANDROID_CERT_SHA256` in the web project).

## Editor regression tests

Run `./gradlew :app:testDebugUnitTest` to check splits, trimming, speed and export sizes on the JVM. Run `./gradlew :app:connectedDebugAndroidTest` on a test device to exercise the real video decoder, renderer and MP4 encoder. The tests use a bundled two-second synthetic H.264/AAC clip. They check both sides of a half-second cut at 24, 30 and 60 fps and require missing video to fail explicitly. The three outputs are in the debug app cache as `edity-test-<fps>.mp4`. For a local server use `-Pedity.host=localhost` with the adb reverse setup above. The first build needs access to Maven Central and Google Maven to cache the test libraries and AndroidX ExifInterface.

`ResumeTest` answers the app itself on port 8787 of the device. Build with `-Pedity.host=localhost` and leave that port out of `adb reverse` while it runs.

### Phone authentication and push

The system browser can use the website’s Better Auth Google client. The web host must expose `/api/auth/phone/providers` and the registered Google redirect URI must end in `/api/auth/callback/google`. The app keeps its verifier until return and exchanges a one-time code. A configured native client can use Credential Manager. Apple stays hidden until the server advertises web support and `features.apple` is enabled. No provider secret goes in this app.

For push QA, put a Firebase configuration for package `com.edity.app` in `app/google-services.json` (ignored by Git). Use the same Firebase project as the API. The build generates the required resources. Without this file remote messaging stays unavailable. Planner alarms work independently. With a configured backend the user chooses categories in account settings. The app requests permission on demand, calls `register()`, uploads the FID received in `onRegistered` and ignores disallowed topics or mismatched registration IDs. Test with a Play services device. See [Firebase migration notes](https://firebase.google.com/docs/cloud-messaging/migrate/tokens-to-fids).
