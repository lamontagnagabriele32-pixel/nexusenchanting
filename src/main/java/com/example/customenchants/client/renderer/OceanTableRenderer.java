package com.example.customenchants.client.renderer;

import com.example.customenchants.block.entity.OceanTableBlockEntity;
import com.example.customenchants.client.utils.TrahsyRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.CodModel;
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
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Cod;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class OceanTableRenderer implements BlockEntityRenderer<OceanTableBlockEntity> {

    private static final ResourceLocation WATER_STILL = ResourceLocation.fromNamespaceAndPath("minecraft", "block/water_still");
    private static final ResourceLocation COD_TEXTURE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/fish/cod.png");
    private static final ResourceLocation CONDUIT_SHELL_TEX = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/conduit/cage.png");
    private static final ResourceLocation CONDUIT_EYE_TEX = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/conduit/open_eye.png");

    private final float[] st = new float[12];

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

    private static final float WATER_CROP_MIN = 5.0F;
    private static final float WATER_CROP_MAX = 11.0F;

    private static final int WATER_R = 50;
    private static final int WATER_G = 130;
    private static final int WATER_B = 220;
    private static final int WATER_ALPHA = 210;

    private static final int GLOW_R = 64;
    private static final int GLOW_G = 165;
    private static final int GLOW_B = 150;
    private static final int GLOW_BASE_ALPHA = 140;

    private static final int FISH_COUNT = 5;
    private static final float FISH_SCALE = 0.32F;

    private static final float SWIM_CENTER_Y = 1.2F;
    private static final float SWIM_AMP_Y = 0.20F;
    private static final float ORBIT_MIN = 0.35F;
    private static final float ORBIT_MAX = 0.48F;

    private static final float CONDUIT_Y = 1.2F;
    private static final float CONDUIT_SCALE = 0.5F;

    private final CodModel<Cod> fishModel;
    private final float[] posA = new float[3];
    private final float[] posB = new float[3];

    private final ModelPart conduitEye;
    private final ModelPart conduitCage;

    public OceanTableRenderer(BlockEntityRendererProvider.Context context) {
        this.fishModel = new CodModel<>(context.bakeLayer(ModelLayers.COD));
        this.conduitEye = context.bakeLayer(ModelLayers.CONDUIT_EYE);
        this.conduitCage = context.bakeLayer(ModelLayers.CONDUIT_CAGE);
    }

    @Override
    public void render(OceanTableBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        float time = blockEntity.time + partialTick;
        float pulse = 0.65F + 0.35F * (float) Math.sin(time * 0.05D);
        renderWaterFace(poseStack, buffer, packedLight, packedOverlay);
        renderGlowCube(poseStack, buffer, pulse);
        renderConduit(time, poseStack, buffer);
        renderHologramFish(blockEntity, time, poseStack, buffer);
    }

    private static float rnd(int seed, int i, int k) {
        int h = seed * 374761393 + i * 668265263 + k * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= (h >>> 16);
        return (h & 0xFFFF) / 65535.0F;
    }

    private static void path(int seed, int fish, float t, float[] out) {
        float dir = rnd(seed, fish, 20) < 0.5F ? -1.0F : 1.0F;
        float w1 = 0.016F + 0.012F * rnd(seed, fish, 21);
        float w2 = 0.020F + 0.020F * rnd(seed, fish, 22);
        float theta = Mth.TWO_PI * rnd(seed, fish, 23) + dir * (w1 * t + 0.3F * Mth.sin(w2 * t + Mth.TWO_PI * rnd(seed, fish, 24)));

        float rv = 0.65F * Mth.sin((0.018F + 0.022F * rnd(seed, fish, 25)) * t + Mth.TWO_PI * rnd(seed, fish, 26)) + 0.35F * Mth.sin((0.031F + 0.030F * rnd(seed, fish, 27)) * t + Mth.TWO_PI * rnd(seed, fish, 28));
        float yv = 0.65F * Mth.sin((0.018F + 0.022F * rnd(seed, fish, 29)) * t + Mth.TWO_PI * rnd(seed, fish, 30)) + 0.35F * Mth.sin((0.031F + 0.030F * rnd(seed, fish, 31)) * t + Mth.TWO_PI * rnd(seed, fish, 32));

        float radius = ORBIT_MIN + (ORBIT_MAX - ORBIT_MIN) * (0.5F + 0.5F * rv);
        out[0] = 0.5F + radius * Mth.cos(theta);
        out[1] = SWIM_CENTER_Y + SWIM_AMP_Y * yv;
        out[2] = 0.5F + radius * Mth.sin(theta);
    }

    private void computeFish(int seed, int i, float time) {
        float t = time + i * 37.0F;
        path(seed, i, t, posA);
        path(seed, i, t + 2.0F, posB);
        float dx = posB[0] - posA[0], dy = posB[1] - posA[1], dz = posB[2] - posA[2];
        float horiz = Mth.sqrt(dx * dx + dz * dz);

        float hue = rnd(seed, i, 99);
        float flicker = 0.75F + 0.25F * Mth.sin(t * 0.37F + i * 1.7F);
        if (Math.floorMod((int) (t * 0.5F) + i * 7, 45) == 0) {
            flicker *= 0.25F;
        }

        st[0] = posA[0];
        st[1] = posA[1];
        st[2] = posA[2];
        st[3] = dx;
        st[4] = dz;
        st[5] = (float) Math.toDegrees(Math.atan2(-dx, dz));
        st[6] = (float) Math.toDegrees(Math.atan2(dy, Math.max(horiz, 1.0E-5F)));
        st[7] = 0.20F + 0.20F * hue;
        st[8] = 0.85F + 0.10F * hue;
        st[9] = 1.00F - 0.15F * hue;
        st[10] = 0.60F * flicker;
        st[11] = t;
    }

    private void renderConduit(float time, PoseStack poseStack, MultiBufferSource buffer) {
        float rot = time * -0.0375F;
        float bobT = Mth.sin(time * 0.1F) / 2.0F + 0.5F;
        float bob = (bobT * bobT + bobT) * 0.2F - 0.2F;
        int light = LightTexture.FULL_BRIGHT;
        int overlay = OverlayTexture.NO_OVERLAY;

        float flicker = 0.80F + 0.20F * Mth.sin(time * 0.37F);
        if (Math.floorMod((int) (time * 0.5F), 53) == 0) {
            flicker *= 0.3F;
        }
        float r = 0.25F, g = 0.92F, b = 1.0F;
        float alpha = 0.65F * flicker;

        Vector3f axis = new Vector3f(0.5F, 1.0F, 0.5F).normalize();

        poseStack.pushPose();
        poseStack.translate(0.5F, CONDUIT_Y, 0.5F);
        poseStack.scale(CONDUIT_SCALE, CONDUIT_SCALE, CONDUIT_SCALE);

        VertexConsumer cageGlow = buffer.getBuffer(TrahsyRenderTypes.holoNoCull(CONDUIT_SHELL_TEX));
        poseStack.pushPose();
        poseStack.translate(0.0F, bob, 0.0F);
        poseStack.mulPose(new Quaternionf().rotationAxis(rot, axis));
        cageGlow.setColor(r, g, b, Math.min(1.0F, flicker));
        this.conduitCage.render(poseStack, cageGlow, light, overlay);
        poseStack.popPose();

        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        VertexConsumer eye = buffer.getBuffer(RenderType.eyes(CONDUIT_EYE_TEX));
        poseStack.pushPose();
        poseStack.translate(0.0F, bob, 0.0F);
        poseStack.scale(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-camera.getYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(camera.getXRot()));
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        eye.setColor(0.6F, 1.0F, 1.0F, Math.min(1.0F, alpha * 1.4F));
        this.conduitEye.render(poseStack, eye, light, overlay);
        poseStack.popPose();

        poseStack.popPose();
    }

    private void applyFishTransform(PoseStack poseStack) {
        poseStack.translate(st[0], st[1], st[2]);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - st[5]));
        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.clamp(st[6], -35.0F, 35.0F)));
        poseStack.scale(-FISH_SCALE, -FISH_SCALE, FISH_SCALE);
        poseStack.translate(0.0F, -1.501F, 0.0F);
    }

    private void renderHologramFish(OceanTableBlockEntity be, float time, PoseStack poseStack, MultiBufferSource buffer) {
        int seed = be.getBlockPos().hashCode();

        for (int i = 0; i < FISH_COUNT; i++) {
            computeFish(seed, i, time);
        }

        VertexConsumer body = buffer.getBuffer(RenderType.eyes(COD_TEXTURE));
        for (int i = 0; i < FISH_COUNT; i++) {
            computeFish(seed, i, time);
            poseStack.pushPose();
            applyFishTransform(poseStack);
            animateFish(st[11] * 1.6F + i * 11.0F);
            body.setColor(st[7], st[8], st[9], st[10]);
            this.fishModel.renderToBuffer(poseStack, body, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
    }

    private void animateFish(float age) {
        var root = this.fishModel.root();
        root.getChild("tail_fin").yRot = -0.45F * Mth.sin(0.6F * age);
        float flap = 0.25F + 0.2F * Mth.sin(0.3F * age);
        root.getChild("right_fin").zRot = -flap;
        root.getChild("left_fin").zRot = flap;
    }

    private void renderWaterFace(PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(WATER_STILL);

        float u0 = sprite.getU(WATER_CROP_MIN);
        float u1 = sprite.getU(WATER_CROP_MAX);
        float v0 = sprite.getV(WATER_CROP_MIN);
        float v1 = sprite.getV(WATER_CROP_MAX);

        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.translucent());
        Matrix4f matrix = poseStack.last().pose();

        emitWaterQuad(vertexConsumer, matrix, packedLight, packedOverlay,
                PORTAL_X0, PORTAL_Y, PORTAL_Z0, u0, v0,
                PORTAL_X0, PORTAL_Y, PORTAL_Z1, u0, v1,
                PORTAL_X1, PORTAL_Y, PORTAL_Z1, u1, v1,
                PORTAL_X1, PORTAL_Y, PORTAL_Z0, u1, v0);

        emitWaterQuad(vertexConsumer, matrix, packedLight, packedOverlay,
                PORTAL_X1, PORTAL_Y, PORTAL_Z0, u1, v0,
                PORTAL_X1, PORTAL_Y, PORTAL_Z1, u1, v1,
                PORTAL_X0, PORTAL_Y, PORTAL_Z1, u0, v1,
                PORTAL_X0, PORTAL_Y, PORTAL_Z0, u0, v0);
    }

    private void emitWaterQuad(VertexConsumer vertexConsumer, Matrix4f matrix, int packedLight, int packedOverlay, float x1, float y1, float z1, float u1v, float v1v, float x2, float y2, float z2, float u2v, float v2v, float x3, float y3, float z3, float u3v, float v3v, float x4, float y4, float z4, float u4v, float v4v) {
        // Vertex 1
        vertexConsumer.setColor(WATER_R, WATER_G, WATER_B, WATER_ALPHA);
        vertexConsumer.setOverlay(packedOverlay);
        vertexConsumer.setLight(packedLight);
        vertexConsumer.setNormal(0.0F, 1.0F, 0.0F);
        vertexConsumer.setUv(u1v, v1v);
        vertexConsumer.addVertex(matrix, x1, y1, z1);

        // Vertex 2
        vertexConsumer.setColor(WATER_R, WATER_G, WATER_B, WATER_ALPHA);
        vertexConsumer.setOverlay(packedOverlay);
        vertexConsumer.setLight(packedLight);
        vertexConsumer.setNormal(0.0F, 1.0F, 0.0F);
        vertexConsumer.setUv(u2v, v2v);
        vertexConsumer.addVertex(matrix, x2, y2, z2);

        // Vertex 3
        vertexConsumer.setColor(WATER_R, WATER_G, WATER_B, WATER_ALPHA);
        vertexConsumer.setOverlay(packedOverlay);
        vertexConsumer.setLight(packedLight);
        vertexConsumer.setNormal(0.0F, 1.0F, 0.0F);
        vertexConsumer.setUv(u3v, v3v);
        vertexConsumer.addVertex(matrix, x3, y3, z3);

        // Vertex 4
        vertexConsumer.setColor(WATER_R, WATER_G, WATER_B, WATER_ALPHA);
        vertexConsumer.setOverlay(packedOverlay);
        vertexConsumer.setLight(packedLight);
        vertexConsumer.setNormal(0.0F, 1.0F, 0.0F);
        vertexConsumer.setUv(u4v, v4v);
        vertexConsumer.addVertex(matrix, x4, y4, z4);
    }

    private void renderGlowCube(PoseStack poseStack, MultiBufferSource buffer, float pulse) {
        VertexConsumer vertexConsumer = buffer.getBuffer(TrahsyRenderTypes.additiveGlow());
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
        vertexConsumer.setColor(GLOW_R, GLOW_G, GLOW_B, alpha1);
        vertexConsumer.setUv(0.0F, 0.0F);
        vertexConsumer.setOverlay(OverlayTexture.NO_OVERLAY);
        vertexConsumer.setLight(LightTexture.FULL_BRIGHT);
        vertexConsumer.setNormal(0.0F, 1.0F, 0.0F);
        vertexConsumer.addVertex(matrix, x1, y1, z1);

        // Vertex 2
        vertexConsumer.setColor(GLOW_R, GLOW_G, GLOW_B, alpha2);
        vertexConsumer.setUv(1.0F, 0.0F);
        vertexConsumer.setOverlay(OverlayTexture.NO_OVERLAY);
        vertexConsumer.setLight(LightTexture.FULL_BRIGHT);
        vertexConsumer.setNormal(0.0F, 1.0F, 0.0F);
        vertexConsumer.addVertex(matrix, x2, y2, z2);

        // Vertex 3
        vertexConsumer.setColor(GLOW_R, GLOW_G, GLOW_B, alpha3);
        vertexConsumer.setUv(1.0F, 1.0F);
        vertexConsumer.setOverlay(OverlayTexture.NO_OVERLAY);
        vertexConsumer.setLight(LightTexture.FULL_BRIGHT);
        vertexConsumer.setNormal(0.0F, 1.0F, 0.0F);
        vertexConsumer.addVertex(matrix, x3, y3, z3);

        // Vertex 4
        vertexConsumer.setColor(GLOW_R, GLOW_G, GLOW_B, alpha4);
        vertexConsumer.setUv(0.0F, 1.0F);
        vertexConsumer.setOverlay(OverlayTexture.NO_OVERLAY);
        vertexConsumer.setLight(LightTexture.FULL_BRIGHT);
        vertexConsumer.setNormal(0.0F, 1.0F, 0.0F);
        vertexConsumer.addVertex(matrix, x4, y4, z4);
    }

    private int alphaForHeight(float y, float pulse) {
        float t = (y - GLOW_Y0) / (GLOW_Y1 - GLOW_Y0);
        float alpha = GLOW_BASE_ALPHA * (1.0F - t) * pulse;
        return Math.max(0, Math.min(255, (int) alpha));
    }
}