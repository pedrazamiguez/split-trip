#!/usr/bin/env python3
"""Unit tests for scripts/validate_store_listing.py."""

from __future__ import annotations

from pathlib import Path
import sys
import tempfile
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parent))

from validate_store_listing import (
    PNG_MAGIC_HEADER,
    main,
    validate_store_listing,
)

REPO_ROOT = Path(__file__).resolve().parent.parent

VALID_EN_TITLE = "SplitTrip: Group Expenses"
VALID_EN_SHORT = (
    "Split group & travel expenses offline, multi-currency. Fair debts, zero stress."
)
VALID_EN_FULL = (
    "Sharing expenses with friends, flatmates, your partner, or family.\n\n"
    "TRUE OFFLINE-FIRST ARCHITECTURE\n"
    "Log expenses anywhere with instant local persistence."
)

VALID_ES_TITLE = "SplitTrip: Gastos compartidos"
VALID_ES_SHORT = (
    "Divide gastos en grupo y viajes sin conexión y multidivisa. Cuentas claras."
)
VALID_ES_FULL = (
    "Compartir gastos con amigos, en pareja o en piso compartido.\n\n"
    "FUNCIONAMIENTO REAL SIN CONEXIÓN (OFFLINE-FIRST)\n"
    "Añade gastos en cualquier lugar de forma instantánea."
)


def _build_markdown(
    en_title: str = VALID_EN_TITLE,
    en_short: str = VALID_EN_SHORT,
    en_full: str = VALID_EN_FULL,
    es_title: str = VALID_ES_TITLE,
    es_short: str = VALID_ES_SHORT,
    es_full: str = VALID_ES_FULL,
    extra_prose: str = "",
) -> str:
    return (
        "# Google Play Store Listing Metadata & Compliance Guide\n\n"
        f"{extra_prose}\n"
        "## 2. English Store Listing (`en-GB` / `en-US`)\n\n"
        "### App Title (25 / 30 characters)\n"
        f"```text\n{en_title}\n```\n\n"
        "### Short Description (79 / 80 characters)\n"
        f"```text\n{en_short}\n```\n\n"
        "### Full Description (100 / 4,000 characters)\n"
        f"```text\n{en_full}\n```\n\n"
        "## 3. Spanish Store Listing (`es-ES`)\n\n"
        "### App Title (29 / 30 characters)\n"
        f"```text\n{es_title}\n```\n\n"
        "### Short Description (75 / 80 characters)\n"
        f"```text\n{es_short}\n```\n\n"
        "### Full Description (100 / 4,000 characters)\n"
        f"```text\n{es_full}\n```\n"
    )


def _create_valid_repo(root: Path) -> None:
    release_dir = root / "docs" / "release"
    assets_dir = release_dir / "assets"

    for locale, title, short_desc, full_desc in (
        ("en-GB", VALID_EN_TITLE, VALID_EN_SHORT, VALID_EN_FULL),
        ("en-US", VALID_EN_TITLE, VALID_EN_SHORT, VALID_EN_FULL),
        ("es-ES", VALID_ES_TITLE, VALID_ES_SHORT, VALID_ES_FULL),
    ):
        locale_dir = assets_dir / locale
        locale_dir.mkdir(parents=True, exist_ok=True)
        (locale_dir / "title.txt").write_text(title + "\n", encoding="utf-8")
        (locale_dir / "short_description.txt").write_text(
            short_desc + "\n", encoding="utf-8"
        )
        (locale_dir / "full_description.txt").write_text(
            full_desc + "\n", encoding="utf-8"
        )

    for locale, suffix in (("en-GB", "en"), ("es-ES", "es")):
        for slot in range(1, 7):
            png_path = assets_dir / locale / f"phone_screenshot_0{slot}_{suffix}.png"
            png_path.write_bytes(PNG_MAGIC_HEADER + b"\x00" * 16)

    (release_dir / "store-listing-metadata.md").write_text(
        _build_markdown(), encoding="utf-8"
    )


class TestValidateStoreListing(unittest.TestCase):
    def test_valid_store_listing_passes(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            _create_valid_repo(root)

            errors = validate_store_listing(root)

            self.assertEqual(errors, [])
            self.assertEqual(main(["--repo-root", str(root)]), 0)

    def test_emoji_in_full_description_fails(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            _create_valid_repo(root)
            bad_full = "⚡ TRUE OFFLINE-FIRST\nLog expenses anywhere."
            (root / "docs/release/assets/en-GB/full_description.txt").write_text(
                bad_full + "\n", encoding="utf-8"
            )
            (root / "docs/release/assets/en-US/full_description.txt").write_text(
                bad_full + "\n", encoding="utf-8"
            )
            (root / "docs/release/store-listing-metadata.md").write_text(
                _build_markdown(en_full=bad_full), encoding="utf-8"
            )

            errors = validate_store_listing(root)

            self.assertTrue(
                any("Emoji found in docs/release/assets/en-GB/full_description.txt" in e for e in errors),
                f"Expected emoji error, got: {errors}",
            )

    def test_emoji_in_store_listing_markdown_fails(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            _create_valid_repo(root)
            (root / "docs/release/store-listing-metadata.md").write_text(
                _build_markdown(extra_prose="Note with emoji 🌍 here."), encoding="utf-8"
            )

            errors = validate_store_listing(root)

            self.assertTrue(
                any("Emoji found in docs/release/store-listing-metadata.md" in e for e in errors),
                f"Expected markdown emoji error, got: {errors}",
            )

    def test_em_dash_in_text_asset_fails(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            _create_valid_repo(root)
            bad_short = "Divide gastos — sin conexión."
            (root / "docs/release/assets/es-ES/short_description.txt").write_text(
                bad_short + "\n", encoding="utf-8"
            )
            (root / "docs/release/store-listing-metadata.md").write_text(
                _build_markdown(es_short=bad_short), encoding="utf-8"
            )

            errors = validate_store_listing(root)

            self.assertTrue(
                any("Em-dash ('—') found in docs/release/assets/es-ES/short_description.txt" in e for e in errors),
                f"Expected em-dash error, got: {errors}",
            )

    def test_title_exceeding_30_chars_fails(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            _create_valid_repo(root)
            long_title = "A" * 31
            (root / "docs/release/assets/en-GB/title.txt").write_text(
                long_title + "\n", encoding="utf-8"
            )
            (root / "docs/release/assets/en-US/title.txt").write_text(
                long_title + "\n", encoding="utf-8"
            )
            (root / "docs/release/store-listing-metadata.md").write_text(
                _build_markdown(en_title=long_title), encoding="utf-8"
            )

            errors = validate_store_listing(root)

            self.assertTrue(
                any("en-GB/title.txt exceeds max length (31 > 30 chars)" in e for e in errors),
                f"Expected title length error, got: {errors}",
            )

    def test_short_description_exceeding_80_chars_fails(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            _create_valid_repo(root)
            long_short = "B" * 81
            (root / "docs/release/assets/es-ES/short_description.txt").write_text(
                long_short + "\n", encoding="utf-8"
            )
            (root / "docs/release/store-listing-metadata.md").write_text(
                _build_markdown(es_short=long_short), encoding="utf-8"
            )

            errors = validate_store_listing(root)

            self.assertTrue(
                any("es-ES/short_description.txt exceeds max length (81 > 80 chars)" in e for e in errors),
                f"Expected short description length error, got: {errors}",
            )

    def test_full_description_exceeding_4000_chars_fails(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            _create_valid_repo(root)
            long_full = "C" * 4001
            (root / "docs/release/assets/en-GB/full_description.txt").write_text(
                long_full + "\n", encoding="utf-8"
            )
            (root / "docs/release/assets/en-US/full_description.txt").write_text(
                long_full + "\n", encoding="utf-8"
            )
            (root / "docs/release/store-listing-metadata.md").write_text(
                _build_markdown(en_full=long_full), encoding="utf-8"
            )

            errors = validate_store_listing(root)

            self.assertTrue(
                any("en-GB/full_description.txt exceeds max length (4001 > 4000 chars)" in e for e in errors),
                f"Expected full description length error, got: {errors}",
            )

    def test_en_gb_en_us_mismatch_fails(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            _create_valid_repo(root)
            (root / "docs/release/assets/en-US/short_description.txt").write_text(
                "Different US short description.\n", encoding="utf-8"
            )

            errors = validate_store_listing(root)

            self.assertTrue(
                any("Parity mismatch between en-GB/short_description.txt and en-US/short_description.txt" in e for e in errors),
                f"Expected en-GB/en-US parity error, got: {errors}",
            )

    def test_markdown_and_txt_drift_fails(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            _create_valid_repo(root)
            (root / "docs/release/store-listing-metadata.md").write_text(
                _build_markdown(es_title="SplitTrip: Otro titulo"), encoding="utf-8"
            )

            errors = validate_store_listing(root)

            self.assertTrue(
                any("Drift detected between docs/release/store-listing-metadata.md (es-ES title)" in e for e in errors),
                f"Expected markdown drift error, got: {errors}",
            )

    def test_insufficient_screenshots_fails(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            _create_valid_repo(root)
            for slot in (4, 5, 6):
                (root / f"docs/release/assets/en-GB/phone_screenshot_0{slot}_en.png").unlink()

            errors = validate_store_listing(root)

            self.assertTrue(
                any("Invalid phone screenshot count in docs/release/assets/en-GB/" in e for e in errors),
                f"Expected screenshot count error, got: {errors}",
            )

    def test_invalid_png_header_fails(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            _create_valid_repo(root)
            (root / "docs/release/assets/en-GB/phone_screenshot_01_en.png").write_bytes(
                b"NOT_A_PNG_FILE"
            )

            errors = validate_store_listing(root)

            self.assertTrue(
                any("Invalid PNG header in docs/release/assets/en-GB/phone_screenshot_01_en.png" in e for e in errors),
                f"Expected invalid PNG error, got: {errors}",
            )

    def test_repository_store_listing_is_valid(self) -> None:
        errors = validate_store_listing(REPO_ROOT)

        self.assertEqual(errors, [])


if __name__ == "__main__":
    unittest.main()
