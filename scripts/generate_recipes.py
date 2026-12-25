#!/usr/bin/env python3
"""
Generates all strict-additive Minecraft 1.21.1 JSON recipes and helper item/fluid tags
for Sustained Industry (`sustained_industry`).

All recipes live strictly under `data/sustained_industry/recipe/` (1.21.1 singular path).
Zero vanilla, Create, or Mekanism recipes are ever touched or overridden.
"""

from __future__ import annotations

import json
from pathlib import Path

MOD_ID = "sustained_industry"
ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "src" / "main" / "resources" / "data"


def write_json(path: Path, obj: dict) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def shaped(name: str, pattern: list[str], key: dict, result_id: str, count: int = 1) -> None:
    write_json(DATA / MOD_ID / "recipe" / "crafting" / f"{name}.json", {
        "type": "minecraft:crafting_shaped",
        "pattern": pattern,
        "key": key,
        "result": {"id": result_id, "count": count},
    })


def shapeless(name: str, ingredients: list[dict], result_id: str, count: int = 1) -> None:
    write_json(DATA / MOD_ID / "recipe" / "crafting" / f"{name}.json", {
        "type": "minecraft:crafting_shapeless",
        "ingredients": ingredients,
        "result": {"id": result_id, "count": count},
    })


def machine_recipe(machine_id: str, name: str, payload: dict) -> None:
    body = {"type": f"{MOD_ID}:{machine_id}"}
    body.update(payload)
    write_json(DATA / MOD_ID / "recipe" / "machines" / machine_id / f"{name}.json", body)


def gen_tags() -> None:
    # 1.21.1 singular tag paths: data/<ns>/tags/item/ and data/<ns>/tags/fluid/
    write_json(DATA / MOD_ID / "tags" / "item" / "flotation_reagents.json", {
        "replace": False,
        "values": [
            "minecraft:charcoal",
            {"id": "#c:dusts/charcoal", "required": False},
        ],
    })
    write_json(DATA / MOD_ID / "tags" / "item" / "leachable_tailings.json", {
        "replace": False,
        "values": [
            f"{MOD_ID}:silicate_tailings",
            "minecraft:tuff",
        ],
    })
    write_json(DATA / MOD_ID / "tags" / "item" / "weatherable_minerals.json", {
        "replace": False,
        "values": [
            f"{MOD_ID}:spent_gypsum_sand",
            "minecraft:andesite",
            "minecraft:tuff",
        ],
    })
    write_json(DATA / MOD_ID / "tags" / "item" / "sulfur_reagents.json", {
        "replace": False,
        "values": [
            "minecraft:gunpowder",
            {"id": "#c:dusts/sulfur", "required": False},
        ],
    })
    # Register weak_acid_filtrate into c:sulfuric_acid? No, keep c:sulfuric_acid clean and use fallback_fluid!
    write_json(DATA / "minecraft" / "tags" / "fluid" / "water.json", {
        "replace": False,
        "values": [],
    }) if False else None


def gen_crafting_recipes() -> None:
    I = {"tag": "c:ingots/iron"}
    C = {"tag": "c:ingots/copper"}
    G = {"tag": "c:ingots/gold"}
    CASING = {"item": f"{MOD_ID}:riveted_steel_casing"}
    FRAME = {"item": f"{MOD_ID}:industrial_steel_frame"}
    GLASS = {"item": f"{MOD_ID}:industrial_sight_glass"}

    # Tools & Structural
    shaped("industrial_wrench", [
        "I C",
        " I ",
        "I  ",
    ], {"I": I, "C": C}, f"{MOD_ID}:industrial_wrench", 1)

    shaped("riveted_steel_casing", [
        "ISI",
        "SCS",
        "ISI",
    ], {"I": I, "C": C, "S": {"tag": "c:stones"}}, f"{MOD_ID}:riveted_steel_casing", 4)

    shaped("industrial_steel_frame", [
        "IBI",
        "B B",
        "IBI",
    ], {"I": I, "B": {"item": "minecraft:iron_bars"}}, f"{MOD_ID}:industrial_steel_frame", 4)

    shaped("industrial_sight_glass", [
        "IGI",
        "GCG",
        "IGI",
    ], {"I": I, "C": C, "G": {"tag": "c:glass_blocks"}}, f"{MOD_ID}:industrial_sight_glass", 4)

    # Storage & Logistics
    shaped("stack_vault", [
        "CSC",
        "SBS",
        "SHS",
    ], {"S": CASING, "C": C, "B": {"item": "minecraft:barrel"}, "H": {"item": "minecraft:hopper"}}, f"{MOD_ID}:stack_vault", 2)

    shaped("heap_vault", [
        "GSG",
        "SBS",
        "SRS",
    ], {"S": CASING, "G": G, "B": {"item": "minecraft:barrel"}, "R": {"item": "minecraft:comparator"}}, f"{MOD_ID}:heap_vault", 2)

    shaped("bulk_chute", [
        "ICI",
        "IHI",
        "ICI",
    ], {"I": I, "C": C, "H": {"item": "minecraft:hopper"}}, f"{MOD_ID}:bulk_chute", 2)

    shaped("bulk_pallet", [
        "NPN",
        "PIP",
        "NPN",
    ], {"P": {"tag": "minecraft:planks"}, "N": {"item": "minecraft:iron_nugget"}, "I": I}, f"{MOD_ID}:bulk_pallet", 4)

    shaped("pallet_packer", [
        "CSC",
        "SPH",
        "SRS",
    ], {"S": CASING, "C": C, "P": {"item": "minecraft:piston"}, "H": {"item": "minecraft:hopper"}, "R": {"item": "minecraft:redstone"}}, f"{MOD_ID}:pallet_packer", 1)

    shaped("universal_bus_hatch", [
        "CSC",
        "HBU",
        "SRS",
    ], {"S": CASING, "C": C, "H": {"item": "minecraft:hopper"}, "B": {"item": "minecraft:bucket"}, "U": {"item": "minecraft:copper_block"}, "R": {"item": "minecraft:redstone_block"}}, f"{MOD_ID}:universal_bus_hatch", 2)

    # Five Heavy Machine Controllers
    shaped("deep_crust_drill", [
        "FSF",
        "SPS",
        "SDS",
    ], {"S": CASING, "F": FRAME, "P": {"item": "minecraft:piston"}, "D": {"item": "minecraft:diamond_pickaxe"}}, f"{MOD_ID}:deep_crust_drill", 1)

    shaped("froth_flotation_cell", [
        "GSG",
        "SWS",
        "SHS",
    ], {"S": CASING, "G": GLASS, "W": {"item": "minecraft:water_bucket"}, "H": {"item": "minecraft:hopper"}}, f"{MOD_ID}:froth_flotation_cell", 1)

    shaped("acid_leaching_column", [
        "GSG",
        "SBS",
        "SCS",
    ], {"S": CASING, "G": GLASS, "B": {"item": "minecraft:brewing_stand"}, "C": {"item": "minecraft:cauldron"}}, f"{MOD_ID}:acid_leaching_column", 1)

    shaped("hpht_press", [
        "FOF",
        "SAS",
        "SOS",
    ], {"S": CASING, "F": FRAME, "O": {"item": "minecraft:obsidian"}, "A": {"item": "minecraft:anvil"}}, f"{MOD_ID}:hpht_press", 1)

    shaped("hydrothermal_autoclave", [
        "GSG",
        "SFS",
        "SQS",
    ], {"S": CASING, "G": GLASS, "F": {"item": "minecraft:blast_furnace"}, "Q": {"item": "minecraft:quartz_block"}}, f"{MOD_ID}:hydrothermal_autoclave", 1)

    # Intermediate Materials & Closed-Loop Conversions
    shapeless("drilling_mud_bucket", [
        {"item": "minecraft:water_bucket"},
        {"item": "minecraft:clay_ball"},
        {"item": "minecraft:clay_ball"},
        {"item": "minecraft:sand"},
    ], f"{MOD_ID}:drilling_mud_bucket", 1)

    shapeless("weak_acid_filtrate_starter", [
        {"item": "minecraft:water_bucket"},
        {"tag": f"{MOD_ID}:sulfur_reagents"},
        {"tag": f"{MOD_ID}:sulfur_reagents"},
        {"item": "minecraft:glowstone_dust"},
    ], f"{MOD_ID}:weak_acid_filtrate_bucket", 1)

    shaped("compressed_graphite_from_coal_blocks", [
        "BB",
        "BB",
    ], {"B": {"item": "minecraft:coal_block"}}, f"{MOD_ID}:compressed_graphite_block", 2)

    shaped("compressed_graphite_from_charcoal", [
        "CCC",
        "CMC",
        "CCC",
    ], {"C": {"item": "minecraft:charcoal"}, "M": {"item": "minecraft:clay_ball"}}, f"{MOD_ID}:compressed_graphite_block", 1)

    shaped("compressed_graphite_from_slag", [
        "SS",
        "SS",
    ], {"S": {"item": f"{MOD_ID}:carbon_slag"}}, f"{MOD_ID}:compressed_graphite_block", 1)

    shaped("silicate_tailings_from_tuff", [
        "TT",
        "TT",
    ], {"T": {"item": "minecraft:tuff"}}, f"{MOD_ID}:silicate_tailings", 4)

    shaped("white_concrete_powder_from_gypsum", [
        "GSG",
        "SKS",
        "GSG",
    ], {
        "G": {"item": f"{MOD_ID}:spent_gypsum_sand"},
        "S": {"item": "minecraft:sand"},
        "K": {"item": "minecraft:gravel"},
    }, "minecraft:white_concrete_powder", 8)


def gen_machine_recipes() -> None:
    # 1. Deep Crust Drill
    machine_recipe("deep_crust_drill", "hydrothermal_extraction", {
        "fluid_inputs": [
            {"fluid": f"{MOD_ID}:drilling_mud", "amount": 2000}
        ],
        "item_outputs": [
            {"fallback": "minecraft:cobblestone", "count": 4, "chance": 1.0},
            {"fallback": "minecraft:ancient_debris", "count": 1, "chance": 0.008, "nether_only": True},
        ],
        "fluid_outputs": [
            {"fluid": f"{MOD_ID}:polymetallic_slurry", "amount": 1000}
        ],
        "duration_ticks": 100,
        "energy_per_tick": 400,
    })

    # 2. Industrial Froth Flotation Cell
    machine_recipe("froth_flotation_cell", "polymetallic_separation", {
        "item_inputs": [
            {"ingredient": {"tag": f"{MOD_ID}:flotation_reagents"}, "count": 1}
        ],
        "fluid_inputs": [
            {"fluid": f"{MOD_ID}:polymetallic_slurry", "amount": 1000},
            {"fluid": "minecraft:water", "amount": 500},
        ],
        "item_outputs": [
            {"tag": "c:raw_materials/copper", "fallback": "minecraft:raw_copper", "count": 1, "chance": 0.85},
            {"tag": "c:raw_materials/zinc", "fallback": "minecraft:raw_iron", "count": 1, "chance": 0.70},
            {"tag": "c:raw_materials/tin", "fallback": "minecraft:raw_copper", "count": 1, "chance": 0.60},
            {"tag": "c:raw_materials/lead", "fallback": "minecraft:raw_iron", "count": 1, "chance": 0.55},
            {"tag": "c:raw_materials/osmium", "fallback": "minecraft:raw_iron", "count": 1, "chance": 0.45},
            {"tag": "c:raw_materials/iron", "fallback": "minecraft:raw_iron", "count": 1, "chance": 0.40},
            {"tag": "c:raw_materials/gold", "fallback": "minecraft:raw_gold", "count": 1, "chance": 0.15},
            {"fallback": f"{MOD_ID}:silicate_tailings", "count": 2, "chance": 1.0},
        ],
        "duration_ticks": 80,
        "energy_per_tick": 250,
    })

    # 3. Counter-Current Acid Leaching Column
    machine_recipe("acid_leaching_column", "tailings_uranium_leach", {
        "item_inputs": [
            {"ingredient": {"tag": f"{MOD_ID}:leachable_tailings"}, "count": 16}
        ],
        "fluid_inputs": [
            {
                "tag": "c:sulfuric_acid",
                "fallback_fluid": f"{MOD_ID}:weak_acid_filtrate",
                "amount": 500,
            }
        ],
        "item_outputs": [
            {"tag": "c:raw_materials/uranium", "fallback": "minecraft:glowstone_dust", "count": 1, "chance": 0.12},
            {"tag": "c:dusts/lead", "fallback": "minecraft:iron_nugget", "count": 1, "chance": 0.10},
            {"tag": "c:dusts/osmium", "fallback": "minecraft:iron_nugget", "count": 1, "chance": 0.10},
            {"fallback": f"{MOD_ID}:spent_gypsum_sand", "count": 12, "chance": 1.0},
        ],
        "fluid_outputs": [
            {"fluid": f"{MOD_ID}:weak_acid_filtrate", "amount": 325}
        ],
        "duration_ticks": 120,
        "energy_per_tick": 600,
    })

    # 4. HPHT Diamond Press
    machine_recipe("hpht_press", "diamond_crystallization", {
        "item_inputs": [
            {"ingredient": {"item": f"{MOD_ID}:compressed_graphite_block"}, "count": 4}
        ],
        "item_outputs": [
            {"fallback": "minecraft:diamond", "count": 1, "chance": 1.0},
            {"fallback": f"{MOD_ID}:carbon_slag", "count": 1, "chance": 0.15},
        ],
        "duration_ticks": 400,
        "energy_per_tick": 2000,
    })

    # 5. Hydrothermal Weathering Autoclave
    machine_recipe("hydrothermal_autoclave", "clay_weathering", {
        "item_inputs": [
            {"ingredient": {"tag": f"{MOD_ID}:weatherable_minerals"}, "count": 4}
        ],
        "fluid_inputs": [
            {"fluid": "minecraft:water", "amount": 1000}
        ],
        "item_outputs": [
            {"fallback": "minecraft:clay", "count": 4, "chance": 1.0}
        ],
        "duration_ticks": 60,
        "energy_per_tick": 300,
    })

    machine_recipe("hydrothermal_autoclave", "redstone_synthesis", {
        "item_inputs": [
            {"ingredient": {"item": "minecraft:quartz"}, "count": 2},
            {"ingredient": {"tag": "c:ingots/copper"}, "count": 1},
            {"ingredient": {"item": "minecraft:iron_nugget"}, "count": 1},
        ],
        "fluid_inputs": [
            {"fluid": "minecraft:water", "amount": 500}
        ],
        "item_outputs": [
            {"fallback": "minecraft:redstone", "count": 4, "chance": 1.0}
        ],
        "duration_ticks": 80,
        "energy_per_tick": 450,
    })

    machine_recipe("hydrothermal_autoclave", "glowstone_synthesis", {
        "item_inputs": [
            {"ingredient": {"item": "minecraft:quartz"}, "count": 2},
            {"ingredient": {"tag": f"{MOD_ID}:sulfur_reagents"}, "count": 1},
            {"ingredient": {"item": "minecraft:gold_nugget"}, "count": 2},
        ],
        "fluid_inputs": [
            {"fluid": "minecraft:water", "amount": 500}
        ],
        "item_outputs": [
            {"fallback": "minecraft:glowstone_dust", "count": 4, "chance": 1.0}
        ],
        "duration_ticks": 80,
        "energy_per_tick": 450,
    })

    machine_recipe("hydrothermal_autoclave", "lapis_synthesis", {
        "item_inputs": [
            {"ingredient": {"item": "minecraft:clay_ball"}, "count": 2},
            {"ingredient": {"tag": f"{MOD_ID}:sulfur_reagents"}, "count": 1},
            {"ingredient": {"item": "minecraft:quartz"}, "count": 1},
        ],
        "fluid_inputs": [
            {"fluid": "minecraft:water", "amount": 500}
        ],
        "item_outputs": [
            {"fallback": "minecraft:lapis_lazuli", "count": 4, "chance": 1.0}
        ],
        "duration_ticks": 100,
        "energy_per_tick": 450,
    })

    machine_recipe("hydrothermal_autoclave", "emerald_synthesis", {
        "item_inputs": [
            {"ingredient": {"item": "minecraft:quartz"}, "count": 4},
            {"ingredient": {"tag": "c:ingots/copper"}, "count": 2},
            {"ingredient": {"item": "minecraft:clay_ball"}, "count": 2},
        ],
        "fluid_inputs": [
            {"fluid": "minecraft:water", "amount": 1000}
        ],
        "item_outputs": [
            {"fallback": "minecraft:emerald", "count": 1, "chance": 1.0}
        ],
        "duration_ticks": 200,
        "energy_per_tick": 1200,
    })

    machine_recipe("hydrothermal_autoclave", "drilling_mud_mixing", {
        "item_inputs": [
            {"ingredient": {"item": "minecraft:clay_ball"}, "count": 2},
            {"ingredient": {"item": "minecraft:sand"}, "count": 1},
        ],
        "fluid_inputs": [
            {"fluid": "minecraft:water", "amount": 1000}
        ],
        "fluid_outputs": [
            {"fluid": f"{MOD_ID}:drilling_mud", "amount": 1000}
        ],
        "duration_ticks": 40,
        "energy_per_tick": 150,
    })

    machine_recipe("hydrothermal_autoclave", "acid_reconcentration", {
        "item_inputs": [
            {"ingredient": {"tag": f"{MOD_ID}:sulfur_reagents"}, "count": 1}
        ],
        "fluid_inputs": [
            {"fluid": "minecraft:water", "amount": 1000}
        ],
        "fluid_outputs": [
            {"fluid": f"{MOD_ID}:weak_acid_filtrate", "amount": 1000}
        ],
        "duration_ticks": 80,
        "energy_per_tick": 300,
    })


def main() -> None:
    gen_tags()
    gen_crafting_recipes()
    gen_machine_recipes()
    print("[generate_recipes] Generated all strict-additive recipes and tags successfully.")


if __name__ == "__main__":
    main()
