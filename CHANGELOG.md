# Changelog
All notable changes to this project are documented here.
This project follows Semantic Versioning (MAJOR.MINOR.PATCH).
## [1.1.0] - 2026-04-04
### Added
- Calibration assistant with 2-point and linear regression modes in App 1 and App 3.
- Bruto x Calibrado presentation in the acquisition flow.
- Desktop package with bundled firmware templates and connection guides.
### Changed
- Desktop runtime texts and calibration labels corrected for proper Portuguese presentation.
- Project documentation revised to explain the current purpose of calibration and the practical workflow with potentiometer and other linear sensors.
- Community roadmap updated to reflect delivered capabilities and next priorities.
- Release packaging updated for a new public revision with desktop firmware bundle.
### Fixed
- Desktop mojibake and broken UTF-8 strings in connection and calibration panels.
## [1.0.0] - 2026-04-02
### Added
- Android App 1 (AIO Analog) with Wi-Fi HTTP, Bluetooth Classic and USB Serial OTG support.
- Android App 2 (AIO Plot) with shared chart.html runtime and live plotting from App 1.
- Desktop App 3 (AIO SCADA Desktop) with local acquisition via Wi-Fi HTTP, USB Serial / COM and Bluetooth SPP / COM.
- Shared protocol package with JSON schema, analog calculation rules and firmware templates for Arduino, ESP32 and ESP8266.
- Industrial visual language across Android, desktop and chart runtime.
- Release packaging workflow for Android APKs and desktop distribution artifacts.
### Documentation
- System architecture, analog calculations, transport guides and desktop flow.
- Community roadmap, contribution guide and GitHub publishing checklist.