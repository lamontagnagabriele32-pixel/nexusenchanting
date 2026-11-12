package com.example.customenchants.client.renderer;

import com.example.customenchants.block.entity.NexusTableBlockEntity;
import com.example.customenchants.client.utils.TrahsyRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class NexusTableRenderer implements BlockEntityRenderer<NexusTableBlockEntity> {

    private static final ResourceLocation PURPUR = ResourceLocation.fromNamespaceAndPath("minecraft", "block/purpur_block");
    private static final ResourceLocation MAGMA = ResourceLocation.fromNamespaceAndPath("minecraft", "block/magma");
    private static final ResourceLocation WATER = ResourceLocation.fromNamespaceAndPath("minecraft", "block/water_still");
    private static final ResourceLocation SCULK = ResourceLocation.fromNamespaceAndPath("minecraft", "block/sculk");
    private static final ResourceLocation[] ORB_SPRITES = {PURPUR, MAGMA, WATER, SCULK};

    private static final float PORTAL_X0 = 5.0F / 16.0F;
    private static final float PORTAL_X1 = 11.0F / 16.0F;
    private static final float PORTAL_Y = 11.5F / 16.0F;
    private static final float PORTAL_Z0 = 5.0F / 16.0F;
    private static final float PORTAL_Z1 = 11.0F / 16.0F;

    private static final float CORE_X = 0.5F;
    private static final float CORE_Y = 1.28F;
    private static final float CORE_Z = 0.5F;

    private static final int ORB_COUNT = 4;
    private static final int[][] ELEMENT_COLORS = {
            {185, 110, 255},
            {255, 135, 35},
            {60, 140, 255},
            {40, 235, 215}
    };
    private static final int[][] ORB_TINTS = {
            {235, 200, 255},
            {255, 235, 170},
            {110, 170, 255},
            {170, 255, 245}
    };

    private static final float[] ORBIT_RADIUS = {0.44F, 0.40F, 0.46F, 0.42F};
    private static final float[] ORBIT_TILT = {0.50F, 0.95F, 0.50F, 0.95F};
    private static final float[] ORBIT_YAW = {0.0F, Mth.HALF_PI, Mth.PI, Mth.HALF_PI * 3.0F};
    private static final float ORB_HALF = 0.042F;
    private static final int TRAIL = 7;
    private static final int ACCENTS = 4;
    private static final float[] ACCENT_RISE = {0.0F, 0.22F, 0.16F, 0.12F};

    private static final float FUSION_CYCLE = 300.0F;
    private static final float CHARGE_START = 170.0F;
    private static final float BURST_AT = 250.0F;

    private static final int STAR_COUNT = 16;
    private static final float BEAT_PERIOD = 70.0F;

    private static final float HIT_DIST = 0.08F;
    private static final float CENTER_RADIUS = 0.10F;
    private static final float PUSH = 0.016F;
    private static final float SPRING = 0.025F;
    private static final float DAMPING = 0.18F;
    private static final int SHARD_COUNT = 28;

    private final float[] orbX = new float[ORB_COUNT];
    private final float[] orbY = new float[ORB_COUNT];
    private final float[] orbZ = new float[ORB_COUNT];
    private final float[] orbTheta = new float[ORB_COUNT];
    private final float[] orbR = new float[ORB_COUNT];
    private final float[] tmp = new float[3];
    private final int[] tmpC = new int[3];

    private final Map<BlockPos, Blast> blasts = new HashMap<>();
    private Blast blast;

    private float charge;
    private float energy;
    private float radiusMul;
    private float orbScale;
    private float spinExtra;
    private float flash;

    public NexusTableRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(NexusTableBlockEntity table, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        float time = table.time + partialTick;
        int seed = table.getBlockPos().hashCode();
        float t = time + (seed & 255);

        blast = blasts.computeIfAbsent(table.getBlockPos().immutable(), k -> new Blast(k.hashCode()));

        updateFusion(t);
        blast.advance(t);
        computeOrbs(t);
        checkCollisions(blast);

        renderPortalFace(poseStack, buffer);
        renderOrbCubes(t, poseStack, buffer);
        renderLightningPass(seed, t, poseStack, buffer);
    }

    private void updateFusion(float t) {
        int cycle = (int) Math.floor(t / FUSION_CYCLE);
        float local = t - cycle * FUSION_CYCLE;

        if (local < CHARGE_START) {
            this.charge = 0.0F;
            this.energy = 0.0F;
            this.flash = 0.0F;
            this.radiusMul = 1.0F;
            this.orbScale = 1.0F;
            this.spinExtra = 0.0F;
        } else if (local < BURST_AT) {
            float c = (local - CHARGE_START) / (BURST_AT - CHARGE_START);
            float s = c * c * (3.0F - 2.0F * c);
            this.charge = c;
            this.energy = c * c;
            this.flash = 0.0F;
            this.radiusMul = 1.0F - 0.85F * s;
            this.orbScale = 1.0F - 0.35F * s;
            this.spinExtra = 4.0F * Mth.PI * c * c * c;
        } else {
            float a = local - BURST_AT;
            float r = Mth.clamp(a / 36.0F, 0.0F, 1.0F);
            float er = 1.0F - (1.0F - r) * (1.0F - r) * (1.0F - r);
            float u = Mth.clamp(a / 45.0F, 0.0F, 1.0F);
            this.charge = 0.0F;
            this.energy = (float) Math.exp(-a / 14.0F);
            this.flash = (float) Math.exp(-a / 7.0F);
            this.radiusMul = 0.15F + 0.85F * er;
            float so = Mth.clamp((a - 3.0F) / 20.0F, 0.0F, 1.0F);
            this.orbScale = so * so * (3.0F - 2.0F * so);
            this.spinExtra = 4.0F * Mth.PI + 2.0F * Mth.PI * (1.0F - (1.0F - u) * (1.0F - u));
        }
    }

    private void computeOrbs(float t) {
        for (int i = 0; i < ORB_COUNT; i++) {
            float dir = (i & 1) == 0 ? 1.0F : -1.0F;
            float base = i * 1.9F + dir * (t * 0.032F * (1.0F + 0.07F * i));
            orbTheta[i] = base + dir * spinExtra;
            orbR[i] = (ORBIT_RADIUS[i] + blast.kick[i] + 0.025F * Mth.sin(t * 0.03F + i * 2.0F)) * radiusMul;
            orbPos(i, orbTheta[i], orbR[i], tmp);
            orbX[i] = tmp[0];
            orbY[i] = tmp[1];
            orbZ[i] = tmp[2];
        }
    }

    private void checkCollisions(Blast fx) {
        for (int i = 0; i < ORB_COUNT; i++) {
            for (int j = i + 1; j < ORB_COUNT; j++) {
                float dx = orbX[i] - orbX[j];
                float dy = orbY[i] - orbY[j];
                float dz = orbZ[i] - orbZ[j];
                float dist = Mth.sqrt(dx * dx + dy * dy + dz * dz);

                if (dist < HIT_DIST) {
                    if (!fx.touching[i][j]) {
                        fx.touching[i][j] = true;

                        float mx = (orbX[i] + orbX[j]) * 0.5F;
                        float my = (orbY[i] + orbY[j]) * 0.5F;
                        float mz = (orbZ[i] + orbZ[j]) * 0.5F;
                        float cx = mx - CORE_X;
                        float cy = my - CORE_Y;
                        float cz = mz - CORE_Z;

                        if (cx * cx + cy * cy + cz * cz < CENTER_RADIUS * CENTER_RADIUS) {
                            fx.explode(i, j, CORE_X, CORE_Y, CORE_Z);
                        }
                    }
                } else if (dist > HIT_DIST * 1.5F) {
                    fx.touching[i][j] = false;
                }
            }
        }
    }

    private static void orbPos(int i, float theta, float radius, float[] out) {
        float x0 = radius * Mth.cos(theta);
        float z0 = radius * Mth.sin(theta);
        float ca = Mth.cos(ORBIT_TILT[i]);
        float sa = Mth.sin(ORBIT_TILT[i]);
        float y1 = -z0 * sa;
        float z1 = z0 * ca;
        float cb = Mth.cos(ORBIT_YAW[i]);
        float sb = Mth.sin(ORBIT_YAW[i]);
        out[0] = CORE_X + x0 * cb + z1 * sb;
        out[1] = CORE_Y + y1;
        out[2] = CORE_Z + (-x0 * sb + z1 * cb);
    }

    private float orbPulse(int i, float t) {
        switch (i) {
            case 0:
                return Math.floorMod((int) (t * 0.5F) + i * 11, 37) == 0 ? 0.4F : 1.0F + 0.08F * Mth.sin(t * 0.4F);
            case 1:
                return 1.0F + 0.12F * Mth.sin(t * 0.35F) + 0.05F * Mth.sin(t * 1.1F);
            case 2:
                return 1.0F + 0.10F * Mth.sin(t * 0.12F + 1.0F);
            default:
                return 1.0F + 0.28F * heartbeat(t);
        }
    }

    private static float heartbeat(float time) {
        float p = (time % BEAT_PERIOD) / BEAT_PERIOD;
        float b1 = (float) Math.exp(-Math.pow((p - 0.05D) / 0.04D, 2.0D));
        float b2 = 0.7F * (float) Math.exp(-Math.pow((p - 0.20D) / 0.05D, 2.0D));
        return Math.min(1.0F, b1 + b2);
    }

    private void renderPortalFace(PoseStack poseStack, MultiBufferSource buffer) {
        VertexConsumer vc = buffer.getBuffer(RenderType.endPortal());
        Matrix4f m = poseStack.last().pose();
        com.mojang.blaze3d.vertex.PoseStack.Pose pose = poseStack.last();

        // End portal face - set all required vertex attributes
        portalVertex(vc, m, pose, PORTAL_X0, PORTAL_Y, PORTAL_Z0, 0.0F, 0.0F);
        portalVertex(vc, m, pose, PORTAL_X0, PORTAL_Y, PORTAL_Z1, 0.0F, 1.0F);
        portalVertex(vc, m, pose, PORTAL_X1, PORTAL_Y, PORTAL_Z1, 1.0F, 1.0F);
        portalVertex(vc, m, pose, PORTAL_X1, PORTAL_Y, PORTAL_Z0, 1.0F, 0.0F);

        portalVertex(vc, m, pose, PORTAL_X1, PORTAL_Y, PORTAL_Z0, 1.0F, 0.0F);
        portalVertex(vc, m, pose, PORTAL_X1, PORTAL_Y, PORTAL_Z1, 1.0F, 1.0F);
        portalVertex(vc, m, pose, PORTAL_X0, PORTAL_Y, PORTAL_Z1, 0.0F, 1.0F);
        portalVertex(vc, m, pose, PORTAL_X0, PORTAL_Y, PORTAL_Z0, 0.0F, 0.0F);
    }

    private void portalVertex(VertexConsumer vc, Matrix4f m, com.mojang.blaze3d.vertex.PoseStack.Pose pose, float x, float y, float z, float u, float v) {
        vc.setColor(255, 255, 255, 255);
        vc.setOverlay(OverlayTexture.NO_OVERLAY);
        vc.setLight(LightTexture.FULL_BRIGHT);
        vc.setNormal(pose, 0.0F, 1.0F, 0.0F);
        vc.setUv(u, v);
        vc.setUv1(0, 0);
        vc.setUv2(0, 0);
        vc.addVertex(m, x, y, z);
    }

    private void renderOrbCubes(float t, PoseStack poseStack, MultiBufferSource buffer) {
        if (orbScale <= 0.02F) {
            return;
        }
        TextureAtlas atlas = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS);
        VertexConsumer vc = buffer.getBuffer(RenderType.eyes(TextureAtlas.LOCATION_BLOCKS));

        for (int i = 0; i < ORB_COUNT; i++) {
            TextureAtlasSprite sprite = atlas.getSprite(ORB_SPRITES[i]);
            float size = ORB_HALF * orbScale * orbPulse(i, t) * (1.0F + 0.35F * energy) * (1.0F + 0.6F * blast.punch);
            int[] tint = ORB_TINTS[i];

            poseStack.pushPose();
            poseStack.translate(orbX[i], orbY[i], orbZ[i]);
            poseStack.mulPose(Axis.YP.rotationDegrees(t * 4.0F + i * 70.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(t * 2.5F + i * 30.0F));
            texCube(vc, poseStack, size, tint[0], tint[1], tint[2], 235, sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1());
            poseStack.popPose();
        }
    }

    private void texCube(VertexConsumer vc, PoseStack poseStack, float h, int r, int g, int b, int a, float u0, float v0, float u1, float v1) {
        Matrix4f m = poseStack.last().pose();
        texQuad(vc, m, poseStack.last(), r, g, b, a, u0, v0, u1, v1, -h, -h, -h, -h, -h, h, -h, h, h, -h, h, -h);
        texQuad(vc, m, poseStack.last(), r, g, b, a, u0, v0, u1, v1, h, -h, h, h, -h, -h, h, h, -h, h, h, h);
        texQuad(vc, m, poseStack.last(), r, g, b, a, u0, v0, u1, v1, h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -h);
        texQuad(vc, m, poseStack.last(), r, g, b, a, u0, v0, u1, v1, -h, -h, h, h, -h, h, h, h, h, -h, h, h);
        texQuad(vc, m, poseStack.last(), r, g, b, a, u0, v0, u1, v1, -h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h);
        texQuad(vc, m, poseStack.last(), r, g, b, a, u0, v0, u1, v1, -h, h, -h, -h, h, h, h, h, h, h, h, -h);
    }

    private void texQuad(VertexConsumer vc, Matrix4f m, com.mojang.blaze3d.vertex.PoseStack.Pose pose, int r, int g, int b, int a, float u0, float v0, float u1, float v1, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4) {
        texVertex(vc, m, pose, x1, y1, z1, u0, v0, r, g, b, a);
        texVertex(vc, m, pose, x2, y2, z2, u1, v0, r, g, b, a);
        texVertex(vc, m, pose, x3, y3, z3, u1, v1, r, g, b, a);
        texVertex(vc, m, pose, x4, y4, z4, u0, v1, r, g, b, a);

        texVertex(vc, m, pose, x4, y4, z4, u0, v1, r, g, b, a);
        texVertex(vc, m, pose, x3, y3, z3, u1, v1, r, g, b, a);
        texVertex(vc, m, pose, x2, y2, z2, u1, v0, r, g, b, a);
        texVertex(vc, m, pose, x1, y1, z1, u0, v0, r, g, b, a);
    }

    private void texVertex(VertexConsumer vc, Matrix4f m, com.mojang.blaze3d.vertex.PoseStack.Pose pose, float x, float y, float z, float u, float v, int r, int g, int b, int a) {
        vc.setColor(r, g, b, a);
        vc.setOverlay(OverlayTexture.NO_OVERLAY);
        vc.setLight(LightTexture.FULL_BRIGHT);
        vc.setNormal(pose, 0.0F, 1.0F, 0.0F);
        vc.setUv(u, v);
        vc.setUv1(0, 0);
        vc.setUv2(0, 0);
        vc.addVertex(m, x, y, z);
    }

    private void renderLightningPass(int seed, float t, PoseStack poseStack, MultiBufferSource buffer) {
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS));
        Matrix4f m = poseStack.last().pose();
        com.mojang.blaze3d.vertex.PoseStack.Pose pose = poseStack.last();

        renderOrbitGuides(vc, poseStack);
        renderOrbFx(vc, m, pose, t, seed);
        renderBlast(vc, m, pose, blast);
        renderStardust(vc, m, pose, t, seed);
    }

    private void renderOrbitGuides(VertexConsumer vc, PoseStack poseStack) {
        if (orbScale <= 0.02F) {
            return;
        }
        for (int i = 0; i < ORB_COUNT; i++) {
            int[] c = ELEMENT_COLORS[i];
            float dir = (i & 1) == 0 ? 1.0F : -1.0F;

            poseStack.pushPose();
            poseStack.translate(CORE_X, CORE_Y, CORE_Z);
            poseStack.mulPose(Axis.YP.rotation(ORBIT_YAW[i]));
            poseStack.mulPose(Axis.XP.rotation(ORBIT_TILT[i]));
            cometRing(vc, poseStack.last().pose(), poseStack.last(), ORBIT_RADIUS[i] * radiusMul, 0.0045F, 44, orbTheta[i], dir, c[0], c[1], c[2], 6, clampA((150 + 80 * energy) * orbScale));
            poseStack.popPose();
        }
    }

    private void renderOrbFx(VertexConsumer vc, Matrix4f m, com.mojang.blaze3d.vertex.PoseStack.Pose pose, float t, int seed) {
        if (orbScale <= 0.02F) {
            return;
        }
        for (int i = 0; i < ORB_COUNT; i++) {
            int[] c = ELEMENT_COLORS[i];
            float dir = (i & 1) == 0 ? 1.0F : -1.0F;
            float size = ORB_HALF * orbScale * orbPulse(i, t) * (1.0F + 0.6F * blast.punch);
            float glowBoost = 1.0F + 0.5F * energy;

            emitCube(vc, m, pose, orbX[i], orbY[i], orbZ[i], size * 1.9F, c[0], c[1], c[2], clampA(85 * glowBoost));
            emitCube(vc, m, pose, orbX[i], orbY[i], orbZ[i], size * 2.9F, c[0], c[1], c[2], clampA(30 * glowBoost));

            for (int k = 1; k <= TRAIL; k++) {
                float th = orbTheta[i] - dir * k * (0.05F + 0.10F * charge);
                orbPos(i, th, orbR[i], tmp);
                float q = 1.0F - (float) k / (TRAIL + 1);
                emitCube(vc, m, pose, tmp[0], tmp[1], tmp[2], size * 0.55F * q + 0.004F, c[0], c[1], c[2], clampA(170.0F * q * q * orbScale));
            }

            for (int k = 0; k < ACCENTS; k++) {
                float ph = rnd(seed, i * 8 + k, 70);
                float frac = Mth.frac(t * (0.012F + 0.004F * k) + ph);
                float fade = Mth.sin(Mth.PI * frac);
                float x, y, z;
                int cr = c[0], cg = c[1], cb = c[2];

                if (i == 0) {
                    int step = (int) (t * 0.25F) + k * 13;
                    float ang = Mth.TWO_PI * rnd(seed + step, i * 8 + k, 71);
                    float rr = 0.06F + 0.05F * rnd(seed + step, i * 8 + k, 72);
                    x = orbX[i] + rr * Mth.cos(ang);
                    y = orbY[i] + (rnd(seed + step, i * 8 + k, 73) - 0.5F) * 0.10F;
                    z = orbZ[i] + rr * Mth.sin(ang);
                    fade = rnd(seed + step, i * 8 + k, 74) > 0.45F ? 1.0F : 0.0F;
                } else {
                    x = orbX[i] + 0.05F * Mth.cos(t * 0.08F + ph * Mth.TWO_PI + k);
                    y = orbY[i] + 0.03F + ACCENT_RISE[i] * frac;
                    z = orbZ[i] + 0.05F * Mth.sin(t * 0.07F + ph * Mth.TWO_PI + k);
                    if (i == 2) {
                        cr = 170;
                        cg = 215;
                        cb = 255;
                    }
                }
                int a = clampA(200.0F * fade * orbScale);
                if (a < 3) {
                    continue;
                }
                emitCube(vc, m, pose, x, y, z, 0.006F + 0.004F * fade, cr, cg, cb, a);
            }
        }
    }

    private void renderBlast(VertexConsumer vc, Matrix4f m, com.mojang.blaze3d.vertex.PoseStack.Pose pose, Blast fx) {
        if (flash > 0.01F) {
            emitCube(vc, m, pose, CORE_X, CORE_Y, CORE_Z, 0.02F + 0.18F * flash, 255, 240, 255, clampA(160.0F * flash));
        }

        if (fx.flashAge < 6.0F) {
            float f = 1.0F - fx.flashAge / 6.0F;
            float core = 0.015F + 0.06F * f;
            float streak = 0.06F + 0.14F * f;
            emitCube(vc, m, pose, fx.flashX, fx.flashY, fx.flashZ, core, 255, 250, 255, clampA(255.0F * f));
            emitCube(vc, m, pose, fx.flashX, fx.flashY, fx.flashZ, core * 2.2F, 200, 160, 255, clampA(100.0F * f));
            emitBox(vc, m, pose, fx.flashX, fx.flashY, fx.flashZ, streak, 0.002F, 0.002F, 255, 245, 255, clampA(180.0F * f));
            emitBox(vc, m, pose, fx.flashX, fx.flashY, fx.flashZ, 0.002F, streak, 0.002F, 255, 245, 255, clampA(180.0F * f));
            emitBox(vc, m, pose, fx.flashX, fx.flashY, fx.flashZ, 0.002F, 0.002F, streak, 255, 245, 255, clampA(180.0F * f));
        }

        for (Blast.Shard s : fx.shards) {
            float fade = 1.0F - s.age / s.life;
            float size = s.size * (0.4F + 0.6F * fade);
            emitCube(vc, m, pose, s.x, s.y, s.z, size, s.r, s.g, s.b, clampA(255.0F * fade));
            emitCube(vc, m, pose, s.x - s.vx * 1.5F, s.y - s.vy * 1.5F, s.z - s.vz * 1.5F, size * 0.6F, s.r, s.g, s.b, clampA(120.0F * fade));
        }
    }

    private void renderStardust(VertexConsumer vc, Matrix4f m, com.mojang.blaze3d.vertex.PoseStack.Pose pose, float t, int seed) {
        for (int k = 0; k < STAR_COUNT; k++) {
            float ph = rnd(seed, k, 80);
            float yawA = Mth.TWO_PI * rnd(seed, k, 81) + t * 0.006F * ((k & 1) == 0 ? 1.0F : -1.0F);
            float cy = 2.0F * rnd(seed, k, 82) - 1.0F;
            float rad = (0.30F + 0.30F * rnd(seed, k, 83)) * (0.55F + 0.45F * radiusMul);
            float ring = Mth.sqrt(Math.max(0.0F, 1.0F - cy * cy));

            float x = CORE_X + rad * ring * Mth.cos(yawA);
            float y = CORE_Y + rad * cy * 0.8F;
            float z = CORE_Z + rad * ring * Mth.sin(yawA);

            float tw = 0.5F + 0.5F * Mth.sin(t * (0.08F + 0.10F * rnd(seed, k, 84)) + ph * Mth.TWO_PI);
            tw = tw * tw * tw;
            int a = clampA(210.0F * tw);
            if (a < 3) {
                continue;
            }
            paletteColor(ph * 4.0F + t * 0.004F, tmpC);
            emitCube(vc, m, pose, x, y, z, 0.005F + 0.005F * tw, lerp(tmpC[0], 255, 0.4F), lerp(tmpC[1], 255, 0.4F), lerp(tmpC[2], 255, 0.4F), a);
        }
    }

    private void cometRing(VertexConsumer vc, Matrix4f m, com.mojang.blaze3d.vertex.PoseStack.Pose pose, float radius, float hw, int segs, float head, float dir, int r, int g, int b, int aMin, int aMax) {
        float ri = radius - hw;
        float ro = radius + hw;
        for (int s = 0; s < segs; s++) {
            float a0 = Mth.TWO_PI * s / segs;
            float a1 = Mth.TWO_PI * (s + 1) / segs;
            int al0 = cometAlpha(a0, head, dir, aMin, aMax);
            int al1 = cometAlpha(a1, head, dir, aMin, aMax);
            if (al0 < 2 && al1 < 2) {
                continue;
            }
            ringQuad(vc, m, pose, ri, ro, a0, a1, r, g, b, al0, al1);
        }
    }

    private static int cometAlpha(float ang, float head, float dir, int aMin, int aMax) {
        float d = Mth.frac(dir * (head - ang) / Mth.TWO_PI);
        float q = 1.0F - d;
        return aMin + (int) ((aMax - aMin) * q * q * q);
    }

    private void ringQuad(VertexConsumer vc, Matrix4f m, com.mojang.blaze3d.vertex.PoseStack.Pose pose, float ri, float ro, float ang0, float ang1, int r, int g, int b, int al0, int al1) {
        float c0 = Mth.cos(ang0), s0 = Mth.sin(ang0);
        float c1 = Mth.cos(ang1), s1 = Mth.sin(ang1);
        vtx(vc, m, pose, ri * c0, 0.0F, ri * s0, r, g, b, al0);
        vtx(vc, m, pose, ro * c0, 0.0F, ro * s0, r, g, b, al0);
        vtx(vc, m, pose, ro * c1, 0.0F, ro * s1, r, g, b, al1);
        vtx(vc, m, pose, ri * c1, 0.0F, ri * s1, r, g, b, al1);

        vtx(vc, m, pose, ri * c1, 0.0F, ri * s1, r, g, b, al1);
        vtx(vc, m, pose, ro * c1, 0.0F, ro * s1, r, g, b, al1);
        vtx(vc, m, pose, ro * c0, 0.0F, ro * s0, r, g, b, al0);
        vtx(vc, m, pose, ri * c0, 0.0F, ri * s0, r, g, b, al0);
    }

    private static void paletteColor(float phase, int[] out) {
        float p = Mth.positiveModulo(phase, 4.0F);
        int i = (int) p;
        float f = p - i;
        f = f * f * (3.0F - 2.0F * f);
        int[] a = ELEMENT_COLORS[i & 3];
        int[] b = ELEMENT_COLORS[(i + 1) & 3];
        out[0] = lerp(a[0], b[0], f);
        out[1] = lerp(a[1], b[1], f);
        out[2] = lerp(a[2], b[2], f);
    }

    private static void vtx(VertexConsumer vc, Matrix4f m, com.mojang.blaze3d.vertex.PoseStack.Pose pose, float x, float y, float z, int r, int g, int b, int a) {
        vc.setColor(r, g, b, a);
        vc.setOverlay(OverlayTexture.NO_OVERLAY);
        vc.setLight(LightTexture.FULL_BRIGHT);
        vc.setNormal(pose, 0.0F, 1.0F, 0.0F);
        vc.setUv(0.0F, 0.0F);
        vc.setUv1(0, 0);
        vc.setUv2(0, 0);
        vc.addVertex(m, x, y, z);
    }

    private void emitCube(VertexConsumer vc, Matrix4f m, com.mojang.blaze3d.vertex.PoseStack.Pose pose, float x, float y, float z, float s, int r, int g, int b, int a) {
        emitBox(vc, m, pose, x, y, z, s, s, s, r, g, b, a);
    }

    private void emitBox(VertexConsumer vc, Matrix4f m, com.mojang.blaze3d.vertex.PoseStack.Pose pose, float x, float y, float z, float hx, float hy, float hz, int r, int g, int b, int a) {
        float x0 = x - hx, x1 = x + hx, y0 = y - hy, y1 = y + hy, z0 = z - hz, z1 = z + hz;
        // -X face
        lightningQuad(vc, m, pose, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a);
        // +X face
        lightningQuad(vc, m, pose, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a);
        // -Z face
        lightningQuad(vc, m, pose, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a);
        // +Z face
        lightningQuad(vc, m, pose, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a);
        // -Y face (bottom)
        lightningQuad(vc, m, pose, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a);
        // +Y face (top)
        lightningQuad(vc, m, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a);
    }

    private void lightningQuad(VertexConsumer vc, Matrix4f m, com.mojang.blaze3d.vertex.PoseStack.Pose pose, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4, int r, int g, int b, int a) {
        lightningVertex(vc, m, pose, x1, y1, z1, r, g, b, a);
        lightningVertex(vc, m, pose, x2, y2, z2, r, g, b, a);
        lightningVertex(vc, m, pose, x3, y3, z3, r, g, b, a);
        lightningVertex(vc, m, pose, x4, y4, z4, r, g, b, a);
    }

    private void lightningVertex(VertexConsumer vc, Matrix4f m, com.mojang.blaze3d.vertex.PoseStack.Pose pose, float x, float y, float z, int r, int g, int b, int a) {
        vc.setColor(r, g, b, a);
        vc.setOverlay(OverlayTexture.NO_OVERLAY);
        vc.setLight(LightTexture.FULL_BRIGHT);
        vc.setNormal(pose, 0.0F, 1.0F, 0.0F);
        vc.setUv(0.0F, 0.0F);
        vc.setUv1(0, 0);
        vc.setUv2(0, 0);
        vc.addVertex(m, x, y, z);
    }

    private static float rnd(int seed, int i, int k) {
        int h = seed * 374761393 + i * 668265263 + k * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= (h >>> 16);
        return (h & 0xFFFF) / 65535.0F;
    }

    private static int lerp(int a, int b, float c) {
        return (int) (a + (b - a) * c);
    }

    private static int clampA(float v) {
        return (int) Mth.clamp(v, 0.0F, 255.0F);
    }

    private static final class Blast {
        final float[] kick = new float[ORB_COUNT];
        final float[] kickVel = new float[ORB_COUNT];
        final boolean[][] touching = new boolean[ORB_COUNT][ORB_COUNT];
        final List<Shard> shards = new ArrayList<>();
        final Random rng;

        float lastT = Float.NaN;
        float flashAge = 1000.0F;
        float flashX;
        float flashY;
        float flashZ;
        float punch;

        Blast(int seed) {
            this.rng = new Random(seed);
        }

        void advance(float t) {
            float dt = Float.isNaN(lastT) ? 0.0F : Mth.clamp(t - lastT, 0.0F, 2.0F);
            lastT = t;

            for (int i = 0; i < ORB_COUNT; i++) {
                kickVel[i] += (-SPRING * kick[i] - DAMPING * kickVel[i]) * dt;
                kick[i] += kickVel[i] * dt;
            }

            punch = Math.max(0.0F, punch - 0.08F * dt);
            flashAge += dt;

            float drag = 1.0F - 0.06F * dt;
            for (Shard s : shards) {
                s.age += dt;
                s.x += s.vx * dt;
                s.y += s.vy * dt;
                s.z += s.vz * dt;
                s.vx *= drag;
                s.vy *= drag;
                s.vz *= drag;
            }
            shards.removeIf(s -> s.age >= s.life);
        }

        void explode(int a, int b, float x, float y, float z) {
            kickVel[a] += PUSH;
            kickVel[b] += PUSH;
            punch = 1.0F;
            flashAge = 0.0F;
            flashX = x;
            flashY = y;
            flashZ = z;

            for (int k = 0; k < SHARD_COUNT; k++) {
                float u = rng.nextFloat() * 2.0F - 1.0F;
                float ang = rng.nextFloat() * Mth.TWO_PI;
                float rr = Mth.sqrt(1.0F - u * u);
                float speed = 0.010F + 0.025F * rng.nextFloat();

                Shard s = new Shard();
                s.x = x;
                s.y = y;
                s.z = z;
                s.vx = rr * Mth.cos(ang) * speed;
                s.vy = u * speed;
                s.vz = rr * Mth.sin(ang) * speed;
                s.life = 14.0F + 20.0F * rng.nextFloat();
                s.size = 0.004F + 0.005F * rng.nextFloat();
                int[] c = ELEMENT_COLORS[rng.nextInt(ORB_COUNT)];
                s.r = c[0];
                s.g = c[1];
                s.b = c[2];
                shards.add(s);
            }
        }

        static final class Shard {
            float x, y, z, vx, vy, vz, age, life, size;
            int r, g, b;
        }
    }
}