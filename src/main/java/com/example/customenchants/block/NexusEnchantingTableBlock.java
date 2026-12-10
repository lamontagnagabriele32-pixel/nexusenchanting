package com.example.customenchants.block;

import com.example.customenchants.block.entity.ModBlockEntities;
import com.example.customenchants.block.entity.NexusTableBlockEntity;
import com.example.customenchants.enchantment.ModEnchantmentPool;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import com.mojang.serialization.MapCodec;

public class NexusEnchantingTableBlock extends CustomEnchantingTableBlock {

    public static final String TITLE_KEY = "container.nexus_enchanting_table";

    public NexusEnchantingTableBlock(Properties properties) {
        this(TITLE_KEY, properties);
    }

    public NexusEnchantingTableBlock(String titleKey, Properties properties) {
        super(ModEnchantmentPool.NEXUS, titleKey, properties);
    }

    @Override
    protected MapCodec<? extends NexusEnchantingTableBlock> codec() {
        return simpleCodec(NexusEnchantingTableBlock::new);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NexusTableBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? createTickerHelper(type, ModBlockEntities.NEXUS_TABLE.get(), NexusTableBlockEntity::tick) : null;
    }
}
