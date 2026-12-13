<div align="center">
  <img src="docs/pathblock.svg" width="96" height="96" alt="Pathblock shield logo">
  <h1>Pathblock</h1>
  <p>Block distracting sites and specific URL paths in Chrome for Android.</p>
  <a href="https://github.com/lukejcollins/pathblock/releases/latest">
    <img src="docs/download-apk.svg" width="122" height="28" alt="Download the latest APK">
  </a>
  <a href="https://github.com/lukejcollins/pathblock/actions/workflows/android.yml">
    <img src="https://github.com/lukejcollins/pathblock/actions/workflows/android.yml/badge.svg" alt="Android CI">
  </a>
</div>

## What you can block

| Add this rule | Pathblock blocks |
| --- | --- |
| `example.com` | The whole site and its subdomains |
| `reddit.com/r/unitedkingdom` | That subreddit and its subpaths while leaving other subreddits accessible |

Rules are case-insensitive. Pause a rule for 5, 10, or 20 minutes after a brief countdown. Long-press a rule to pause, resume, or remove several rules together.

## Install

1. Download the signed APK from the [latest release](https://github.com/lukejcollins/pathblock/releases/latest) and open it on an Android 11 or newer device.
2. If prompted, allow your browser or file manager to install the APK.
3. Open Pathblock and tap **Enable guard**. Read the disclosure and choose **Agree and continue** if you want to enable **Pathblock for Chrome** in Android Accessibility settings. If Android labels it a restricted setting, go to Pathblock's **App info**, open the overflow menu, and choose **Allow restricted settings** if available. Then return to Accessibility.

## Update from your phone

Open **Settings** in Pathblock to check immediately. Turn on **Notify me about updates** to check about once a day and get an alert for new releases. **Check for updates** runs a manual check at any time.

Tap **Open GitHub release** when a new version is available, download the signed APK, and open it to install through Android. An in-place update keeps your rules.

## Suggestions

Open **Suggestions** from the rules screen. In **Suggestion settings**, turn on **Count site visits** to start collecting counts as you browse Chrome with the guard on. **Count individual paths** is a separate opt-in. Domains and Paths each show the top ten observations from the last seven days, with more results as you scroll. **View paths** opens a site's ranking. **Block** prefills the rule editor for review, and **Dismiss** hides the suggestion for seven days.

Counts are approximate. Pathblock counts a stable change in Chrome's visible address bar and skips recognized Incognito and unfamiliar toolbar layouts. It keeps aggregate counts on your device and drops URL schemes, credentials, query strings and fragments before storage. Paths can still contain identifiers or private text. **Clear activity** clears the rankings. Turning off path counting clears the stored path activity, and turning off site counting clears all suggestion activity.

## Privacy

With your consent, Pathblock's Accessibility service reads Chrome's address bar and compares the URL with rules stored on your phone. On a match, it covers the page and may replace it with a local block screen. Tap the guard control in Pathblock to stop monitoring at any time. Update checks contact GitHub for release information. Pathblock keeps your browsing URLs and rules on the device.

## Build and test

Use JDK 17 and Android SDK Platform 35 with Build Tools 36.0.0.

```sh
./gradlew :app:assembleRelease :app:lintRelease
```

On Windows, run `gradlew.bat`. The build produces an unsigned APK. GitHub Actions runs the build, lint, rule-matching checks, and Android emulator smoke tests. Release APKs are signed separately.
