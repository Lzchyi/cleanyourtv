# Traffic TV 1.0.2 for Android TV

An independent, local dashboard for Android TV 8 and newer. Open from CleanYourTV’s live speed control or the TV app library. Usage Access enables historical network totals. The app uses no Internet permission, VPN, packet capture or background service.

- The top graph shows aggregate interface rates while the dashboard is open. The mint line is download and the lavender line is upload. The graph restarts after a fresh launch.
- Today, 7 days and 30 days use calendar days including today. Select a period or Refresh to read the available Android history. Totals use decimal bytes. Sort cycles through total, upload, background and download. A row opens the directions and accounting states for one Android UID.
- Watch saves a local baseline. Return or refresh to compare reported counters with that baseline. Restart replaces it and Clear deletes it. Live sampling stops offscreen. The baseline persists without any background process. Use Watch for one continuous test, and restart it after changing the clock, reinstalling apps or seeing a history reset.
- The current time bucket is read in full to avoid artificial growth from partial bucket interpolation. Android still updates its counters late. Background means Android's default accounting state. Streaming can continue offscreen. State data cannot identify exact screen-off activity. An empty report is inconclusive.
- For privacy, only visible app identities are resolved. Android may group removed apps, retain unresolved UIDs or combine multiple packages. VPN accounting can differ from physical throughput. The dashboard does not collect remote IPs or identify individual protocols.

## Try a comparison

1. Open Traffic TV from the app library or the [CleanYourTV speed control](../../docs/premium-redesign.md#home-and-navigation). To see app totals, select **Open Usage Access**, allow **Traffic TV** in Android settings and return to the dashboard.
2. Select **Watch → Start watch**. Leave the TV on Home or play a video in another app.
3. Return to Traffic TV and select **Refresh**. Choose a row to inspect the download and upload amounts by Android state. Choose **Watch → Clear** to remove the snapshot.

## Build

From `companions/traffic-tv`, use the Gradle wrapper, JDK 17 and Android SDK 34. Set ANDROID_USER_HOME to a dedicated private Android user directory for this project. Run `./gradlew --no-daemon testReleaseUnitTest lintRelease assembleRelease`. This test build uses the local Android debug signing configuration. Preserve the same signing key for in-place updates. Never distribute it. The launcher opens `com.lzchyi.traffic.tv/.MainActivity`.

The output is `app/build/outputs/apk/release/app-release.apk` under this companion directory. A clean checkout generates a new test key. A TV with an existing install requires a build signed with its original key.

Outfit is distributed under the SIL Open Font License in app/src/main/assets.
