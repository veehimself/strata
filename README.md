# Strata

Local-first markdown notes for Android. Notes live on the device, work fully offline,
and are organised with `#tags` that appear as folders.

Status: early development, not released. Current version: 0.x (see Releases).

## Features

- Markdown editor with live styling, fenced code blocks with syntax colours, `[[wikilinks]]`
- Tags as folders: `#dev/kotlin` shows up under `dev` and `kotlin` in the explorer and filters
- Search with operators: `#tag`, `lang:zig`, `is:pinned`, `has:code`, `has:todo`, `edited:today`, `no:tag`
- Pull down on the notes list to search, long-press to select notes
- No account, no network permission

Planned: multi-device sync (LAN peer-to-peer plus an encrypted relay), version history, trash.

## Build

Requirements: JDK 17, Android SDK 35.

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Debug builds seed sample notes so the UI is populated on first launch.

## Release

Pushing a tag like `v0.1.0` builds, signs and publishes an APK through GitHub Actions.
Required repository secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
Versions follow [Semantic Versioning](https://semver.org).

## Project layout

- `data/` Room database, DAO, repository
- `domain/` tag parsing, search query parsing, previews (plain Kotlin, unit tested)
- `ui/` Compose screens and components, one package per screen

## License

MIT. See [LICENSE](LICENSE). Third-party libraries keep their own licenses.
