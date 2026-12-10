package com.example.customenchants.block;

import com.example.customenchants.block.entity.ModBlockEntities;
import com.example.customenchants.block.entity.OceanTableBlockEntity;
import com.example.customenchants.enchantment.ModEnchantmentPool;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import com.mojang.serialization.MapCodec;

public class OceanEnchantingTableBlock extends CustomEnchantingTableBlock {

    public static final String TITLE_KEY = "container.ocean_enchanting_table";

    public OceanEnchantingTableBlock(Properties properties) {
        this(TITLE_KEY, properties);
    }

    public OceanEnchantingTableBlock(String titleKey, Properties properties) {
        super(ModEnchantmentPool.OCEAN, titleKey, properties);
    }

    @Override
    protected MapCodec<? extends OceanEnchantingTableBlock> codec() {
        return simpleCodec(OceanEnchantingTableBlock::new);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OceanTableBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? createTickerHelper(type, ModBlockEntities.OCEAN_TABLE.get(), OceanTableBlockEntity::tick) : null;
    }
}
