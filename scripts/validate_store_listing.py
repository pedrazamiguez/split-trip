#!/usr/bin/env python3
"""
Google Play Store Listing Validator for SplitTrip.

Validates:
  1. Required text assets exist and are non-empty for en-GB, en-US, and es-ES.
  2. Character limits (title <= 30, short_description <= 80, full_description <= 4000).
  3. Zero emojis across all 9 .txt files and docs/release/store-listing-metadata.md.
  4. Zero em-dashes across all 9 .txt files.
  5. Byte-exact parity between en-GB/*.txt and en-US/*.txt.
  6. Exact sync between docs/release/store-listing-metadata.md and {en-GB,es-ES}/*.txt.
  7. Screenshot count (4-8 per locale) and valid PNG magic header for phone screenshots.

Usage:
    python3 scripts/validate_store_listing.py [--repo-root <path>]
"""

from __future__ import annotations

import argparse
from pathlib import Path
import re
import sys

MAX_TITLE_CHARS: int = 30
MAX_SHORT_DESCRIPTION_CHARS: int = 80
MAX_FULL_DESCRIPTION_CHARS: int = 4000
MIN_PHONE_SCREENSHOTS: int = 4
MAX_PHONE_SCREENSHOTS: int = 8

PNG_MAGIC_HEADER: bytes = b"\x89PNG\r\n\x1a\n"
UTF8_BOM: bytes = b"\xef\xbb\xbf"

LOCALES: tuple[str, ...] = ("en-GB", "en-US", "es-ES")
TEXT_ASSET_FIELDS: tuple[tuple[str, str, int], ...] = (
    ("title", "title.txt", MAX_TITLE_CHARS),
    ("short_description", "short_description.txt", MAX_SHORT_DESCRIPTION_CHARS),
    ("full_description", "full_description.txt", MAX_FULL_DESCRIPTION_CHARS),
)
SCREENSHOT_LOCALES: tuple[tuple[str, str], ...] = (
    ("en-GB", "en"),
    ("es-ES", "es"),
)

EMOJI_PATTERN: re.Pattern[str] = re.compile(
    r"[\U0001F300-\U0001FFFF]"
    r"|[\u2600-\u27BF]"
    r"|[\U0001F600-\U0001F64F]"
    r"|[\U0001F900-\U0001F9FF]"
    r"|[\U0001F1E6-\U0001F1FF]{2}"
    r"|[\u00A9\u00AE\u2122]\uFE0F"
    r"|[0-9#*]\uFE0F?\u20E3"
)

_FIELD_HEADING_MAP: tuple[tuple[str, str], ...] = (
    ("### App Title", "title"),
    ("### Short Description", "short_description"),
    ("### Full Description", "full_description"),
)


def _normalize_text(text: str) -> str:
    return text.replace("\r\n", "\n").rstrip("\n")


def find_emoji_violations(text: str, source_label: str) -> list[str]:
    """Return error strings for every line containing prohibited emoji characters."""
    violations: list[str] = []
    for line_num, line in enumerate(text.splitlines(), start=1):
        matches = EMOJI_PATTERN.findall(line)
        if matches:
            unique = ", ".join(dict.fromkeys(matches))
            violations.append(
                f"Emoji found in {source_label} (line {line_num}): {unique}"
            )
    return violations


def find_em_dash_violations(text: str, source_label: str) -> list[str]:
    """Return error strings for every line containing prohibited em-dash characters."""
    violations: list[str] = []
    for line_num, line in enumerate(text.splitlines(), start=1):
        if "\u2014" in line:
            violations.append(
                f"Em-dash ('—') found in {source_label} (line {line_num})."
            )
    return violations


def extract_markdown_store_blocks(markdown_text: str) -> dict[str, dict[str, str]]:
    """Parse fenced ```text blocks under ## 2. English and ## 3. Spanish Store Listing."""
    blocks: dict[str, dict[str, str]] = {"en-GB": {}, "es-ES": {}}
    current_locale: str | None = None
    current_field: str | None = None
    in_text_fence = False
    fence_lines: list[str] = []

    for raw_line in markdown_text.replace("\r\n", "\n").split("\n"):
        if in_text_fence:
            if raw_line.strip() == "```":
                if current_locale is not None and current_field is not None:
                    blocks[current_locale][current_field] = "\n".join(fence_lines)
                in_text_fence = False
                current_field = None
                fence_lines = []
            else:
                fence_lines.append(raw_line)
            continue

        if raw_line.startswith("## "):
            if raw_line.startswith("## 2. English Store Listing"):
                current_locale = "en-GB"
            elif raw_line.startswith("## 3. Spanish Store Listing"):
                current_locale = "es-ES"
            else:
                current_locale = None
            current_field = None
            continue

        if current_locale is None:
            continue

        matched_field = False
        for prefix, field_name in _FIELD_HEADING_MAP:
            if raw_line.startswith(prefix):
                current_field = field_name
                matched_field = True
                break
        if matched_field:
            continue

        if current_field is not None and raw_line.strip() == "```text":
            in_text_fence = True
            fence_lines = []

    return blocks


def _validate_text_assets(
    assets_root: Path,
) -> tuple[dict[str, dict[str, str]], dict[str, dict[str, bytes]], list[str]]:
    errors: list[str] = []
    parsed_texts: dict[str, dict[str, str]] = {locale: {} for locale in LOCALES}
    raw_bytes_map: dict[str, dict[str, bytes]] = {locale: {} for locale in LOCALES}

    for locale in LOCALES:
        for field_name, filename, max_chars in TEXT_ASSET_FIELDS:
            file_path = assets_root / locale / filename
            rel_label = f"docs/release/assets/{locale}/{filename}"

            if not file_path.is_file():
                errors.append(f"Missing required store text file: {rel_label}")
                continue

            raw = file_path.read_bytes()
            raw_bytes_map[locale][filename] = raw
            if raw.startswith(UTF8_BOM):
                errors.append(f"UTF-8 BOM is not allowed in {rel_label}")

            try:
                decoded = raw.decode("utf-8")
            except UnicodeDecodeError as exc:
                errors.append(f"Invalid UTF-8 encoding in {rel_label}: {exc}")
                continue

            normalized = _normalize_text(decoded)
            if not normalized.strip():
                errors.append(f"Store text file is empty: {rel_label}")
                continue

            parsed_texts[locale][field_name] = normalized

            if len(normalized) > max_chars:
                errors.append(
                    f"{rel_label} exceeds max length ({len(normalized)} > {max_chars} chars)."
                )

            errors.extend(find_emoji_violations(normalized, rel_label))
            errors.extend(find_em_dash_violations(normalized, rel_label))

    return parsed_texts, raw_bytes_map, errors


def _validate_en_parity(raw_bytes_map: dict[str, dict[str, bytes]]) -> list[str]:
    errors: list[str] = []
    for _, filename, _ in TEXT_ASSET_FIELDS:
        en_gb_bytes = raw_bytes_map.get("en-GB", {}).get(filename)
        en_us_bytes = raw_bytes_map.get("en-US", {}).get(filename)
        if en_gb_bytes is not None and en_us_bytes is not None and en_gb_bytes != en_us_bytes:
            errors.append(
                f"Parity mismatch between en-GB/{filename} and en-US/{filename} "
                "(must be byte-identical)."
            )
    return errors


def _validate_markdown_sync(
    metadata_path: Path, parsed_texts: dict[str, dict[str, str]]
) -> list[str]:
    errors: list[str] = []
    rel_label = "docs/release/store-listing-metadata.md"

    if not metadata_path.is_file():
        return [f"Missing source-of-truth file: {rel_label}"]

    markdown_text = metadata_path.read_text(encoding="utf-8")
    errors.extend(find_emoji_violations(markdown_text, rel_label))

    markdown_blocks = extract_markdown_store_blocks(markdown_text)
    for locale in ("en-GB", "es-ES"):
        for field_name, filename, _ in TEXT_ASSET_FIELDS:
            md_value = markdown_blocks.get(locale, {}).get(field_name)
            txt_value = parsed_texts.get(locale, {}).get(field_name)

            if md_value is None:
                errors.append(
                    f"Missing fenced ```text block for {locale} '{field_name}' in {rel_label}"
                )
                continue

            normalized_md = _normalize_text(md_value)
            if txt_value is not None and normalized_md != txt_value:
                errors.append(
                    f"Drift detected between {rel_label} ({locale} {field_name}) "
                    f"and docs/release/assets/{locale}/{filename}."
                )

    return errors


def _validate_screenshots(assets_root: Path) -> list[str]:
    errors: list[str] = []
    for locale, suffix in SCREENSHOT_LOCALES:
        locale_dir = assets_root / locale
        pattern = f"phone_screenshot_*_{suffix}.png"
        screenshots = sorted(locale_dir.glob(pattern)) if locale_dir.is_dir() else []

        count = len(screenshots)
        if count < MIN_PHONE_SCREENSHOTS or count > MAX_PHONE_SCREENSHOTS:
            errors.append(
                f"Invalid phone screenshot count in docs/release/assets/{locale}/: "
                f"found {count} matching '{pattern}', expected between "
                f"{MIN_PHONE_SCREENSHOTS} and {MAX_PHONE_SCREENSHOTS}."
            )

        for screenshot in screenshots:
            header = screenshot.read_bytes()[: len(PNG_MAGIC_HEADER)]
            if header != PNG_MAGIC_HEADER:
                errors.append(
                    f"Invalid PNG header in docs/release/assets/{locale}/{screenshot.name}."
                )

    return errors


def validate_store_listing(repo_root: Path) -> list[str]:
    """Run all store listing checks against repo_root and return any error messages."""
    assets_root = repo_root / "docs" / "release" / "assets"
    metadata_path = repo_root / "docs" / "release" / "store-listing-metadata.md"

    parsed_texts, raw_bytes_map, errors = _validate_text_assets(assets_root)
    errors.extend(_validate_en_parity(raw_bytes_map))
    errors.extend(_validate_markdown_sync(metadata_path, parsed_texts))
    errors.extend(_validate_screenshots(assets_root))
    return errors


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Validate Google Play Store listing metadata and assets."
    )
    parser.add_argument(
        "--repo-root",
        type=Path,
        default=Path("."),
        help="Path to the repository root (default: current directory).",
    )
    args = parser.parse_args(argv)

    errors = validate_store_listing(args.repo_root.resolve())
    if errors:
        print("Store listing validation failed:", file=sys.stderr)
        for error in errors:
            print(f"  - {error}", file=sys.stderr)
        return 1

    print(
        "Store listing validation passed (0 emojis, 0 em-dashes, "
        "char limits OK, en-GB/en-US parity OK, markdown sync OK, PNG screenshots OK)."
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
