# TikTok Xeno

TikTok Xeno is an Android mod based on [TTStar](https://github.com/Bebrazui/TTStar), itself derived from [MargyT](https://git.narez.xyz/narezany/MargyT). This repository contains the mod's source code, patcher, resources, tests, and optional server code.

The repository is private. Keep it private unless its owner explicitly approves a visibility change. This project does not include or redistribute TikTok's APK. Each local build uses a TikTok APK supplied by the person building it.

## What the mod includes

- **Feed:** hide ads, LIVE streams, photo posts, stories, and suggested posts; hide creators or recommendation cards from a post menu.
- **Comments:** custom comment layout, text selection and copying, comment archives for offline viewing, and comment actions.
- **Media and playback:** download available video qualities, photos, and audio; task progress and retry; playback speed, seeking, and frame capture.
- **Appearance:** accent and theme colors, AMOLED surfaces, app icon choices, fonts, profile layout, and Material styling for the feed, profile, inbox, direct messages, and comment sheet.
- **Messages:** pinned friends, message timestamps, favorite stickers, repost controls, and streak tools.
- **Privacy:** optional Ghost controls for presence, read receipts, typing, and view reports; copied TikTok links can be cleaned of referral tracking.
- **Advanced:** device-region responses, selected server feature flags, settings backup/restore, diagnostics, and a plugin system.
- **Notifications:** mod notification filters and streak scheduling.

TikTok's native screens remain responsible for settings the mod does not replace. Xeno settings group the available controls into Feed, Media, Chat, Navigation, Appearance, Advanced, Privacy, and About. Media includes download quality and avatar saving; Chat includes comment layout, direct message styling, and the optional offline comment archive; Privacy includes Ghost mode and copied-link cleaning; About explains Xeno's lightweight goal and credits its upstream projects.

## External services

Some inherited features still reference public MargyT services, including badges, cat assets, and companion-patcher metadata. Those URLs contain no credentials and were kept for compatibility. The optional `server/` source is not yet configured as a replacement for those endpoints; changing them requires a deployed Xeno service.

## Build locally

### Requirements

- Python 3
- A Java Development Kit (JDK)
- A universal TikTok APK for `arm64-v8a` and `nodpi` (an APK file, not an Android App Bundle or split bundle)

The TikTok APK is a local input and must not be committed or attached to a release. The build downloads and caches its own tools under `tools/`; generated files, extracted APK contents, caches, and APKs are ignored by Git.

### Windows

From this folder, run:

```powershell
python -m margyt "C:\path\to\TikTok.apk"
```

### Linux or macOS

```sh
./build.sh /path/to/TikTok.apk
```

The generated APK is written to `build/xeno.apk`. It uses TikTok's original package name, so it installs in place of the official TikTok app. The locally generated APK is not part of this repository or its source-only Releases.

## Optional server

The `server/` directory contains the optional badge, plugin, and Telegram bot services. It uses Python modules and deployment data that are separate from building the Android mod. See [server/README.md](server/README.md) for configuration. Operator IDs, bot tokens, supporter-group IDs, databases, and other deployment data belong only on the server and are excluded from Git.

## Updating

Releases contain source code only. Automatic in-app update checks are disabled while this repository is private and no redistributable APK is attached. Update the release metadata and configure an authorized metadata endpoint only if that changes.

## License and attribution

This fork retains the license and additional terms in [LICENSE](LICENSE) and [ADDITIONAL-TERMS.md](ADDITIONAL-TERMS.md). Keep the original project credits when redistributing or modifying the source. TikTok's application and assets are not included in this repository.

The download pipeline, quality picker, media saver, photo watermark hooks, and native save-sheet integration are adapted from MargyT 2.5.1 and remain under GPL-3.0. The Xeno integration preserves the upstream approach and adds Portuguese labels for the native save sheet.
