# Hanshow Nebula NFC Inspector

Read-only Android diagnostic app for the standard NFC Forum Type 4 / ISO-DEP NDEF interface.

## Safety and scope

This first version sends only standard Type 4 discovery/read APDUs:
- SELECT NFC Forum NDEF application (D2760000850101)
- SELECT Capability Container file (E103)
- READ BINARY for the Capability Container
- Parse NDEF File Control TLV, NDEF file ID, maximum size and access bytes
- SELECT NDEF file and read NLEN

It does not write, erase, lock, authenticate, or send guessed Hanshow-private commands. It is not a Hanshow protocol implementation.

## Build

1. Install Android Studio.
2. Open this `android-nfc-inspector` folder in Android Studio.
3. Allow Gradle sync. Install Android SDK Platform 35 if prompted.
4. Connect an NFC-enabled Android phone with USB debugging enabled.
5. Run the `app` configuration and scan the label.

Minimum Android version: Android 8.0 (API 26).

## Status words

- `9000`: success
- `6A82`: application or file not found
- `6982`: security status not satisfied
- `6985`: conditions of use not satisfied
- `6A86`: incorrect command parameters

In the NDEF File Control TLV, write access `00` means free access, `FF` means prohibited, and other values indicate an application-specific/security condition.

## Limitations

- Reads the first 15 bytes of the Capability Container.
- Expects the standard Type 4 NDEF application and CC file layout.
- Does not discover vendor-specific applications or proprietary commands.
- Has not yet been tested against physical Hanshow hardware.

If the standard NDEF application cannot be selected, the APDU status is recorded for evidence-based follow-up.
