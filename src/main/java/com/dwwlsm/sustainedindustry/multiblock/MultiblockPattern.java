package com.dwwlsm.sustainedindustry.multiblock;

import com.dwwlsm.sustainedindustry.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Purpose:
 *   Declarative 3×3×H multiblock pattern registry and validator for all five Sustained Industry
 *   heavy machines. Supports arbitrary horizontal controller facing, automatic Universal Bus Hatch
 *   substitution on casing walls, Industrial Sight Glass discovery, and pinpoint missing-block
 *   diagnostics for players.
 *
 * Invariants:
 *   - Controller always sits at local coordinate {@code (right=0, up=0, back=0)}.
 *   - Any {@link SlotKind#CASING_OR_BUS} slot accepts either {@code riveted_steel_casing} or
 *     {@code universal_bus_hatch}.
 *   - Validation stops at the first missing block in deterministic bottom-to-top order, guaranteeing
 *     clear, repeatable guidance while building.
 *
 * Boundaries:
 *   - Read-only world queries; strictly respects {@link Level#isLoaded(BlockPos)}.
 *
 * Side Effects:
 *   - None.
 */
public final class MultiblockPattern {

    public enum SlotKind {
        CONTROLLER,
        CASING_OR_BUS,
        STEEL_FRAME,
        SIGHT_GLASS,
        OPEN_AIR
    }

    public record SlotExpectation(int right, int up, int back, SlotKind kind) {
    }

    private static final Map<MachineType, List<SlotExpectation>> PATTERNS = new EnumMap<>(MachineType.class);

    static {
        PATTERNS.put(MachineType.DEEP_CRUST_DRILL, buildDeepCrustDrill());
        PATTERNS.put(MachineType.FROTH_FLOTATION_CELL, buildFrothFlotationCell());
        PATTERNS.put(MachineType.ACID_LEACHING_COLUMN, buildAcidLeachingColumn());
        PATTERNS.put(MachineType.HPHT_PRESS, buildHphtPress());
        PATTERNS.put(MachineType.HYDROTHERMAL_AUTOCLAVE, buildHydrothermalAutoclave());
    }

    private MultiblockPattern() {
    }

    public static List<SlotExpectation> getSlots(MachineType type) {
        return PATTERNS.get(type);
    }

    /**
     * Converts a local pattern coordinate {@code (right, up, back)} into a world {@link BlockPos}
     * given the controller position and the direction the controller's front face points toward.
     */
    public static BlockPos toWorldPos(BlockPos controllerPos, Direction frontFacing, int right, int up, int back) {
        Direction backDir = frontFacing.getOpposite();
        Direction rightDir = frontFacing.getCounterClockWise();
        return controllerPos
                .relative(rightDir, right)
                .relative(backDir, back)
                .above(up);
    }

    public static MultiblockValidationResult validate(Level level, BlockPos controllerPos, Direction frontFacing, MachineType type) {
        List<SlotExpectation> slots = PATTERNS.get(type);
        List<BlockPos> busHatches = new ArrayList<>();
        List<BlockPos> sightGlasses = new ArrayList<>();

        for (SlotExpectation slot : slots) {
            if (slot.kind == SlotKind.CONTROLLER) {
                continue;
            }
            BlockPos worldPos = toWorldPos(controllerPos, frontFacing, slot.right, slot.up, slot.back);
            if (!level.isLoaded(worldPos)) {
                return MultiblockValidationResult.invalid(worldPos, expectedName(slot.kind));
            }
            BlockState state = level.getBlockState(worldPos);
            switch (slot.kind) {
                case CASING_OR_BUS -> {
                    if (state.is(ModBlocks.UNIVERSAL_BUS_HATCH.get())) {
                        busHatches.add(worldPos);
                    } else if (!state.is(ModBlocks.RIVETED_STEEL_CASING.get())) {
                        return MultiblockValidationResult.invalid(worldPos, expectedName(slot.kind));
                    }
                }
                case STEEL_FRAME -> {
                    if (!state.is(ModBlocks.INDUSTRIAL_STEEL_FRAME.get())) {
                        return MultiblockValidationResult.invalid(worldPos, expectedName(slot.kind));
                    }
                }
                case SIGHT_GLASS -> {
                    if (state.is(ModBlocks.INDUSTRIAL_SIGHT_GLASS.get())) {
                        sightGlasses.add(worldPos);
                    } else {
                        return MultiblockValidationResult.invalid(worldPos, expectedName(slot.kind));
                    }
                }
                case OPEN_AIR -> {
                    // Accepts air or fluids inside open chambers to remain builder-friendly
                    if (!state.isAir() && state.getFluidState().isEmpty()) {
                        return MultiblockValidationResult.invalid(worldPos, expectedName(slot.kind));
                    }
                }
                default -> {
                }
            }
        }
        return MultiblockValidationResult.valid(busHatches, sightGlasses);
    }

    private static Component expectedName(SlotKind kind) {
        return switch (kind) {
            case CASING_OR_BUS -> ModBlocks.RIVETED_STEEL_CASING.get().getName();
            case STEEL_FRAME -> ModBlocks.INDUSTRIAL_STEEL_FRAME.get().getName();
            case SIGHT_GLASS -> ModBlocks.INDUSTRIAL_SIGHT_GLASS.get().getName();
            case OPEN_AIR -> Component.literal("Air");
            case CONTROLLER -> Component.literal("Controller");
        };
    }

    // 1. Deep Crust Drill: 3x3x7
    private static List<SlotExpectation> buildDeepCrustDrill() {
        List<SlotExpectation> s = new ArrayList<>();
        // Layer 0 & 1: 3x3 solid base and collar (controller at 0,0,0)
        for (int y = 0; y <= 1; y++) {
            for (int r = -1; r <= 1; r++) {
                for (int b = 0; b <= 2; b++) {
                    if (y == 0 && r == 0 && b == 0) {
                        s.add(new SlotExpectation(r, y, b, SlotKind.CONTROLLER));
                    } else {
                        s.add(new SlotExpectation(r, y, b, SlotKind.CASING_OR_BUS));
                    }
                }
            }
        }
        // Layers 2..5: 4 corner steel frame columns + central drill stem
        for (int y = 2; y <= 5; y++) {
            for (int r = -1; r <= 1; r++) {
                for (int b = 0; b <= 2; b++) {
                    boolean corner = (r != 0 && b != 1);
                    boolean center = (r == 0 && b == 1);
                    if (corner || center) {
                        s.add(new SlotExpectation(r, y, b, SlotKind.STEEL_FRAME));
                    }
                }
            }
        }
        // Layer 6: 3x3 crown of steel frames with central casing hoist block
        for (int r = -1; r <= 1; r++) {
            for (int b = 0; b <= 2; b++) {
                SlotKind k = (r == 0 && b == 1) ? SlotKind.CASING_OR_BUS : SlotKind.STEEL_FRAME;
                s.add(new SlotExpectation(r, 6, b, k));
            }
        }
        return List.copyOf(s);
    }

    // 2. Froth Flotation Cell: 3x3x3
    private static List<SlotExpectation> buildFrothFlotationCell() {
        List<SlotExpectation> s = new ArrayList<>();
        // Layer 0: 3x3 base
        for (int r = -1; r <= 1; r++) {
            for (int b = 0; b <= 2; b++) {
                s.add(new SlotExpectation(r, 0, b, (r == 0 && b == 0) ? SlotKind.CONTROLLER : SlotKind.CASING_OR_BUS));
            }
        }
        // Layer 1: corners casing/bus, 4 mid-walls sight glass, center open chamber
        for (int r = -1; r <= 1; r++) {
            for (int b = 0; b <= 2; b++) {
                if (r == 0 && b == 1) {
                    s.add(new SlotExpectation(r, 1, b, SlotKind.OPEN_AIR));
                } else if (r == 0 || b == 1) {
                    s.add(new SlotExpectation(r, 1, b, SlotKind.SIGHT_GLASS));
                } else {
                    s.add(new SlotExpectation(r, 1, b, SlotKind.CASING_OR_BUS));
                }
            }
        }
        // Layer 2: 3x3 top cap
        for (int r = -1; r <= 1; r++) {
            for (int b = 0; b <= 2; b++) {
                s.add(new SlotExpectation(r, 2, b, SlotKind.CASING_OR_BUS));
            }
        }
        return List.copyOf(s);
    }

    // 3. Acid Leaching Column: 3x3x6
    private static List<SlotExpectation> buildAcidLeachingColumn() {
        List<SlotExpectation> s = new ArrayList<>();
        // Layer 0: 3x3 base
        for (int r = -1; r <= 1; r++) {
            for (int b = 0; b <= 2; b++) {
                s.add(new SlotExpectation(r, 0, b, (r == 0 && b == 0) ? SlotKind.CONTROLLER : SlotKind.CASING_OR_BUS));
            }
        }
        // Layers 1..4: corners casing/bus, 4 mid-walls sight glass, center hollow
        for (int y = 1; y <= 4; y++) {
            for (int r = -1; r <= 1; r++) {
                for (int b = 0; b <= 2; b++) {
                    if (r == 0 && b == 1) {
                        s.add(new SlotExpectation(r, y, b, SlotKind.OPEN_AIR));
                    } else if (r == 0 || b == 1) {
                        s.add(new SlotExpectation(r, y, b, SlotKind.SIGHT_GLASS));
                    } else {
                        s.add(new SlotExpectation(r, y, b, SlotKind.CASING_OR_BUS));
                    }
                }
            }
        }
        // Layer 5: 3x3 roof
        for (int r = -1; r <= 1; r++) {
            for (int b = 0; b <= 2; b++) {
                s.add(new SlotExpectation(r, 5, b, SlotKind.CASING_OR_BUS));
            }
        }
        return List.copyOf(s);
    }

    // 4. HPHT Diamond Press: 3x3x4
    private static List<SlotExpectation> buildHphtPress() {
        List<SlotExpectation> s = new ArrayList<>();
        // Layer 0: 3x3 anvil base
        for (int r = -1; r <= 1; r++) {
            for (int b = 0; b <= 2; b++) {
                s.add(new SlotExpectation(r, 0, b, (r == 0 && b == 0) ? SlotKind.CONTROLLER : SlotKind.CASING_OR_BUS));
            }
        }
        // Layers 1..2: 4 corner steel frame columns + central anvil core
        for (int y = 1; y <= 2; y++) {
            for (int r = -1; r <= 1; r++) {
                for (int b = 0; b <= 2; b++) {
                    boolean corner = (r != 0 && b != 1);
                    boolean center = (r == 0 && b == 1);
                    if (corner) {
                        s.add(new SlotExpectation(r, y, b, SlotKind.STEEL_FRAME));
                    } else if (center) {
                        s.add(new SlotExpectation(r, y, b, SlotKind.CASING_OR_BUS));
                    }
                }
            }
        }
        // Layer 3: 3x3 heavy crown
        for (int r = -1; r <= 1; r++) {
            for (int b = 0; b <= 2; b++) {
                s.add(new SlotExpectation(r, 3, b, SlotKind.CASING_OR_BUS));
            }
        }
        return List.copyOf(s);
    }

    // 5. Hydrothermal Autoclave: 3x3x3
    private static List<SlotExpectation> buildHydrothermalAutoclave() {
        List<SlotExpectation> s = new ArrayList<>();
        // Layer 0: 3x3 base
        for (int r = -1; r <= 1; r++) {
            for (int b = 0; b <= 2; b++) {
                s.add(new SlotExpectation(r, 0, b, (r == 0 && b == 0) ? SlotKind.CONTROLLER : SlotKind.CASING_OR_BUS));
            }
        }
        // Layer 1: front & left/right mid-walls sight glass, back wall + corners + center core casing/bus
        for (int r = -1; r <= 1; r++) {
            for (int b = 0; b <= 2; b++) {
                boolean isSight = (r == 0 && b == 0) || (b == 1 && r != 0);
                s.add(new SlotExpectation(r, 1, b, isSight ? SlotKind.SIGHT_GLASS : SlotKind.CASING_OR_BUS));
            }
        }
        // Layer 2: 3x3 pressure lid
        for (int r = -1; r <= 1; r++) {
            for (int b = 0; b <= 2; b++) {
                s.add(new SlotExpectation(r, 2, b, SlotKind.CASING_OR_BUS));
            }
        }
        return List.copyOf(s);
    }
}
