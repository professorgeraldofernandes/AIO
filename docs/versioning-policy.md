# Versioning Policy

This suite uses Semantic Versioning (`MAJOR.MINOR.PATCH`).

## Meaning
- `MAJOR`: incompatible protocol, packaging or workflow changes.
- `MINOR`: backward-compatible features, new transports, new hardware templates or major UX improvements.
- `PATCH`: bug fixes, packaging fixes, documentation corrections and diagnostics improvements.

## Current version
- `1.0.0`

## Android version code rule
- `versionCode = MAJOR * 10000 + MINOR * 100 + PATCH`
- Example: `1.0.0 -> 10000`

## Release flow
1. Update `VERSION`.
2. Run `scripts/sync-version.ps1`.
3. Update `CHANGELOG.md`.
4. Generate Android APKs and desktop installer artifacts.
5. Publish source code to GitHub.
6. Publish binaries through GitHub Releases, not inside the repository history.