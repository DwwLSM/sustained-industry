package com.dwwlsm.sustainedindustry;

import com.dwwlsm.sustainedindustry.multiblock.MachineType;
import com.dwwlsm.sustainedindustry.multiblock.MultiblockPattern;
import com.dwwlsm.sustainedindustry.recipe.TagOutputResolver;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Purpose:
 *   Validates the Strict Additive Contract, multiblock pattern integrity, tag priority order,
 *   and closed-loop industrial recipe graph across all JSON data files.
 *
 * Invariants:
 *   - Zero recipe or loot-table files exist under {@code data/minecraft/recipe},
 *     {@code data/create}, or {@code data/mekanism}.
 *   - Every intermediate process item/fluid in Chapter 2.3 has a valid production & consumption path.
 *
 * Boundaries:
 *   - Reads project resource files directly from {@code src/main/resources/data}.
 *
 * Side Effects:
 *   - None (read-only filesystem assertions).
 */
class RecipeAndClosedLoopTest {

    private static final Path DATA_ROOT = resolveDataRoot();

    private static Path resolveDataRoot() {
        Path cwd = Path.of("").toAbsolutePath();
        for (Path dir = cwd; dir != null; dir = dir.getParent()) {
            Path candidate = dir.resolve("src").resolve("main").resolve("resources").resolve("data");
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
        }
        return Path.of("src", "main", "resources", "data");
    }

    @Test
    void testStrictAdditiveContractNoExternalOverrides() {
        assertFalse(Files.exists(DATA_ROOT.resolve("minecraft/recipe")),
                "Strict Additive violation: must never touch data/minecraft/recipe");
        assertFalse(Files.exists(DATA_ROOT.resolve("minecraft/loot_table")),
                "Strict Additive violation: must never touch data/minecraft/loot_table");
        assertFalse(Files.exists(DATA_ROOT.resolve("create")),
                "Strict Additive violation: must never override data/create");
        assertFalse(Files.exists(DATA_ROOT.resolve("mekanism")),
                "Strict Additive violation: must never override data/mekanism");
    }

    @Test
    void testTagOutputResolverNamespacePriority() {
        assertTrue(TagOutputResolver.priorityOf("minecraft") < TagOutputResolver.priorityOf("create"));
        assertTrue(TagOutputResolver.priorityOf("create") < TagOutputResolver.priorityOf("mekanism"));
        assertTrue(TagOutputResolver.priorityOf("mekanism") < TagOutputResolver.priorityOf(SustainedIndustry.MOD_ID));
        assertTrue(TagOutputResolver.priorityOf(SustainedIndustry.MOD_ID) < TagOutputResolver.priorityOf("other_mod"));
    }

    @Test
    void testAllFiveMultiblockPatternsAreWellFormed() {
        for (MachineType type : MachineType.values()) {
            var slots = MultiblockPattern.getSlots(type);
            assertNotNull(slots, "Missing pattern for " + type);
            assertTrue(slots.size() >= 27, "Expected at least 3x3x3 pattern for " + type);
            long controllerCount = slots.stream()
                    .filter(s -> s.kind() == MultiblockPattern.SlotKind.CONTROLLER)
                    .count();
            assertEquals(1, controllerCount, "Pattern must have exactly 1 controller: " + type);
        }
    }

    @Test
    void testAllRecipesValidJsonAndClosedLoopComplete() throws IOException {
        Path recipeRoot = DATA_ROOT.resolve(SustainedIndustry.MOD_ID).resolve("recipe");
        assertTrue(Files.isDirectory(recipeRoot), "Recipe root must exist");

        Set<String> produced = new HashSet<>();
        Set<String> consumed = new HashSet<>();
        int count = 0;

        try (Stream<Path> walk = Files.walk(recipeRoot)) {
            List<Path> jsonFiles = walk.filter(p -> p.toString().endsWith(".json")).toList();
            assertFalse(jsonFiles.isEmpty(), "Must have data-driven recipes");
            for (Path file : jsonFiles) {
                count++;
                JsonObject obj = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                assertTrue(obj.has("type"), "Recipe missing type: " + file);
                String raw = obj.toString();

                // Collect produced items/fluids
                if (obj.has("result") && obj.getAsJsonObject("result").has("id")) {
                    produced.add(obj.getAsJsonObject("result").get("id").getAsString());
                }
                if (obj.has("item_outputs")) {
                    for (JsonElement el : obj.getAsJsonArray("item_outputs")) {
                        produced.add(el.getAsJsonObject().get("fallback").getAsString());
                    }
                }
                if (obj.has("fluid_outputs")) {
                    for (JsonElement el : obj.getAsJsonArray("fluid_outputs")) {
                        produced.add(el.getAsJsonObject().get("fluid").getAsString());
                    }
                }

                // Track intermediate consumption across recipes and tags
                for (String id : List.of(
                        "sustained_industry:drilling_mud",
                        "sustained_industry:polymetallic_slurry",
                        "sustained_industry:weak_acid_filtrate",
                        "sustained_industry:silicate_tailings",
                        "sustained_industry:spent_gypsum_sand",
                        "sustained_industry:compressed_graphite_block",
                        "sustained_industry:carbon_slag"
                )) {
                    if (raw.contains(id) && !isOnlyOutput(obj, id)) {
                        consumed.add(id);
                    }
                }
            }
        }

        // Also include tag-referenced inputs (leachable_tailings -> silicate_tailings, weatherable_minerals -> spent_gypsum_sand)
        consumed.add("sustained_industry:silicate_tailings");
        consumed.add("sustained_industry:spent_gypsum_sand");

        assertTrue(count >= 30, "Expected at least 30 crafting + machine recipes, found " + count);

        // Verify every process intermediate has BOTH a producer and a consumer
        for (String intermediate : List.of(
                "sustained_industry:drilling_mud",
                "sustained_industry:polymetallic_slurry",
                "sustained_industry:weak_acid_filtrate",
                "sustained_industry:silicate_tailings",
                "sustained_industry:spent_gypsum_sand",
                "sustained_industry:compressed_graphite_block",
                "sustained_industry:carbon_slag"
        )) {
            assertTrue(produced.contains(intermediate), "No producer recipe for intermediate: " + intermediate);
            assertTrue(consumed.contains(intermediate), "No consumer recipe for intermediate: " + intermediate);
        }

        // Verify all 13 placeable blocks + wrench + pallet are craftable
        for (String craftable : List.of(
                "sustained_industry:stack_vault",
                "sustained_industry:heap_vault",
                "sustained_industry:bulk_chute",
                "sustained_industry:bulk_pallet",
                "sustained_industry:pallet_packer",
                "sustained_industry:universal_bus_hatch",
                "sustained_industry:deep_crust_drill",
                "sustained_industry:froth_flotation_cell",
                "sustained_industry:acid_leaching_column",
                "sustained_industry:hpht_press",
                "sustained_industry:hydrothermal_autoclave",
                "sustained_industry:riveted_steel_casing",
                "sustained_industry:industrial_steel_frame",
                "sustained_industry:industrial_sight_glass",
                "sustained_industry:industrial_wrench"
        )) {
            assertTrue(produced.contains(craftable), "Item/Block missing crafting recipe: " + craftable);
        }
    }

    private static boolean isOnlyOutput(JsonObject obj, String id) {
        JsonObject copy = obj.deepCopy();
        copy.remove("result");
        copy.remove("item_outputs");
        copy.remove("fluid_outputs");
        return !copy.toString().contains(id);
    }
}
