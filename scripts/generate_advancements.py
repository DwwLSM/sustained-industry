#!/usr/bin/env python3
"""
Generates the in-game Vanilla Advancement Guide Tab for Sustained Industry (`sustained_industry`)
under Minecraft 1.21.1's singular `data/sustained_industry/advancement/` directory.

Layout:
  - Root (`root`): unlocks on any entry block/tool, explains the two parallel tracks.
  - Branch 1 (CPU-Friendly Logistics):
      bulk_chute -> stack_vault -> heap_vault -> pallet_logistics
  - Branch 2 (Sustainable Heavy Industry):
      industrial_wrench -> deep_crust_drill -> froth_flotation_cell ->
        { acid_leaching_column, hpht_press, hydrothermal_autoclave }
"""

from __future__ import annotations

import json
from pathlib import Path

MOD_ID = "sustained_industry"
ROOT = Path(__file__).resolve().parent.parent
ADV_ROOT = ROOT / "src" / "main" / "resources" / "data" / MOD_ID / "advancement"


def write_json(path: Path, obj: dict) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def has_item_criterion(item_id: str) -> dict:
    return {
        "trigger": "minecraft:inventory_changed",
        "conditions": {
            "items": [
                {"items": item_id}
            ]
        },
    }


def make_adv(
    rel_path: str,
    key_id: str,
    icon_item: str,
    criteria: dict,
    parent: str | None = None,
    frame: str = "task",
    background: str | None = None,
    show_toast: bool = True,
    announce_to_chat: bool = True,
    requirements: list[list[str]] | None = None,
) -> None:
    display: dict = {
        "icon": {"id": icon_item},
        "title": {"translate": f"advancement.{MOD_ID}.{key_id}.title"},
        "description": {"translate": f"advancement.{MOD_ID}.{key_id}.description"},
        "frame": frame,
        "show_toast": show_toast,
        "announce_to_chat": announce_to_chat,
        "hidden": False,
    }
    if background is not None:
        display["background"] = background

    body: dict = {"display": display, "criteria": criteria}
    if parent is not None:
        body["parent"] = f"{MOD_ID}:{parent}"
    if requirements is not None:
        body["requirements"] = requirements

    write_json(ADV_ROOT / f"{rel_path}.json", body)


def main() -> None:
    # Root tab
    make_adv(
        rel_path="root",
        key_id="root",
        icon_item=f"{MOD_ID}:riveted_steel_casing",
        background=f"{MOD_ID}:textures/block/riveted_steel_casing.png",
        show_toast=False,
        announce_to_chat=False,
        criteria={
            "has_casing": has_item_criterion(f"{MOD_ID}:riveted_steel_casing"),
            "has_wrench": has_item_criterion(f"{MOD_ID}:industrial_wrench"),
            "has_chute": has_item_criterion(f"{MOD_ID}:bulk_chute"),
            "has_stack_vault": has_item_criterion(f"{MOD_ID}:stack_vault"),
        },
        requirements=[["has_casing", "has_wrench", "has_chute", "has_stack_vault"]],
    )

    # Branch 1: CPU-Friendly Bulk Logistics
    make_adv(
        rel_path="logistics/bulk_chute",
        key_id="bulk_chute",
        parent="root",
        icon_item=f"{MOD_ID}:bulk_chute",
        criteria={"has_bulk_chute": has_item_criterion(f"{MOD_ID}:bulk_chute")},
    )
    make_adv(
        rel_path="logistics/stack_vault",
        key_id="stack_vault",
        parent="logistics/bulk_chute",
        icon_item=f"{MOD_ID}:stack_vault",
        criteria={"has_stack_vault": has_item_criterion(f"{MOD_ID}:stack_vault")},
    )
    make_adv(
        rel_path="logistics/heap_vault",
        key_id="heap_vault",
        parent="logistics/stack_vault",
        icon_item=f"{MOD_ID}:heap_vault",
        criteria={"has_heap_vault": has_item_criterion(f"{MOD_ID}:heap_vault")},
    )
    make_adv(
        rel_path="logistics/pallet_logistics",
        key_id="pallet_logistics",
        parent="logistics/heap_vault",
        icon_item=f"{MOD_ID}:bulk_pallet",
        frame="goal",
        criteria={
            "has_packer": has_item_criterion(f"{MOD_ID}:pallet_packer"),
            "has_pallet": has_item_criterion(f"{MOD_ID}:bulk_pallet"),
        },
        requirements=[["has_packer"], ["has_pallet"]],
    )

    # Branch 2: Sustainable Heavy Industry
    make_adv(
        rel_path="industry/industrial_wrench",
        key_id="industrial_wrench",
        parent="root",
        icon_item=f"{MOD_ID}:industrial_wrench",
        criteria={"has_wrench": has_item_criterion(f"{MOD_ID}:industrial_wrench")},
    )
    make_adv(
        rel_path="industry/deep_crust_drill",
        key_id="deep_crust_drill",
        parent="industry/industrial_wrench",
        icon_item=f"{MOD_ID}:deep_crust_drill",
        criteria={"has_drill": has_item_criterion(f"{MOD_ID}:deep_crust_drill")},
    )
    make_adv(
        rel_path="industry/froth_flotation_cell",
        key_id="froth_flotation_cell",
        parent="industry/deep_crust_drill",
        icon_item=f"{MOD_ID}:froth_flotation_cell",
        criteria={"has_flotation": has_item_criterion(f"{MOD_ID}:froth_flotation_cell")},
    )
    make_adv(
        rel_path="industry/acid_leaching_column",
        key_id="acid_leaching_column",
        parent="industry/froth_flotation_cell",
        icon_item=f"{MOD_ID}:acid_leaching_column",
        frame="goal",
        criteria={"has_acid_column": has_item_criterion(f"{MOD_ID}:acid_leaching_column")},
    )
    make_adv(
        rel_path="industry/hpht_press",
        key_id="hpht_press",
        parent="industry/froth_flotation_cell",
        icon_item=f"{MOD_ID}:hpht_press",
        frame="challenge",
        criteria={"has_hpht": has_item_criterion(f"{MOD_ID}:hpht_press")},
    )
    make_adv(
        rel_path="industry/hydrothermal_autoclave",
        key_id="hydrothermal_autoclave",
        parent="industry/froth_flotation_cell",
        icon_item=f"{MOD_ID}:hydrothermal_autoclave",
        frame="goal",
        criteria={"has_autoclave": has_item_criterion(f"{MOD_ID}:hydrothermal_autoclave")},
    )

    print("[generate_advancements] Generated 11 Minecraft 1.21.1 advancement guide entries successfully.")


if __name__ == "__main__":
    main()
