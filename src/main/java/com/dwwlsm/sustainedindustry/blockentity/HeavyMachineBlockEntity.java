package com.dwwlsm.sustainedindustry.blockentity;

import com.dwwlsm.sustainedindustry.SustainedConfig;
import com.dwwlsm.sustainedindustry.api.IBulkItemHandler;
import com.dwwlsm.sustainedindustry.api.ItemKey;
import com.dwwlsm.sustainedindustry.block.HeavyMachineBlock;
import com.dwwlsm.sustainedindustry.block.SightGlassBlock;
import com.dwwlsm.sustainedindustry.compat.create.CreateCompat;
import com.dwwlsm.sustainedindustry.multiblock.MachineType;
import com.dwwlsm.sustainedindustry.multiblock.MultiblockPattern;
import com.dwwlsm.sustainedindustry.multiblock.MultiblockValidationResult;
import com.dwwlsm.sustainedindustry.recipe.ChanceOutput;
import com.dwwlsm.sustainedindustry.recipe.IndustrialMachineRecipe;
import com.dwwlsm.sustainedindustry.registry.ModBlockEntities;
import com.dwwlsm.sustainedindustry.registry.ModRecipes;
import com.dwwlsm.sustainedindustry.storage.HeapVaultStorage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Purpose:
 *   Unified server-side multiblock controller BlockEntity driving all five Sustained Industry
 *   heavy machines. Manages periodic structure validation, Universal Bus Hatch binding,
 *   Industrial Sight Glass coarse level indicators (0..4), dual fluid input tanks, bulk item
 *   input/output buffers, FE + optional Create SU power consumption, and data-driven recipes.
 *
 * Invariants:
 *   - Machine executes recipes ONLY while {@code formed == true}.
 *   - Sight glass BlockStates update exclusively when {@code fillLevel (0..4)} changes.
 *   - All inputs are verified before consumption; probabilistic yields strictly follow
 *     {@link SustainedConfig#yieldMultiplier()}.
 *
 * Boundaries:
 *   - Exposes unified {@link IBulkItemHandler}, 2-slot {@link IItemHandler}, 3-tank
 *     {@link IFluidHandler}, and {@link IEnergyStorage} both directly and via bound Bus Hatches.
 *
 * Side Effects:
 *   - Binds/unbinds {@link UniversalBusHatchBlockEntity} members, updates sight glass & active
 *     BlockStates, and spawns diagnostic particles on missing blocks during player checks.
 */
public final class HeavyMachineBlockEntity extends BlockEntity {

    private static final int VALIDATION_INTERVAL_TICKS = 40;
    private static final long ITEM_BUFFER_CAPACITY = 8192L;

    private final MachineType machineType;
    private final HeapVaultStorage inputItems;
    private final HeapVaultStorage outputItems;
    private final FluidTank inputFluid0;
    private final FluidTank inputFluid1;
    private final FluidTank outputFluid;
    private final EnergyStorage energy;

    private boolean formed = false;
    private int validationCooldown = 0;
    private int progressTicks = 0;
    private int activeRecipeDuration = 1;
    private int lastSightFillLevel = -1;

    private final List<BlockPos> boundBusHatches = new ArrayList<>();
    private final List<BlockPos> boundSightGlasses = new ArrayList<>();

    private final IBulkItemHandler unifiedBulkHandler = new IBulkItemHandler() {
        @Override
        public long stateVersion() {
            return inputItems.stateVersion() + outputItems.stateVersion();
        }

        @Override
        public long capacity() {
            return inputItems.capacity();
        }

        @Override
        public long totalCount() {
            return outputItems.totalCount();
        }

        @Override
        public long insertBulk(ItemKey key, long amount, boolean simulate) {
            return inputItems.insertBulk(key, amount, simulate);
        }

        @Override
        public long extractBulk(ItemKey key, long amount, boolean simulate) {
            return outputItems.extractBulk(key, amount, simulate);
        }

        @Override
        public @Nullable ItemKey peekDefault() {
            return outputItems.peekDefault();
        }

        @Override
        public long getCount(ItemKey key) {
            return outputItems.getCount(key);
        }
    };

    private final IItemHandler unifiedItemHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            if (slot != 0) {
                return ItemStack.EMPTY;
            }
            ItemKey key = outputItems.peekDefault();
            if (key == null) {
                return ItemStack.EMPTY;
            }
            long avail = outputItems.getCount(key);
            return key.toStack((int) Math.min(avail, key.getMaxStackSize()));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || ItemKey.isContainerBomb(stack)) {
                return stack;
            }
            ItemKey key = ItemKey.of(stack);
            long inserted = inputItems.insertBulk(key, stack.getCount(), simulate);
            if (inserted <= 0L) {
                return stack;
            }
            return inserted >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount((int) (stack.getCount() - inserted));
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 0 || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemKey key = outputItems.peekDefault();
            if (key == null) {
                return ItemStack.EMPTY;
            }
            long taken = outputItems.extractBulk(key, Math.min(amount, key.getMaxStackSize()), simulate);
            return taken > 0L ? key.toStack((int) taken) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return !stack.isEmpty() && !ItemKey.isContainerBomb(stack);
        }
    };

    private final IFluidHandler unifiedFluidHandler = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 3;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return switch (tank) {
                case 0 -> inputFluid0.getFluid();
                case 1 -> inputFluid1.getFluid();
                case 2 -> outputFluid.getFluid();
                default -> FluidStack.EMPTY;
            };
        }

        @Override
        public int getTankCapacity(int tank) {
            return switch (tank) {
                case 0 -> inputFluid0.getCapacity();
                case 1 -> inputFluid1.getCapacity();
                case 2 -> outputFluid.getCapacity();
                default -> 0;
            };
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return tank == 0 || tank == 1;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) {
                return 0;
            }
            // Prefer tank already holding the same fluid
            if (!inputFluid0.isEmpty() && FluidStack.isSameFluidSameComponents(inputFluid0.getFluid(), resource)) {
                return inputFluid0.fill(resource, action);
            }
            if (!inputFluid1.isEmpty() && FluidStack.isSameFluidSameComponents(inputFluid1.getFluid(), resource)) {
                return inputFluid1.fill(resource, action);
            }
            if (inputFluid0.isEmpty()) {
                return inputFluid0.fill(resource, action);
            }
            if (inputFluid1.isEmpty()) {
                return inputFluid1.fill(resource, action);
            }
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return outputFluid.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return outputFluid.drain(maxDrain, action);
        }
    };

    public HeavyMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HEAVY_MACHINE.get(), pos, state);
        this.machineType = state.getBlock() instanceof HeavyMachineBlock hmb
                ? hmb.getMachineType()
                : MachineType.DEEP_CRUST_DRILL;
        this.inputItems = new HeapVaultStorage(ITEM_BUFFER_CAPACITY, 128, this::setChanged);
        this.outputItems = new HeapVaultStorage(ITEM_BUFFER_CAPACITY, 128, this::setChanged);
        int tankCap = machineType.fluidCapacityMb();
        this.inputFluid0 = new FluidTank(tankCap) {
            @Override
            protected void onContentsChanged() {
                setChanged();
            }
        };
        this.inputFluid1 = new FluidTank(tankCap) {
            @Override
            protected void onContentsChanged() {
                setChanged();
            }
        };
        this.outputFluid = new FluidTank(tankCap) {
            @Override
            protected void onContentsChanged() {
                setChanged();
            }
        };
        this.energy = new EnergyStorage(machineType.energyCapacity(), Math.max(2000, machineType.nominalFePerTick() * 4), 0);
    }

    public MachineType getMachineType() {
        return machineType;
    }

    public boolean isFormed() {
        return formed;
    }

    public IBulkItemHandler getBulkItemHandler() {
        return unifiedBulkHandler;
    }

    public IBulkItemHandler getOutputBulkBuffer() {
        return outputItems;
    }

    public IItemHandler getItemHandler() {
        return unifiedItemHandler;
    }

    public IFluidHandler getFluidHandler() {
        return unifiedFluidHandler;
    }

    public IFluidHandler getOutputFluidTank() {
        return outputFluid;
    }

    public IEnergyStorage getEnergyStorage() {
        return energy;
    }

    public int getTotalFluidStored() {
        return inputFluid0.getFluidAmount() + inputFluid1.getFluidAmount() + outputFluid.getFluidAmount();
    }

    public long getTotalBulkItemsStored() {
        return inputItems.totalCount() + outputItems.totalCount();
    }

    /**
     * Allows soft-dependency bridges (e.g., Mekanism Chemical Sulfuric Acid) to inject equivalent fluid.
     */
    public int injectCompatFluid(FluidStack stack, IFluidHandler.FluidAction action) {
        return unifiedFluidHandler.fill(stack, action);
    }

    public MultiblockValidationResult revalidateStructure() {
        if (level == null) {
            return MultiblockValidationResult.invalid(worldPosition, Component.literal("Unloaded"));
        }
        var facing = getBlockState().getValue(HeavyMachineBlock.FACING);
        MultiblockValidationResult result = MultiblockPattern.validate(level, worldPosition, facing, machineType);
        if (result.formed()) {
            this.formed = true;
            rebindMembers(result.busHatches(), result.sightGlasses());
        } else {
            if (this.formed) {
                unbindAllMembers();
            }
            this.formed = false;
            this.progressTicks = 0;
        }
        return result;
    }

    public void validateAndReport(Player player) {
        MultiblockValidationResult result = revalidateStructure();
        if (result.formed()) {
            int pct = activeRecipeDuration > 0 ? Math.min(100, (progressTicks * 100) / activeRecipeDuration) : 0;
            player.displayClientMessage(
                    Component.translatable(
                            "message.sustained_industry.multiblock.formed",
                            getBlockState().getBlock().getName(),
                            energy.getEnergyStored(),
                            energy.getMaxEnergyStored(),
                            pct,
                            boundBusHatches.size()
                    ).withStyle(ChatFormatting.GREEN),
                    false
            );
            if (machineType == MachineType.DEEP_CRUST_DRILL
                    && level != null
                    && level.dimension() != Level.NETHER
                    && worldPosition.getY() > 16) {
                player.displayClientMessage(
                        Component.translatable("message.sustained_industry.multiblock.depth_hint").withStyle(ChatFormatting.GOLD),
                        false
                );
            }
        } else if (result.missingPos() != null && result.expectedBlockName() != null) {
            BlockPos mp = result.missingPos();
            player.displayClientMessage(
                    Component.translatable(
                            "message.sustained_industry.multiblock.missing",
                            mp.getX(), mp.getY(), mp.getZ(),
                            result.expectedBlockName()
                    ).withStyle(ChatFormatting.RED),
                    false
            );
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(
                        ParticleTypes.FLAME,
                        mp.getX() + 0.5, mp.getY() + 0.5, mp.getZ() + 0.5,
                        16, 0.25, 0.25, 0.25, 0.01
                );
                serverLevel.sendParticles(
                        ParticleTypes.END_ROD,
                        mp.getX() + 0.5, mp.getY() + 0.5, mp.getZ() + 0.5,
                        8, 0.15, 0.15, 0.15, 0.02
                );
            }
        }
    }

    private void rebindMembers(List<BlockPos> newBuses, List<BlockPos> newSightGlasses) {
        unbindAllMembers();
        if (level == null) {
            return;
        }
        for (BlockPos busPos : newBuses) {
            if (level.isLoaded(busPos) && level.getBlockEntity(busPos) instanceof UniversalBusHatchBlockEntity bus) {
                bus.bindToController(worldPosition);
                boundBusHatches.add(busPos);
            }
        }
        boundSightGlasses.addAll(newSightGlasses);
    }

    private void unbindAllMembers() {
        if (level != null) {
            for (BlockPos busPos : boundBusHatches) {
                if (level.isLoaded(busPos) && level.getBlockEntity(busPos) instanceof UniversalBusHatchBlockEntity bus) {
                    bus.bindToController(null);
                }
            }
            for (BlockPos sgPos : boundSightGlasses) {
                if (level.isLoaded(sgPos)) {
                    BlockState st = level.getBlockState(sgPos);
                    if (st.getBlock() instanceof SightGlassBlock && st.getValue(SightGlassBlock.FILL_LEVEL) != 0) {
                        level.setBlock(sgPos, st.setValue(SightGlassBlock.FILL_LEVEL, 0), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        boundBusHatches.clear();
        boundSightGlasses.clear();
        lastSightFillLevel = -1;
    }

    public void onControllerRemoved() {
        unbindAllMembers();
        if (level == null || level.isClientSide) {
            return;
        }
        dropBuffer(inputItems);
        dropBuffer(outputItems);
    }

    private void dropBuffer(HeapVaultStorage buf) {
        for (HeapVaultStorage.StoredEntry e : buf.drainAll()) {
            long rem = Math.min(e.count(), e.key().getMaxStackSize() * 16L);
            int max = e.key().getMaxStackSize();
            while (rem > 0L) {
                int c = (int) Math.min(rem, max);
                Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                        e.key().toStack(c));
                rem -= c;
            }
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HeavyMachineBlockEntity machine) {
        if (level.isClientSide) {
            return;
        }
        machine.validationCooldown--;
        if (machine.validationCooldown <= 0) {
            machine.validationCooldown = VALIDATION_INTERVAL_TICKS;
            machine.revalidateStructure();
        }
        if (!machine.formed) {
            machine.setActiveState(level, pos, state, false);
            return;
        }

        // Strict depth gate only when player explicitly disabled relaxed default mode
        if (machine.machineType == MachineType.DEEP_CRUST_DRILL
                && !SustainedConfig.isStrictModeDisabledByDefault()
                && level.dimension() != Level.NETHER
                && pos.getY() > 16) {
            machine.setActiveState(level, pos, state, false);
            return;
        }

        // Pull soft Create kinetic power conversion if Create is installed & adjacent
        CreateCompat.tryHarvestStressEnergy(level, pos, machine.energy);

        IndustrialMachineRecipe recipe = machine.findMatchingRecipe(level);
        if (recipe == null || !machine.hasOutputRoom(recipe)) {
            machine.progressTicks = 0;
            machine.setActiveState(level, pos, state, false);
            machine.updateSightGlasses(0);
            return;
        }

        int feCost = Math.max(0, (int) Math.round(recipe.energyPerTick() * SustainedConfig.energyMultiplier()));
        if (feCost > 0 && machine.energy.getEnergyStored() < feCost) {
            machine.setActiveState(level, pos, state, false);
            return;
        }

        if (feCost > 0) {
            machine.energy.extractEnergy(feCost, false);
        }
        machine.activeRecipeDuration = recipe.durationTicks();
        machine.progressTicks++;
        machine.setActiveState(level, pos, state, true);

        int visualLevel = Math.min(4, Math.max(1, (machine.progressTicks * 4) / Math.max(1, recipe.durationTicks())));
        machine.updateSightGlasses(visualLevel);

        if (machine.progressTicks >= recipe.durationTicks()) {
            machine.progressTicks = 0;
            machine.completeRecipe(level, recipe);
        }
        machine.setChanged();
    }

    private void setActiveState(Level level, BlockPos pos, BlockState state, boolean active) {
        if (state.getValue(HeavyMachineBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(HeavyMachineBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    private void updateSightGlasses(int fillLevel) {
        if (fillLevel == lastSightFillLevel || level == null) {
            return;
        }
        lastSightFillLevel = fillLevel;
        for (BlockPos sgPos : boundSightGlasses) {
            if (level.isLoaded(sgPos)) {
                BlockState st = level.getBlockState(sgPos);
                if (st.getBlock() instanceof SightGlassBlock && st.getValue(SightGlassBlock.FILL_LEVEL) != fillLevel) {
                    level.setBlock(sgPos, st.setValue(SightGlassBlock.FILL_LEVEL, fillLevel), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    @Nullable
    private IndustrialMachineRecipe findMatchingRecipe(Level level) {
        var recipes = level.getRecipeManager().getAllRecipesFor(ModRecipes.typeFor(machineType));
        for (RecipeHolder<IndustrialMachineRecipe> holder : recipes) {
            IndustrialMachineRecipe r = holder.value();
            if (matchesInputs(r)) {
                return r;
            }
        }
        return null;
    }

    private boolean matchesInputs(IndustrialMachineRecipe recipe) {
        // Check item ingredients against inputItems HeapVaultStorage
        for (IndustrialMachineRecipe.CountedIngredient ci : recipe.itemInputs()) {
            long matched = 0L;
            for (HeapVaultStorage.StoredEntry e : inputItems.snapshotEntries()) {
                if (ci.ingredient().test(e.key().toStack(1))) {
                    matched += e.count();
                    if (matched >= ci.count()) {
                        break;
                    }
                }
            }
            if (matched < ci.count()) {
                return false;
            }
        }
        // Check fluid inputs against inputFluid0 & inputFluid1
        boolean tank0Reserved = false;
        boolean tank1Reserved = false;
        for (IndustrialMachineRecipe.FluidInput fi : recipe.fluidInputs()) {
            if (!tank0Reserved && fi.matches(inputFluid0.getFluid())) {
                tank0Reserved = true;
            } else if (!tank1Reserved && fi.matches(inputFluid1.getFluid())) {
                tank1Reserved = true;
            } else {
                return false;
            }
        }
        return true;
    }

    private boolean hasOutputRoom(IndustrialMachineRecipe recipe) {
        long estimatedItems = 0L;
        for (ChanceOutput co : recipe.itemOutputs()) {
            estimatedItems += Math.max(1L, Math.round(co.count() * SustainedConfig.yieldMultiplier()));
        }
        if ((outputItems.capacity() - outputItems.totalCount()) < estimatedItems) {
            return false;
        }
        for (IndustrialMachineRecipe.FluidOutput fo : recipe.fluidOutputs()) {
            FluidStack out = fo.toFluidStack();
            if (!out.isEmpty() && outputFluid.fill(out, IFluidHandler.FluidAction.SIMULATE) < out.getAmount()) {
                return false;
            }
        }
        return true;
    }

    private void completeRecipe(Level level, IndustrialMachineRecipe recipe) {
        // 1. Consume item inputs
        for (IndustrialMachineRecipe.CountedIngredient ci : recipe.itemInputs()) {
            long remaining = ci.count();
            for (HeapVaultStorage.StoredEntry e : inputItems.snapshotEntries()) {
                if (remaining <= 0L) {
                    break;
                }
                if (ci.ingredient().test(e.key().toStack(1))) {
                    long taken = inputItems.extractBulk(e.key(), remaining, false);
                    remaining -= taken;
                }
            }
        }

        // 2. Consume fluid inputs
        boolean tank0Used = false;
        boolean tank1Used = false;
        for (IndustrialMachineRecipe.FluidInput fi : recipe.fluidInputs()) {
            if (!tank0Used && fi.matches(inputFluid0.getFluid())) {
                inputFluid0.drain(fi.amount(), IFluidHandler.FluidAction.EXECUTE);
                tank0Used = true;
            } else if (!tank1Used && fi.matches(inputFluid1.getFluid())) {
                inputFluid1.drain(fi.amount(), IFluidHandler.FluidAction.EXECUTE);
                tank1Used = true;
            }
        }

        // 3. Emit item outputs with yieldMultiplier & optional depth/Nether modifier
        boolean inNether = level.dimension() == Level.NETHER;
        double depthScale = 1.0D;
        if (machineType == MachineType.DEEP_CRUST_DRILL && !inNether && worldPosition.getY() > 16) {
            depthScale = 0.75D;
        }
        double yieldScale = SustainedConfig.yieldMultiplier() * depthScale;

        for (ChanceOutput co : recipe.itemOutputs()) {
            if (co.netherOnly() && !inNether) {
                continue;
            }
            double expected = co.count() * co.chance() * yieldScale;
            long guaranteed = (long) Math.floor(expected);
            double frac = expected - guaranteed;
            if (frac > 0.0D && level.random.nextDouble() < frac) {
                guaranteed++;
            }
            if (guaranteed > 0L) {
                Item resolved = co.resolveItem();
                outputItems.insertBulk(ItemKey.of(resolved), guaranteed, false);
            }
        }

        // 4. Emit fluid outputs
        for (IndustrialMachineRecipe.FluidOutput fo : recipe.fluidOutputs()) {
            FluidStack out = fo.toFluidStack();
            if (!out.isEmpty()) {
                outputFluid.fill(out, IFluidHandler.FluidAction.EXECUTE);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("InputItems", inputItems.save(registries));
        tag.put("OutputItems", outputItems.save(registries));
        tag.put("InputFluid0", inputFluid0.writeToNBT(registries, new CompoundTag()));
        tag.put("InputFluid1", inputFluid1.writeToNBT(registries, new CompoundTag()));
        tag.put("OutputFluid", outputFluid.writeToNBT(registries, new CompoundTag()));
        tag.putInt("Energy", energy.getEnergyStored());
        tag.putInt("Progress", progressTicks);
        tag.putBoolean("Formed", formed);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("InputItems")) {
            inputItems.load(tag.getCompound("InputItems"), registries);
        }
        if (tag.contains("OutputItems")) {
            outputItems.load(tag.getCompound("OutputItems"), registries);
        }
        if (tag.contains("InputFluid0")) {
            inputFluid0.readFromNBT(registries, tag.getCompound("InputFluid0"));
        }
        if (tag.contains("InputFluid1")) {
            inputFluid1.readFromNBT(registries, tag.getCompound("InputFluid1"));
        }
        if (tag.contains("OutputFluid")) {
            outputFluid.readFromNBT(registries, tag.getCompound("OutputFluid"));
        }
        int storedFe = tag.getInt("Energy");
        if (storedFe > 0) {
            energy.receiveEnergy(storedFe, false);
        }
        progressTicks = tag.getInt("Progress");
        formed = tag.getBoolean("Formed");
    }
}
