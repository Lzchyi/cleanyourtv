# Traffic TV

Keep this Android TV companion independent of Home. Use the existing app ID and launch activity. Keep reports local, request usage access only for historical counters, and preserve the zero Internet-permission build. Never log the app list or commit reports, device data or signing material. Keep Android default-state usage distinct from a verified idle period, and skip reset counters.

Use JDK 17 and SDK 34. Run ./gradlew --no-daemon testReleaseUnitTest lintRelease assembleRelease with a dedicated ANDROID_USER_HOME for test signing. Never run simulators. Check physical TV navigation and compare a fresh Watch interval across leaving and reopening the dashboard.
