package com.chroniclesofsteel.client;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.block.ChroniclerPedestalBlockEntity;
import com.chroniclesofsteel.registry.ModBlockEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.elifian.chaoslib.common.api.renderer.GeoBlockRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ChroniclesOfSteel.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ChroniclerPedestalRenderer extends GeoBlockRenderer<ChroniclerPedestalBlockEntity> {
    private static final ResourceLocation SHADOW_TEXTURE =
            new ResourceLocation(ChroniclesOfSteel.MOD_ID, "textures/misc/pedestal_shadow.png");

    private final ItemRenderer itemRenderer;

    public ChroniclerPedestalRenderer(BlockEntityRendererProvider.Context context) {
        super(new ChroniclerPedestalModel());
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public AABB getRenderBoundingBox(ChroniclerPedestalBlockEntity animatable) {
        BlockPos pos = animatable.getBlockPos();
        return new AABB(pos.getX() - 0.5, pos.getY(), pos.getZ() - 0.5, pos.getX() + 1.5, pos.getY() + 2.2, pos.getZ() + 1.5);
    }

    @Override
    protected boolean hasStaticAdditionsToRender(ChroniclerPedestalBlockEntity animatable) {
        return !animatable.getDisplayedItem().isEmpty();
    }

    @Override
    protected void renderCustomAdditions(
            PoseStack poseStack,
            ChroniclerPedestalBlockEntity animatable,
            MultiBufferSource bufferSource,
            float partialTick,
            int packedLight,
            int packedOverlay
    ) {
        ItemStack stack = animatable.getDisplayedItem();
        if (stack.isEmpty()) {
            return;
        }
        Level level = animatable.getLevel();
        float time = level != null ? (float) (level.getGameTime() + partialTick) : 0.0f;
        float bob = (float) Math.sin(time * 0.07f) * 0.045f;
        float rotation = (time * 1.2f) % 360.0f;

        renderContactShadow(poseStack, bufferSource, bob, packedLight);

        poseStack.pushPose();
        poseStack.translate(0.0, 1.24 + bob, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));
        RelicAuraShader.renderRelicAuraHalo(poseStack, bufferSource, stack, time, 0.34f);
        if (isHeroicTiltItem(stack)) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(35.0f));
        }
        poseStack.scale(0.82f, 0.82f, 0.82f);
        itemRenderer.renderStatic(
                stack,
                ItemDisplayContext.GROUND,
                packedLight,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                bufferSource,
                level,
                0
        );
        poseStack.popPose();
    }

    private static void renderContactShadow(PoseStack poseStack, MultiBufferSource bufferSource, float bob, int packedLight) {
        float radius = 0.26f - bob * 0.55f;
        int alpha = Math.max(40, Math.min(180, Math.round((0.48f - bob * 1.4f) * 255.0f)));
        poseStack.pushPose();
        poseStack.translate(0.0, 1.005, 0.0);
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityTranslucent(SHADOW_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        consumer.vertex(pose.pose(), -radius, 0.0f, -radius).color(255, 255, 255, alpha).uv(0.0f, 0.0f)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(pose.normal(), 0.0f, 1.0f, 0.0f).endVertex();
        consumer.vertex(pose.pose(), -radius, 0.0f, radius).color(255, 255, 255, alpha).uv(0.0f, 1.0f)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(pose.normal(), 0.0f, 1.0f, 0.0f).endVertex();
        consumer.vertex(pose.pose(), radius, 0.0f, radius).color(255, 255, 255, alpha).uv(1.0f, 1.0f)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(pose.normal(), 0.0f, 1.0f, 0.0f).endVertex();
        consumer.vertex(pose.pose(), radius, 0.0f, -radius).color(255, 255, 255, alpha).uv(1.0f, 0.0f)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(pose.normal(), 0.0f, 1.0f, 0.0f).endVertex();
        poseStack.popPose();
    }

    private static boolean isHeroicTiltItem(ItemStack stack) {
        return stack.getItem() instanceof TieredItem
                || stack.getItem() instanceof TridentItem
                || stack.getItem() instanceof ProjectileWeaponItem;
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.CHRONICLER_PEDESTAL.get(), ChroniclerPedestalRenderer::new);
    }
}
