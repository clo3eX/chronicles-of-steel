package com.chroniclesofsteel.trait;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.config.ModCommonConfig;
import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.ModDataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ForgedUnityService {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private static final ResourceLocation FORGED_UNITY_HEALTH_ID =
            ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "forged_unity_max_health");

    private static final Map<UUID, Long> REGEN_COOLDOWN_UNTIL = new ConcurrentHashMap<>();

    private ForgedUnityService() {
    }

    public static int countMatchingPieces(Player player, ItemStack reference) {
        if (player == null || reference.isEmpty() || !ChronicleEligibility.isArmor(reference)) {
            return 0;
        }
        ItemChronicleData refData = reference.get(ModDataComponents.CHRONICLE.get());
        if (!isValidUnityData(refData)) {
            return 0;
        }
        String creator = refData.creatorName();
        int count = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack piece = player.getItemBySlot(slot);
            if (!ChronicleEligibility.isArmor(piece)) {
                continue;
            }
            ItemChronicleData data = piece.get(ModDataComponents.CHRONICLE.get());
            if (isValidUnityData(data) && creator.equals(data.creatorName())) {
                count++;
            }
        }
        return count;
    }

    public static boolean hasForgedUnity(Player player) {
        if (player == null || !ModCommonConfig.isForgedUnityEnabled()) {
            return false;
        }
        List<ItemStack> armorSlots = new ArrayList<>(ARMOR_SLOTS.length);
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            armorSlots.add(player.getItemBySlot(slot));
        }
        return hasForgedUnity(armorSlots);
    }

    public static boolean hasForgedUnity(List<ItemStack> armorSlots) {
        return getUnityMasterName(armorSlots).isPresent();
    }

    public static Optional<String> getUnityMasterName(List<ItemStack> armorSlots) {
        if (armorSlots == null || armorSlots.size() != ARMOR_SLOTS.length || !ModCommonConfig.isForgedUnityEnabled()) {
            return Optional.empty();
        }
        String expectedCreator = null;
        for (ItemStack piece : armorSlots) {
            if (piece == null || !ChronicleEligibility.isArmor(piece)) {
                return Optional.empty();
            }
            ItemChronicleData data = piece.get(ModDataComponents.CHRONICLE.get());
            if (!isValidUnityData(data)) {
                return Optional.empty();
            }
            if (expectedCreator == null) {
                expectedCreator = data.creatorName();
            } else if (!expectedCreator.equals(data.creatorName())) {
                return Optional.empty();
            }
        }
        return Optional.ofNullable(expectedCreator);
    }

    @SubscribeEvent
    public static void onPlayerTickPost(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        if (player.tickCount % 10 != 0) {
            return;
        }
        boolean active = hasForgedUnity(player);
        updateHealthModifier(player, active);
        if (!active || !player.isAlive()) {
            return;
        }
        emitUnityAmbientParticles(player);
        float maxHealth = player.getMaxHealth();
        if (maxHealth <= 0.0f) {
            return;
        }
        double threshold = ModCommonConfig.forgedUnityRegenThresholdRatio();
        if (player.getHealth() / maxHealth <= threshold) {
            long gameTime = player.level().getGameTime();
            long cooldownUntil = REGEN_COOLDOWN_UNTIL.getOrDefault(player.getUUID(), 0L);
            if (gameTime >= cooldownUntil) {
                player.addEffect(new MobEffectInstance(
                        MobEffects.REGENERATION,
                        ModCommonConfig.forgedUnityRegenDurationTicks(),
                        0,
                        true,
                        false,
                        true
                ));
                REGEN_COOLDOWN_UNTIL.put(player.getUUID(), gameTime + ModCommonConfig.forgedUnityRegenCooldownTicks());
                emitEmergencyRegenBurst(player);
            }
        }
    }

    private static void emitUnityAmbientParticles(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        double angle = (player.tickCount * 0.25) % (Math.PI * 2.0);
        double radius = 0.52;
        double px = player.getX() + Math.cos(angle) * radius;
        double py = player.getY() + 0.25 + (player.getRandom().nextDouble() * 0.55);
        double pz = player.getZ() + Math.sin(angle) * radius;
        var particle = (player.tickCount / 10) % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.WAX_ON;
        level.sendParticles(particle, px, py, pz, 1, 0.05, 0.04, 0.05, 0.005);
        if (player.tickCount % 20 == 0) {
            level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 0.65, player.getZ(), 2, 0.38, 0.2, 0.38, 0.02);
        }
    }

    private static void emitEmergencyRegenBurst(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        double x = player.getX();
        double y = player.getY() + 0.9;
        double z = player.getZ();
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y, z, 20, 0.45, 0.5, 0.45, 0.2);
        level.sendParticles(ParticleTypes.FLAME, x, y, z, 12, 0.35, 0.3, 0.35, 0.04);
        level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.4f, 1.3f);
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        REGEN_COOLDOWN_UNTIL.remove(event.getEntity().getUUID());
    }

    private static void updateHealthModifier(ServerPlayer player, boolean active) {
        AttributeInstance maxHealthAttr = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealthAttr == null) {
            return;
        }
        if (active) {
            double bonus = ModCommonConfig.forgedUnityHealthBonus();
            if (bonus > 0.0) {
                maxHealthAttr.addOrUpdateTransientModifier(new AttributeModifier(
                        FORGED_UNITY_HEALTH_ID,
                        bonus,
                        AttributeModifier.Operation.ADD_VALUE
                ));
            } else {
                maxHealthAttr.removeModifier(FORGED_UNITY_HEALTH_ID);
            }
        } else if (maxHealthAttr.getModifier(FORGED_UNITY_HEALTH_ID) != null) {
            maxHealthAttr.removeModifier(FORGED_UNITY_HEALTH_ID);
            if (player.getHealth() > player.getMaxHealth()) {
                player.setHealth(player.getMaxHealth());
            }
        }
    }

    private static boolean isValidUnityData(ItemChronicleData data) {
        return data != null && !data.broken() && !data.creatorName().isEmpty() && !data.unlockedTraits().isEmpty();
    }
}
