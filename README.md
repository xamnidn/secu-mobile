# SECU Password Generator — Android

Deterministic password generator for Android. Derives site passwords from a
master password with Argon2id. No passwords are stored, and the app requires no
network access.

Version 3.0.0 uses the same salt profile and output as
[SECU-Exe v3.0.0](https://github.com/xamnidn/secu-exe) when both use portable
mode (Bind to Device OFF) with identical inputs and settings. Android only;
there is no iOS app in this repository.

## Profiles

- **v3.0.0 (default)**: `argon2id$v=19$m=65536,t=3,p=4:{device}:{service}:{version}`
- **Fixed Argon2id parameters**: 3 iterations, 65,536 KB memory, 4 lanes, 32-byte hash
- **Length mixing**: the requested length is hashed into expansion, so a
  16-character password is not a prefix of the 24-character password
- **Character-class guarantee**: each enabled class appears at least once.
  `Symbols` is one whole 28-character class
  (`!@#$%^&*()_+-=[]{}|;:,.<>?/~`); custom symbol subsets are not supported
- **Normalized service names**: trimmed, Unicode category `C` rejected, NFC,
  lowercased with `Locale.ROOT`, and `:` rejected
- **Version range**: VER 1-999; length 8-128
- **Device binding**: optional; uses Android Keystore-backed
  `EncryptedSharedPreferences` and a random device tag. Device-bound passwords
  are not portable to other devices

## Compatibility with v1.3.0

Passwords created by SECU Mobile 1.3.0 use the legacy salt
`v1.3.0::{service}:{version}` and are not reproduced by v3.0.0. Regenerate
legacy passwords with the desktop CLI:

```bash
python main.py legacy --service google.com --version 1 --length 16
```

The legacy profile uses the old salt, no class enforcement, and no length
mixing. Its Argon2 memory cost is fixed at 64 MiB.

## Build and test

Requirements: JDK 17 and Android SDK 34.

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Release builds are signed in GitHub Actions from repository secrets:

- `SECU_KEYSTORE_BASE64` — base64-encoded PKCS#12 keystore
- `SECU_STORE_PASSWORD` — keystore password
- `SECU_KEY_ALIAS` — signing key alias
- `SECU_KEY_PASSWORD` — signing key password

The keystore and passwords are not stored in the repository. A local signed
release can be built by setting the same values as environment variables
(`SECU_KEYSTORE_PATH` for the keystore file path).

## Security notes

- Clipboard copy is overwritten with 48 random bytes after 10 seconds
- Master password and generated password are cleared from the UI after 10 seconds
- If the device is compromised, clipboard and memory are not protected
- The release APK is signed by the SECU CI key; verify the SHA-256 checksum
  published with each GitHub Release
- Release signing certificate SHA-256:
  `3B:2C:2A:6D:5E:1F:61:B6:56:FF:AF:BF:06:9A:C8:F3:11:0A:39:8E:50:74:90:7F:EF:9F:9E:FC:AD:0F:3E:F5`
- Version 1.3.0 was signed with an exposed key. Version 3.0.0 uses a new key,
  so an installed 1.3.0 APK must be uninstalled before installing 3.0.0

## License

MIT
