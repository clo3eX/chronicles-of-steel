package com.chroniclesofsteel.client;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.config.ModClientConfig;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.ModDataComponents;
import com.chroniclesofsteel.trait.AwakenedTrait;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import dev.elifian.chaoslib.common.api.iris.IrisCompat;
import dev.elifian.chaoslib.common.api.iris.IrisCompatibleShaderInstance;
import net.minecraft.Util;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import java.io.IOException;
import java.util.function.Function;

@EventBusSubscriber(modid = ChroniclesOfSteel.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RelicAuraShader {
    public static final ResourceLocation AURA_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "textures/misc/relic_aura.png");
    public static final ResourceLocation ARMOR_SHEEN_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "textures/misc/armor_sheen.png");
    private static final ResourceLocation SHADER_ID =
            ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "relic_aura");

    private static ShaderInstance shader;

    private static final Function<ResourceLocation, RenderType> AURA_LAYERS = Util.memoize(AuraRenderType::new);

    private RelicAuraShader() {
    }

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(
                new IrisCompatibleShaderInstance(event.getResourceProvider(), SHADER_ID, DefaultVertexFormat.NEW_ENTITY),
                instance -> shader = instance
        );
    }

    public static RenderType getAuraRenderType(ResourceLocation texture) {
        RenderType effectLayer = AURA_LAYERS.apply(texture);
        RenderType fallback = RenderType.entityTranslucentEmissive(texture);
        return IrisCompat.wrapEntityRenderLayer(effectLayer, fallback);
    }

    public static RenderType getArmorSheenRenderType(float uOffset, float vOffset) {
        RenderType effectLayer = new ArmorSheenRenderType(uOffset, vOffset);
        RenderType fallback = RenderType.energySwirl(ARMOR_SHEEN_TEXTURE, uOffset, vOffset);
        return IrisCompat.wrapEntityRenderLayer(effectLayer, fallback);
    }

    public static int resolveAuraColor(ItemStack stack) {
        if (stack.isEmpty() || !ModClientConfig.enableRelicShaderAura()) {
            return 0;
        }
        ItemChronicleData data = stack.get(ModDataComponents.CHRONICLE.get());
        if (data == null || data.broken() || data.unlockedTraits().isEmpty()) {
            return 0;
        }
        if (data.hasTrait(AwakenedTrait.BLOODLUST.getId())) {
            return 0x34E0283C;
        }
        if (data.hasTrait(AwakenedTrait.UNDYING_OATH.getId())) {
            return 0x303FD9FF;
        }
        if (data.hasTrait(AwakenedTrait.HEART_OF_THE_DEEP.getId())
                || data.hasTrait(AwakenedTrait.DIMENSION_WALKER.getId())) {
            return 0x2C4CE8FF;
        }
        return 0x2CFFD85A;
    }

    public static int resolveArmorSheenColor(ItemStack stack, boolean unityActive) {
        if (stack.isEmpty() || !ModClientConfig.enableRelicShaderAura()) {
            return 0;
        }
        ItemChronicleData data = stack.get(ModDataComponents.CHRONICLE.get());
        if (data == null || data.broken() || data.unlockedTraits().isEmpty()) {
            return 0;
        }
        int alpha = unityActive ? 0x4C : 0x32;
        if (data.hasTrait(AwakenedTrait.BLOODLUST.getId())) {
            return (alpha << 24) | 0xD8283C;
        }
        if (data.hasTrait(AwakenedTrait.UNDYING_OATH.getId())) {
            return (alpha << 24) | 0x3FD9FF;
        }
        if (data.hasTrait(AwakenedTrait.DIMENSION_WALKER.getId())) {
            return (alpha << 24) | 0x4CE8FF;
        }
        return (alpha << 24) | 0xFFD85A;
    }

    public static void renderRelicAuraHalo(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            ItemStack stack,
            float time,
            float halfSize
    ) {
        int argb = resolveAuraColor(stack);
        if (argb == 0) {
            return;
        }
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        float pulse = 0.94f + 0.06f * (float) Math.sin(time * 0.12f);
        float s = halfSize * pulse;

        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees((time * 1.1f) % 360.0f));
        VertexConsumer consumer = bufferSource.getBuffer(getAuraRenderType(AURA_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        consumer.addVertex(pose, -s, -s, 0.0f).setColor(r, g, b, a).setUv(0.0f, 1.0f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0f, 0.0f, 1.0f);
        consumer.addVertex(pose, s, -s, 0.0f).setColor(r, g, b, a).setUv(1.0f, 1.0f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0f, 0.0f, 1.0f);
        consumer.addVertex(pose, s, s, 0.0f).setColor(r, g, b, a).setUv(1.0f, 0.0f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0f, 0.0f, 1.0f);
        consumer.addVertex(pose, -s, s, 0.0f).setColor(r, g, b, a).setUv(0.0f, 0.0f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0f, 0.0f, 1.0f);
        poseStack.popPose();
    }

    private static final class AuraRenderType extends RenderType {
        private AuraRenderType(ResourceLocation texture) {
            super(
                    "chronicles_of_steel_relic_aura",
                    DefaultVertexFormat.NEW_ENTITY,
                    VertexFormat.Mode.QUADS,
                    1536,
                    false,
                    true,
                    () -> {
                        if (shader != null) {
                            new RenderStateShard.ShaderStateShard(() -> shader).setupRenderState();
                        }
                        new RenderStateShard.TextureStateShard(texture, false, false).setupRenderState();
                        RenderStateShard.ADDITIVE_TRANSPARENCY.setupRenderState();
                        RenderStateShard.COLOR_WRITE.setupRenderState();
                        RenderStateShard.NO_CULL.setupRenderState();
                        RenderStateShard.LIGHTMAP.setupRenderState();
                        RenderStateShard.OVERLAY.setupRenderState();
                    },
                    () -> {
                        RenderStateShard.OVERLAY.clearRenderState();
                        RenderStateShard.LIGHTMAP.clearRenderState();
                        RenderStateShard.NO_CULL.clearRenderState();
                        RenderStateShard.COLOR_WRITE.clearRenderState();
                        RenderStateShard.ADDITIVE_TRANSPARENCY.clearRenderState();
                        new RenderStateShard.TextureStateShard(texture, false, false).clearRenderState();
                        if (shader != null) {
                            new RenderStateShard.ShaderStateShard(() -> shader).clearRenderState();
                        }
                    }
            );
        }
    }

    private static final class ArmorSheenRenderType extends RenderType {
        private ArmorSheenRenderType(float uOffset, float vOffset) {
            super(
                    "chronicles_of_steel_armor_sheen",
                    DefaultVertexFormat.NEW_ENTITY,
                    VertexFormat.Mode.QUADS,
                    1536,
                    false,
                    true,
                    () -> {
                        if (shader != null) {
                            new RenderStateShard.ShaderStateShard(() -> shader).setupRenderState();
                        }
                        new RenderStateShard.TextureStateShard(ARMOR_SHEEN_TEXTURE, false, false).setupRenderState();
                        new RenderStateShard.OffsetTexturingStateShard(uOffset, vOffset).setupRenderState();
                        RenderStateShard.ADDITIVE_TRANSPARENCY.setupRenderState();
                        RenderStateShard.COLOR_WRITE.setupRenderState();
                        RenderStateShard.LEQUAL_DEPTH_TEST.setupRenderState();
                        RenderStateShard.NO_CULL.setupRenderState();
                        RenderStateShard.LIGHTMAP.setupRenderState();
                        RenderStateShard.OVERLAY.setupRenderState();
                    },
                    () -> {
                        RenderStateShard.OVERLAY.clearRenderState();
                        RenderStateShard.LIGHTMAP.clearRenderState();
                        RenderStateShard.NO_CULL.clearRenderState();
                        RenderStateShard.LEQUAL_DEPTH_TEST.clearRenderState();
                        RenderStateShard.COLOR_WRITE.clearRenderState();
                        RenderStateShard.ADDITIVE_TRANSPARENCY.clearRenderState();
                        new RenderStateShard.OffsetTexturingStateShard(uOffset, vOffset).clearRenderState();
                        new RenderStateShard.TextureStateShard(ARMOR_SHEEN_TEXTURE, false, false).clearRenderState();
                        if (shader != null) {
                            new RenderStateShard.ShaderStateShard(() -> shader).clearRenderState();
                        }
                    }
            );
        }
    }
}
