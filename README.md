# Kalin Music 503

Kalin Music 503 is a free, open-source music player for Android (GPL-3.0) with no ads, no paywalls, and no forced accounts.

> Built on top of **[Mochy Music](https://github.com/realidkroo/mochy-music)** by **realidkroo**.
> Self-contained Kotlin + Jetpack Compose + Material 3 + Media3 ExoPlayer + Room Android app featuring a neon cyan-blue ambient glow interface matching the Kalin Music 503 emblem, local playback, synced lyrics, playlists, and DSP audio controls.

## Features

- **Home & Speed Dial** — Studio hero banner, mood filter chips, Speed Dial quick picks, mixes carousel, and recently played tracks.
- **Real Audio Playback & Built-in Samples** — Media3 ExoPlayer engine with background `MediaSessionService`, gapless queue, shuffle/repeat, sleep timer, and 6 synthesized playable stereo `.wav` sample tracks ready on first launch.
- **Local Music Import** — Scan and import MP3, FLAC, M4A, OPUS, and WAV audio files directly from your device via Android `MediaStore` (with runtime audio permission flow).
- **Synced Lyrics & LRCLib** — Auto-scrolling time-synced LRC lyrics, tap-to-seek lines, per-track timing offset (`-0.25s / +0.25s`), font size slider, and live online lookup via [LRCLib](https://lrclib.net).
- **Playlists & Library** — Room-backed library with Songs, Playlists, Albums, Artists, and Liked views, full playlist create/edit/delete/reorder CRUD, sorting, and search history.
- **Online Search & Streaming (No Login)** — Browse trending charts and search full-length free audio tracks via [Audius](https://audius.co) API v1, with zero accounts or API keys required.
- **Audio Lab & 5-Band Equalizer** — Android platform `Equalizer`, `BassBoost`, `LoudnessEnhancer`, and `PresetReverb` attached to the active playback session, built-in and custom saveable presets, skip silence, crossfade envelope, plus speed & pitch sliders.
- **Obsidian, OLED & Ambient Glow Themes** — Obsidian Dark, Pure OLED Black, and Follow System themes with dynamic track accents, adjustable ambient glow intensity, subtle black text outline toggle, keep-screen-on, vinyl default, and CSV library export.

## Credits & Upstream Projects

<!-- mochy-credit -->
Kalin Music is based on **Mochy Music** by **realidkroo**: https://github.com/realidkroo/mochy-music
Every fork and rename must keep attribution to Mochy Music and its upstream authors under GPL-3.0.
<!-- /mochy-credit -->

| Project | Creator | Why |
| --- | --- | --- |
| [Mochy Music](https://github.com/realidkroo/mochy-music) | [realidkroo](https://github.com/realidkroo) | Base project & design origin |
| [Vivi-music](https://github.com/vivizzz007/vivi-music) | [vivizzz007](https://github.com/vivizzz007) | Upstream foundation of Mochy Music |
| [Metrolist](https://github.com/MetrolistGroup/Metrolist) | [MetrolistGroup](https://github.com/MetrolistGroup) | Upstream base framework |
| [ArchiveTune](https://github.com/rukamori/ArchiveTune) | [Rukamori](https://github.com/rukamori) | Design and inspiration |
| [AutoEq](https://autoeq.app) |  | Equalizer inspiration |
| [LRCLib](https://github.com/tranxuanthang/lrclib) | [tranxuanthang](https://github.com/tranxuanthang) | Time-synced lyrics API |
| [Audius](https://audius.co) | Audius | Free, no-login open streaming & search catalog |

## What Was Omitted / Simplified

- YouTube Music private stream scraping (`innertubex`, `:modules:*`, `:providers:*`), Google Drive/Dropbox/OneDrive cloud backup, Discord Rich Presence, Android Auto, TV LAN link, native C++ USB DAC exclusive driver, and ShazamKit audio recognition were omitted because the imported repository snapshot was truncated and did not include those modules or credentials.

## License

Licensed under **GPL-3.0** — see `LICENSE` and `NOTICE`.
