package com.example.customenchants.client.renderer;

import com.example.customenchants.block.entity.VoidTableBlockEntity;
import com.example.customenchants.client.utils.TrahsyRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EndermanModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.monster.EnderMan;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class VoidTableRenderer implements BlockEntityRenderer<VoidTableBlockEntity> {

    private static final ResourceLocation ENDERMAN_TEXTURE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/enderman/enderman.png");
    private static final ResourceLocation ENDERMAN_EYES_TEXTURE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/enderman/enderman_eyes.png");
    public static final ResourceLocation EYE_OF_ENDER_MODEL = ResourceLocation.fromNamespaceAndPath("nexus_enchanting", "block/eye_of_ender");

    private static final float PORTAL_X0 = 5.0F / 16.0F;
    private static final float PORTAL_X1 = 11.0F / 16.0F;
    private static final float PORTAL_Y = 11.5F / 16.0F;
    private static final float PORTAL_Z0 = 5.0F / 16.0F;
    private static final float PORTAL_Z1 = 11.0F / 16.0F;

    private static final float GLOW_X0 = 5.001F / 16.0F;
    private static final float GLOW_X1 = 10.999F / 16.0F;
    private static final float GLOW_Y0 = 11.499F / 16.0F;
    private static final float GLOW_Y1 = 18.0F / 16.0F;
    private static final float GLOW_Z0 = 5.001F / 16.0F;
    private static final float GLOW_Z1 = 10.999F / 16.0F;

    private static final int GLOW_R = 110;
    private static final int GLOW_G = 255;
    private static final int GLOW_B = 210;
    private static final int GLOW_BASE_ALPHA = 140;

    private static final float HOLO_R = GLOW_R / 255.0F;
    private static final float HOLO_G = GLOW_G / 255.0F;
    private static final float HOLO_B = GLOW_B / 255.0F;

    private static final int ENDERMAN_COUNT = 3;
    private static final float ENDERMAN_SCALE = 0.32F;
    private static final float ENDERMAN_Y = PORTAL_Y + 0.35F;
    private static final float ORBIT_RADIUS = 0.56F;
    private static final float BLINK_CYCLE = 110.0F;
    private static final int SPARK_COUNT = 8;
    private static final float ENDERMAN_YAW_OFFSET = 0.0F;

    private static final float EYE_SCALE = 0.42F;
    private static final float FRONT_YAW_OFFSET = 0.0F;

    private static final float ARRIVE_WINDOW = 0.07F;
    private static final float LEAVE_WINDOW = 0.14F;
    private static final float ARRIVE_START_DIST = 0.30F;
    private static final float LEAVE_END_DIST = 0.22F;

    private final EndermanModel<EnderMan> endermanModel;
    private final float[] es = new float[7];

    public VoidTableRenderer(BlockEntityRendererProvider.Context context) {
        this.endermanModel = new EndermanModel<>(context.bakeLayer(ModelLayers.ENDERMAN));
    }

    @Override
    public void render(VoidTableBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        float time = blockEntity.time + partialTick;
        float pulse = 0.65F + 0.35F * (float) Math.sin(time * 0.05D);
        int seed = blockEntity.getBlockPos().hashCode();

        renderPortalFace(poseStack, buffer);
        renderGlowCube(poseStack, buffer, pulse);
        renderEndermen(blockEntity, time, poseStack, buffer);
        renderTeleportSparks(seed, time, poseStack, buffer);
        renderEye(blockEntity, time, partialTick, poseStack, buffer);
    }

    private static float rnd(int seed, int i, int k) {
        int h = seed * 374761393 + i * 668265263 + k * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= (h >>> 16);
        return (h & 0xFFFF) / 65535.0F;
    }

    private void renderPortalFace(PoseStack poseStack, MultiBufferSource buffer) {
        VertexConsumer vc = buffer.getBuffer(RenderType.endPortal());
        Matrix4f m = poseStack.last().pose();

        vc.addVertex(m, PORTAL_X0, PORTAL_Y, PORTAL_Z0);
        vc.addVertex(m, PORTAL_X0, PORTAL_Y, PORTAL_Z1);
        vc.addVertex(m, PORTAL_X1, PORTAL_Y, PORTAL_Z1);
        vc.addVertex(m, PORTAL_X1, PORTAL_Y, PORTAL_Z0);

        vc.addVertex(m, PORTAL_X1, PORTAL_Y, PORTAL_Z0);
        vc.addVertex(m, PORTAL_X1, PORTAL_Y, PORTAL_Z1);
        vc.addVertex(m, PORTAL_X0, PORTAL_Y, PORTAL_Z1);
        vc.addVertex(m, PORTAL_X0, PORTAL_Y, PORTAL_Z0);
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

    private void renderEye(VoidTableBlockEntity be, float time, float partialTick, PoseStack poseStack, MultiBufferSource buffer) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(EYE_OF_ENDER_MODEL));

        float awareness = Mth.lerp(partialTick, be.prevAwareness, be.awareness);
        float lookYaw = Mth.rotLerp(partialTick, be.prevYaw, be.yaw);
        float lookPitch = Mth.lerp(partialTick, be.prevPitch, be.pitch);

        float idleYaw = Mth.rotLerp(partialTick, be.prevIdleYaw, be.idleYaw);
        float idlePitch = Mth.lerp(partialTick, be.prevIdlePitch, be.idlePitch);
        float idleBob = Mth.lerp(partialTick, be.prevIdleBob, be.idleBob) + 0.008F * Mth.sin(time * 0.08F);

        float nearBob = 0.015F * Mth.sin(time * 0.15F);
        float bob = Mth.lerp(awareness, idleBob, nearBob);

        float yaw = Mth.rotLerp(awareness, idleYaw, lookYaw);
        float pitch = Mth.rotLerp(awareness, idlePitch, lookPitch);

        float scale = EYE_SCALE * (1.0F + 0.12F * awareness + 0.03F * Mth.sin(time * 0.3F) * awareness);

        float flicker = 0.80F + 0.20F * Mth.sin(time * 0.37F);
        if (Math.floorMod((int) (time * 0.5F), 53) == 0) {
            flicker *= 0.3F;
        }
        float baseAlpha = Mth.lerp(awareness, 0.45F, 0.85F);
        float alpha = Math.min(1.0F, baseAlpha * flicker);

        float jitter = (Math.floorMod((int) (time * 0.5F), 53) == 0) ? 0.015F * Mth.sin(time * 40.0F) : 0.0F;

        poseStack.pushPose();
        poseStack.translate(0.5F + jitter, VoidTableBlockEntity.EYE_Y + bob, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw + FRONT_YAW_OFFSET));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        poseStack.scale(scale, scale, scale);
        poseStack.translate(-0.5F, -0.5F, -0.5F);

        VertexConsumer bodyVc = buffer.getBuffer(TrahsyRenderTypes.holoNoCull(TextureAtlas.LOCATION_BLOCKS));
        renderQuads(poseStack, bodyVc, model, 0.45F, 1.0F, 0.9F, alpha * 0.7F);

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.scale(1.12F, 1.12F, 1.12F);
        poseStack.translate(-0.5F, -0.5F, -0.5F);
        VertexConsumer glowVc = buffer.getBuffer(RenderType.eyes(TextureAtlas.LOCATION_BLOCKS));
        renderQuads(poseStack, glowVc, model, HOLO_R, HOLO_G, HOLO_B, alpha * 0.35F);
        poseStack.popPose();

        poseStack.popPose();
    }

    private void renderQuads(PoseStack poseStack, VertexConsumer vc, BakedModel model, float r, float g, float b, float a) {
        PoseStack.Pose pose = poseStack.last();
        RandomSource random = RandomSource.create();
        for (Direction dir : Direction.values()) {
            random.setSeed(42L);
            for (net.minecraft.client.renderer.block.model.BakedQuad quad : model.getQuads(null, dir, random, ModelData.EMPTY, null)) {
                emitBakedQuad(pose, vc, quad, r, g, b, a);
            }
        }
        random.setSeed(42L);
        for (net.minecraft.client.renderer.block.model.BakedQuad quad : model.getQuads(null, null, random, ModelData.EMPTY, null)) {
            emitBakedQuad(pose, vc, quad, r, g, b, a);
        }
    }

    private void emitBakedQuad(PoseStack.Pose pose, VertexConsumer vc, net.minecraft.client.renderer.block.model.BakedQuad quad, float r, float g, float b, float a) {
        int[] data = quad.getVertices();
        Matrix4f mat = pose.pose();
        Direction face = quad.getDirection();
        Vector3f n = pose.normal().transform(new Vector3f(face.getStepX(), face.getStepY(), face.getStepZ()));

        int ri = (int) (r * 255.0F);
        int gi = (int) (g * 255.0F);
        int bi = (int) (b * 255.0F);
        int ai = (int) (Mth.clamp(a, 0.0F, 1.0F) * 255.0F);

        for (int v = 0; v < 4; v++) {
            int o = v * 8;
            float x = Float.intBitsToFloat(data[o]);
            float y = Float.intBitsToFloat(data[o + 1]);
            float z = Float.intBitsToFloat(data[o + 2]);
            float u = Float.intBitsToFloat(data[o + 4]);
            float vv = Float.intBitsToFloat(data[o + 5]);

            vc.addVertex(mat, x, y, z);
            vc.setColor(ri, gi, bi, ai).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(n.x(), n.y(), n.z());
            vc.setUv(u, vv);
        }
    }

    private void endermanState(int seed, int i, float time, float[] out) {
        float t = time + i * 41.0F;
        float cyc = t / BLINK_CYCLE;
        int idx = (int) Math.floor(cyc);
        float f = cyc - idx;
        int s = seed * 31 + idx * 131;

        float dir = (i % 2 == 0) ? 1.0F : -1.0F;
        float theta = Mth.TWO_PI * i / ENDERMAN_COUNT + (rnd(s, i, 23) - 0.5F) * 1.6F + 0.25F * Mth.sin(t * 0.021F + Mth.TWO_PI * rnd(seed, i, 1)) + dir * (f - 0.5F) * 0.35F;
        float radius = ORBIT_RADIUS + (rnd(s, i, 2) - 0.5F) * 0.12F + 0.04F * Mth.sin(t * 0.031F + Mth.TWO_PI * rnd(seed, i, 2));

        out[0] = 0.5F + radius * Mth.cos(theta);
        out[1] = ENDERMAN_Y + 0.02F * Mth.sin(t * 0.07F);
        out[2] = 0.5F + radius * Mth.sin(theta);
        out[3] = theta;
        out[4] = Mth.clamp(Math.min(f, 1.0F - f) / 0.07F, 0.0F, 1.0F);
        out[5] = f;
        out[6] = idx;
    }

    private void renderEndermen(VoidTableBlockEntity be, float time, PoseStack poseStack, MultiBufferSource buffer) {
        int seed = be.getBlockPos().hashCode();

        VertexConsumer base = buffer.getBuffer(TrahsyRenderTypes.holoNoCull(ENDERMAN_TEXTURE));
        for (int i = 0; i < ENDERMAN_COUNT; i++) {
            renderOneEnderman(seed, i, time, poseStack, base, 0.35F, 0.7F, 1.0F, 0.6F);
        }

        VertexConsumer glow = buffer.getBuffer(RenderType.eyes(ENDERMAN_EYES_TEXTURE));
        for (int i = 0; i < ENDERMAN_COUNT; i++) {
            renderOneEnderman(seed, i, time, poseStack, glow, HOLO_R, HOLO_G, HOLO_B, 1.0F);
        }
    }

    private void renderOneEnderman(int seed, int i, float time, PoseStack poseStack, VertexConsumer consumer, float r, float g, float b, float alphaMul) {
        endermanState(seed, i, time, es);
        float vis = es[4];
        if (vis <= 0.02F) {
            return;
        }
        float t = time + i * 41.0F;
        float theta = es[3];

        float yaw = (float) Math.toDegrees(Math.atan2(Mth.cos(theta), -Mth.sin(theta)));

        float flicker = 0.85F + 0.15F * Mth.sin(t * 0.5F + i * 1.7F);
        if (Math.floorMod((int) (t * 0.5F) + i * 7, 30) == 0) {
            flicker *= 0.4F;
        }

        float ease = vis * vis * (3.0F - 2.0F * vis);
        float sxz = ENDERMAN_SCALE * (0.35F + 0.65F * ease);
        float sy = ENDERMAN_SCALE * (1.0F + 0.6F * (1.0F - ease));
        float glitch = (1.0F - ease) * 0.025F * Mth.sin(t * 2.7F);

        poseStack.pushPose();
        poseStack.translate(es[0] + glitch, es[1], es[2]);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw + ENDERMAN_YAW_OFFSET));
        poseStack.scale(-sxz, -sy, sxz);
        poseStack.translate(0.0F, -1.501F, 0.0F);
        animateEnderman(t * 1.2F);
        consumer.setColor(r, g, b, Math.min(1.0F, alphaMul * flicker * ease));
        this.endermanModel.renderToBuffer(poseStack, consumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }

    private void animateEnderman(float age) {
        EndermanModel<EnderMan> m = this.endermanModel;
        m.carrying = false;
        m.creepy = false;

        m.head.y = -9.0f;
        m.head.z = 0.0F;
        m.head.xRot = 0.1F * Mth.sin(age * 0.05F);
        m.head.yRot = 0.3F * Mth.sin(age * 0.03F);
        m.hat.visible = false;
        m.body.xRot = 0.0F;

        m.rightArm.xRot = -0.25F + 0.20F * Mth.sin(age * 0.08F);
        m.leftArm.xRot = -0.25F - 0.20F * Mth.sin(age * 0.08F);
        m.rightArm.zRot = 0.05F;
        m.leftArm.zRot = -0.05F;
        m.rightLeg.xRot = 0.0F;
        m.leftLeg.xRot = 0.0F;
    }

    private void renderTeleportSparks(int seed, float time, PoseStack poseStack, MultiBufferSource buffer) {
        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
        Matrix4f m = poseStack.last().pose();

        for (int i = 0; i < ENDERMAN_COUNT; i++) {
            endermanState(seed, i, time, es);
            float f = es[5];
            boolean arriving = f < ARRIVE_WINDOW;
            boolean leaving = f > 1.0F - LEAVE_WINDOW;
            if (!arriving && !leaving) {
                continue;
            }

            float q;
            float dist;
            if (arriving) {
                q = f / ARRIVE_WINDOW;
                dist = (1.0F - q * q) * ARRIVE_START_DIST;
            } else {
                q = (f - (1.0F - LEAVE_WINDOW)) / LEAVE_WINDOW;
                dist = q * LEAVE_END_DIST;
            }

            float fade = Mth.sin(Mth.PI * q);
            int a = (int) (230.0F * fade);
            if (a < 3) {
                continue;
            }

            int s = seed * 31 + (int) es[6] * 131 + i * 7;
            float cx = es[0], cy = es[1] + 0.45F, cz = es[2];

            for (int k = 0; k < SPARK_COUNT; k++) {
                float dx = rnd(s, k, 60) * 2.0F - 1.0F;
                float dy = (rnd(s, k, 61) * 2.0F - 1.0F) * 1.4F;
                float dz = rnd(s, k, 62) * 2.0F - 1.0F;
                float len = Math.max(0.25F, Mth.sqrt(dx * dx + dy * dy + dz * dz));
                float d = dist / len;
                boolean teal = (k % 2 == 0);
                emitCube(vc, m, cx + dx * d, cy + dy * d, cz + dz * d, 0.012F * (0.5F + 0.5F * fade), teal ? 110 : 190, teal ? 255 : 120, teal ? 210 : 255, a);
            }
        }
    }

    private void renderGlowCube(PoseStack poseStack, MultiBufferSource buffer, float pulse) {
        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.lightning());
        Matrix4f matrix = poseStack.last().pose();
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
        vertexConsumer.addVertex(matrix, x1, y1, z1);
        vertexConsumer.setColor(GLOW_R, GLOW_G, GLOW_B, alphaForHeight(y1, pulse));
        vertexConsumer.addVertex(matrix, x2, y2, z2);
        vertexConsumer.setColor(GLOW_R, GLOW_G, GLOW_B, alphaForHeight(y2, pulse));
        vertexConsumer.addVertex(matrix, x3, y3, z3);
        vertexConsumer.setColor(GLOW_R, GLOW_G, GLOW_B, alphaForHeight(y3, pulse));
        vertexConsumer.addVertex(matrix, x4, y4, z4);
        vertexConsumer.setColor(GLOW_R, GLOW_G, GLOW_B, alphaForHeight(y4, pulse));
    }

    private int alphaForHeight(float y, float pulse) {
        float t = (y - GLOW_Y0) / (GLOW_Y1 - GLOW_Y0);
        float alpha = GLOW_BASE_ALPHA * (1.0F - t) * pulse;
        return Math.max(0, Math.min(255, (int) alpha));
    }
}