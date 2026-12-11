package com.chroniclesofsteel.trait;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.config.ModCommonConfig;
import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.data.ChronicleStorage;
import com.chroniclesofsteel.data.ItemChronicleData;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ForgedUnityService {
    private static final UUID FORGED_UNITY_HEALTH_UUID = UUID.nameUUIDFromBytes(
            (ChroniclesOfSteel.MOD_ID + ":forged_unity_health").getBytes(StandardCharsets.UTF_8)
    );

    private static final Map<UUID, Long> REGEN_COOLDOWN_UNTIL = new ConcurrentHashMap<>();

    private ForgedUnityService() {
    }

    public static int countMatchingPieces(Player player, ItemStack reference) {
        if (player == null || reference.isEmpty() || !ChronicleEligibility.isArmor(reference)) {
            return 0;
        }
        ItemChronicleData refData = ChronicleStorage.get(reference);
        if (!isValidUnityData(refData)) {
            return 0;
        }
        String creator = refData.creatorName();
        int count = 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.ARMOR) {
                continue;
            }
            ItemStack piece = player.getItemBySlot(slot);
            if (!ChronicleEligibility.isArmor(piece)) {
                continue;
            }
            ItemChronicleData data = ChronicleStorage.get(piece);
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
        List<ItemStack> armorSlots = new ArrayList<>(4);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.ARMOR) {
                armorSlots.add(player.getItemBySlot(slot));
            }
        }
        return hasForgedUnity(armorSlots);
    }

    public static boolean hasForgedUnity(List<ItemStack> armorSlots) {
        return getUnityMasterName(armorSlots).isPresent();
    }

    public static Optional<String> getUnityMasterName(List<ItemStack> armorSlots) {
        if (armorSlots == null || armorSlots.size() != 4 || !ModCommonConfig.isForgedUnityEnabled()) {
            return Optional.empty();
        }
        String expectedCreator = null;
        for (ItemStack piece : armorSlots) {
            if (piece == null || !ChronicleEligibility.isArmor(piece)) {
                return Optional.empty();
            }
            ItemChronicleData data = ChronicleStorage.get(piece);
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
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player instanceof FakePlayer) {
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
        double bonus = ModCommonConfig.forgedUnityHealthBonus();
        AttributeModifier existing = maxHealthAttr.getModifier(FORGED_UNITY_HEALTH_UUID);
        if (active && bonus > 0.0) {
            if (existing == null || Double.compare(existing.getAmount(), bonus) != 0) {
                if (existing != null) {
                    maxHealthAttr.removeModifier(FORGED_UNITY_HEALTH_UUID);
                }
                maxHealthAttr.addTransientModifier(new AttributeModifier(
                        FORGED_UNITY_HEALTH_UUID,
                        "chronicles_of_steel:forged_unity_health",
                        bonus,
                        AttributeModifier.Operation.ADDITION
                ));
                if (player.getHealth() > player.getMaxHealth()) {
                    player.setHealth(player.getMaxHealth());
                }
            }
        } else if (existing != null) {
            maxHealthAttr.removeModifier(FORGED_UNITY_HEALTH_UUID);
            if (player.getHealth() > player.getMaxHealth()) {
                player.setHealth(player.getMaxHealth());
            }
        }
    }

    private static boolean isValidUnityData(ItemChronicleData data) {
        return data != null && !data.broken() && !data.creatorName().isEmpty() && !data.unlockedTraits().isEmpty();
    }
}
