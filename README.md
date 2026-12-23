# Thorphin - an Android TV client built for Remux

Thorphin is a fork of [Wholphin](https://github.com/damontecres/Wholphin), the open-source Android TV client for Jellyfin. It aims to be the main player for [Remux](https://github.com/lostb1t/remux), with an interface closer to the Apple TV apps.

Remux is a self-hosted media server that speaks the Jellyfin API. Instead of scanning a library of files, it resolves streams on demand from Stremio addons, WebDAV shares and local storage. Jellyfin clients can connect to it, but they assume a Jellyfin server and miss things such as the subtitles addons provide. Thorphin fixes those gaps, and plays the Dolby Vision remuxes these catalogs are full of on TVs that cannot play them in Dolby Vision on their own.

Thorphin still works with a regular Jellyfin server. Everything Wholphin does is still here: ExoPlayer and MPV playback, a customizable home page, Live TV, music, Seerr, trickplay and more, see the [Wholphin README](https://github.com/damontecres/Wholphin#features).

## Screenshots

New installs start in **Simple mode** (see below). With it turned off, Thorphin has six home screen styles, picked in Settings > Appearance > Home screen style: Classic, Modern, Squared, Thorphin, Thorphin Minimalist List and Thorphin Minimalist Cards. Modern is not pictured, it is Squared with round poster cards. The movie and TV show catalogs look the same, so only Movies is shown. Library is part of the top bar styles only.

### Classic

| Home | Library | Movies |
|---|---|---|
| ![Classic home](screenshots/1-classic/1-home.jpg) | ![Classic library](screenshots/1-classic/2-library.jpg) | ![Classic movies](screenshots/1-classic/3-movies.jpg) |

### Squared

| Home | Library | Movies |
|---|---|---|
| ![Squared home](screenshots/2-squared/1-home.jpg) | ![Squared library](screenshots/2-squared/2-library.jpg) | ![Squared movies](screenshots/2-squared/3-movies.jpg) |

### Thorphin

| Home | Movies |
|---|---|
| ![Thorphin home](screenshots/3-thorphin/1-home.jpg) | ![Thorphin movies](screenshots/3-thorphin/3-movies.jpg) |

### Thorphin Minimalist List

| Home | Movies |
|---|---|
| ![Minimalist List home](screenshots/4-minimalist-list/1-home.jpg) | ![Minimalist List movies](screenshots/4-minimalist-list/3-movies.jpg) |

### Thorphin Minimalist Cards

| Home | Movies |
|---|---|
| ![Minimalist Cards home](screenshots/5-minimalist-cards/1-home.jpg) | ![Minimalist Cards movies](screenshots/5-minimalist-cards/3-movies.jpg) |

### Details page

The details page is the same in every style.

![Movie details](screenshots/details.jpg)

## What Thorphin adds

### Simple mode

Made for people who only want to watch something. It is on for new installs; existing ones keep their look and can turn it on at the top of Settings > Appearance.

- **Home** has a large hero with Play (or Continue) and Details, then plain rows. Cards only show progress and what came out recently.
- **Menu**: Home, Movies, TV Shows, Search and My list (your favorites). Live TV, music and home videos show up when the server has them.
- **Details pages** have text on every button and say "4K · Dolby Vision" or "English · Dolby Atmos" instead of codecs.
- **Settings** are a short list, with everything else behind Advanced Settings.
- **First start** asks for the language, finds the server, signs you in and asks about subtitles.

### When something does not play

- **Next version.** When a version of a movie or episode cannot be played, Thorphin goes on with another one from the same place. If none works, it explains the problem in plain words and offers to try again or pick a version.
- **Test this TV** (Settings) lists the picture and sound formats the TV supports, and offers to change the settings that do not suit it.

### Remux

- **Addon subtitles.** Remux lists subtitle streams, including the external ones from addons, only in the PlaybackInfo response and not in the item's media sources. Thorphin reads them from there, so they show up in the subtitle menu and in the automatic subtitle choice.
- **The right tracks for the release that plays.** Remux picks the release and numbers the subtitle tracks based on the device profile and bitrate limit. Thorphin sends the same ones as the playback request, then matches the chosen audio and subtitle tracks against the source actually played. An "English" entry plays English instead of another language from a different release.
- **A Library page.** Remux catalogs often add dozens of libraries. Instead of one navigation row per library, a single Library page shows them all. You can still pin individual libraries.

### Dolby Vision

- **Profile 7 to 8.1 conversion.** UHD Blu-ray remuxes use Dolby Vision profile 7, which many TV decoders (MediaTek ones, for example) do not play in Dolby Vision. Thorphin rewrites the RPU into its profile 8.1 form and drops the enhancement layer while playing, the way Kodi, Vimu and Dune do. Nothing is re-encoded.
- **Only where it helps.** Thorphin checks what the TV can decode. The conversion is used on TVs that play profile 8 but not 7, and the setting is greyed out, with the reason, where it does nothing. TVs without usable Dolby Vision get the clean HDR10 picture that is in the same file. If a TV does not say whether it plays profile 8, the conversion can be forced (Settings > System > Experimental settings).

### Apple TV style interface

- **Top navigation bar.** Pill tabs (Home, Library, pinned items, Search, Settings) with the profile on the left replace the side drawer. The bar slides away while you browse the rows. The side drawer is still available under Settings > Appearance > Navigation style.
- **Hero card** (optional). The details of the focused item are shown above the rows: logo, year, ratings, runtime, genres and overview.
- **Background trailers.** After 5 seconds on an item, its trailer replaces the hero image, with sound, Netflix style. Thorphin uses a trailer on the server when there is one, otherwise a direct video link from the metadata or from a trailer add-on. YouTube trailers do not play in the background, they open from the Trailer button on the details page. It can be turned off, or muted, in Settings > Trailers & music.
- **Cards.** Rounder posters with "Genre · ★ rating" along the bottom, and titles with the year below them.

## Installation

Download the APK from the [latest release](https://github.com/MadDinu93/Thorphin/releases/latest) and sideload it:

```sh
adb install -r <downloaded file>.apk
```

The app then checks this repository for updates.

To build it yourself:

```sh
./gradlew :app:assembleAppstoreDebug
adb install -r app/build/outputs/apk/appstore/debug/Thorphin-appstore-debug-<version>-armeabi-v7a.apk
```

- Pick the APK matching the device's ABI (`adb shell getprop ro.product.cpu.abilist`). Most TVs are `armeabi-v7a` or `arm64-v8a`.
- The `default` flavor has the built-in updater, which checks the Thorphin releases. The `appstore` and `firetv` flavors have none.
- A release build (`assembleAppstoreRelease`) needs a signing config, set with the `release.signing.config` Gradle property, or the APK comes out unsigned.
- The debug build installs as a separate app (`io.github.maddinu93.thorphin.debug`) next to the release one (`io.github.maddinu93.thorphin`).

See [DEVELOPMENT.md](DEVELOPMENT.md) for the development setup.

## Compatibility

- Android 7+ / Fire TV OS 6+.
- Remux, or a Jellyfin server `10.10.x` / `10.11.x`.
- Tested mostly on a Philips Google TV (TA5, MediaTek).

## Acknowledgements

- [Wholphin](https://github.com/damontecres/Wholphin) by damontecres, which Thorphin is built on. Almost all of the app is their work.
- [Remux](https://github.com/lostb1t/remux) by lostb1t.
- The Jellyfin team, the official Jellyfin Android TV client developers and the Jellyfin Kotlin SDK developers, as credited by Wholphin.
- ExoplayerHdrUtils (`com.suyashbelekar:exoplayerhdrutils`, libdovi), used for the Dolby Vision conversion.

## License

Thorphin is licensed under the GNU General Public License v2, like Wholphin. See [LICENSE](LICENSE).
