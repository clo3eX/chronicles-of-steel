package com.chroniclesofsteel.trait;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.compat.AccessorySlotCompat;
import com.chroniclesofsteel.config.ModCommonConfig;
import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.data.ChronicleStorage;
import com.chroniclesofsteel.data.ItemChronicleData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Vector3f;

import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TraitEffectsHandler {
    private static final DustParticleOptions RADIANCE_PARTICLE =
            new DustParticleOptions(new Vector3f(1.0f, 0.84f, 0.25f), 0.75f);

    private static final DustParticleOptions BLOODLUST_PARTICLE =
            new DustParticleOptions(new Vector3f(0.65f, 0.05f, 0.08f), 0.85f);

    private static final UUID DIMENSION_WALKER_SPEED_UUID = UUID.nameUUIDFromBytes(
            (ChroniclesOfSteel.MOD_ID + ":dimension_walker_speed").getBytes(StandardCharsets.UTF_8)
    );

    private static final EnumMap<EquipmentSlot, UUID> BATTLE_HARDENED_UUIDS = new EnumMap<>(EquipmentSlot.class);
    private static final Map<UUID, EnumMap<EquipmentSlot, ArmorDamageSnapshot>> ARMOR_DAMAGE_SNAPSHOTS = new HashMap<>();
    private static final Map<ResourceKey<Level>, Set<UUID>> TRACKED_OATH_DROPS = new ConcurrentHashMap<>();

    static {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.ARMOR) {
                BATTLE_HARDENED_UUIDS.put(slot, UUID.nameUUIDFromBytes(
                        (ChroniclesOfSteel.MOD_ID + ":battle_hardened_" + slot.getName()).getBytes(StandardCharsets.UTF_8)
                ));
            }
        }
    }

    private record ArmorDamageSnapshot(Item item, int damageValue) {
    }

    private TraitEffectsHandler() {
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.isCanceled()) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) {
            return;
        }
        if (target instanceof ServerPlayer defender && target.level() instanceof ServerLevel serverLevel) {
            emitArmorHitSparks(defender, serverLevel);
        }

        DamageSource source = event.getSource();
        if (source.getEntity() instanceof Player attacker) {
            ItemStack weapon = resolveAttackWeapon(attacker, source);
            if (target.getMobType() == MobType.UNDEAD
                    && ModCommonConfig.isRadianceEnabled()
                    && hasTrait(weapon, AwakenedTrait.RADIANCE_OF_THE_WARDEN)) {
                float bonus = (float) ModCommonConfig.radianceUndeadDamageBonus();
                event.setAmount(event.getAmount() * (1.0f + bonus));
            }
            if (!(source.getDirectEntity() instanceof Projectile)
                    && ModCommonConfig.isBloodlustEnabled()
                    && hasTrait(weapon, AwakenedTrait.BLOODLUST)) {
                float bonus = (float) ModCommonConfig.bloodlustMeleeDamageBonus();
                event.setAmount(event.getAmount() * (1.0f + bonus));
                attacker.causeFoodExhaustion((float) ModCommonConfig.bloodlustExtraExhaustion());
            }
        }

        if (target instanceof ServerPlayer player && !(player instanceof FakePlayer) && ModCommonConfig.isBattleHardenedEnabled()) {
            snapshotBattleHardenedArmor(player);
        }
    }

    @SubscribeEvent
    public static void onCriticalHit(CriticalHitEvent event) {
        if (!event.isVanillaCritical() || !(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        Entity target = event.getTarget();
        if (target == null) {
            return;
        }
        ItemStack weapon = resolveWeaponWithTraits(player);
        if (weapon.isEmpty()) {
            return;
        }
        ParticleOptions particle;
        if (hasTrait(weapon, AwakenedTrait.BLOODLUST)) {
            particle = BLOODLUST_PARTICLE;
        } else if (hasTrait(weapon, AwakenedTrait.RADIANCE_OF_THE_WARDEN)) {
            particle = RADIANCE_PARTICLE;
        } else {
            particle = ParticleTypes.ENCHANT;
        }
        level.sendParticles(
                particle,
                target.getX(),
                target.getY() + target.getBbHeight() * 0.5,
                target.getZ(),
                6,
                0.3,
                0.35,
                0.3,
                0.08
        );
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        EnumMap<EquipmentSlot, ArmorDamageSnapshot> snapshots = ARMOR_DAMAGE_SNAPSHOTS.remove(player.getUUID());
        if (event.isCanceled() || snapshots == null || snapshots.isEmpty() || !ModCommonConfig.isBattleHardenedEnabled()) {
            return;
        }
        double saveChance = ModCommonConfig.battleDurabilitySaveChance();
        if (saveChance <= 0.0) {
            return;
        }
        for (Map.Entry<EquipmentSlot, ArmorDamageSnapshot> entry : snapshots.entrySet()) {
            ItemStack current = player.getItemBySlot(entry.getKey());
            ArmorDamageSnapshot snap = entry.getValue();
            if (!current.isEmpty()
                    && current.getItem() == snap.item()
                    && current.getDamageValue() > snap.damageValue()
                    && player.getRandom().nextDouble() < saveChance) {
                current.setDamageValue(snap.damageValue());
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getPlayer() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        if (!ModCommonConfig.isHeartOfTheDeepEnabled()) {
            return;
        }
        ItemStack tool = player.getMainHandItem();
        if (!hasTrait(tool, AwakenedTrait.HEART_OF_THE_DEEP)) {
            return;
        }

        BlockPos pos = event.getPos();
        if (pos.getY() < 0) {
            player.addEffect(new MobEffectInstance(
                    MobEffects.DIG_SPEED,
                    ModCommonConfig.heartHasteDurationTicks(),
                    0,
                    true,
                    false,
                    true
            ));
        }

        BlockState state = event.getState();
        // Skip Silk Touch and creative breaks to avoid duplicating ore blocks.
        if (!player.isCreative()
                && state.is(Tags.Blocks.ORES)
                && tool.getEnchantmentLevel(Enchantments.SILK_TOUCH) == 0
                && level.random.nextDouble() < ModCommonConfig.heartExtraOreDropChance()) {
            List<ItemStack> drops = Block.getDrops(state, level, pos, level.getBlockEntity(pos), player, tool);
            Item oreBlockItem = state.getBlock().asItem();
            for (ItemStack drop : drops) {
                if (!drop.isEmpty() && drop.getItem() != oreBlockItem) {
                    Block.popResource(level, pos, drop.copyWithCount(1));
                    break;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onItemAttributeModifiers(ItemAttributeModifierEvent event) {
        if (!ModCommonConfig.isBattleHardenedEnabled()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof ArmorItem armor) || event.getSlotType() != armor.getEquipmentSlot()) {
            return;
        }
        if (!hasTrait(stack, AwakenedTrait.BATTLE_HARDENED)) {
            return;
        }
        UUID modifierId = BATTLE_HARDENED_UUIDS.get(armor.getEquipmentSlot());
        if (modifierId == null) {
            return;
        }
        event.addModifier(
                Attributes.KNOCKBACK_RESISTANCE,
                new AttributeModifier(
                        modifierId,
                        "chronicles_of_steel:battle_hardened",
                        ModCommonConfig.battleKnockbackResistanceBonus(),
                        AttributeModifier.Operation.ADDITION
                )
        );
    }

    @SubscribeEvent
    public static void onLivingExperienceDrop(LivingExperienceDropEvent event) {
        if (event.isCanceled()) {
            return;
        }
        Player attacker = event.getAttackingPlayer();
        int base = event.getDroppedExperience();
        if (attacker == null || base <= 0) {
            return;
        }
        ItemStack main = attacker.getMainHandItem();
        ItemStack off = attacker.getOffhandItem();
        boolean hasSlayers = hasTrait(main, AwakenedTrait.SLAYERS_ECHO) || hasTrait(off, AwakenedTrait.SLAYERS_ECHO);
        boolean hasRedeemed = isRedeemed(main) || isRedeemed(off);
        if (!hasSlayers || !hasRedeemed) {
            for (ItemStack accessory : AccessorySlotCompat.getEquippedAccessories(attacker)) {
                if (!hasSlayers && hasTrait(accessory, AwakenedTrait.SLAYERS_ECHO)) {
                    hasSlayers = true;
                }
                if (!hasRedeemed && isRedeemed(accessory)) {
                    hasRedeemed = true;
                }
            }
        }
        int extra = 0;
        if (ModCommonConfig.isSlayersEchoEnabled() && hasSlayers) {
            extra += Math.max(1, Math.round(base * (float) ModCommonConfig.slayersXpDropBonus()));
        }
        if (ModCommonConfig.isRedemptionEnabled() && hasRedeemed) {
            double bonusRate = ModCommonConfig.redeemedXpBonus();
            if (bonusRate > 0.0) {
                extra += Math.max(1, Math.round(base * (float) bonusRate));
            }
        }
        if (extra > 0) {
            event.setDroppedExperience(base + extra);
        }
    }
    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level) || !ModCommonConfig.isUndyingOathEnabled()) {
            return;
        }
        for (ItemEntity drop : event.getDrops()) {
            if (hasTrait(drop.getItem(), AwakenedTrait.UNDYING_OATH)) {
                drop.setInvulnerable(true);
                drop.lifespan = ModCommonConfig.undyingOathLifespanTicks();
                TRACKED_OATH_DROPS
                        .computeIfAbsent(level.dimension(), ignored -> ConcurrentHashMap.newKeySet())
                        .add(drop.getUUID());
            }
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.getGameTime() % 6 != 0) {
            return;
        }
        Set<UUID> uuids = TRACKED_OATH_DROPS.get(level.dimension());
        if (uuids == null || uuids.isEmpty()) {
            return;
        }
        Iterator<UUID> iterator = uuids.iterator();
        while (iterator.hasNext()) {
            UUID uuid = iterator.next();
            Entity entity = level.getEntity(uuid);
            if (!(entity instanceof ItemEntity itemEntity) || !itemEntity.isAlive()) {
                iterator.remove();
                continue;
            }
            if (itemEntity.isInLava()) {
                Vec3 motion = itemEntity.getDeltaMovement();
                itemEntity.setDeltaMovement(motion.x * 0.8, Math.min(0.08, Math.max(motion.y, 0.0) + 0.04), motion.z * 0.8);
            }
            double x = itemEntity.getX();
            double y = itemEntity.getY();
            double z = itemEntity.getZ();
            for (int i = 0; i < 3; i++) {
                double py = y + 0.25 + i * 1.35;
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, py, z, 1, 0.08, 0.05, 0.08, 0.01);
                level.sendParticles(ParticleTypes.SOUL, x, py + 0.15, z, 1, 0.08, 0.05, 0.08, 0.01);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (player.tickCount % 10 == 0) {
            updateDimensionWalkerSpeed(player);
        }
        if (player.tickCount % 8 == 0) {
            emitArmorMovementTrail(player, level);
        }
        if (player.tickCount % 12 == 0) {
            emitRadianceParticles(player, level);
            emitBloodlustParticles(player, level);
        }
        if (player.tickCount % 24 == 0) {
            emitHeldRelicAmbientParticles(player, level);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ARMOR_DAMAGE_SNAPSHOTS.remove(event.getEntity().getUUID());
    }

    private static void snapshotBattleHardenedArmor(ServerPlayer player) {
        EnumMap<EquipmentSlot, ArmorDamageSnapshot> snapshots = null;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.ARMOR) {
                continue;
            }
            ItemStack armor = player.getItemBySlot(slot);
            if (!armor.isEmpty() && armor.isDamageableItem() && hasTrait(armor, AwakenedTrait.BATTLE_HARDENED)) {
                if (snapshots == null) {
                    snapshots = new EnumMap<>(EquipmentSlot.class);
                }
                snapshots.put(slot, new ArmorDamageSnapshot(armor.getItem(), armor.getDamageValue()));
            }
        }
        if (snapshots != null) {
            ARMOR_DAMAGE_SNAPSHOTS.put(player.getUUID(), snapshots);
        } else {
            ARMOR_DAMAGE_SNAPSHOTS.remove(player.getUUID());
        }
    }

    private static void updateDimensionWalkerSpeed(ServerPlayer player) {
        AttributeInstance speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr == null) {
            return;
        }
        boolean active = ModCommonConfig.isDimensionWalkerEnabled() && hasEquippedTrait(player, AwakenedTrait.DIMENSION_WALKER);
        double bonus = ModCommonConfig.dimensionWalkerSpeedBonus();
        AttributeModifier existing = speedAttr.getModifier(DIMENSION_WALKER_SPEED_UUID);
        if (active) {
            if (existing == null || Double.compare(existing.getAmount(), bonus) != 0) {
                if (existing != null) {
                    speedAttr.removeModifier(DIMENSION_WALKER_SPEED_UUID);
                }
                speedAttr.addTransientModifier(new AttributeModifier(
                        DIMENSION_WALKER_SPEED_UUID,
                        "chronicles_of_steel:dimension_walker",
                        bonus,
                        AttributeModifier.Operation.MULTIPLY_BASE
                ));
            }
        } else if (existing != null) {
            speedAttr.removeModifier(DIMENSION_WALKER_SPEED_UUID);
        }
    }

    private static void emitRadianceParticles(ServerPlayer player, ServerLevel level) {
        if (!ModCommonConfig.isRadianceEnabled()) {
            return;
        }
        boolean holdingRadiance = hasTrait(player.getMainHandItem(), AwakenedTrait.RADIANCE_OF_THE_WARDEN)
                || hasTrait(player.getOffhandItem(), AwakenedTrait.RADIANCE_OF_THE_WARDEN);
        if (!holdingRadiance) {
            return;
        }
        double radius = ModCommonConfig.radianceDetectionRadius();
        AABB box = player.getBoundingBox().inflate(radius);
        List<LivingEntity> nearbyUndead = level.getEntitiesOfClass(
                LivingEntity.class,
                box,
                entity -> entity != player
                        && entity.isAlive()
                        && entity instanceof Enemy
                        && entity.getMobType() == MobType.UNDEAD
        );
        if (nearbyUndead.isEmpty()) {
            return;
        }
        emitHandParticle(player, level, RADIANCE_PARTICLE, 3);
    }

    private static void emitBloodlustParticles(ServerPlayer player, ServerLevel level) {
        if (!ModCommonConfig.isBloodlustEnabled()) {
            return;
        }
        boolean holdingBloodlust = hasTrait(player.getMainHandItem(), AwakenedTrait.BLOODLUST)
                || hasTrait(player.getOffhandItem(), AwakenedTrait.BLOODLUST);
        if (!holdingBloodlust) {
            return;
        }
        emitSideBladeParticle(player, level, ParticleTypes.CRIMSON_SPORE, 2);
    }

    private static void emitHeldRelicAmbientParticles(ServerPlayer player, ServerLevel level) {
        ItemStack held = resolveWeaponWithTraits(player);
        if (held.isEmpty() || hasTrait(held, AwakenedTrait.BLOODLUST)) {
            return;
        }
        ParticleOptions particle = level.random.nextInt(3) == 0 ? ParticleTypes.END_ROD : ParticleTypes.ENCHANT;
        emitSideBladeParticle(player, level, particle, 1);
    }

    private static void emitSideBladeParticle(ServerPlayer player, ServerLevel level, ParticleOptions particle, int count) {
        double yawRad = Math.toRadians(player.getYRot() + 55.0);
        double px = player.getX() - Math.sin(yawRad) * 0.55;
        double py = player.getY() + 0.92;
        double pz = player.getZ() + Math.cos(yawRad) * 0.55;
        level.sendParticles(particle, px, py, pz, count, 0.08, 0.08, 0.08, 0.008);
    }

    private static void emitArmorMovementTrail(ServerPlayer player, ServerLevel level) {
        if (!player.isSprinting() && player.onGround()) {
            return;
        }
        boolean hasCursed = false;
        boolean hasLight = false;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.ARMOR) {
                continue;
            }
            ItemStack piece = player.getItemBySlot(slot);
            if (!hasAnyTrait(piece)) {
                continue;
            }
            if (hasTrait(piece, AwakenedTrait.UNDYING_OATH) || hasTrait(piece, AwakenedTrait.BLOODLUST)) {
                hasCursed = true;
            } else {
                hasLight = true;
            }
        }
        if (!hasCursed && !hasLight) {
            return;
        }
        ParticleOptions particle = hasCursed ? ParticleTypes.CRIMSON_SPORE : ParticleTypes.WAX_ON;
        level.sendParticles(particle, player.getX(), player.getY() + 0.25, player.getZ(), 1, 0.28, 0.15, 0.28, 0.01);
    }

    private static void emitArmorHitSparks(ServerPlayer defender, ServerLevel level) {
        boolean hasCursed = false;
        boolean hasLight = false;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.ARMOR) {
                continue;
            }
            ItemStack piece = defender.getItemBySlot(slot);
            if (!hasAnyTrait(piece)) {
                continue;
            }
            if (hasTrait(piece, AwakenedTrait.UNDYING_OATH) || hasTrait(piece, AwakenedTrait.BLOODLUST)) {
                hasCursed = true;
            } else {
                hasLight = true;
            }
        }
        if (!hasCursed && !hasLight) {
            return;
        }
        ParticleOptions particle = hasCursed ? ParticleTypes.CRIMSON_SPORE : RADIANCE_PARTICLE;
        level.sendParticles(particle, defender.getX(), defender.getY() + 1.0, defender.getZ(), 4, 0.35, 0.35, 0.35, 0.03);
    }

    private static void emitHandParticle(ServerPlayer player, ServerLevel level, DustParticleOptions particle, int count) {
        emitSideBladeParticle(player, level, particle, count);
    }

    private static ItemStack resolveWeaponWithTraits(Player player) {
        ItemStack main = player.getMainHandItem();
        if (ChronicleEligibility.isWeapon(main) && hasAnyTrait(main)) {
            return main;
        }
        ItemStack off = player.getOffhandItem();
        if (ChronicleEligibility.isWeapon(off) && hasAnyTrait(off)) {
            return off;
        }
        return ItemStack.EMPTY;
    }

    private static boolean hasAnyTrait(ItemStack stack) {
        ItemChronicleData data = ChronicleStorage.get(stack);
        return data != null && !data.broken() && !data.unlockedTraits().isEmpty();
    }

    private static ItemStack resolveAttackWeapon(Player player, DamageSource source) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (source.getDirectEntity() instanceof Projectile) {
            if (isRangedWeapon(main)) {
                return main;
            }
            if (isRangedWeapon(off)) {
                return off;
            }
        }
        return !main.isEmpty() ? main : off;
    }

    private static boolean isRangedWeapon(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() instanceof ProjectileWeaponItem
                || stack.getItem() instanceof TridentItem
                || stack.is(Tags.Items.TOOLS_BOWS)
                || stack.is(Tags.Items.TOOLS_CROSSBOWS)
                || stack.is(Tags.Items.TOOLS_TRIDENTS));
    }

    private static boolean hasEquippedTrait(Player player, AwakenedTrait trait) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (hasTrait(player.getItemBySlot(slot), trait)) {
                return true;
            }
        }
        for (ItemStack accessory : AccessorySlotCompat.getEquippedAccessories(player)) {
            if (hasTrait(accessory, trait)) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasTrait(ItemStack stack, AwakenedTrait trait) {
        ItemChronicleData data = ChronicleStorage.get(stack);
        return data != null && !data.broken() && data.hasTrait(trait.getId());
    }

    private static boolean isRedeemed(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ItemChronicleData data = ChronicleStorage.get(stack);
        return data != null && !data.broken() && data.redeemed();
    }
}