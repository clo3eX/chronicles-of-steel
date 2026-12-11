package com.chroniclesofsteel.client;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.block.ArmoryStandBlock;
import com.chroniclesofsteel.block.ArmoryStandBlockEntity;
import com.chroniclesofsteel.registry.ModBlockEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.elifian.chaoslib.common.api.renderer.GeoBlockRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ChroniclesOfSteel.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ArmoryStandRenderer extends GeoBlockRenderer<ArmoryStandBlockEntity> {
    private static final double[] SLOT_X = {0.0, 0.0, 0.0, 0.0, -0.56, 0.56};
    private static final double[] SLOT_Y = {1.72, 1.24, 0.78, 0.38, 1.18, 1.18};
    private static final float[] SLOT_SCALE = {0.62f, 0.68f, 0.64f, 0.56f, 0.62f, 0.62f};

    private final ItemRenderer itemRenderer;

    public ArmoryStandRenderer(BlockEntityRendererProvider.Context context) {
        super(new ArmoryStandModel());
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public Direction getFacing(ArmoryStandBlockEntity animatable) {
        return animatable.getBlockState().getValue(ArmoryStandBlock.FACING);
    }

    @Override
    public AABB getRenderBoundingBox(ArmoryStandBlockEntity animatable) {
        return animatable.getRenderBoundingBox();
    }

    @Override
    protected boolean hasStaticAdditionsToRender(ArmoryStandBlockEntity animatable) {
        return !animatable.isEmpty();
    }

    @Override
    protected void renderCustomAdditions(
            PoseStack poseStack,
            ArmoryStandBlockEntity animatable,
            MultiBufferSource bufferSource,
            float partialTick,
            int packedLight,
            int packedOverlay
    ) {
        if (animatable.isEmpty()) {
            return;
        }
        Level level = animatable.getLevel();
        float time = level != null ? (float) (level.getGameTime() + partialTick) : 0.0f;

        for (int i = 0; i < ArmoryStandBlockEntity.SLOT_COUNT; i++) {
            ItemStack stack = animatable.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(SLOT_X[i], SLOT_Y[i], 0.0);
            if (i == ArmoryStandBlockEntity.SLOT_MAINHAND) {
                poseStack.mulPose(Axis.ZP.rotationDegrees(-12.0f));
            } else if (i == ArmoryStandBlockEntity.SLOT_OFFHAND) {
                poseStack.mulPose(Axis.ZP.rotationDegrees(12.0f));
            }
            RelicAuraShader.renderRelicAuraHalo(poseStack, bufferSource, stack, time + i * 7.0f, 0.24f);
            float scale = SLOT_SCALE[i];
            poseStack.scale(scale, scale, scale);
            itemRenderer.renderStatic(
                    stack,
                    ItemDisplayContext.FIXED,
                    packedLight,
                    OverlayTexture.NO_OVERLAY,
                    poseStack,
                    bufferSource,
                    level,
                    0
            );
            poseStack.popPose();
        }
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.ARMORY_STAND.get(), ArmoryStandRenderer::new);
    }
}
