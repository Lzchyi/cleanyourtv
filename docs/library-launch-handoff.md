# Library app-launch handoff — 7 November 2026

Selecting an app previously closed Library and restored Home before starting the destination. Library now stays visible as the outgoing surface through onPause, then closes in onStop after the destination covers Home. The pending launch flag resets on resume, including a return from a translucent destination. A failed start keeps Library usable; App info uses the same handoff.

Only MainActivity.java and AppLibraryDialog.java changed at runtime. Existing app launch intent categories/flags, remote-key handling and the optional Sony saved-layout companion remain unchanged. There is no new permission, runtime dependency or background service.

Tested on Sony KD-55X9000H, Android 12 / API 31, PA firmware STT2.230505.001.S137 / 626241. The owner confirmed that the Home flash is gone. Default Home, the Apps category route, the disabled accessibility input filter and the external theme were checked unchanged. The automated app-selector check was inconclusive and briefly restored the original APK before the final installation and owner confirmation; it is not claimed as a passed visual test.

189 JVM tests passed; release build and lint passed with 0 errors and 68 warnings. No simulator or fresh performance comparison was run.

## Backup and restore

> These instructions cover the two November builds only. For build 17, see the [current upgrade guide](premium-redesign.md#build-and-upgrade).

The [dated backup branch](https://github.com/Lzchyi/cleanyourtv/tree/backup/sony-launcher-2026-11-07) holds the current signed APK, the preceding known-working APK, the exact installed Apps-layout companion, public source and checksums in one archive. Both launcher APKs use version code 16 deliberately, allowing an in-place rollback with install -r rather than a downgrade or data wipe.

The archive includes the installed Sony resource defaults for reproducible builds. Keep the existing signing key when rebuilding an in-place upgrade. Signing/ADB private keys and raw device records are excluded from public GitHub and remain private on the owner's Mac.

The earlier build stalled on macOS cloud placeholders, including Java native libraries and Python modules. The successful build used local temporary Java 17/SDK 34 tools, a local checkout of the published fork and the owner's existing signing identity. Check file residency before building from a cloud-synced workspace.

