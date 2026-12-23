# Known issues, mismatches and open questions

Found during the 2026-10-29 documentation audit. Remove items once resolved.

## Docs that disagree with the code

| Doc | Says | Code does |
|---|---|---|
| `Intents.md` | `-n 'com.github.damontecres.wholphin/.MainActivity'` | The installed package is `io.github.maddinu93.thorphin` (`.debug` for debug). The component must be `io.github.maddinu93.thorphin/com.github.damontecres.wholphin.MainActivity`. URI form (`wholphin://...`) is unaffected |
| `DEVELOPMENT.md` | Titled/written as Wholphin's guide | Still accurate for structure and settings; Thorphin-specific setup is in [build-and-development.md](build-and-development.md) |

## Upstream-merge hazards

- **Proto numbering**: `AppThemeColors.GLASS = 0`, `PURPLE = 8`, fork-only `LAVENDER = 100`, `AMBER = 101`.
  Upstream colors added later also need a `ThemePalette` and a place in `ThemeColorChoices` (the settings list is not
  ordered by number), and upstream's own color schemes are no longer used. In `InterfacePreferences` the fork has 16-30
  and upstream went on from 16 too, so a merged upstream field gets its upstream number + 100
  (`card_interface_preferences = 116`, `trailer_app = 117`). Check `PlaybackPreferences` (27) and
  `ExperimentalPreferences` (6, 100) as well. Never change a number that has shipped or reuse one: existing installs
  would read their settings as something else.
- **Room version**: fork uses v42 (`AutoMigration(41, 42)`). An upstream v42 with a different schema conflicts with
  `app/schemas/.../42.json`; the fork's change would need to move to a later version with a migration.
- `HomeViewModel.loadHomeRows` was restructured (always incremental select loop); upstream edits there will not apply
  cleanly.
- Upstream's movie/TV library tabs (Recommended, Genres, ...) were removed; upstream fixes to `RecommendedMovie` /
  `RecommendedTvShow` no longer have a target.

## Repository-state notes

- `.gitignore` ignores `docs/*` (upstream had `docs/`) with an exception for `docs/ai/`. It must stay `docs/*`, not
  `docs/`: git cannot re-include a path inside an ignored directory.
- Local branches `fix/playbackinfo-subtitle-streams`, `pr-2017`, and `main` exist; the active branch is `thorphin`,
  tracking `thorphin/main`. The repo has three remotes: `origin` (Wholphin fork), `thorphin` (this project),
  `upstream` (damontecres/Wholphin).

## Open questions (not verified)

- DV7 conversion correctness on devices other than the tested MediaTek TV (README: Philips TA5) is unknown.
- `HomeRowsCache` keys on server+user only; behavior after server-side library permission changes relies on the
  fresh load replacing rows.
- Trailer delays (5 s start, 1 s prepare) and the add-on contract are fork conventions; no tests cover them.
