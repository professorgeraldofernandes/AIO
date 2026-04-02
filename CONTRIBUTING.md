# Contributing

## Objective
This repository exists to make analog acquisition, normalization, visualization and supervision accessible across Android, desktop and common embedded hardware.

## Good first contributions
- Validate a new hardware + sensor combination and document the wiring.
- Improve desktop and Android diagnostics for transport failures.
- Add firmware examples for more boards and bridges.
- Expand documentation with real-world calibration examples.
- Improve the chart runtime for alarms, annotations and export.

## Contribution workflow
1. Create a branch from `main`.
2. Keep changes focused by feature, bugfix or documentation topic.
3. Update documentation when behavior or setup changes.
4. Validate builds locally when touching Android or desktop packaging.
5. Open a pull request with hardware, transport and test notes.

## Guardrails
- Do not commit signing keys, passwords or local SDK files.
- Do not commit generated `build/`, `dist/`, `node_modules/` or release binaries.
- Prefer documenting limitations instead of hiding them.