package com.example.customenchants.client.renderer;

import com.example.customenchants.block.entity.SkulkTableBlockEntity;
import com.example.customenchants.client.utils.TrahsyRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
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
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class SculkTableRenderer implements BlockEntityRenderer<SkulkTableBlockEntity> {

    private static final ResourceLocation SCULK_SPRITE = ResourceLocation.fromNamespaceAndPath("minecraft", "block/sculk");
    private static final ResourceLocation WARDEN_TEXTURE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/warden/warden.png");
    private static final ResourceLocation WARDEN_BIO_TEXTURE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/warden/warden_bioluminescent_layer.png");
    private static final ResourceLocation WARDEN_HEART_TEXTURE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/warden/warden_heart.png");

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

    private static final float SCULK_CROP_MIN = 5.0F / 16.0F;
    private static final float SCULK_CROP_MAX = 11.0F / 16.0F;

    private static final int GLOW_R = 40;
    private static final int GLOW_G = 190;
    private static final int GLOW_B = 220;
    private static final int GLOW_BASE_ALPHA = 140;

    private static final float BEAT_PERIOD = 70.0F;

    private static final int RIPPLE_GRID = 6;
    private static final float RIPPLE_WIDTH = 1.0F / 16.0F;
    private static final float RIPPLE_Y = PORTAL_Y + 0.002F;
    private static final float RIPPLE_MAX_RADIUS = 0.30F;

    private static final float WARDEN_SCALE = 0.12F;
    private static final float WARDEN_Y = 1.0F;

    private static final int WISP_COUNT = 7;
    private static final int WISP_TRAIL = 4;
    private static final float WISP_SIZE = 0.018F;
    private static final float WISP_BOTTOM = PORTAL_Y + 0.05F;
    private static final float WISP_HEIGHT = 0.75F;

    private final ModelPart wardenRoot;
    private final ModelPart wardenBone;
    private final ModelPart wardenBody;
    private final ModelPart wardenHead;
    private final ModelPart wardenLeftTendril;
    private final ModelPart wardenRightTendril;
    private final ModelPart wardenLeftArm;
    private final ModelPart wardenRightArm;

    public SculkTableRenderer(BlockEntityRendererProvider.Context context) {
        this.wardenRoot = context.bakeLayer(ModelLayers.WARDEN);
        this.wardenBone = this.wardenRoot.getChild("bone");
        this.wardenBody = this.wardenBone.getChild("body");
        this.wardenHead = this.wardenBody.getChild("head");
        this.wardenLeftTendril = this.wardenHead.getChild("left_tendril");
        this.wardenRightTendril = this.wardenHead.getChild("right_tendril");
        this.wardenLeftArm = this.wardenBody.getChild("left_arm");
        this.wardenRightArm = this.wardenBody.getChild("right_arm");
    }

    @Override
    public void render(SkulkTableBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        float time = blockEntity.time + partialTick;
        float beat = heartbeat(time);
        float pulse = Math.min(1.0F, 0.55F + 0.15F * (float) Math.sin(time * 0.05D) + 0.45F * beat);

        renderSculkFace(poseStack, buffer, packedLight, packedOverlay);
        renderChargeRipple(poseStack, buffer, time);
        renderGlowCube(poseStack, buffer, pulse);
        renderWarden(time, beat, poseStack, buffer);
        renderSoulWisps(blockEntity, time, poseStack, buffer);
    }

    private static float rnd(int seed, int i, int k) {
        int h = seed * 374761393 + i * 668265263 + k * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= (h >>> 16);
        return (h & 0xFFFF) / 65535.0F;
    }

    private static float hash(int x, int z) {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0F;
    }

    private static int lerp(int a, int b, float c) {
        return (int) (a + (b - a) * c);
    }

    private static float heartbeat(float time) {
        float p = (time % BEAT_PERIOD) / BEAT_PERIOD;
        float b1 = (float) Math.exp(-Math.pow((p - 0.05D) / 0.04D, 2.0D));
        float b2 = 0.7F * (float) Math.exp(-Math.pow((p - 0.20D) / 0.05D, 2.0D));
        return Math.min(1.0F, b1 + b2);
    }

    private void renderSculkFace(PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(SCULK_SPRITE);

        float u0 = sprite.getU(SCULK_CROP_MIN);
        float u1 = sprite.getU(SCULK_CROP_MAX);
        float v0 = sprite.getV(SCULK_CROP_MIN);
        float v1 = sprite.getV(SCULK_CROP_MAX);

        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS));
        Matrix4f matrix = poseStack.last().pose();

        emitSculkQuad(vertexConsumer, matrix, packedLight, packedOverlay,
                PORTAL_X0, PORTAL_Y, PORTAL_Z0, u0, v0,
                PORTAL_X0, PORTAL_Y, PORTAL_Z1, u0, v1,
                PORTAL_X1, PORTAL_Y, PORTAL_Z1, u1, v1,
                PORTAL_X1, PORTAL_Y, PORTAL_Z0, u1, v0);

        emitSculkQuad(vertexConsumer, matrix, packedLight, packedOverlay,
                PORTAL_X1, PORTAL_Y, PORTAL_Z0, u1, v0,
                PORTAL_X1, PORTAL_Y, PORTAL_Z1, u1, v1,
                PORTAL_X0, PORTAL_Y, PORTAL_Z1, u0, v1,
                PORTAL_X0, PORTAL_Y, PORTAL_Z0, u0, v0);
    }

    private void emitSculkQuad(VertexConsumer vertexConsumer, Matrix4f matrix, int packedLight, int packedOverlay, float x1, float y1, float z1, float u1v, float v1v, float x2, float y2, float z2, float u2v, float v2v, float x3, float y3, float z3, float u3v, float v3v, float x4, float y4, float z4, float u4v, float v4v) {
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

    private void renderChargeRipple(PoseStack poseStack, MultiBufferSource buffer, float time) {
        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
        Matrix4f matrix = poseStack.last().pose();

        float p = (time % BEAT_PERIOD) / BEAT_PERIOD;
        float progress = Mth.clamp((p - 0.05F) / 0.65F, 0.0F, 1.0F);
        boolean active = p >= 0.05F && p <= 0.70F;
        float ringR = progress * RIPPLE_MAX_RADIUS;
        float ringFade = (1.0F - progress) * (1.0F - progress);

        float cell = (PORTAL_X1 - PORTAL_X0) / RIPPLE_GRID;

        for (int cx = 0; cx < RIPPLE_GRID; cx++) {
            for (int cz = 0; cz < RIPPLE_GRID; cz++) {
                float x0 = PORTAL_X0 + cx * cell, x1 = x0 + cell;
                float z0 = PORTAL_Z0 + cz * cell, z1 = z0 + cell;

                float dx = (x0 + cell * 0.5F) - 0.5F;
                float dz = (z0 + cell * 0.5F) - 0.5F;
                float d = Mth.sqrt(dx * dx + dz * dz);

                float ring = 0.0F;
                if (active) {
                    float k = (d - ringR) / RIPPLE_WIDTH;
                    ring = (float) Math.exp(-k * k) * ringFade;
                }

                float seed = hash(cx, cz);
                float wave = 0.5F + 0.5F * Mth.sin(time * 0.04F + seed * Mth.TWO_PI);
                float glint = wave * wave * wave * 0.30F;

                float strength = Mth.clamp(ring * 0.9F + glint, 0.0F, 1.0F);
                int a = (int) (170.0F * strength);
                if (a < 3) {
                    continue;
                }
                int r = lerp(20, 140, ring);
                int g = lerp(150, 255, ring);
                int b = lerp(170, 255, ring);

                vc.addVertex(matrix, x0, RIPPLE_Y, z0).setColor(r, g, b, a);
                vc.addVertex(matrix, x0, RIPPLE_Y, z1).setColor(r, g, b, a);
                vc.addVertex(matrix, x1, RIPPLE_Y, z1).setColor(r, g, b, a);
                vc.addVertex(matrix, x1, RIPPLE_Y, z0).setColor(r, g, b, a);
            }
        }
    }

    private void animateWarden(float age, float beat) {
        this.wardenBone.xRot = 0.0F;
        this.wardenBody.xRot = 0.04F * Mth.sin(age * 0.04F);
        this.wardenHead.xRot = 0.12F * Mth.sin(age * 0.05F);
        this.wardenHead.yRot = 0.35F * Mth.sin(age * 0.03F);

        this.wardenRightArm.xRot = 0.10F * Mth.sin(age * 0.06F);
        this.wardenLeftArm.xRot = -0.10F * Mth.sin(age * 0.06F);
        this.wardenRightArm.zRot = 0.04F;
        this.wardenLeftArm.zRot = -0.04F;

        float tendril = (0.25F + 0.75F * beat) * Mth.cos(age * 0.9F) * 0.3F;
        this.wardenLeftTendril.xRot = tendril;
        this.wardenRightTendril.xRot = -tendril;
    }

    private void renderWardenPass(PoseStack poseStack, VertexConsumer consumer, float yaw, float scale, float bob, float r, float g, float b, float a) {
        poseStack.pushPose();
        poseStack.translate(0.5F, WARDEN_Y + bob, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.scale(-scale, -scale, scale);
        poseStack.translate(0.0F, -1.501F, 0.0F);
        consumer.setColor(r, g, b, a);
        this.wardenRoot.render(poseStack, consumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }

    private void renderWarden(float time, float beat, PoseStack poseStack, MultiBufferSource buffer) {
        float flicker = 0.85F + 0.15F * Mth.sin(time * 0.37F);
        if (Math.floorMod((int) (time * 0.5F), 61) == 0) {
            flicker *= 0.3F;
        }

        float yaw = 180.0F + time * 0.8F;
        float bob = 0.03F * Mth.sin(time * 0.06F);
        float scale = WARDEN_SCALE * (1.0F + 0.03F * beat);

        animateWarden(time, beat);

        VertexConsumer base = buffer.getBuffer(TrahsyRenderTypes.holoNoCull(WARDEN_TEXTURE));
        renderWardenPass(poseStack, base, yaw, scale, bob, 0.15F, 0.55F, 0.65F, 0.55F * flicker);

        VertexConsumer bio = buffer.getBuffer(RenderType.eyes(WARDEN_BIO_TEXTURE));
        renderWardenPass(poseStack, bio, yaw, scale, bob, 0.35F, 1.0F, 1.0F, Math.min(1.0F, 0.9F * flicker));

        VertexConsumer heart = buffer.getBuffer(RenderType.eyes(WARDEN_HEART_TEXTURE));
        renderWardenPass(poseStack, heart, yaw, scale, bob, 0.5F, 1.0F, 1.0F, 0.25F + 0.75F * beat);
    }

    private void renderSoulWisps(SkulkTableBlockEntity be, float time, PoseStack poseStack, MultiBufferSource buffer) {
        int seed = be.getBlockPos().hashCode();
        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
        Matrix4f matrix = poseStack.last().pose();

        for (int i = 0; i < WISP_COUNT; i++) {
            float dir = (i % 2 == 0) ? 1.0F : -1.0F;
            float phase = rnd(seed, i, 40);
            float speed = 0.8F + 0.5F * rnd(seed, i, 41);
            float radiusBase = 0.36F + 0.08F * rnd(seed, i, 42);

            for (int k = 0; k < WISP_TRAIL; k++) {
                float t = time - k * 2.5F;
                float frac = Mth.frac(t * 0.0045F * speed + phase);
                float fade = Mth.sin(Mth.PI * frac);
                float trailFade = 1.0F - (float) k / WISP_TRAIL;

                float theta = phase * Mth.TWO_PI + dir * t * 0.035F * speed;
                float radius = radiusBase + 0.05F * Mth.sin(t * 0.03F + i * 2.0F);
                float x = 0.5F + radius * Mth.cos(theta);
                float z = 0.5F + radius * Mth.sin(theta);
                float y = WISP_BOTTOM + frac * WISP_HEIGHT;

                float size = WISP_SIZE * (1.0F - 0.15F * k) * (0.6F + 0.4F * fade);
                int a = (int) (210.0F * fade * trailFade);
                if (a < 3) {
                    continue;
                }
                emitCube(vc, matrix, x, y, z, size, 110, 250, 255, a);
            }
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