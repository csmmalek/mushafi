#!/usr/bin/env python3
"""Extract the supplied transparent MUS'HAFI UI sprite sheets into named PNGs.

Requires Pillow (python -m pip install Pillow). The crop map is intentionally
explicit and reviewable: each rectangle is one visible item in its source board.
The output PNGs retain the source RGBA pixels and are trimmed to the visible alpha
bounds; no recolouring, upscaling, or shape reconstruction is performed.
"""

from __future__ import annotations

import csv
import hashlib
import shutil
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "design-assets" / "source"
OUT = ROOT / "design-assets"

# (file, x, y, width, height). Rectangles include generous gutters around each
# item; alpha trimming removes only transparent margins, preserving glows/shadows.
BOARDS: dict[str, list[tuple[str, int, int, int, int]]] = {
    "buttons": [
        ("start_reading", 30, 195, 315, 122),
        ("continue_reading", 351, 195, 315, 122),
        ("open_mushaf", 670, 195, 325, 122),
        ("listen_recitation", 38, 367, 305, 122),
        ("tafsir_ayah", 358, 367, 310, 122),
        ("adhkar", 679, 367, 306, 122),
        ("tasbih", 38, 540, 307, 120),
        ("prayer_times", 352, 540, 314, 120),
        ("tasbih_round", 682, 526, 150, 150),
        ("mushaf_round", 837, 526, 150, 150),
        ("confirm", 38, 712, 307, 122),
        ("cancel", 358, 712, 308, 122),
        ("open_mushaf_menu", 672, 712, 315, 122),
    ],
    "decorations": [
        ("medallion_crown", 42, 40, 198, 205),
        ("medallion_flower", 229, 40, 168, 211),
        ("medallion_star", 386, 54, 174, 190),
        ("label_long", 555, 70, 428, 150),
        ("surah_arch_01", 45, 530, 202, 211),
        ("surah_arch_02", 289, 530, 202, 211),
        ("pendant_tulip", 535, 530, 197, 211),
        ("pendant_leaf", 800, 530, 157, 211),
        ("bookmark_ribbon_pattern", 90, 743, 105, 245),
        ("bookmark_ribbon_lattice", 335, 743, 111, 245),
        ("corner_left", 530, 780, 200, 205),
        ("corner_right", 777, 780, 200, 205),
    ],
    "quran_markers": [
        # No separate marker board was attached; these seven medallions are
        # extracted from the supplied ornamental board without editing them.
        ("surah_marker_crown", 42, 40, 198, 205),
        ("surah_marker_flower", 229, 40, 168, 211),
        ("surah_marker_star", 386, 54, 174, 190),
        ("ayah_marker_01", 42, 285, 210, 214),
        ("ayah_marker_02", 287, 285, 208, 214),
        ("ayah_marker_03", 533, 285, 208, 214),
        ("ayah_marker_04", 778, 285, 208, 214),
    ],
    "icons": [
        # Row 1: primary navigation and layout actions.
        ("home", 42, 48, 86, 112),
        ("mushaf", 143, 48, 82, 112),
        ("search", 230, 48, 94, 112),
        ("settings", 325, 48, 92, 112),
        ("reading_mode", 420, 48, 90, 112),
        ("back", 512, 48, 94, 112),
        ("forward", 608, 48, 94, 112),
        ("close", 704, 48, 94, 112),
        ("grid", 800, 48, 94, 112),
        ("list", 906, 48, 94, 112),
        # Row 2: Quran, mosque and writing tools.
        ("quran_stand", 42, 204, 138, 132),
        ("mosque", 205, 204, 132, 132),
        ("kaaba", 368, 204, 132, 132),
        ("bookmark", 550, 204, 100, 132),
        ("quran_with_pen", 680, 204, 140, 132),
        ("qalam", 845, 204, 140, 132),
        # Row 3: playback and audio.
        ("play", 42, 378, 115, 128),
        ("pause", 175, 378, 91, 128),
        ("stop", 280, 378, 100, 128),
        ("repeat", 397, 378, 103, 128),
        ("volume", 512, 378, 100, 128),
        ("headphones", 608, 378, 100, 128),
        ("microphone", 704, 378, 100, 128),
        ("waveform", 800, 378, 100, 128),
        # Row 4: review and habit tracking.
        ("eye", 42, 532, 140, 136),
        ("trophy", 204, 532, 140, 136),
        ("medal", 367, 532, 140, 136),
        ("crown", 526, 532, 140, 136),
        ("achievement_rosette", 684, 532, 140, 136),
        ("calendar", 846, 532, 140, 136),
        # Row 5: dhikr, qibla and devotional imagery.
        ("beads", 42, 690, 140, 150),
        ("compass", 204, 690, 140, 150),
        ("goal_arrow", 367, 690, 140, 150),
        ("moon", 526, 690, 140, 150),
        ("sun", 684, 690, 140, 150),
        ("lantern", 846, 690, 140, 150),
        # Row 6: utility/status symbols.
        ("brightness", 42, 860, 96, 130),
        ("palette", 148, 860, 103, 130),
        ("bell", 257, 860, 102, 130),
        ("lock", 367, 860, 102, 130),
        ("cloud_sync", 464, 860, 105, 130),
        ("share", 570, 860, 105, 130),
        ("check", 675, 860, 102, 130),
        ("warning", 778, 860, 102, 130),
        ("cloud", 882, 860, 104, 130),
    ],
    "controls": [
        # Toggle and check states (two rows).
        ("switch_on_gold", 45, 44, 99, 64),
        ("switch_on_amber", 162, 44, 99, 64),
        ("switch_off", 278, 44, 99, 64),
        ("switch_on_icon", 395, 44, 99, 64),
        ("checkbox_empty", 528, 44, 58, 64),
        ("checkbox_checked", 593, 44, 58, 64),
        ("checkbox_indeterminate", 658, 44, 58, 64),
        ("checkbox_disabled", 723, 44, 58, 64),
        ("checkbox_checked_alt_01", 848, 44, 63, 64),
        ("checkbox_checked_alt_02", 913, 44, 63, 64),
        ("switch_selected_left", 45, 126, 99, 66),
        ("switch_selected_right", 162, 126, 99, 66),
        ("switch_disabled", 278, 126, 99, 66),
        ("switch_gold_thumb", 395, 126, 99, 66),
        ("radio_empty", 528, 126, 58, 66),
        ("radio_selected_small", 593, 126, 58, 66),
        ("radio_selected", 658, 126, 58, 66),
        ("radio_disabled", 723, 126, 58, 66),
        ("radio_disabled_selected", 848, 126, 63, 66),
        ("radio_checked_alt", 913, 126, 63, 66),
        # Range, volume, and brightness sliders.
        ("slider_single", 44, 214, 451, 54),
        ("slider_selected", 44, 271, 451, 54),
        ("slider_range", 44, 326, 451, 60),
        ("volume_slider_a", 526, 214, 457, 54),
        ("volume_slider_b", 526, 271, 457, 54),
        ("brightness_slider", 526, 328, 457, 60),
        # Linear progress variants.
        ("progress_empty", 44, 404, 451, 37),
        ("progress_short", 44, 442, 451, 37),
        ("progress_half", 44, 479, 451, 37),
        ("progress_full", 44, 516, 451, 37),
        ("progress_track", 44, 553, 451, 37),
        ("progress_segmented", 44, 590, 451, 42),
        # Circular progress indicators and playback scrubbers.
        ("ring_empty", 526, 404, 87, 92),
        ("ring_low", 617, 404, 87, 92),
        ("ring_mid", 708, 404, 87, 92),
        ("ring_high", 799, 404, 87, 92),
        ("ring_complete", 890, 404, 91, 92),
        ("audio_waveform_seek", 526, 516, 457, 64),
        ("audio_playback_seek", 526, 587, 457, 50),
        # Segmented navigation controls and arrows.
        ("segmented_pill", 44, 652, 451, 65),
        ("segmented_tabs", 44, 726, 451, 61),
        ("chevron_down_gold", 536, 655, 44, 54),
        ("chevron_up_gold", 615, 655, 44, 54),
        ("chevron_right_gold", 693, 655, 46, 54),
        ("chevron_left_gold", 770, 655, 46, 54),
        ("chevron_up_gold_alt", 847, 655, 46, 54),
        ("chevron_down_gold_alt", 925, 655, 49, 54),
        ("chevron_down_small", 536, 731, 44, 58),
        ("chevron_up_small", 615, 731, 44, 58),
        ("chevron_right_small", 693, 731, 46, 58),
        ("chevron_left_active", 770, 731, 46, 58),
        ("chevron_down_active", 847, 731, 46, 58),
        ("chevron_down_active_alt", 925, 731, 49, 58),
        # Six palette swatches and eight text/audio segments.
        ("swatch_emerald", 44, 811, 69, 78),
        ("swatch_deep_emerald", 121, 811, 69, 78),
        ("swatch_gold", 197, 811, 69, 78),
        ("swatch_ivory", 273, 811, 69, 78),
        ("swatch_amber", 349, 811, 69, 78),
        ("swatch_teal", 425, 811, 69, 78),
        ("text_segment_small", 526, 811, 54, 78),
        ("text_segment_medium", 577, 811, 54, 78),
        ("text_segment_large", 628, 811, 56, 78),
        ("text_segment_minus", 687, 811, 60, 78),
        ("audio_segment_low", 758, 811, 53, 78),
        ("audio_segment_high", 807, 811, 53, 78),
        ("audio_segment_text", 856, 811, 60, 78),
        ("audio_segment_minus", 918, 811, 64, 78),
        # Bottom row: knobs and status dots.
        ("knob_round", 44, 906, 73, 85),
        ("knob_pill", 119, 906, 108, 85),
        ("knob_pill_alt", 264, 906, 99, 85),
        ("dial_small", 350, 906, 75, 85),
        ("dial_large", 426, 906, 72, 85),
        ("status_dot_emerald", 526, 923, 52, 48),
        ("status_dot_gold", 591, 923, 52, 48),
        ("status_dot_muted", 655, 923, 52, 48),
        ("status_dot_emerald_alt", 736, 923, 52, 48),
        ("status_dot_gold_alt", 801, 923, 52, 48),
        ("status_dot_muted_alt", 865, 923, 52, 48),
        ("status_dot_success", 927, 923, 58, 48),
    ],
    "ornaments": [
        # Corners and dividers from the fifth, separately supplied board.
        ("corner_floral", 42, 78, 145, 145),
        ("corner_geometric", 197, 77, 145, 146),
        ("corner_filigree_01", 355, 78, 145, 145),
        ("corner_filigree_02", 512, 78, 145, 145),
        ("divider_01", 677, 77, 304, 55),
        ("divider_02", 677, 125, 304, 56),
        ("divider_03", 677, 175, 304, 55),
        # Four frame shapes.
        ("frame_landscape", 43, 280, 304, 174),
        ("frame_portrait", 364, 280, 142, 174),
        ("frame_square", 522, 280, 175, 174),
        ("frame_plaque", 710, 323, 274, 90),
        # Architectural frame, two rosettes, and a hexagonal medallion.
        ("arch_mihrab", 43, 726, 211, 150),
        ("rosette_geometric", 274, 725, 153, 150),
        ("rosette_floral", 438, 725, 153, 150),
        ("rosette_hexagonal", 606, 725, 137, 150),
        # Small embellishments and blank labels; no source lettering is added.
        ("flourish_01", 43, 928, 110, 64),
        ("flourish_02", 164, 927, 106, 66),
        ("flourish_03", 283, 928, 107, 64),
        ("flourish_04", 402, 927, 105, 66),
        ("glow_01", 524, 920, 106, 67),
        ("glow_02", 644, 920, 106, 67),
        ("label_badge_01", 758, 896, 110, 100),
        ("label_badge_02", 872, 896, 111, 100),
    ],
    "badges": [
        ("crown_badge", 42, 510, 162, 164),
        ("trophy_badge", 218, 512, 139, 164),
        ("medal_badge", 385, 511, 102, 165),
        ("star_badge", 506, 508, 166, 166),
        ("crescent_badge", 682, 514, 151, 150),
        ("premium_badge", 849, 508, 132, 166),
    ],
}

SOURCE_FILES = {
    "buttons": "buttons-board.png",
    "decorations": "decorations-board.png",
    "quran_markers": "decorations-board.png",
    "icons": "icons-board.png",
    "controls": "controls-board.png",
    "ornaments": "ornaments-board.png",
    "badges": "ornaments-board.png",
}

# Only the artwork used directly by app layouts/code is copied into Android
# drawable resources. The complete, lazily reusable library stays outside the
# APK under design-assets/ so unused PNGs do not increase install size.
ANDROID_ASSETS = {
    "buttons": [
        ("start_reading", "ui_button_start_reading"),
        ("continue_reading", "ui_button_continue_reading"),
    ],
    "icons": [
        ("home", "ui_icon_home"),
        ("back", "ui_icon_back"),
        ("forward", "ui_icon_forward"),
        ("mushaf", "ui_icon_mushaf"),
        ("search", "ui_icon_search"),
        ("settings", "ui_icon_settings"),
        ("grid", "ui_icon_grid"),
        ("list", "ui_icon_list"),
        ("quran_stand", "ui_icon_quran_stand"),
        ("bookmark", "ui_icon_bookmark"),
        ("pause", "ui_icon_pause"),
        ("volume", "ui_icon_volume"),
        ("headphones", "ui_icon_headphones"),
        ("microphone", "ui_icon_microphone"),
        ("qalam", "ui_icon_qalam"),
        ("eye", "ui_icon_eye"),
        ("trophy", "ui_icon_trophy"),
        ("calendar", "ui_icon_calendar"),
        ("beads", "ui_icon_beads"),
        ("moon", "ui_icon_moon"),
        ("cloud_sync", "ui_icon_cloud_sync"),
        ("compass", "ui_icon_compass"),
        ("mosque", "ui_icon_mosque"),
        ("share", "ui_icon_share"),
        ("check", "ui_icon_check"),
    ],
    "decorations": [
        ("label_long", "ui_decor_label_long"),
    ],
    "ornaments": [
        ("divider_01", "ui_ornament_divider"),
    ],
    "badges": [
        ("crown_badge", "ui_badge_crown"),
        ("medal_badge", "ui_badge_medal"),
        ("star_badge", "ui_badge_star"),
    ],
    "quran_markers": [
        ("surah_marker_star", "ui_marker_surah_star"),
    ],
    "controls": [
        ("switch_on_gold", "ui_control_switch_on"),
        ("switch_off", "ui_control_switch_off"),
    ],
}


def extract() -> list[dict[str, str]]:
    crop_names = {category: {entry[0] for entry in entries}
                  for category, entries in BOARDS.items()}
    if set(BOARDS) != set(SOURCE_FILES):
        raise ValueError("Every crop group must have exactly one source board")

    android_outputs: list[str] = []
    for category, mappings in ANDROID_ASSETS.items():
        if category not in crop_names:
            raise ValueError(f"Unknown Android asset group: {category}")
        missing = {source_name for source_name, _ in mappings} - crop_names[category]
        if missing:
            raise ValueError(f"Android assets missing source crops in {category}: {sorted(missing)}")
        android_outputs.extend(f"{resource_name}.png" for _, resource_name in mappings)
    if len(android_outputs) != len(set(android_outputs)):
        raise ValueError("Android resource names must be unique")

    rows: list[dict[str, str]] = []
    for category, entries in BOARDS.items():
        source_path = SOURCE / SOURCE_FILES[category]
        with Image.open(source_path) as original:
            image = original.convert("RGBA")
        if image.size != (1024, 1024):
            raise ValueError(f"Expected a 1024x1024 board, got {image.size}: {source_path}")
        if image.getpixel((0, 0))[3] != 0:
            raise ValueError(f"Source board does not have transparent corners: {source_path}")
        target_dir = OUT / category
        target_dir.mkdir(parents=True, exist_ok=True)
        for name, x, y, width, height in entries:
            if min(x, y, width, height) < 0 or x + width > image.width or y + height > image.height:
                raise ValueError(f"Crop outside source bounds: {category}/{name}")
            crop = image.crop((x, y, x + width, y + height))
            visible = crop.getchannel("A").getbbox()
            if visible is None:
                raise ValueError(f"Empty crop: {category}/{name}")
            # One transparent guard pixel keeps filtered edges clean when scaled.
            left, top, right, bottom = visible
            left = max(0, left - 1)
            top = max(0, top - 1)
            right = min(crop.width, right + 1)
            bottom = min(crop.height, bottom + 1)
            crop = crop.crop((left, top, right, bottom))
            output = target_dir / f"{name}.png"
            crop.save(output, format="PNG", optimize=True, compress_level=9)
            payload = output.read_bytes()
            rows.append({
                "category": category,
                "name": name,
                "path": output.relative_to(ROOT).as_posix(),
                "source": SOURCE_FILES[category],
                "source_crop": f"{x},{y},{width},{height}",
                "pixels": f"{crop.width}x{crop.height}",
                "sha256": hashlib.sha256(payload).hexdigest(),
            })

    # These category folders are generated outputs: prune obsolete PNG crops
    # (including artifacts left by older crop maps) so reruns are reproducible.
    for category, entries in BOARDS.items():
        target_dir = OUT / category
        expected = {f"{entry[0]}.png" for entry in entries}
        for output in target_dir.glob("*.png"):
            if output.name not in expected:
                output.unlink()

    manifest = OUT / "asset-manifest.csv"
    with manifest.open("w", newline="", encoding="utf-8") as handle:
        writer = csv.DictWriter(handle, fieldnames=list(rows[0]))
        writer.writeheader()
        writer.writerows(rows)

    drawable_dir = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
    drawable_dir.mkdir(parents=True, exist_ok=True)
    for category, mappings in ANDROID_ASSETS.items():
        for source_name, resource_name in mappings:
            source = OUT / category / f"{source_name}.png"
            destination = drawable_dir / f"{resource_name}.png"
            shutil.copyfile(source, destination)
    expected_android = set(android_outputs)
    # The ui_* PNG namespace in drawable-nodpi is generated by this script.
    for output in drawable_dir.glob("ui_*.png"):
        if output.name not in expected_android:
            output.unlink()
    return rows


if __name__ == "__main__":
    assets = extract()
    print(f"Extracted {len(assets)} individually trimmed transparent assets.")
    for category in BOARDS:
        print(f"{category}: {sum(a['category'] == category for a in assets)}")
