package com.chroniclesofsteel.block;

import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.ModDataComponents;
import com.chroniclesofsteel.registry.ModBlockEntities;
import com.chroniclesofsteel.trait.ForgedUnityService;
import dev.elifian.chaoslib.common.animatable.cache.AnimatableInstanceCache;
import dev.elifian.chaoslib.common.api.animatable.GeoBlockEntity;
import dev.elifian.chaoslib.common.api.animation.AnimatableManager;
import dev.elifian.chaoslib.common.api.animation.AnimationController;
import dev.elifian.chaoslib.common.api.animation.PlayState;
import dev.elifian.chaoslib.common.api.animation.RawAnimation;
import dev.elifian.chaoslib.common.util.ChaosLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ArmoryStandBlockEntity extends BlockEntity implements GeoBlockEntity {
    public static final int SLOT_HEAD = 0;
    public static final int SLOT_CHEST = 1;
    public static final int SLOT_LEGS = 2;
    public static final int SLOT_LEGS_MAX = SLOT_LEGS;
    public static final int SLOT_FEET = 3;
    public static final int SLOT_MAINHAND = 4;
    public static final int SLOT_OFFHAND = 5;
    public static final int SLOT_COUNT = 6;

    private static final RawAnimation UNITY_PULSE_ANIM = RawAnimation.begin().thenLoop("animation.armory_stand.unity_pulse");
    private static final DustParticleOptions GOLD_SPARKLE =
            new DustParticleOptions(new Vector3f(1.0f, 0.85f, 0.25f), 0.7f);
    private static final Set<ArmoryStandBlockEntity> LOADED_ARMORIES =
            Collections.newSetFromMap(new ConcurrentHashMap<>());

    private final AnimatableInstanceCache animCache = ChaosLibUtil.createInstanceCache(this);
    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);

    public ArmoryStandBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARMORY_STAND.get(), pos, state);
    }

    public AABB getRenderBoundingBox() {
        return new AABB(
                worldPosition.getX() - 0.5,
                worldPosition.getY(),
                worldPosition.getZ() - 0.5,
                worldPosition.getX() + 1.5,
                worldPosition.getY() + 2.5,
                worldPosition.getZ() + 1.5
        );
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, 5, state -> {
            if (!hasForgedUnity()) {
                return PlayState.STOP;
            }
            return state.setAndContinue(UNITY_PULSE_ANIM);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animCache;
    }

    @Override
    public boolean hasLivePose() {
        return hasForgedUnity();
    }

    @Override
    public Object getPoseKey() {
        return hasForgedUnity() ? "unity" : "static";
    }

    public NonNullList<ItemStack> getItems() {
        return items;
    }

    public ItemStack getItem(int slot) {
        if (slot < 0 || slot >= items.size()) {
            return ItemStack.EMPTY;
        }
        return items.get(slot);
    }

    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= items.size()) {
            return;
        }
        items.set(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        setChanged();
        if (level != null && !level.isClientSide()) {
            syncUnityLightState();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    private void syncUnityLightState() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof ArmoryStandBlock)) {
            return;
        }
        boolean lit = hasForgedUnity();
        if (state.getValue(ArmoryStandBlock.UNITY_LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(ArmoryStandBlock.UNITY_LIT, lit), Block.UPDATE_ALL);
        }
    }

    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public int resolveSlotFor(ItemStack stack) {
        if (stack.isEmpty()) {
            return -1;
        }
        if (stack.getItem() instanceof ArmorItem armor) {
            return switch (armor.getEquipmentSlot()) {
                case HEAD -> SLOT_HEAD;
                case CHEST -> SLOT_CHEST;
                case LEGS -> SLOT_LEGS;
                case FEET -> SLOT_FEET;
                default -> -1;
            };
        }
        if (ChronicleEligibility.isShield(stack)) {
            if (items.get(SLOT_OFFHAND).isEmpty()) {
                return SLOT_OFFHAND;
            }
            return items.get(SLOT_MAINHAND).isEmpty() ? SLOT_MAINHAND : SLOT_OFFHAND;
        }
        if (ChronicleEligibility.isEligible(stack)) {
            if (items.get(SLOT_MAINHAND).isEmpty()) {
                return SLOT_MAINHAND;
            }
            return items.get(SLOT_OFFHAND).isEmpty() ? SLOT_OFFHAND : SLOT_MAINHAND;
        }
        return -1;
    }

    public boolean placeItem(ItemStack single) {
        if (single.isEmpty()) {
            return false;
        }
        int slot = resolveSlotFor(single);
        if (slot < 0) {
            return false;
        }
        if (!items.get(slot).isEmpty()) {
            if (!(single.getItem() instanceof ArmorItem) && (slot == SLOT_MAINHAND || slot == SLOT_OFFHAND)) {
                int alt = slot == SLOT_MAINHAND ? SLOT_OFFHAND : SLOT_MAINHAND;
                if (items.get(alt).isEmpty()) {
                    slot = alt;
                } else {
                    return false;
                }
            } else {
                return false;
            }
        }
        setItem(slot, single.copyWithCount(1));
        return true;
    }

    public ItemStack removeLastItem() {
        for (int i = items.size() - 1; i >= 0; i--) {
            ItemStack current = items.get(i);
            if (!current.isEmpty()) {
                ItemStack removed = current.copy();
                setItem(i, ItemStack.EMPTY);
                return removed;
            }
        }
        return ItemStack.EMPTY;
    }

    public boolean hasForgedUnity() {
        return ForgedUnityService.hasForgedUnity(items.subList(0, 4));
    }

    public Optional<String> getUnityMasterName() {
        return ForgedUnityService.getUnityMasterName(items.subList(0, 4));
    }

    public int computeTotalLegacyScore() {
        int total = 0;
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                ItemChronicleData data = stack.get(ModDataComponents.CHRONICLE.get());
                if (data != null) {
                    total += data.computeLegacyScore();
                }
            }
        }
        return total;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, true, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        Collections.fill(items, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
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
            LOADED_ARMORIES.add(this);
            syncUnityLightState();
        }
    }

    @Override
    public void setRemoved() {
        LOADED_ARMORIES.remove(this);
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        LOADED_ARMORIES.remove(this);
        super.onChunkUnloaded();
    }

    public static List<ArmoryStandBlockEntity> getLoadedArmories(MinecraftServer server) {
        List<ArmoryStandBlockEntity> result = new ArrayList<>();
        for (ArmoryStandBlockEntity armory : LOADED_ARMORIES) {
            if (!armory.isRemoved() && armory.hasLevel() && !armory.isEmpty()) {
                if (server == null || armory.getLevel().getServer() == server) {
                    result.add(armory);
                }
            }
        }
        return result;
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, ArmoryStandBlockEntity be) {
        if (level.getGameTime() % 10L != 0L || !be.hasForgedUnity()) {
            return;
        }
        RandomSource random = level.getRandom();
        double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.55;
        double y = pos.getY() + 1.1 + (random.nextDouble() - 0.5) * 0.45;
        double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.55;
        level.addParticle(random.nextBoolean() ? ParticleTypes.END_ROD : GOLD_SPARKLE, x, y, z, 0.0, 0.015, 0.0);
    }
}
