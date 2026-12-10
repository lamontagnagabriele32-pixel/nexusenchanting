package com.example.customenchants.block;

import com.example.customenchants.block.entity.ModBlockEntities;
import com.example.customenchants.block.entity.VoidTableBlockEntity;
import com.example.customenchants.enchantment.ModEnchantmentPool;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import com.mojang.serialization.MapCodec;

public class VoidEnchantingTableBlock extends CustomEnchantingTableBlock {

    public static final String TITLE_KEY = "container.void_enchanting_table";

    public VoidEnchantingTableBlock(Properties properties) {
        this(TITLE_KEY, properties);
    }

    public VoidEnchantingTableBlock(String titleKey, Properties properties) {
        super(ModEnchantmentPool.VOID, titleKey, properties);
    }

    @Override
    protected MapCodec<? extends VoidEnchantingTableBlock> codec() {
        return simpleCodec(VoidEnchantingTableBlock::new);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VoidTableBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? createTickerHelper(type, ModBlockEntities.VOID_TABLE.get(), VoidTableBlockEntity::tick) : null;
    }
}
