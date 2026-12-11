package com.chroniclesofsteel.block;

import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.ModDataComponents;
import com.chroniclesofsteel.registry.ModBlockEntities;
import com.chroniclesofsteel.trait.AwakenedTrait;
import dev.elifian.chaoslib.common.animatable.cache.AnimatableInstanceCache;
import dev.elifian.chaoslib.common.api.animatable.GeoBlockEntity;
import dev.elifian.chaoslib.common.api.animation.AnimatableManager;
import dev.elifian.chaoslib.common.api.animation.AnimationController;
import dev.elifian.chaoslib.common.api.animation.AnimationPlaybackController;
import dev.elifian.chaoslib.common.api.animation.PlayState;
import dev.elifian.chaoslib.common.api.animation.RawAnimation;
import dev.elifian.chaoslib.common.network.GeoAnimationSync;
import dev.elifian.chaoslib.common.util.ChaosLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ChroniclerPedestalBlockEntity extends BlockEntity implements GeoBlockEntity {
    public enum RelicAuraMode {
        NONE,
        PLAIN,
        RADIANT,
        CURSED,
        BROKEN
    }

    private static final String TAG_DISPLAYED_ITEM = "DisplayedItem";
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("animation.chronicler_pedestal.idle");
    private static final RawAnimation RITUAL_BURST_ANIM = RawAnimation.begin().thenPlay("animation.chronicler_pedestal.ritual_burst");

    private static final DustParticleOptions GOLD_DUST =
            new DustParticleOptions(new Vector3f(1.0f, 0.85f, 0.25f), 0.75f);
    private static final DustParticleOptions CRIMSON_DUST =
            new DustParticleOptions(new Vector3f(0.85f, 0.12f, 0.16f), 0.75f);
    private static final Set<ChroniclerPedestalBlockEntity> LOADED_PEDESTALS =
            Collections.newSetFromMap(new ConcurrentHashMap<>());

    private final AnimatableInstanceCache animCache = ChaosLibUtil.createInstanceCache(this);
    private ItemStack displayedItem = ItemStack.EMPTY;
    private long ritualBurstUntilTick;

    public ChroniclerPedestalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHRONICLER_PEDESTAL.get(), pos, state);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, 5, state -> {
            if (displayedItem.isEmpty() && !isRitualBurstActive()) {
                return PlayState.STOP;
            }
            return state.setAndContinue(IDLE_ANIM);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animCache;
    }

    @Override
    public boolean hasLivePose() {
        return !displayedItem.isEmpty() || isRitualBurstActive();
    }

    @Override
    public Object getPoseKey() {
        if (isRitualBurstActive()) {
            return "ritual";
        }
        return getRelicAuraMode().name();
    }

    public ItemStack getDisplayedItem() {
        return displayedItem;
    }

    public void setDisplayedItem(ItemStack stack) {
        this.displayedItem = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
        setChanged();
        if (level != null && !level.isClientSide()) {
            syncAuraLightState();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    public void triggerRitualBurst(ServerLevel serverLevel) {
        this.ritualBurstUntilTick = serverLevel.getGameTime() + 26L;
        syncAuraLightState();
        GeoAnimationSync.trigger(this, RITUAL_BURST_ANIM, AnimationPlaybackController.BlendMode.OVERRIDE);
        requestTransientSync();
        flushTransientSyncIfNeeded();
    }

    public boolean isRitualBurstActive() {
        return level != null && level.getGameTime() <= ritualBurstUntilTick;
    }

    public RelicAuraMode getRelicAuraMode() {
        if (displayedItem.isEmpty()) {
            return RelicAuraMode.NONE;
        }
        ItemChronicleData data = displayedItem.get(ModDataComponents.CHRONICLE.get());
        if (data == null) {
            return RelicAuraMode.PLAIN;
        }
        if (data.broken()) {
            return RelicAuraMode.BROKEN;
        }
        boolean hasCursed = data.hasTrait(AwakenedTrait.BLOODLUST.getId())
                || data.hasTrait(AwakenedTrait.UNDYING_OATH.getId());
        if (hasCursed) {
            return RelicAuraMode.CURSED;
        }
        if (!data.unlockedTraits().isEmpty()) {
            return RelicAuraMode.RADIANT;
        }
        return RelicAuraMode.PLAIN;
    }

    public int getRuneGlowColor() {
        if (displayedItem.isEmpty()) {
            return 0xFF7D632B;
        }
        ItemChronicleData data = displayedItem.get(ModDataComponents.CHRONICLE.get());
        if (data == null) {
            return 0xFFB8944A;
        }
        if (data.broken()) {
            return 0xFF7A3A3A;
        }
        if (data.hasTrait(AwakenedTrait.BLOODLUST.getId())) {
            return 0xFFE0283C;
        }
        if (data.hasTrait(AwakenedTrait.UNDYING_OATH.getId())) {
            return 0xFF3FD9FF;
        }
        if (data.hasTrait(AwakenedTrait.HEART_OF_THE_DEEP.getId())
                || data.hasTrait(AwakenedTrait.DIMENSION_WALKER.getId())) {
            return 0xFF4CE8FF;
        }
        for (ResourceLocation id : data.unlockedTraits()) {
            if (id != null) {
                return 0xFFFFD85A;
            }
        }
        return 0xFFB8944A;
    }

    private void syncAuraLightState() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof ChroniclerPedestalBlock)) {
            return;
        }
        int targetLight = switch (getRelicAuraMode()) {
            case NONE -> 0;
            case PLAIN, BROKEN -> 6;
            case CURSED -> 9;
            case RADIANT -> 10;
        };
        if (isRitualBurstActive()) {
            targetLight = 12;
        }
        if (state.getValue(ChroniclerPedestalBlock.AURA_LIGHT) != targetLight) {
            level.setBlock(worldPosition, state.setValue(ChroniclerPedestalBlock.AURA_LIGHT, targetLight), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!displayedItem.isEmpty()) {
            tag.put(TAG_DISPLAYED_ITEM, displayedItem.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_DISPLAYED_ITEM, Tag.TAG_COMPOUND)) {
            displayedItem = ItemStack.parseOptional(registries, tag.getCompound(TAG_DISPLAYED_ITEM));
        } else {
            displayedItem = ItemStack.EMPTY;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) {
            LOADED_PEDESTALS.add(this);
            syncAuraLightState();
        }
    }

    @Override
    public void setRemoved() {
        LOADED_PEDESTALS.remove(this);
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        LOADED_PEDESTALS.remove(this);
        super.onChunkUnloaded();
    }

    public static List<ChroniclerPedestalBlockEntity> getLoadedPedestals(MinecraftServer server) {
        List<ChroniclerPedestalBlockEntity> result = new ArrayList<>();
        for (ChroniclerPedestalBlockEntity pedestal : LOADED_PEDESTALS) {
            if (!pedestal.isRemoved() && pedestal.hasLevel() && !pedestal.getDisplayedItem().isEmpty()) {
                if (server == null || pedestal.getLevel().getServer() == server) {
                    result.add(pedestal);
                }
            }
        }
        return result;
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, ChroniclerPedestalBlockEntity be) {
        if (be.displayedItem.isEmpty()) {
            return;
        }
        RelicAuraMode mode = be.getRelicAuraMode();
        if (mode == RelicAuraMode.BROKEN) {
            if (level.getGameTime() % 12L == 0L) {
                spawnSoftParticle(level, pos, ParticleTypes.SMOKE);
            }
            return;
        }
        if (level.getGameTime() % 8L != 0L) {
            return;
        }
        ItemChronicleData data = be.displayedItem.get(ModDataComponents.CHRONICLE.get());
        if (mode == RelicAuraMode.CURSED) {
            spawnSoftParticle(level, pos, ParticleTypes.CRIMSON_SPORE);
            if (data != null && data.hasTrait(AwakenedTrait.BLOODLUST.getId())) {
                spawnSoftParticle(level, pos, CRIMSON_DUST);
            }
            if (data != null && data.hasTrait(AwakenedTrait.UNDYING_OATH.getId())) {
                spawnSoftParticle(level, pos, ParticleTypes.SOUL_FIRE_FLAME);
            }
            return;
        }
        if (mode == RelicAuraMode.RADIANT && data != null) {
            spawnSoftParticle(level, pos, level.getRandom().nextBoolean() ? ParticleTypes.END_ROD : ParticleTypes.ENCHANT);
            if (data.hasTrait(AwakenedTrait.RADIANCE_OF_THE_WARDEN.getId())) {
                spawnSoftParticle(level, pos, GOLD_DUST);
            }
            if (data.hasTrait(AwakenedTrait.DIMENSION_WALKER.getId())) {
                spawnSoftParticle(level, pos, ParticleTypes.PORTAL);
            }
            return;
        }
        spawnSoftParticle(level, pos, ParticleTypes.ENCHANT);
    }

    private static void spawnSoftParticle(Level level, BlockPos pos, ParticleOptions options) {
        RandomSource random = level.getRandom();
        double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.45;
        double y = pos.getY() + 1.15 + (random.nextDouble() - 0.5) * 0.25;
        double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.45;
        level.addParticle(options, x, y, z, 0.0, 0.02, 0.0);
    }
}
