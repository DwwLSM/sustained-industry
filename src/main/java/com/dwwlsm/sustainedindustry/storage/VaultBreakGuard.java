package com.dwwlsm.sustainedindustry.storage;

import com.dwwlsm.sustainedindustry.api.VaultContentsData;
import com.dwwlsm.sustainedindustry.block.HeapVaultBlock;
import com.dwwlsm.sustainedindustry.block.StackVaultBlock;
import com.dwwlsm.sustainedindustry.blockentity.AbstractVaultBlockEntity;
import com.dwwlsm.sustainedindustry.blockentity.HeapVaultBlockEntity;
import com.dwwlsm.sustainedindustry.blockentity.StackVaultBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Purpose:
 *   Server-side Anti-Book-Ban guard intercepting {@link BlockEvent.BreakEvent} on Stack Vaults and
 *   Heap Vaults BEFORE block removal. If breaking the block would require boxing remaining items
 *   into a {@link VaultContentsData} component whose serialized byte length exceeds
 *   {@link VaultContentsData#MAX_SERIALIZED_BYTES}, cancels the break cleanly and notifies the
 *   player to drain part of the inventory first.
 *
 * Invariants:
 *   - Read-only pre-break check: never mutates vault storage when evaluating or canceling a break.
 *   - Creative-mode breaks bypass boxing checks since Creative mode does not drop block items.
 *
 * Boundaries:
 *   - Registered on {@code NeoForge.EVENT_BUS} during mod initialization.
 *
 * Side Effects:
 *   - May cancel {@link BlockEvent.BreakEvent} and send a red diagnostic message to the player.
 */
public final class VaultBreakGuard {

    private VaultBreakGuard() {
    }

    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof Level level) || level.isClientSide) {
            return;
        }
        Player player = event.getPlayer();
        if (player == null || player.isCreative()) {
            return;
        }
        Block block = event.getState().getBlock();
        Class<? extends AbstractVaultBlockEntity> vaultClass;
        if (block instanceof StackVaultBlock) {
            vaultClass = StackVaultBlockEntity.class;
        } else if (block instanceof HeapVaultBlock) {
            vaultClass = HeapVaultBlockEntity.class;
        } else {
            return;
        }

        BlockPos pos = event.getPos();
        VaultContentsData simulatedDrop = VaultMultiblockHelper.simulateBreakLeftover(level, pos, vaultClass);
        if (simulatedDrop == null || simulatedDrop.isEmpty()) {
            return;
        }

        int bytes = simulatedDrop.measureSerializedBytes(level.registryAccess());
        if (bytes > VaultContentsData.MAX_SERIALIZED_BYTES) {
            event.setCanceled(true);
            player.displayClientMessage(
                    Component.translatable(
                            "message.sustained_industry.vault.break_blocked_too_large",
                            bytes,
                            VaultContentsData.MAX_SERIALIZED_BYTES
                    ).withStyle(ChatFormatting.RED),
                    false
            );
        }
    }
}
