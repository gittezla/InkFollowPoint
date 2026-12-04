# InkFollowPoint companion app

The Android app that tells the reader where the audiobook is. It reads the playback state of the Storyteller
app and offers it to the reader over Bluetooth LE. Android 12 or newer. No internet permission.

```sh
gradle -p companion testDebugUnitTest lintDebug assembleDebug      # from the repository root
# APK: companion/app/build/outputs/apk/debug/app-debug.apk
```

- A ready-made APK: on the Releases page of this repository. There is no release yet; until then, build it
  as above.
- Installing and the first start: [docs/setup.md](../docs/setup.md#5-install-the-companion-app)
- The screen, explained: [docs/usage.md](../docs/usage.md#the-app-screen)
- How it works inside: [docs/companion-app.md](../docs/companion-app.md)
- The messages it sends: [docs/protocol.md](../docs/protocol.md)
