# Anime Vault (Android)

Native Android rewrite of **Anime Vault** built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **Navigation Compose**, **OkHttp**, and **Coil**.

## Features Ported
- **Library & Continue Watching**: Hero banner with resume info, poster grid and compact list modes, live title search, watch/storage filter chips, sorting, and franchise grouping using union-find over AniList prequel/sequel relations.
- **Series Details**: Poster artwork, metadata badges, synopsis, inline watch status selector, 1–10 rating, editable notes, season/episode health analyzer (`Healthy`, `Missing Episodes`, `Duplicate Episodes`, `Boundaries unverified`), season numbering editor, manual series grouping, live AniList rematching, and local video playback via Android `ACTION_VIEW` intents.
- **Updates & Broadcast Schedule**: Weekly Monday–Sunday airing strip, full month Calendar view in local time, live AniList metadata & airing schedule sync, and update disposition filters (`New`, `Later`, `Not interested`, `Muted`).
- **New Anime Releases (Discover)**: Live AniList GraphQL discovery queries with date windows (`Last 30 days`, `Upcoming 90d`, `Announced`), genre/theme/format filters, sorting, pagination, offline caching, and one-tap add to library.
- **Storage & Organizer**: Real device capacity via `StatFs`, indexed/reclaimable storage breakdown, Storage Access Framework (`OpenDocumentTree`) recursive video scanner (no broad storage permissions), duplicate episode review with protected keeper, and a magnet-link queue that hands off to installed torrent apps.
- **Watched TXT Importer**: Import `.txt` files or pasted titles with numbering/tag cleaning and duplicate detection.
- **Themes & Accessibility**: All four preserved themes (**Sakura Dark**, **Sakura Light**, **Manga Brutalism Light**, **Manga Brutalism Dark**) with bundled **Inter**, **Noto Serif**, and **JetBrains Mono** fonts, text scaling, high contrast, reduced motion, and toggleable decorative tags.
- **Security & Backups**: PBKDF2-HMAC-SHA256 password lock with 3 security questions for mature content visibility, plus JSON backup/restore and formula-safe CSV export.

## Notes on Platform Differences
- The Windows desktop built-in `libtorrent` engine and Chrome native-messaging bridge are omitted on Android; magnet links are saved locally and launched via Android intents to an external torrent client.
- External desktop player integrations (PotPlayer/MPV/VLC executables) are replaced with Android's system video player chooser.
- Environment configuration overrides (`ANILIST_GRAPHQL_URL`, `JIKAN_BASE_URL`, `OFFLINE_MODE`) can be provided via `.env` (see `.env.example`).
