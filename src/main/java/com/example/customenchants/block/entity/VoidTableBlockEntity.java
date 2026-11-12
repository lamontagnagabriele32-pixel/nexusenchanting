package com.example.customenchants.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class VoidTableBlockEntity extends BlockEntity {

    public static final double DETECTION_RANGE = 8.0D;
    public static final float EYE_Y = 1.3F;

    public float idleYaw, prevIdleYaw;
    public float idlePitch, prevIdlePitch;
    public float idleBob, prevIdleBob;
    private float idleBobVel;
    private float idleTargetYaw, idleTargetPitch;
    private int idleTimer = 20;

    public float time;

    public float yaw, prevYaw;
    public float pitch, prevPitch;
    public float awareness, prevAwareness;

    public VoidTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VOID_TABLE.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, VoidTableBlockEntity be) {
        be.time += 1.0F;
        if (!level.isClientSide) return;

        be.prevYaw = be.yaw;
        be.prevPitch = be.pitch;
        be.prevAwareness = be.awareness;
        be.prevIdleYaw = be.idleYaw;
        be.prevIdlePitch = be.idlePitch;
        be.prevIdleBob = be.idleBob;

        be.idleBobVel += -be.idleBob * 0.25F;
        be.idleBobVel *= 0.82F;
        be.idleBob += be.idleBobVel;

        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + EYE_Y;
        double cz = pos.getZ() + 0.5D;

        Player player = level.getNearestPlayer(cx, cy, cz, DETECTION_RANGE, false);

        if (player != null) {
            double dx = player.getX() - cx;
            double dy = player.getEyeY() - cy;
            double dz = player.getZ() - cz;
            double horiz = Math.sqrt(dx * dx + dz * dz);

            float targetYaw = (float) Math.toDegrees(Math.atan2(-dx, -dz));
            float targetPitch = (float) Math.toDegrees(Math.atan2(dy, horiz));
            targetPitch = Mth.clamp(targetPitch, -60.0F, 60.0F);

            be.yaw += Mth.wrapDegrees(targetYaw - be.yaw) * 0.25F;
            be.pitch += (targetPitch - be.pitch) * 0.25F;
            be.awareness = Math.min(1.0F, be.awareness + 0.08F);

            be.idleYaw = be.yaw;
            be.idlePitch = be.pitch;
            be.idleTargetYaw = be.yaw;
            be.idleTargetPitch = be.pitch;
            be.idleTimer = 20;
        } else {
            be.awareness = Math.max(0.0F, be.awareness - 0.04F);

            be.idleTimer--;
            if (be.idleTimer <= 0) {
                RandomSource r = level.random;
                float turn = 50.0F + r.nextFloat() * 130.0F;
                if (r.nextBoolean()) turn = -turn;

                be.idleTargetYaw = be.idleYaw + turn;
                be.idleTargetPitch = (r.nextFloat() - 0.5F) * 50.0F;
                be.idleTimer = 25 + r.nextInt(60);
                be.idleBobVel = 0.035F;
            }

            be.idleYaw += Mth.wrapDegrees(be.idleTargetYaw - be.idleYaw) * 0.45F;
            be.idlePitch += (be.idleTargetPitch - be.idlePitch) * 0.45F;
        }
    }
}