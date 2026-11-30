# Changelog

All notable changes to this project are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and
versions follow [Semantic Versioning](https://semver.org).

## [Unreleased]

## [0.10.0] - 2026-12-01

First tagged release. Notes live on the device only: there is no sync yet.

### Added
- Local-first notes stored in a Room database, with pinning, soft delete and a per-note version counter
- Home screen with a live note count, tag filter chips, rows with inline code previews, and pull-down to search
- Tags as folders: `#tag` and `#parent/child`, an explorer opened from the note count, and a scoped home view
- Filter chips that treat every segment of a nested tag as its own tag and follow the notes in view
- Search with operators (`#tag`, `lang:`, `is:pinned`, `has:code`, `has:todo`, `edited:today`, `no:tag`),
  recent searches and quick filters
- Multi-select: long-press to select, select all, pin or delete with a five-second undo
- Markdown editor with live preview: markers are hidden except on the line being edited
  (headings, bold, italic, inline code, wikilinks), bullet lists, horizontal rules,
  fenced code blocks with syntax colours
- Task lists drawn as checkboxes that toggle with a tap
- Wikilinks that open the linked note, or offer to create it when it does not exist
- Formatting bar shown only while editing the note body
- Sync status page showing this device and, once sync ships, other devices with per-note versions
- GitHub Actions: CI with secret scanning, unit tests and a debug APK, and tag-triggered signed release builds

### Fixed
- Note previews keep their line breaks
- Word count ignores markdown syntax and tags

[Unreleased]: https://github.com/veehimself/strata/compare/v0.10.0...HEAD
[0.10.0]: https://github.com/veehimself/strata/releases/tag/v0.10.0
