# Playback

`W/` = `app/src/main/java/com/github/damontecres/wholphin/`. Mostly upstream; fork parts flagged *(fork)*.

## Main pieces

| Piece | File | Role |
|---|---|---|
| Screen | `W/ui/playback/PlaybackPage.kt` | Compose UI; maps `PlaybackAction`s (from `overlay/PlaybackControls.kt`) to ViewModel calls |
| State machine | `W/ui/playback/PlaybackViewModel.kt` | `init` → `play` (choose source/tracks, build URL, create player) → `changeStreams` / `changeAudioStream` / `changeSubtitleStream` / `changeMediaSource` *(fork)*, progress reporting, next up, segments, trickplay, websocket playstate commands |
| Player construction | `W/services/PlayerFactory.kt` | ExoPlayer (`WholphinRenderersFactory`, extractors, libass for ASS, audio offload) or `MpvPlayer`; keeps `currentPlayer` |
| Backend choice | `PlaybackViewModel.choosePlayerBackend` | ExoPlayer / MPV / prefer-MPV (ExoPlayer for HDR or 4K+software decode) / external player |
| Device profile | `W/services/DeviceProfileService.kt`, `W/util/profile/` | What the server may direct-play vs transcode; `MediaCodecCapabilitiesTest` probes codecs. See `util/profile/README.md` |
| Track defaults | `W/services/StreamChoiceService.kt` | Picks source, audio and subtitle from user prefs + saved per-series choices |
| Menus/info | `CurrentMediaInfo.kt`, `PlaybackDialog.kt`, `overlay/PlaybackDebugOverlay.kt` | Track lists, dialogs, debug overlay |
| Session/lifecycle | `MediaSessionPlayer.kt`, `services/PlaybackLifecycleObserver.kt` | Media session, pause/stop with activity |

Trailers use separate lightweight ExoPlayers, not this pipeline: see
[trailers-and-theme-music.md](trailers-and-theme-music.md).

## Remux PlaybackInfo streams *(fork)* — `W/ui/playback/PlaybackInfoStreams.kt`

Remux lists subtitles (incl. add-on external ones) only in the PlaybackInfo response, not in the item's media
sources.
1. `withPlaybackInfoStreams`: if the chosen source has no subtitle streams, request PlaybackInfo with the **same device
   profile and max bitrate** as the real playback request (`deviceProfileFor`, `maxStreamingBitrate`) and use its
   streams. Remembered in `playbackInfoStreamsSource`.
2. `remapToPlayedSource`: the server may still answer playback with a different release; chosen audio/subtitle
   indexes are matched by `(language, codec, title, external, forced, HI)` against the source actually played. An
   unmatched track is dropped (no subtitle / default audio) rather than playing another language.

Changing how the playback request is built requires keeping step 1's request identical, or tracks will mismatch.

## Subtitles *(fork additions)*

- Per-user fallback subtitle language (`JellyfinUserPreferences.fallbackSubtitleLanguage`, Room v42), used by
  `StreamChoiceService` when nothing matches the preferred language. `isSameLanguage` treats ISO 639-2 B/T pairs
  (e.g. `rum`/`ron`) as equal.
- `getSubtitleStreams` (`CurrentMediaInfo.kt`) orders: preferred embedded, preferred external, fallback embedded,
  fallback external, rest — stable within groups. `only_preferred_subtitles` marks the rest `hidden`; the current
  track always stays visible in the dialog.
- Controls show a "SUB" text button instead of the CC icon.

## Choose version while playing *(fork)*

`PlaybackDialogType.VERSION` in `PlaybackDialog.kt` lists `mediaSources`; `PlaybackAction.ChangeVersion` →
`PlaybackViewModel.changeMediaSource(sourceId)`. All version lists take their texts from `W/ui/components/VersionText.kt`:
the title is the file name, which Remux sends as `/remux/<id>/<file name>` in `path`, and the many short lines an add-on
puts in `name` are joined into one. The details page uses the wide `DialogPopup`.

## When playback fails *(fork)*

`PlaybackViewModel.onSourceFailed` first goes on with another version (`VersionFailover.kt` picks the next one that was
not tried, at the same position and with the matching tracks). When none is left, `PlaybackErrorPage` offers Try again,
Other version and Back. `friendlyErrorMessage` (`W/ui/components/FriendlyError.kt`) turns exceptions into plain words; it
returns null for the ones it cannot explain, and `ErrorMessage` then shows only the technical text. Tests:
`VersionFailoverTest`, `PlaybackViewModelTests`.

## Dolby Vision profile 7 → 8.1 *(fork)*

`DolbyVisionProfile7Conversion` (`W/util/`) decides per device, through `DeviceProfileService.dolbyVisionProfile7Handling`:

| `Profile7Support` | When | `Profile7Handling` |
|---|---|---|
| `NATIVE` | decoder lists profile 7 | `UNTOUCHED`, setting greyed out |
| `CONVERTIBLE` | lists profile 8, not 7 | `CONVERT` with the setting on (default), else `UNTOUCHED` (the server transcodes) |
| `UNCONFIRMED` | Dolby Vision decoder listing neither (some MediaTek TVs list only 5) | `BASE_LAYER`; `CONVERT` with "Convert Profile 7 even if unconfirmed" |
| `NO_DOLBY_VISION` | no decoder, or the display lacks Dolby Vision (media3's own rule) | `BASE_LAYER`, setting greyed out |

`BASE_LAYER` needs an HDR10 HEVC decoder, otherwise it is `UNTOUCHED`. Whatever is not `UNTOUCHED` is applied in:

| Part | File | Effect |
|---|---|---|
| Extractor | `DolbyVisionProfile7ExtractorsFactory.kt` | `Format.codecs` `dvhe.07.xx` → `dvhe.08.xx`, so media3 picks the DV decoder, or an HEVC one if there is none for profile 8. Outermost in `PlayerFactory` (also wraps libass's MKV extractor). Skips DRM tracks |
| DV decoder | `DolbyVisionProfile7Filter.kt` | `CONVERT` only: drops NAL type 63 (EL) and rewrites the RPU (type 62) via libdovi. Runs before `Hdr10PlusMaskingFilter` |
| HEVC decoder | `DolbyVisionBaseLayerFilter.kt` | Drops EL and RPU of dual layer access units; some HEVC decoders show a black picture otherwise |
| Decoder order | `DolbyVisionFirstVideoRenderer.kt` | Only for a forced conversion: media3 would prefer the HEVC decoder |
| Device profile | `DeviceProfileService` | Adds the profile 7 range types so the server direct-plays |

- The RPU profile is checked on **every** access unit (`DolbyVisionRpuHeader.kt`): the filter outlives a video, and
  libdovi's mode 2 also "converts" profile 5, with completely wrong colors. Do not use libdovi's `getFrameInfo` for it:
  the packaged version loops forever on an RPU it cannot parse.
- Settings: `ExperimentalPreferences.convert_dolby_vision_profile_7` and `force_convert_dolby_vision_profile_7`, both
  gated by `ExperimentalPreferences.enabled`. Reasons for the greyed out state: `PreferenceAvailability.kt`.
- ExoPlayer only, MPV is unaffected. Tests: `app/src/test/.../util/DolbyVision*Test.kt`; nothing covers real decoders.
- Failure mode: an access unit libdovi refuses passes through untouched; `LinkageError` on ABIs without the native lib.
