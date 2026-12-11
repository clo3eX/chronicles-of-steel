package com.chroniclesofsteel.client;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.block.ArmoryStandBlockEntity;
import dev.elifian.chaoslib.common.api.model.GeoModel;
import dev.elifian.chaoslib.common.api.model.render.GeoRenderPass;
import dev.elifian.chaoslib.common.model.AnimatedBoneSelection;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public class ArmoryStandModel extends GeoModel<ArmoryStandBlockEntity> {
    private static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "geo/armory_stand.geo.json");
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "textures/entity/armory_stand_geo.png");
    private static final ResourceLocation EMISSIVE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "textures/entity/armory_stand_crest_emissive.png");
    private static final ResourceLocation ANIMATION =
            ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "animations/armory_stand.animation.json");

    @Override
    public ResourceLocation getModelResource(ArmoryStandBlockEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(ArmoryStandBlockEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(ArmoryStandBlockEntity animatable) {
        return ANIMATION;
    }

    @Override
    public boolean usePoseCache(ArmoryStandBlockEntity animatable) {
        return true;
    }

    @Override
    public boolean sharePoseCacheAcrossInstances(ArmoryStandBlockEntity animatable) {
        return true;
    }

    @Override
    protected List<GeoRenderPass<ArmoryStandBlockEntity>> createRenderPasses() {
        return List.of(
                GeoRenderPass.<ArmoryStandBlockEntity>builder("body")
                        .liveBones(AnimatedBoneSelection.of("base", "post", "crossbar"))
                        .liveTexture(TEXTURE)
                        .build(),
                GeoRenderPass.<ArmoryStandBlockEntity>builder("unity_crest_idle")
                        .when(be -> !be.hasForgedUnity())
                        .liveBones(AnimatedBoneSelection.of("unity_crest"))
                        .liveTexture(TEXTURE)
                        .build(),
                GeoRenderPass.<ArmoryStandBlockEntity>builder("unity_crest_lit")
                        .when(ArmoryStandBlockEntity::hasForgedUnity)
                        .liveBones(AnimatedBoneSelection.of("unity_crest"))
                        .liveTexture(TEXTURE)
                        .liveEmissiveTexture(EMISSIVE_TEXTURE)
                        .liveEmissiveStrength(1.0f)
                        .liveColor(0xFFFFD85A)
                        .build()
        );
    }
}
