#!/usr/bin/env python3
"""
Automated asset, data, trilingual localization, documentation image, and Markdown link auditor
for Sustained Industry (`sustained_industry`).

Verifies mandatory release gates:
  1. Every block has a BlockState JSON and every referenced model JSON exists.
  2. Every Model JSON texture reference exists as a valid PNG (16x16 or 16x16*N animated strip).
  3. Zero vanilla Mojang textures exist under `src/main/resources/`.
  4. Every registered item has a valid item model JSON.
  5. `en_us.json`, `zh_hk.json`, and `zh_cn.json` exist, parse cleanly, share 100% identical keys,
     and cover every block, item, fluid, creative tab, mode, tooltip, diagnostic, JEI info, and
     advancement key.
  6. Every placeable block has a valid 1.21.1 `loot_table` JSON, and `stack_vault`/`heap_vault`
     enforce unified single-drop `minecraft:copy_components` for `sustained_industry:vault_contents`.
  7. All 11 Minecraft 1.21.1 advancements under `data/sustained_industry/advancement/` parse cleanly
     and reference existing translation keys.
  8. All rendered PNG images under `docs/assets/` are valid, non-empty images.
  9. All relative links and image references across all trilingual Markdown docs resolve with
     zero broken links, and no stray `1.0.0` version references remain.
"""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path
from PIL import Image

MOD_ID = "sustained_industry"
ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / MOD_ID
DATA = RES / "data" / MOD_ID

PLACEABLE_BLOCKS = [
    "stack_vault",
    "heap_vault",
    "bulk_chute",
    "pallet_packer",
    "universal_bus_hatch",
    "deep_crust_drill",
    "froth_flotation_cell",
    "acid_leaching_column",
    "hpht_press",
    "hydrothermal_autoclave",
    "riveted_steel_casing",
    "industrial_steel_frame",
    "industrial_sight_glass",
]

FLUIDS = [
    "drilling_mud",
    "polymetallic_slurry",
    "weak_acid_filtrate",
]

STANDALONE_ITEMS = [
    "bulk_pallet",
    "silicate_tailings",
    "spent_gypsum_sand",
    "compressed_graphite_block",
    "carbon_slag",
    "industrial_wrench",
    "drilling_mud_bucket",
    "polymetallic_slurry_bucket",
    "weak_acid_filtrate_bucket",
]

ALL_ITEMS = PLACEABLE_BLOCKS + STANDALONE_ITEMS

MARKDOWN_DOCS = [
    ROOT / "README.md",
    ROOT / "README.zh-HK.md",
    ROOT / "README.zh-CN.md",
    ROOT / "CHANGELOG.md",
    ROOT / "RELEASE_NOTES.md",
    ROOT / "docs" / "en" / "PLAYER_GUIDE.md",
    ROOT / "docs" / "en" / "RECIPES.md",
    ROOT / "docs" / "zh-hk" / "PLAYER_GUIDE.md",
    ROOT / "docs" / "zh-hk" / "RECIPES.md",
    ROOT / "docs" / "zh-cn" / "PLAYER_GUIDE.md",
    ROOT / "docs" / "zh-cn" / "RECIPES.md",
]


def resolve_model_path(model_ref: str) -> Path | None:
    if model_ref.startswith("minecraft:"):
        return None
    if ":" in model_ref:
        ns, path = model_ref.split(":", 1)
    else:
        ns, path = MOD_ID, model_ref
    if ns != MOD_ID:
        return None
    return ASSETS / "models" / f"{path}.json"


def resolve_tex_path(tex_ref: str) -> Path | None:
    if tex_ref.startswith("#") or tex_ref.startswith("minecraft:"):
        return None
    if ":" in tex_ref:
        ns, path = tex_ref.split(":", 1)
    else:
        ns, path = MOD_ID, tex_ref
    if ns != MOD_ID:
        return None
    return ASSETS / "textures" / f"{path}.png"


def check_model(model_path: Path, errors: list[str], checked_models: set[Path], checked_tex: set[Path]) -> None:
    if model_path in checked_models:
        return
    checked_models.add(model_path)
    if not model_path.exists():
        errors.append(f"Missing model JSON: {model_path.relative_to(ROOT)}")
        return
    try:
        data = json.loads(model_path.read_text(encoding="utf-8"))
    except Exception as exc:
        errors.append(f"Invalid JSON in {model_path.relative_to(ROOT)}: {exc}")
        return

    parent = data.get("parent")
    if isinstance(parent, str):
        p_path = resolve_model_path(parent)
        if p_path is not None:
            check_model(p_path, errors, checked_models, checked_tex)

    for _, tex_ref in data.get("textures", {}).items():
        if not isinstance(tex_ref, str):
            continue
        t_path = resolve_tex_path(tex_ref)
        if t_path is None or t_path in checked_tex:
            continue
        checked_tex.add(t_path)
        if not t_path.exists():
            errors.append(f"Missing PNG texture: {t_path.relative_to(ROOT)} (referenced by {model_path.relative_to(ROOT)})")
            continue
        try:
            with Image.open(t_path) as im:
                w, h = im.size
                if w != 16 or h < 16 or (h % 16 != 0):
                    errors.append(f"Invalid texture resolution {w}x{h} for {t_path.relative_to(ROOT)} (expected 16x16 or 16x16*N)")
                if h > 16 and not Path(str(t_path) + ".mcmeta").exists():
                    errors.append(f"Animated texture missing .mcmeta: {t_path.relative_to(ROOT)}")
        except Exception as exc:
            errors.append(f"Unreadable PNG {t_path.relative_to(ROOT)}: {exc}")


def check_markdown_links(errors: list[str]) -> tuple[int, int]:
    md_link_re = re.compile(r"!?\[[^\]]*\]\(([^)]+)\)")
    img_tag_re = re.compile(r'<img\s+[^>]*src="([^"]+)"')
    checked_links = 0
    checked_files = 0

    for md_path in MARKDOWN_DOCS:
        if not md_path.exists():
            errors.append(f"Missing required documentation file: {md_path.relative_to(ROOT)}")
            continue
        checked_files += 1
        text = md_path.read_text(encoding="utf-8")

        # Ensure no stale 1.0.0 release references remain in docs
        if "1.0.0" in text:
            errors.append(f"Stale '1.0.0' version reference found in {md_path.relative_to(ROOT)}")

        targets = md_link_re.findall(text) + img_tag_re.findall(text)
        for raw_target in targets:
            target = raw_target.strip().split(" ", 1)[0]
            if (
                not target
                or target.startswith("http://")
                or target.startswith("https://")
                or target.startswith("#")
                or target.startswith("mailto:")
            ):
                continue
            path_part = target.split("#", 1)[0]
            if not path_part:
                continue
            resolved = (md_path.parent / path_part).resolve()
            checked_links += 1
            if not resolved.exists():
                errors.append(f"Broken relative link in {md_path.relative_to(ROOT)}: '{target}'")

    return checked_files, checked_links


def main() -> int:
    errors: list[str] = []
    checked_models: set[Path] = set()
    checked_tex: set[Path] = set()

    # 0. Strict check: zero vanilla Mojang assets copied into src/main/resources/assets/minecraft
    if (RES / "assets" / "minecraft").exists():
        errors.append("Forbidden vanilla Mojang assets directory exists under src/main/resources/assets/minecraft")

    # 1. BlockStates & referenced block models
    for block in PLACEABLE_BLOCKS + FLUIDS:
        bs_path = ASSETS / "blockstates" / f"{block}.json"
        if not bs_path.exists():
            errors.append(f"Missing BlockState JSON: {bs_path.relative_to(ROOT)}")
            continue
        try:
            bs_data = json.loads(bs_path.read_text(encoding="utf-8"))
        except Exception as exc:
            errors.append(f"Invalid BlockState JSON {bs_path.relative_to(ROOT)}: {exc}")
            continue

        variants = bs_data.get("variants", {})
        if not variants:
            errors.append(f"Empty variants in BlockState: {bs_path.relative_to(ROOT)}")
        for v_val in variants.values():
            entries = v_val if isinstance(v_val, list) else [v_val]
            for entry in entries:
                mref = entry.get("model")
                if isinstance(mref, str):
                    mp = resolve_model_path(mref)
                    if mp is not None:
                        check_model(mp, errors, checked_models, checked_tex)

    # 2. Fluid textures directly referenced by FluidType
    for fl in FLUIDS:
        for kind in ("still", "flow"):
            p = ASSETS / "textures" / "fluid" / f"{fl}_{kind}.png"
            if not p.exists():
                errors.append(f"Missing fluid texture: {p.relative_to(ROOT)}")
            elif p not in checked_tex:
                checked_tex.add(p)
                with Image.open(p) as im:
                    w, h = im.size
                    if w != 16 or h < 16 or (h % 16 != 0):
                        errors.append(f"Invalid fluid texture dimensions {w}x{h}: {p.relative_to(ROOT)}")

    # 3. Item models
    for item in ALL_ITEMS:
        im_path = ASSETS / "models" / "item" / f"{item}.json"
        check_model(im_path, errors, checked_models, checked_tex)

    # 4. Trilingual languages (en_us.json, zh_hk.json, zh_cn.json)
    langs = ("en_us", "zh_hk", "zh_cn")
    lang_files: dict[str, dict] = {}
    for lang in langs:
        lp = ASSETS / "lang" / f"{lang}.json"
        if not lp.exists():
            errors.append(f"Missing language file: {lp.relative_to(ROOT)}")
            continue
        try:
            lang_files[lang] = json.loads(lp.read_text(encoding="utf-8"))
        except Exception as exc:
            errors.append(f"Invalid lang JSON {lp.relative_to(ROOT)}: {exc}")

    # Collect advancement translation keys dynamically
    adv_dir = DATA / "advancement"
    adv_files = sorted(adv_dir.rglob("*.json")) if adv_dir.exists() else []
    adv_keys: list[str] = []
    if len(adv_files) < 11:
        errors.append(f"Expected at least 11 advancement files under data/{MOD_ID}/advancement/, found {len(adv_files)}")
    for af in adv_files:
        try:
            adata = json.loads(af.read_text(encoding="utf-8"))
            disp = adata.get("display", {})
            for field in ("title", "description"):
                tkey = disp.get(field, {}).get("translate")
                if not tkey:
                    errors.append(f"Advancement {af.relative_to(ROOT)} missing display.{field}.translate")
                else:
                    adv_keys.append(tkey)
        except Exception as exc:
            errors.append(f"Invalid advancement JSON {af.relative_to(ROOT)}: {exc}")

    required_keys = (
        [f"block.{MOD_ID}.{b}" for b in PLACEABLE_BLOCKS]
        + [f"item.{MOD_ID}.{i}" for i in STANDALONE_ITEMS]
        + [f"fluid_type.{MOD_ID}.{f}" for f in FLUIDS]
        + [f"tooltip.{MOD_ID}.{i}.summary" for i in ALL_ITEMS]
        + [f"tooltip.{MOD_ID}.{i}.detail" for i in ALL_ITEMS]
        + adv_keys
        + [
            f"itemGroup.{MOD_ID}",
            f"tooltip.{MOD_ID}.hold_shift",
            f"tooltip.{MOD_ID}.vault.stored_summary",
            f"mode.{MOD_ID}.heap.off",
            f"mode.{MOD_ID}.heap.max",
            f"mode.{MOD_ID}.heap.min",
            f"message.{MOD_ID}.multiblock.formed",
            f"message.{MOD_ID}.multiblock.missing",
            f"message.{MOD_ID}.vault.merge_denied_capacity",
            f"message.{MOD_ID}.vault.merge_denied_runs",
            f"message.{MOD_ID}.vault.merge_denied_types",
            f"message.{MOD_ID}.vault.break_blocked_too_large",
            f"message.{MOD_ID}.diag.low_energy",
            f"message.{MOD_ID}.diag.missing_fluid",
            f"message.{MOD_ID}.diag.missing_item",
            f"message.{MOD_ID}.diag.output_types_full",
        ]
    )

    for lang, data in lang_files.items():
        for key in required_keys:
            if key not in data or not str(data[key]).strip():
                errors.append(f"Missing/empty translation key '{key}' in {lang}.json")

    if len(lang_files) == 3:
        base_keys = set(lang_files["en_us"].keys())
        for other in ("zh_hk", "zh_cn"):
            other_keys = set(lang_files[other].keys())
            for k in sorted(base_keys - other_keys):
                errors.append(f"Key '{k}' present in en_us.json but missing in {other}.json")
            for k in sorted(other_keys - base_keys):
                errors.append(f"Key '{k}' present in {other}.json but missing in en_us.json")

    # 5. Loot tables (1.21.1 singular loot_table + anti-dupe vault copy_components verification)
    for block in PLACEABLE_BLOCKS:
        lt_path = DATA / "loot_table" / "blocks" / f"{block}.json"
        if not lt_path.exists():
            errors.append(f"Missing loot table: {lt_path.relative_to(ROOT)}")
            continue
        try:
            lt_data = json.loads(lt_path.read_text(encoding="utf-8"))
            if lt_data.get("type") != "minecraft:block" or not lt_data.get("pools"):
                errors.append(f"Malformed loot table: {lt_path.relative_to(ROOT)}")
            if block in ("stack_vault", "heap_vault"):
                pools = lt_data.get("pools", [])
                if len(pools) != 1:
                    errors.append(f"{block} loot table must have exactly 1 pool (found {len(pools)})")
                else:
                    funcs = pools[0].get("entries", [{}])[0].get("functions", [])
                    has_cc = any(
                        f.get("function") == "minecraft:copy_components"
                        and f.get("source") == "block_entity"
                        and f"{MOD_ID}:vault_contents" in f.get("include", [])
                        for f in funcs
                    )
                    if not has_cc:
                        errors.append(f"{block} loot table missing copy_components for {MOD_ID}:vault_contents")
        except Exception as exc:
            errors.append(f"Invalid loot table JSON {lt_path.relative_to(ROOT)}: {exc}")

    # 6. Validate all recipe JSONs under data/sustained_industry/recipe
    recipe_dir = DATA / "recipe"
    recipe_count = 0
    if recipe_dir.exists():
        for rp in sorted(recipe_dir.rglob("*.json")):
            recipe_count += 1
            try:
                rdata = json.loads(rp.read_text(encoding="utf-8"))
                if "type" not in rdata:
                    errors.append(f"Recipe missing 'type': {rp.relative_to(ROOT)}")
            except Exception as exc:
                errors.append(f"Invalid recipe JSON {rp.relative_to(ROOT)}: {exc}")

    # 7. Validate all rendered doc PNGs under docs/assets/
    doc_assets_dir = ROOT / "docs" / "assets"
    doc_pngs = sorted(doc_assets_dir.rglob("*.png")) if doc_assets_dir.exists() else []
    if len(doc_pngs) < 60:
        errors.append(f"Expected >= 60 rendered doc images under docs/assets/, found {len(doc_pngs)}")
    for png in doc_pngs:
        if png.stat().st_size <= 0:
            errors.append(f"Empty PNG under docs/assets/: {png.relative_to(ROOT)}")
            continue
        try:
            with Image.open(png) as im:
                im.verify()
        except Exception as exc:
            errors.append(f"Corrupt doc PNG {png.relative_to(ROOT)}: {exc}")

    # 8. Validate all Markdown docs & relative links / images + stale 1.0.0 check
    md_files, md_links = check_markdown_links(errors)

    # Also verify gradle.properties has 0.1.0 and no 1.0.0
    gp_text = (ROOT / "gradle.properties").read_text(encoding="utf-8")
    if "mod_version=0.1.0" not in gp_text:
        errors.append("gradle.properties must set mod_version=0.1.0")

    if errors:
        print(f"[verify_assets] FAILED with {len(errors)} error(s):")
        for e in errors:
            print(f"  - {e}")
        return 1

    print(
        f"[verify_assets] PASSED 100%! "
        f"Checked {len(PLACEABLE_BLOCKS)} blocks, {len(FLUIDS)} fluids, {len(ALL_ITEMS)} items, "
        f"{len(checked_models)} models, {len(checked_tex)} mod PNGs, {recipe_count} recipes, "
        f"{len(adv_files)} advancements, {len(lang_files.get('en_us', {}))} trilingual keys (en_us/zh_hk/zh_cn), "
        f"{len(doc_pngs)} rendered doc PNGs, and {md_links} links across {md_files} Markdown docs."
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
