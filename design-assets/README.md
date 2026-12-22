# MUS'HAFI UI asset pack

This folder contains the user-supplied transparent PNG boards and individually cropped assets. The source sheets are retained only for provenance and reproducible extraction; the Android app does **not** load or package the source collages.

## Supplied boards

| Source file | Interpreted group | Resolution | Alpha |
|---|---|---:|---|
| `source/icons-board.png` | Icons | 1024×1024 | RGBA, transparent |
| `source/buttons-board.png` | Labeled buttons | 1024×1024 | RGBA, transparent |
| `source/controls-board.png` | Switches, sliders, rings and controls | 1024×1024 | RGBA, transparent |
| `source/decorations-board.png` | Frames, rosettes, bookmarks and ornaments | 1024×1024 | RGBA, transparent |
| `source/ornaments-board.png` | Corners, dividers, frames, achievement badges and small flourishes | 1024×1024 | RGBA, transparent |

Five boards are now available. There is still no separate Quran-marker board; `quran_markers/` contains seven medallions cropped from the earlier decorations board and does not claim to be a verified Quran-symbol set.

## Extracted library

- `icons/`: 45 independently named icons.
- `buttons/`: 13 Arabic action buttons.
- `controls/`: 79 individual switch, checkbox/radio state, slider, progress, ring, arrow, swatch and status-control images.
- `quran_markers/`: 7 medallions taken from the original decoration board.
- `decorations/`: 12 frames, corners, pendants and bookmark ornaments.
- `ornaments/`: 23 corners, dividers, frames, rosettes, flourishes and labels from the fifth board.
- `badges/`: 6 award and emblem crops from the fifth board.
- `asset-manifest.csv`: source rectangle, output size and SHA-256 for all 185 crops.

All crops retain the source RGBA data and are trimmed to the visible alpha bounds, with a one-pixel transparent guard. They are neither redrawn nor recoloured. The full library remains outside `app/src/main/res` to avoid forcing unused images into the APK. The current allowlist copies 35 assets referenced by the implemented UI to `app/src/main/res/drawable-nodpi/`; these include the streak-achievement badges and the note-writing icon. Other assets stay in the separated library until the corresponding screen uses them.

## Re-extracting

From the repository root, install Pillow and run:

```sh
python3 -m pip install Pillow
python3 scripts/extract_design_assets.py
```

Crop coordinates and the limited runtime-resource allowlist are reviewable in `scripts/extract_design_assets.py`. Each run validates that every Android mapping has a corresponding crop and prunes obsolete generated PNGs, so stale files cannot accumulate between crop-map revisions.
