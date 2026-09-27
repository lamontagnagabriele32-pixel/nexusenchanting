package com.example.customenchants.block;

import com.example.customenchants.menu.RestrictedEnchantingMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * A specialized enchanting table. No block entity needed (mirrors vanilla's own
 * EnchantingTableBlock - the item+lapis inventory lives inside the menu, not the block).
 * Each instance is tied to one enchantment pool index (see ModEnchantmentPool) - that's the only
 * thing that makes e.g. the Nether table different from the main one under the hood.
 */
public class CustomEnchantingTableBlock extends Block {

    private final int poolIndex;
    private final String titleKey;

    public CustomEnchantingTableBlock(int poolIndex, String titleKey, Properties properties) {
        super(properties);
        this.poolIndex = poolIndex;
        this.titleKey = titleKey;
    }

    public int getPoolIndex() {
        return poolIndex;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (player instanceof FakePlayer) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            player.openMenu(new SimpleMenuProvider(
                    (containerId, inventory, p) -> new RestrictedEnchantingMenu(containerId, inventory,
                            net.minecraft.world.inventory.ContainerLevelAccess.create(level, pos), poolIndex),
                    Component.translatable(titleKey)
            ), buffer -> buffer.writeVarInt(poolIndex));
        }
        return InteractionResult.SUCCESS;
    }
}
