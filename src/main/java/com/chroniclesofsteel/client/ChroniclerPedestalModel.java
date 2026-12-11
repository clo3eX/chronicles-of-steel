package com.chroniclesofsteel.client;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.block.ChroniclerPedestalBlockEntity;
import dev.elifian.chaoslib.common.api.model.GeoModel;
import dev.elifian.chaoslib.common.api.model.render.GeoRenderPass;
import dev.elifian.chaoslib.common.model.AnimatedBoneSelection;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public class ChroniclerPedestalModel extends GeoModel<ChroniclerPedestalBlockEntity> {
    private static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "geo/chronicler_pedestal.geo.json");
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "textures/entity/chronicler_pedestal_geo.png");
    private static final ResourceLocation EMISSIVE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "textures/entity/chronicler_pedestal_rune_emissive.png");
    private static final ResourceLocation ANIMATION =
            ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "animations/chronicler_pedestal.animation.json");

    @Override
    public ResourceLocation getModelResource(ChroniclerPedestalBlockEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(ChroniclerPedestalBlockEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(ChroniclerPedestalBlockEntity animatable) {
        return ANIMATION;
    }

    @Override
    public boolean usePoseCache(ChroniclerPedestalBlockEntity animatable) {
        return true;
    }

    @Override
    public boolean sharePoseCacheAcrossInstances(ChroniclerPedestalBlockEntity animatable) {
        return true;
    }

    @Override
    protected List<GeoRenderPass<ChroniclerPedestalBlockEntity>> createRenderPasses() {
        return List.of(
                GeoRenderPass.<ChroniclerPedestalBlockEntity>builder("body")
                        .liveBones(AnimatedBoneSelection.of("base", "pillar", "basin"))
                        .liveTexture(TEXTURE)
                        .build(),
                GeoRenderPass.<ChroniclerPedestalBlockEntity>builder("rune_aura")
                        .when(be -> !be.getDisplayedItem().isEmpty())
                        .liveBones(AnimatedBoneSelection.of("rune_ring", "ritual_halo"))
                        .liveTexture(TEXTURE)
                        .liveEmissiveTexture(EMISSIVE_TEXTURE)
                        .liveEmissiveStrength(1.0f)
                        .liveColor(ChroniclerPedestalBlockEntity::getRuneGlowColor)
                        .liveColorTransition(0.15f)
                        .build()
        );
    }
}
