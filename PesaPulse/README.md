# PesaPulse

PesaPulse is an Android personal finance tracker for KES transactions. It includes local transaction storage, budget and spending insights, receipt scanning, optional SMS import, loans, shared debts, savings goals, recurring bills, and an AI coach with an offline fallback.

## Build

- Open the project in Android Studio with Android SDK Platform 37 installed.
- Use JDK 17 (the Gradle build configures a Java 17 toolchain).
- Sync Gradle, then run the `app` configuration on an Android 8.0+ device or emulator.

The command line build is `./gradlew :app:assembleDebug` (Windows: `gradlew.bat :app:assembleDebug`). Set `ANDROID_HOME` or configure `sdk.dir` in an untracked `local.properties` file first.

## AI coach

In the AI Coach tab, open **Key** and enter an OpenAI API key to enable cloud advice. The key is encrypted with an Android Keystore key and saved only on this device. It is not bundled in the APK or stored in the repository. Without a key, the offline coach remains available. Cloud advice sends the financial summary and question to OpenAI.

For a production release shared with other people, route AI requests through a trusted backend so the API key is not distributed in the app.

## Privacy and permissions

SMS import is optional and requires granting SMS permission. Transaction records are stored locally in Room. Android backup is disabled to avoid copying financial records into device backup storage.
