# Hanshow Nebula NFC Inspector

Read-only Android diagnostic app for the standard NFC Forum Type 4 / ISO-DEP NDEF interface.

## Windows build (no system Gradle installation required)

1. Install [Android Studio](https://developer.android.com/studio). Its bundled Java runtime can be used automatically.
2. Open Android Studio > **Tools > SDK Manager**.
3. Install **Android SDK Platform 35** and **Android SDK Build-Tools 35.0.0**.
4. Extract the repository ZIP and open this `android-nfc-inspector` folder.
5. Double-click `SETUP-WINDOWS.bat` once. It downloads Gradle 8.9 into `%USERPROFILE%\.gradle\manual-wrapper` on first run.
6. Double-click `BUILD-WINDOWS.bat`.

The APK is generated at `app\build\outputs\apk\debug\app-debug.apk`.

You can also use Command Prompt in this folder:

```bat
gradlew.bat --version
gradlew.bat tasks
gradlew.bat :app:assembleDebug
gradlew.bat clean :app:assembleDebug
```

`gradle.bat` is an alias for `gradlew.bat`. The first run needs internet access to download Gradle and Android Gradle Plugin dependencies.

## Install on Android

With Android platform-tools installed and USB debugging authorised:

```bat
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Alternatively, copy the APK to the phone and open it. Android may ask you to allow installation from that source.

Minimum Android version: Android 8.0 (API 26).

## Safety and scope

The app sends only standard Type 4 discovery/read APDUs: SELECT the NFC Forum NDEF application, SELECT the Capability Container file, READ BINARY, parse the NDEF File Control TLV, SELECT the NDEF file and read NLEN. It does not write, erase, lock, authenticate, or send guessed Hanshow-private commands. It is not a Hanshow protocol implementation.

## Status words

- `9000`: success
- `6A82`: application or file not found
- `6982`: security status not satisfied
- `6985`: conditions of use not satisfied
- `6A86`: incorrect command parameters

Write access `00` means free access, `FF` means prohibited, and other values indicate an application-specific/security condition.

## Limitations

Reads the first 15 bytes of the Capability Container, expects the standard Type 4 NDEF application and CC file layout, and has not yet been tested against physical Hanshow hardware. It does not discover vendor-specific applications or proprietary commands.
