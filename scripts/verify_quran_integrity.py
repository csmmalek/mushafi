#!/usr/bin/env python3
"""Read-only integrity gate for the Quran text, page data, and Quran fonts.

The pinned digests detect repository changes; they do not establish that the
pinned bytes came from an authoritative source. Source provenance still needs
independent review. This script never writes or normalizes any protected file.
"""

from __future__ import annotations

import hashlib
import re
import sys
from pathlib import Path
from typing import Iterable

ROOT = Path(__file__).resolve().parents[1]

# Explicit repository pins. Update only as a separately reviewed change with
# source verification; never regenerate these automatically from current files.
EXPECTED_SHA256 = {
    "data/quran-simple.txt": "b3638f5cf03e2b05e4000efc0e4b656aafb3cf6ed28f8770b6497c5b43c46089",
    "app/src/main/assets/quran-simple.txt": "b3638f5cf03e2b05e4000efc0e4b656aafb3cf6ed28f8770b6497c5b43c46089",
    "app/src/main/assets/mushaf-lines.json": "44f6b73421e0064c867ac84286d43a8e80b57d1898f3210648c0e3b8e58be580",
    "app/src/main/assets/mushaf-meta.json": "d35a51049f3c247d133f1f161bf6c9e159cb665ba8ea1ae955da6a8248b7aadc",
    "app/src/main/assets/muqattaat-display.json": "cc8869aa376324ea116744f2a6c835da59a111b50a98d7f62726fb414bcf8f70",
    "app/src/main/res/font/hafs_uthmanic.ttf": "a0636e68e375af9552470d67773936f54d536e6586ce2608311b2fe7f9cbec3a",
    "app/src/main/res/font/surah_header.ttf": "701055263f1c00e22df8b0001406b167aecbbceba928482f8abfd7cf1747866e",
    "tools/fonts/surah-header.woff2": "2c487e8a5432c8e4d3e8c7895af5b40ab28e01038ff91aac6e792a80816e0791",
}

# Standard verse totals used as a second structural check, not a source claim.
EXPECTED_AYAH_COUNTS = (
    7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52,
    99, 128, 111, 110, 98, 135, 112, 78, 118, 64, 77, 227, 93, 88,
    69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53, 89, 59,
    37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13,
    14, 11, 11, 18, 12, 12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31,
    50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26, 30, 20, 15, 21,
    11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4,
    5, 6,
)


class IntegrityError(ValueError):
    """A protected file or Quran record failed an integrity check."""


def sha256(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def verify_digest(data: bytes, expected: str, label: str) -> None:
    actual = sha256(data)
    if actual != expected:
        raise IntegrityError(
            f"SHA-256 mismatch for {label}: expected {expected}, got {actual}"
        )


def validate_quran_text(
    data: bytes, expected_counts: Iterable[int] = EXPECTED_AYAH_COUNTS
) -> tuple[int, ...]:
    """Validate UTF-8 records and canonical numeric ordering without changing text."""
    counts_expected = tuple(expected_counts)
    try:
        text = data.decode("utf-8", errors="strict")
    except UnicodeDecodeError as exc:
        raise IntegrityError(f"Quran text is not valid UTF-8: {exc}") from exc

    if text.startswith("\ufeff"):
        raise IntegrityError("Unexpected UTF-8 BOM in Quran text")

    counts = [0] * len(counts_expected)
    previous_surah = 0
    previous_ayah = 0
    records = 0

    for line_no, line in enumerate(text.split("\n"), start=1):
        if not line or line.startswith("#"):
            continue
        if "\r" in line:
            raise IntegrityError(f"Unexpected CR character on line {line_no}")

        fields = line.split("|")
        if len(fields) != 3:
            raise IntegrityError(f"Malformed record on line {line_no}")
        surah_text, ayah_text, verse_text = fields
        if not (surah_text.isascii() and surah_text.isdigit()
                and ayah_text.isascii() and ayah_text.isdigit()):
            raise IntegrityError(f"Invalid numeric reference on line {line_no}")
        if not verse_text:
            raise IntegrityError(f"Empty verse text on line {line_no}")

        surah = int(surah_text)
        ayah = int(ayah_text)
        if surah < 1 or surah > len(counts_expected):
            raise IntegrityError(f"Surah out of range on line {line_no}: {surah}")
        if surah == previous_surah:
            if ayah != previous_ayah + 1:
                raise IntegrityError(f"Non-sequential or duplicate ayah on line {line_no}")
        elif surah == previous_surah + 1:
            if ayah != 1:
                raise IntegrityError(f"Surah {surah} does not start at ayah 1")
        else:
            raise IntegrityError(f"Surahs are out of order on line {line_no}")

        previous_surah = surah
        previous_ayah = ayah
        counts[surah - 1] = ayah
        records += 1

    if tuple(counts) != counts_expected:
        raise IntegrityError(
            f"Verse totals differ: expected {len(counts_expected)} surahs / "
            f"{sum(counts_expected)} records, got {len(counts)} / {records}"
        )
    return tuple(counts)


def verify_repository(root: Path = ROOT) -> dict[str, int]:
    """Verify all pinned files and the text's structure. This is read-only."""
    protected: dict[str, bytes] = {}
    for relative_path, expected in EXPECTED_SHA256.items():
        path = root / relative_path
        try:
            data = path.read_bytes()
        except OSError as exc:
            raise IntegrityError(f"Cannot read protected file {relative_path}: {exc}") from exc
        verify_digest(data, expected, relative_path)
        protected[relative_path] = data

    source_text = protected["data/quran-simple.txt"]
    packaged_text = protected["app/src/main/assets/quran-simple.txt"]
    if source_text != packaged_text:
        raise IntegrityError("Root Quran source and packaged Quran asset differ")

    counts = validate_quran_text(packaged_text)

    verifier_path = root / "app/src/main/java/com/csm/mushafi/quran/QuranVerifier.java"
    try:
        verifier_source = verifier_path.read_text(encoding="utf-8")
    except OSError as exc:
        raise IntegrityError(f"Cannot read runtime Quran verifier: {exc}") from exc
    match = re.search(r'EXPECTED_SHA256\s*=\s*"([0-9a-f]{64})"', verifier_source)
    expected_text_digest = EXPECTED_SHA256["app/src/main/assets/quran-simple.txt"]
    if match is None or match.group(1) != expected_text_digest:
        raise IntegrityError("Runtime QuranVerifier hash differs from the repository pin")

    return {"surahs": len(counts), "records": sum(counts)}


def main() -> int:
    try:
        result = verify_repository()
    except IntegrityError as exc:
        print(f"FAIL: {exc}", file=sys.stderr)
        return 1

    for relative_path in EXPECTED_SHA256:
        print(f"PASS SHA-256: {relative_path}")
    print(f"PASS structure: {result['records']} records across {result['surahs']} surahs")
    print("PASS duplicate source/asset equality and runtime hash alignment")
    print("Note: hashes pin repository bytes; they do not prove source authenticity.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
