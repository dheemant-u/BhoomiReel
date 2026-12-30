# BhoomiReel (placeholder name)

A video-first Android app for buying, selling and renting land and homes. Kotlin and Jetpack Compose.

## Get the app without Android Studio

1. Create a **public**, empty repository on github.com (public so the download link works for anyone).
2. Put the contents of this folder in it, including the hidden `.github` folder. In Finder, press `Cmd + Shift + .` to see hidden files.
3. Open the **Actions** tab. "Build Android app" starts by itself.
4. When it has a green tick, open **Releases** on the repository's front page. On an Android phone, tap `BhoomiReel.apk`.

If the build has a red cross, open it, open the failed step and copy the error.

## Change the name and logo

| What | Where |
|---|---|
| Name | `app/src/main/res/values/strings.xml` |
| Logo | `app/src/main/res/drawable/logo.xml` |
| Logo background | `app/src/main/res/values/colors.xml` |
| App colours | `app/src/main/java/com/bhoomireel/app/ui/Theme.kt` |
| Permanent app ID | `applicationId` in `app/build.gradle.kts`. Set it before the first Play Store upload; it can never change afterwards. |

## What is real and what is a demo

- **Real:** recording or choosing a video, posting, the map, GPS boundary measuring, nearby places, search, saving, comparing, offers and visits as records on the phone.
- **Demo:** the sample properties and people are invented, their videos are drawn scenes, and replies marked "Automatic demo message" are written by the app. Buttons that start with "Demo:" play the other person.
- **Not built:** accounts, a server, notifications, identity checks, moderation and payments. Two phones cannot see each other's listings yet.

## Before a public launch

1. A server for accounts, videos, chat and listings. `data/Actions.kt` holds every rule and `data/Store.kt` is the part to replace.
2. A paid map tile provider and nearby-places service. The free OpenStreetMap services are for light use.
3. Reporting and review of listings, account deletion and a privacy policy, which Google Play asks for in apps with user content.
4. Remove `sampleState` and the "Demo:" buttons.
5. Legal advice on the property rules that apply to you, such as RERA registration for agents and projects in India.

## Play Store

The Play Store needs a signed AAB file. Create a signing key once, keep it and its password safe, and never upload the key file to GitHub:

    keytool -genkeypair -keystore release.keystore -alias upload -keyalg RSA -keysize 2048 -validity 10950

In the repository, go to Settings > Secrets and variables > Actions, and add `RELEASE_KEYSTORE_BASE64` (from `base64 -i release.keystore`), `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD`. The next build then has a `play-store-aab` file at the bottom of its Actions page.
