package com.example.customenchants.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class NexusTableBlockEntity extends BlockEntity {

    public float time;

    public static void tick(Level level, BlockPos pos, BlockState state, NexusTableBlockEntity blockEntity) {
        blockEntity.time += 1.0F;
    }

    public NexusTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NEXUS_TABLE.get(), pos, state);
    }
}