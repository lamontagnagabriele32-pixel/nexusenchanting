package com.example.customenchants.client.renderer;

import com.example.customenchants.block.entity.NetherTableBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.BlazeModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.Blaze;
import org.joml.Matrix4f;

public class NetherTableRenderer implements BlockEntityRenderer<NetherTableBlockEntity> {

    private static final ResourceLocation LAVA_STILL = ResourceLocation.fromNamespaceAndPath("minecraft", "block/lava_still");
    private static final ResourceLocation MAGMA_SPRITE = ResourceLocation.fromNamespaceAndPath("minecraft", "block/magma");
    private static final ResourceLocation BLAZE_TEXTURE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/blaze.png");

    private static final float HOLO_CENTER_Y = 1.2F;
    private static final float MAGMA_HALF = 0.14F;

    private static final int BLAZE_COUNT = 3;
    private static final float BLAZE_SCALE = 0.2F;
    private static final float ORBIT_MIN = 0.36F;
    private static final float ORBIT_MAX = 0.46F;

    private static final float PORTAL_X0 = 5.0F / 16.0F;
    private static final float PORTAL_X1 = 11.0F / 16.0F;
    private static final float PORTAL_Y = 11.5F / 16.0F;
    private static final float PORTAL_Z0 = 5.0F / 16.0F;
    private static final float PORTAL_Z1 = 11.0F / 16.0F;

    private static final float GLOW_X0 = 5.001F / 16.0F;
    private static final float GLOW_X1 = 10.999F / 16.0F;
    private static final float GLOW_Y0 = 11.499F / 16.0F;
    private static final float GLOW_Y1 = 15.0F / 16.0F;
    private static final float GLOW_Z0 = 5.001F / 16.0F;
    private static final float GLOW_Z1 = 10.999F / 16.0F;

    private static final float[][] GOLD_SPOTS = {
            {0.925F, 0.9F, 2.275F, 2.2F},
            {12.925F, 0.875F, 2.2F, 2.25F},
            {0.975F, 12.875F, 2.2F, 2.25F},
            {12.925F, 12.9F, 2.275F, 2.2F}
    };

    private static final float GOLD_Y = 12.4501F / 16.0F;
    private static final int GOLD_CELLS = 2;
    private static final float GOLD_SPEED = 0.06F;
    private static final int GOLD_MAX_ALPHA = 80;

    private static final float LAVA_CROP_MIN = 5.0F / 16.0F;
    private static final float LAVA_CROP_MAX = 11.0F / 16.0F;

    private static final int GLOW_R = 217;
    private static final int GLOW_G = 100;
    private static final int GLOW_B = 21;
    private static final int GLOW_BASE_ALPHA = 140;

    private static final float ERUPT_CYCLE = 160.0F;
    private static final float ERUPT_CHARGE = 110.0F;
    private static final float EMBER_LIFE = 40.0F;
    private static final float EMBER_GRAVITY = 0.0022F;
    private static final int BURST_EMBERS = 26;
    private static final int EMBER_TRAIL = 3;
    private static final int IDLE_EMBERS = 9;

    private final BlazeModel<Blaze> blazeModel;
    private final float[] posA = new float[3];
    private final float[] posB = new float[3];

    private float charge;
    private float heat;
    private float burstAge;
    private float pull;
    private int cycleIdx;

    public NetherTableRenderer(BlockEntityRendererProvider.Context context) {
        this.blazeModel = new BlazeModel<>(context.bakeLayer(ModelLayers.BLAZE));
    }

    @Override
    public void render(NetherTableBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        float time = blockEntity.time + partialTick;
        int seed = blockEntity.getBlockPos().hashCode();
        updateEruption(time + (seed & 127));

        float pulse = Math.min(1.35F, 0.65F + 0.25F * (float) Math.sin(time * 0.05D) + 0.5F * this.heat);

        renderLavaFace(poseStack, buffer, LightTexture.FULL_BRIGHT, packedOverlay);
        renderGlowCube(poseStack, buffer, pulse);
        renderGoldShimmer(poseStack, buffer, time);
        renderHoloMagma(poseStack, buffer, time);
        renderHoloBlazes(blockEntity, time, poseStack, buffer);
        renderEruptionFx(seed, time, poseStack, buffer);
    }

    private void updateEruption(float t) {
        float cyc = t / ERUPT_CYCLE;
        this.cycleIdx = (int) Math.floor(cyc);
        float local = t - this.cycleIdx * ERUPT_CYCLE;

        if (local < ERUPT_CHARGE) {
            float c = local / ERUPT_CHARGE;
            this.charge = c;
            this.burstAge = -1.0F;
            this.heat = c * c;
            this.pull = -0.15F * c * c;
        } else {
            float a = local - ERUPT_CHARGE;
            this.charge = 1.0F;
            this.burstAge = a;
            this.heat = (float) Math.exp(-a / 12.0F);
            this.pull = -0.15F * (float) Math.exp(-a / 10.0F) + 0.25F * (1.0F - (float) Math.exp(-a / 4.0F)) * (float) Math.exp(-a / 15.0F);
        }
    }

    private static float rnd(int seed, int i, int k) {
        int h = seed * 374761393 + i * 668265263 + k * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= (h >>> 16);
        return (h & 0xFFFF) / 65535.0F;
    }

    private void renderEruptionFx(int seed, float time, PoseStack poseStack, MultiBufferSource buffer) {
        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
        var pose = poseStack.last();

        if (this.burstAge >= 0.0F && this.burstAge <= EMBER_LIFE + EMBER_TRAIL * 1.6F) {
            int cs = seed * 31 + this.cycleIdx * 7919;
            for (int k = 0; k < BURST_EMBERS; k++) {
                float ang = Mth.TWO_PI * rnd(cs, k, 1);
                float spread = 0.003F + 0.006F * rnd(cs, k, 2);
                float v0 = 0.026F + 0.026F * rnd(cs, k, 3);
                float sx = 0.5F + (rnd(cs, k, 4) - 0.5F) * 0.28F;
                float sz = 0.5F + (rnd(cs, k, 5) - 0.5F) * 0.28F;
                float size0 = 0.010F + 0.012F * rnd(cs, k, 6);

                for (int j = 0; j < EMBER_TRAIL; j++) {
                    float a = this.burstAge - j * 1.6F;
                    if (a < 0.0F || a > EMBER_LIFE) {
                        continue;
                    }
                    float life = a / EMBER_LIFE;
                    float x = sx + Mth.cos(ang) * spread * a;
                    float z = sz + Mth.sin(ang) * spread * a;
                    float y = PORTAL_Y + 0.02F + v0 * a - 0.5F * EMBER_GRAVITY * a * a;
                    if (y < PORTAL_Y) {
                        continue;
                    }
                    int g = lerp(235, 70, life);
                    int b = lerp(130, 10, life);
                    float trailFade = 1.0F - 0.7F * j / EMBER_TRAIL;
                    int al = (int) (230.0F * (1.0F - life) * trailFade);
                    if (al < 3) {
                        continue;
                    }
                    float size = size0 * (1.0F - 0.5F * life) * (1.0F - 0.2F * j);
                    emitCube(vc, pose.pose(), x, y, z, size, 255, g, b, al);
                }
            }
        }

        float boost = 0.55F + 0.9F * this.heat;
        for (int k = 0; k < IDLE_EMBERS; k++) {
            float phase = rnd(seed, k, 40);
            float speed = 0.7F + 0.6F * rnd(seed, k, 41);
            float frac = Mth.frac(time * 0.006F * speed + phase);
            float fade = Mth.sin(Mth.PI * frac);

            float x = 0.5F + (rnd(seed, k, 42) - 0.5F) * 0.30F + 0.04F * Mth.sin(time * 0.05F + k * 2.3F);
            float z = 0.5F + (rnd(seed, k, 43) - 0.5F) * 0.30F + 0.04F * Mth.cos(time * 0.045F + k * 1.7F);
            float y = PORTAL_Y + 0.03F + frac * 0.55F;

            int g = lerp(170, 90, frac);
            int b = lerp(40, 20, frac);
            int a = (int) Mth.clamp(170.0F * fade * boost, 0.0F, 255.0F);
            if (a < 3) {
                continue;
            }
            float size = 0.008F + 0.008F * rnd(seed, k, 44);
            emitCube(vc, pose.pose(), x, y, z, size, 255, g, b, a);
        }
    }

    private void emitCube(VertexConsumer vc, Matrix4f m, float x, float y, float z, float s, int r, int g, int b, int a) {
        float x0 = x - s, x1 = x + s, y0 = y - s, y1 = y + s, z0 = z - s, z1 = z + s;
        quad(vc, m, r, g, b, a, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        quad(vc, m, r, g, b, a, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        quad(vc, m, r, g, b, a, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        quad(vc, m, r, g, b, a, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        quad(vc, m, r, g, b, a, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        quad(vc, m, r, g, b, a, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
    }

    private void quad(VertexConsumer vc, Matrix4f m, int r, int g, int b, int a, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4) {
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a);
        vc.addVertex(m, x2, y2, z2).setColor(r, g, b, a);
        vc.addVertex(m, x3, y3, z3).setColor(r, g, b, a);
        vc.addVertex(m, x4, y4, z4).setColor(r, g, b, a);
    }

    private void renderGoldShimmer(PoseStack poseStack, MultiBufferSource buffer, float time) {
        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
        Matrix4f m = poseStack.last().pose();

        for (int s = 0; s < GOLD_SPOTS.length; s++) {
            float baseX = GOLD_SPOTS[s][0] / 16.0F;
            float baseZ = GOLD_SPOTS[s][1] / 16.0F;
            float cellX = (GOLD_SPOTS[s][2] / 16.0F) / GOLD_CELLS;
            float cellZ = (GOLD_SPOTS[s][3] / 16.0F) / GOLD_CELLS;

            for (int cx = 0; cx < GOLD_CELLS; cx++) {
                for (int cz = 0; cz < GOLD_CELLS; cz++) {
                    float seed = hash(s * 7 + cx, s * 13 + cz);

                    float wave = 0.5F + 0.5F * (float) Math.sin(time * GOLD_SPEED + seed * 6.2831F);
                    float glint = wave * wave;

                    int r = lerp(201, 255, glint);
                    int g = lerp(154, 225, glint);
                    int b = lerp(0, 90, glint);
                    int a = (int) (GOLD_MAX_ALPHA * glint);

                    float x0 = baseX + cx * cellX, x1 = x0 + cellX;
                    float z0 = baseZ + cz * cellZ, z1 = z0 + cellZ;

                    vc.addVertex(m, x0, GOLD_Y, z0).setColor(r, g, b, a);
                    vc.addVertex(m, x0, GOLD_Y, z1).setColor(r, g, b, a);
                    vc.addVertex(m, x1, GOLD_Y, z1).setColor(r, g, b, a);
                    vc.addVertex(m, x1, GOLD_Y, z0).setColor(r, g, b, a);
                }
            }
        }
    }

    private static float hash(int x, int z) {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ (h >>> 32)) * 1274126177;
        return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0F;
    }

    private static int lerp(int a, int b, float c) {
        return (int) (a + (b - a) * c);
    }

    private void renderHoloMagma(PoseStack poseStack, MultiBufferSource buffer, float time) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(MAGMA_SPRITE);

        float flicker = 0.80F + 0.20F * Mth.sin(time * 0.37F);
        if (Math.floorMod((int) (time * 0.5F), 47) == 0) {
            flicker *= 0.3F;
        }
        int alpha = (int) Mth.clamp((210.0F + 45.0F * this.heat) * flicker, 0.0F, 255.0F);

        float bob = 0.04F * Mth.sin(time * 0.08F) + 0.08F * this.heat;
        float c2 = this.burstAge >= 0.0F ? 0.0F : this.charge * this.charge;
        float shakeX = 0.012F * c2 * Mth.sin(time * 3.1F);
        float shakeZ = 0.012F * c2 * Mth.cos(time * 2.7F);
        float swell = 1.0F + 0.12F * this.heat;

        poseStack.pushPose();
        poseStack.translate(0.5F + shakeX, HOLO_CENTER_Y + bob, 0.5F + shakeZ);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 1.5F));
        poseStack.mulPose(Axis.XP.rotationDegrees(12.0F * Mth.sin(time * 0.03F)));
        poseStack.scale(swell, swell, swell);

        VertexConsumer vc = buffer.getBuffer(RenderType.eyes(TextureAtlas.LOCATION_BLOCKS));
        float u0 = sprite.getU0(), u1 = sprite.getU1(), v0 = sprite.getV0(), v1 = sprite.getV1();

        drawMagmaCube(vc, poseStack, MAGMA_HALF, 255, 235, 120, alpha, u0, v0, u1, v1);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-time * 3.1F));
        poseStack.mulPose(Axis.XP.rotationDegrees(time * 2.0F));
        float coreHalf = 0.065F * (1.0F + 0.35F * this.heat);
        int coreAlpha = (int) Mth.clamp((150.0F + 105.0F * this.heat) * flicker, 0.0F, 255.0F);
        drawMagmaCube(vc, poseStack, coreHalf, 255, 255, 210, coreAlpha, u0, v0, u1, v1);
        poseStack.popPose();

        poseStack.popPose();
    }

    private void drawMagmaCube(VertexConsumer vc, PoseStack poseStack, float h, int r, int g, int b, int alpha, float u0, float v0, float u1, float v1) {
        Matrix4f matrix = poseStack.last().pose();
        float s = h * 2;
        int light = LightTexture.FULL_BRIGHT;
        int ov = OverlayTexture.NO_OVERLAY;

        holoFace(vc, matrix, light, ov, r, g, b, alpha, u0, v0, u1, v1, -h, h, -h, s, 0, 0, 0, 0, s);
        holoFace(vc, matrix, light, ov, r, g, b, alpha, u0, v0, u1, v1, -h, -h, -h, s, 0, 0, 0, 0, s);
        holoFace(vc, matrix, light, ov, r, g, b, alpha, u0, v0, u1, v1, -h, -h, -h, s, 0, 0, 0, s, 0);
        holoFace(vc, matrix, light, ov, r, g, b, alpha, u0, v0, u1, v1, -h, -h, h, s, 0, 0, 0, s, 0);
        holoFace(vc, matrix, light, ov, r, g, b, alpha, u0, v0, u1, v1, -h, -h, -h, 0, 0, s, 0, s, 0);
        holoFace(vc, matrix, light, ov, r, g, b, alpha, u0, v0, u1, v1, h, -h, -h, 0, 0, s, 0, s, 0);
    }

    private void holoFace(VertexConsumer vc, Matrix4f m, int light, int ov, int r, int g, int b, int alpha, float u0, float v0, float u1, float v1, float ox, float oy, float oz, float ux, float uy, float uz, float vx, float vy, float vz) {
        float[][] p = {
                {ox, oy, oz},
                {ox + ux, oy + uy, oz + uz},
                {ox + ux + vx, oy + uy + vy, oz + uz + vz},
                {ox + vx, oy + vy, oz + vz}
        };
        float[][] uv = {{u0, v0}, {u1, v0}, {u1, v1}, {u0, v1}};
        for (int i = 0; i < 4; i++) holoVertex(vc, m, p[i], uv[i], light, ov, r, g, b, alpha);
        for (int i = 3; i >= 0; i--) holoVertex(vc, m, p[i], uv[i], light, ov, r, g, b, alpha);
    }

    private void holoVertex(VertexConsumer vc, Matrix4f m, float[] p, float[] uv, int light, int ov, int r, int g, int b, int alpha) {
        vc.addVertex(m, p[0], p[1], p[2]);
        vc.setColor(r, g, b, alpha);
        vc.setOverlay(ov);
        vc.setLight(light);
        vc.setNormal(0.0F, 1.0F, 0.0F);
        vc.setUv(uv[0], uv[1]);
    }

    private static void blazePath(int seed, int i, float t, float radiusMul, float[] out) {
        float dir = (i % 2 == 0) ? 1.0F : -1.0F;
        float phase = Mth.TWO_PI * i / BLAZE_COUNT + (seed & 0xFF) * 0.05F;
        float theta = phase + dir * (0.014F * t + 0.15F * Mth.sin(0.01F * t + i));
        float radius = (ORBIT_MIN + (ORBIT_MAX - ORBIT_MIN) * (0.5F + 0.5F * Mth.sin(0.012F * t + i * 2.0F))) * radiusMul;
        out[0] = 0.5F + radius * Mth.cos(theta);
        out[1] = HOLO_CENTER_Y + 0.08F * Mth.sin(0.02F * t + i * 1.9F);
        out[2] = 0.5F + radius * Mth.sin(theta);
    }

    private void renderHoloBlazes(NetherTableBlockEntity be, float time, PoseStack poseStack, MultiBufferSource buffer) {
        int seed = be.getBlockPos().hashCode();
        VertexConsumer vc = buffer.getBuffer(RenderType.eyes(BLAZE_TEXTURE));
        float radiusMul = 1.0F + this.pull;

        for (int i = 0; i < BLAZE_COUNT; i++) {
            float t = time + i * 53.0F;
            blazePath(seed, i, t, radiusMul, posA);
            blazePath(seed, i, t + 6.0F, radiusMul, posB);
            float dx = posB[0] - posA[0];
            float dz = posB[2] - posA[2];
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));

            float flicker = 0.75F + 0.25F * Mth.sin(t * 0.37F + i * 1.7F);
            if (Math.floorMod((int) (t * 0.5F) + i * 7, 45) == 0) {
                flicker *= 0.25F;
            }

            poseStack.pushPose();
            poseStack.translate(posA[0], posA[1], posA[2]);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.scale(-BLAZE_SCALE, -BLAZE_SCALE, BLAZE_SCALE);
            poseStack.translate(0.0F, -1.501F + 0.9F, 0.0F);

            this.blazeModel.setupAnim(null, 0.0F, 0.0F, t * 0.5F + i * 11.0F, 0.0F, 0.0F);
            vc.setColor(1.0F, 0.55F + 0.30F * this.heat, 0.15F + 0.25F * this.heat, Math.min(1.0F, 0.65F * flicker * (1.0F + 0.3F * this.heat)));
            this.blazeModel.renderToBuffer(poseStack, vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
    }

    private void emitLavaQuad(VertexConsumer vertexConsumer, Matrix4f matrix, int packedLight, int packedOverlay, float x1, float y1, float z1, float u1v, float v1v, float x2, float y2, float z2, float u2v, float v2v, float x3, float y3, float z3, float u3v, float v3v, float x4, float y4, float z4, float u4v, float v4v) {
        // Vertex 1
        vertexConsumer.addVertex(matrix, x1, y1, z1);
        vertexConsumer.setColor(255, 255, 255, 255);
        vertexConsumer.setOverlay(packedOverlay);
        vertexConsumer.setLight(packedLight);
        vertexConsumer.setNormal(0.0F, 1.0F, 0.0F);
        vertexConsumer.setUv(u1v, v1v);

        // Vertex 2
        vertexConsumer.addVertex(matrix, x2, y2, z2);
        vertexConsumer.setColor(255, 255, 255, 255);
        vertexConsumer.setOverlay(packedOverlay);
        vertexConsumer.setLight(packedLight);
        vertexConsumer.setNormal(0.0F, 1.0F, 0.0F);
        vertexConsumer.setUv(u2v, v2v);

        // Vertex 3
        vertexConsumer.addVertex(matrix, x3, y3, z3);
        vertexConsumer.setColor(255, 255, 255, 255);
        vertexConsumer.setOverlay(packedOverlay);
        vertexConsumer.setLight(packedLight);
        vertexConsumer.setNormal(0.0F, 1.0F, 0.0F);
        vertexConsumer.setUv(u3v, v3v);

        // Vertex 4
        vertexConsumer.addVertex(matrix, x4, y4, z4);
        vertexConsumer.setColor(255, 255, 255, 255);
        vertexConsumer.setOverlay(packedOverlay);
        vertexConsumer.setLight(packedLight);
        vertexConsumer.setNormal(0.0F, 1.0F, 0.0F);
        vertexConsumer.setUv(u4v, v4v);
    }

    private void renderLavaFace(PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(LAVA_STILL);

        float u0 = sprite.getU(LAVA_CROP_MIN);
        float u1 = sprite.getU(LAVA_CROP_MAX);
        float v0 = sprite.getV(LAVA_CROP_MIN);
        float v1 = sprite.getV(LAVA_CROP_MAX);

        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS));
        Matrix4f matrix = poseStack.last().pose();

        emitLavaQuad(vertexConsumer, matrix, packedLight, packedOverlay,
                PORTAL_X0, PORTAL_Y, PORTAL_Z0, u0, v0,
                PORTAL_X0, PORTAL_Y, PORTAL_Z1, u0, v1,
                PORTAL_X1, PORTAL_Y, PORTAL_Z1, u1, v1,
                PORTAL_X1, PORTAL_Y, PORTAL_Z0, u1, v0);

        emitLavaQuad(vertexConsumer, matrix, packedLight, packedOverlay,
                PORTAL_X1, PORTAL_Y, PORTAL_Z0, u1, v0,
                PORTAL_X1, PORTAL_Y, PORTAL_Z1, u1, v1,
                PORTAL_X0, PORTAL_Y, PORTAL_Z1, u0, v1,
                PORTAL_X0, PORTAL_Y, PORTAL_Z0, u0, v0);
    }

    private void renderGlowCube(PoseStack poseStack, MultiBufferSource buffer, float pulse) {
        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.lightning());
        var pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        float x0 = GLOW_X0, x1 = GLOW_X1;
        float y0 = GLOW_Y0, y1 = GLOW_Y1;
        float z0 = GLOW_Z0, z1 = GLOW_Z1;
        emitDoubleQuad(vertexConsumer, matrix, pulse, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        emitDoubleQuad(vertexConsumer, matrix, pulse, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        emitDoubleQuad(vertexConsumer, matrix, pulse, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        emitDoubleQuad(vertexConsumer, matrix, pulse, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        emitDoubleQuad(vertexConsumer, matrix, pulse, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        emitDoubleQuad(vertexConsumer, matrix, pulse, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1);
    }

    private void emitDoubleQuad(VertexConsumer vertexConsumer, Matrix4f matrix, float pulse, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4) {
        emitQuad(vertexConsumer, matrix, pulse, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4);
        emitQuad(vertexConsumer, matrix, pulse, x4, y4, z4, x3, y3, z3, x2, y2, z2, x1, y1, z1);
    }

    private void emitQuad(VertexConsumer vertexConsumer, Matrix4f matrix, float pulse, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4) {
        int alpha1 = alphaForHeight(y1, pulse);
        int alpha2 = alphaForHeight(y2, pulse);
        int alpha3 = alphaForHeight(y3, pulse);
        int alpha4 = alphaForHeight(y4, pulse);

        // Vertex 1
        vertexConsumer.addVertex(matrix, x1, y1, z1);
        vertexConsumer.setColor(GLOW_R, GLOW_G, GLOW_B, alpha1);
        vertexConsumer.setUv(0.0F, 0.0F);
        vertexConsumer.setOverlay(OverlayTexture.NO_OVERLAY);
        vertexConsumer.setLight(LightTexture.FULL_BRIGHT);
        vertexConsumer.setNormal(0.0F, 1.0F, 0.0F);

        // Vertex 2
        vertexConsumer.addVertex(matrix, x2, y2, z2);
        vertexConsumer.setColor(GLOW_R, GLOW_G, GLOW_B, alpha2);
        vertexConsumer.setUv(1.0F, 0.0F);
        vertexConsumer.setOverlay(OverlayTexture.NO_OVERLAY);
        vertexConsumer.setLight(LightTexture.FULL_BRIGHT);
        vertexConsumer.setNormal(0.0F, 1.0F, 0.0F);

        // Vertex 3
        vertexConsumer.addVertex(matrix, x3, y3, z3);
        vertexConsumer.setColor(GLOW_R, GLOW_G, GLOW_B, alpha3);
        vertexConsumer.setUv(1.0F, 1.0F);
        vertexConsumer.setOverlay(OverlayTexture.NO_OVERLAY);
        vertexConsumer.setLight(LightTexture.FULL_BRIGHT);
        vertexConsumer.setNormal(0.0F, 1.0F, 0.0F);

        // Vertex 4
        vertexConsumer.addVertex(matrix, x4, y4, z4);
        vertexConsumer.setColor(GLOW_R, GLOW_G, GLOW_B, alpha4);
        vertexConsumer.setUv(0.0F, 1.0F);
        vertexConsumer.setOverlay(OverlayTexture.NO_OVERLAY);
        vertexConsumer.setLight(LightTexture.FULL_BRIGHT);
        vertexConsumer.setNormal(0.0F, 1.0F, 0.0F);
    }

    private int alphaForHeight(float y, float pulse) {
        float t = (y - GLOW_Y0) / (GLOW_Y1 - GLOW_Y0);
        float alpha = GLOW_BASE_ALPHA * (1.0F - t) * pulse;
        return Math.max(0, Math.min(255, (int) alpha));
    }
}