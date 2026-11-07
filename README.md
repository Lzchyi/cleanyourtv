# Verified Sony launcher backup — 7 November 2026

Download **TV-launcher-backup-2026-11-07.zip** from this branch. It contains the currently working signed launcher, the prior known-working recovery APK, the exact installed Sony Apps-button companion, complete launcher/companion source, Sony defaults and SHA-256 checksums.

Source revision: 53eb79a40e4fd9d05434025d5566cd9996b3a6de on v2.6.0-redesign. The owner confirmed the App Library launch Home flash is gone. 189 JVM tests and the release build passed; lint: zero errors, 68 warnings. Both launcher APKs use version code 16 and the same signing certificate for in-place rollback. Restore/build instructions are inside the archive.

Private signing/ADB keys and raw device records are excluded from this public backup and remain private on the owner’s Mac. The TV works independently of the Mac; removing build caches does not change it.
