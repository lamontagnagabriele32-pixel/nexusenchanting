package com.example.customenchants.block;

import com.example.customenchants.block.entity.ModBlockEntities;
import com.example.customenchants.block.entity.NetherTableBlockEntity;
import com.example.customenchants.enchantment.ModEnchantmentPool;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import com.mojang.serialization.MapCodec;

public class NetherEnchantingTableBlock extends CustomEnchantingTableBlock {

    public static final String TITLE_KEY = "container.nether_enchanting_table";

    public NetherEnchantingTableBlock(Properties properties) {
        this(TITLE_KEY, properties);
    }

    public NetherEnchantingTableBlock(String titleKey, Properties properties) {
        super(ModEnchantmentPool.NETHER, titleKey, properties);
    }

    @Override
    protected MapCodec<? extends NetherEnchantingTableBlock> codec() {
        return simpleCodec(NetherEnchantingTableBlock::new);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NetherTableBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? createTickerHelper(type, ModBlockEntities.NETHER_TABLE.get(), NetherTableBlockEntity::tick) : null;
    }
}
