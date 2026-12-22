import hashlib
import unittest
from pathlib import Path

import verify_quran_integrity as guard


class QuranIntegrityTests(unittest.TestCase):
    def test_repository_assets_match_reviewed_pins(self):
        result = guard.verify_repository(Path(__file__).resolve().parents[1])
        self.assertEqual(114, result["surahs"])
        self.assertEqual(6236, result["records"])

    def test_valid_synthetic_text_keeps_sequential_references(self):
        counts = guard.validate_quran_text(
            b"# header\n1|1|first\n1|2|second\n2|1|third\n",
            expected_counts=(2, 1),
        )
        self.assertEqual((2, 1), counts)

    def test_gap_or_duplicate_is_rejected(self):
        with self.assertRaises(guard.IntegrityError):
            guard.validate_quran_text(
                b"1|1|first\n1|3|third\n", expected_counts=(2,)
            )

    def test_invalid_utf8_is_rejected(self):
        with self.assertRaises(guard.IntegrityError):
            guard.validate_quran_text(b"1|1|\xff\n", expected_counts=(1,))

    def test_single_byte_change_fails_pinned_digest(self):
        original = b"1|1|text\n"
        expected = hashlib.sha256(original).hexdigest()
        with self.assertRaises(guard.IntegrityError):
            guard.verify_digest(b"1|1|texT\n", expected, "fixture")


if __name__ == "__main__":
    unittest.main()
