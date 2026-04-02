# AIO Suite Local

## Objective
AIO is a cross-platform analog acquisition and visualization suite focused on low-cost hardware, industrial-style monitoring and educational/laboratory use. The project reads analog signals from boards such as Arduino, ESP32 and ESP8266, normalizes the data with a shared protocol and presents it on Android and Windows with the same visual language.

## Modules
- `App 1 - AIO Analog`: Android acquisition app for Wi-Fi HTTP, Bluetooth Classic and USB Serial OTG.
- `App 2 - AIO Plot Android`: Android real-time plotting app built on the shared `chart.html` runtime.
- `App 3 - AIO SCADA Desktop`: Windows supervisory app with local acquisition via Wi-Fi HTTP, USB Serial / COM and Bluetooth SPP / COM.
- `App 4 - AIO Protocol`: shared data contract, formulas, schemas and firmware templates.

## Repository structure
- `android/`: Android source for App 1, App 2 and shared protocol module.
- `desktop/aio-scada-desktop/`: Electron source for App 3.
- `packages/aio-protocol/`: firmware templates, examples and JSON schema.
- `packages/chart-runtime/`: shared plotting runtime used by Android and desktop.
- `docs/`: architecture, formulas, publish checklist and roadmap.
- `scripts/`: local build and utility scripts.

## Current flows
- Android: `Hardware -> App 1 -> normalized sample -> App 2 -> chart.html`
- Desktop: `Hardware -> App 3 -> chart.html`

## Versioning
- Current version: `1.0.0`
- Policy: [docs/versioning-policy.md](docs/versioning-policy.md)
- Changelog: [CHANGELOG.md](CHANGELOG.md)

## Community roadmap
- Roadmap and contribution ideas: [docs/community-roadmap.md](docs/community-roadmap.md)
- Contribution guide: [CONTRIBUTING.md](CONTRIBUTING.md)
- Credits: [CREDITS.md](CREDITS.md)

## Publish notes
- GitHub publish checklist: [docs/github-publish-checklist.md](docs/github-publish-checklist.md)
- Final release artifacts kept locally: [releases/README.md](releases/README.md)
## License
- License: [Apache-2.0](LICENSE)
- Attribution notices: [NOTICE](NOTICE)
- Naming and branding guidance: [TRADEMARKS.md](TRADEMARKS.md)
