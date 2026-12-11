package com.chroniclesofsteel.event;

import com.chroniclesofsteel.compat.AccessorySlotCompat;
import com.chroniclesofsteel.config.ModCommonConfig;
import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.data.ChronicleEvent;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.title.BossTrophyFrame;
import com.chroniclesofsteel.title.ChronicleTitle;
import com.chroniclesofsteel.title.TitleUnlockService;
import com.chroniclesofsteel.trait.BrokenRelicService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class ChronicleCombatHandler {
    private ChronicleCombatHandler() {
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        long day = ChronicleUpdater.currentDay(level);
        String dimId = ChronicleUpdater.dimensionId(level);

        if (victim instanceof ServerPlayer deadPlayer && !(deadPlayer instanceof FakePlayer)) {
            recordOwnerDeath(deadPlayer, level, day, dimId);
        }

        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer killer) || killer instanceof FakePlayer || killer == victim) {
            return;
        }

        ItemStack weapon = resolveLiveWeapon(killer, source);
        boolean undead = victim.getMobType() == MobType.UNDEAD;
        boolean boss = victim.getType().is(Tags.EntityTypes.BOSSES);
        boolean passiveOrNeutral = isPassiveOrNeutral(victim);
        String victimKey = victim.getType().getDescriptionId();
        BossTrophyFrame candidateFrame = resolveBossFrame(victim.getType());

        if (ChronicleEligibility.isEligible(weapon) && !BrokenRelicService.isBroken(weapon)) {
            recordKill(weapon, killer, level, day, dimId, undead, boss, passiveOrNeutral, victimKey, candidateFrame);
        }
        for (ItemStack accessory : AccessorySlotCompat.getEquippedAccessories(killer)) {
            if (accessory != weapon && ChronicleEligibility.isEligible(accessory) && !BrokenRelicService.isBroken(accessory)) {
                recordKill(accessory, killer, level, day, dimId, undead, boss, passiveOrNeutral, victimKey, candidateFrame);
            }
        }
    }

    private static void recordKill(
            ItemStack item,
            ServerPlayer killer,
            ServerLevel level,
            long day,
            String dimId,
            boolean undead,
            boolean boss,
            boolean passiveOrNeutral,
            String victimKey,
            BossTrophyFrame candidateFrame
    ) {
        boolean[] frameUnlocked = {false};

        ChronicleUpdater.update(item, killer, level, data -> {
            ItemChronicleData next = data.withKill(undead, boss, passiveOrNeutral);
            if (next.totalKills() == 1) {
                next = next.addMilestone(ChronicleEvent.of(
                        day,
                        "chronicle.event.first_kill",
                        dimId,
                        ChronicleEvent.translatableArg(victimKey)
                ));
            }
            if (boss) {
                next = next.addMilestone(ChronicleEvent.of(
                        day,
                        "chronicle.event.boss_kill",
                        dimId,
                        ChronicleEvent.translatableArg(victimKey)
                ));
            }
            if (candidateFrame == BossTrophyFrame.ENDER_DRAGON || candidateFrame == BossTrophyFrame.WITHER) {
                next = TitleUnlockService.unlockSpecific(next, ChronicleTitle.ABYSS_BANE, day, dimId);
            }
            if (candidateFrame != null
                    && next.bossFrame().isEmpty()
                    && level.getRandom().nextDouble() < bossFrameChance(candidateFrame)) {
                next = next.withBossFrame(candidateFrame.getId())
                        .addMilestone(ChronicleEvent.of(
                                day,
                                "chronicle.event.boss_frame",
                                dimId,
                                ChronicleEvent.translatableArg(candidateFrame.getNameKey())
                        ));
                frameUnlocked[0] = true;
            }
            int kills = next.totalKills();
            if (kills == 100 || kills == 500 || (kills >= 1000 && kills % 500 == 0)) {
                next = next.addMilestone(ChronicleEvent.of(
                        day,
                        "chronicle.event.kill_milestone",
                        dimId,
                        ChronicleEvent.literalArg(Integer.toString(kills))
                ));
            }
            return next;
        });

        if (frameUnlocked[0]) {
            killer.displayClientMessage(
                    Component.translatable(
                            "chronicle.message.boss_frame_unlocked",
                            Component.translatable(candidateFrame.getNameKey()),
                            item.getHoverName()
                    ).withStyle(ChatFormatting.GOLD),
                    true
            );
        }
    }

    private static BossTrophyFrame resolveBossFrame(EntityType<?> type) {
        if (type == EntityType.ENDER_DRAGON) {
            return BossTrophyFrame.ENDER_DRAGON;
        }
        if (type == EntityType.WITHER) {
            return BossTrophyFrame.WITHER;
        }
        if (type == EntityType.WARDEN) {
            return BossTrophyFrame.WARDEN;
        }
        if (type == EntityType.ELDER_GUARDIAN || type.is(Tags.EntityTypes.BOSSES)) {
            return BossTrophyFrame.ABYSSAL_SOVEREIGN;
        }
        return null;
    }

    private static double bossFrameChance(BossTrophyFrame frame) {
        return frame == BossTrophyFrame.ABYSSAL_SOVEREIGN
                ? ModCommonConfig.bossFrameOtherChance()
                : ModCommonConfig.bossFrameEliteChance();
    }

    private static void recordOwnerDeath(ServerPlayer deadPlayer, ServerLevel level, long day, String dimId) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack equipped = deadPlayer.getItemBySlot(slot);
            if (!ChronicleEligibility.isEligible(equipped)) {
                continue;
            }
            ChronicleUpdater.update(equipped, deadPlayer, level, data -> data.withOwnerDeath()
                    .addMilestone(ChronicleEvent.of(day, "chronicle.event.owner_death", dimId)));
        }
        for (ItemStack accessory : AccessorySlotCompat.getEquippedAccessories(deadPlayer)) {
            if (ChronicleEligibility.isEligible(accessory)) {
                ChronicleUpdater.update(accessory, deadPlayer, level, data -> data.withOwnerDeath()
                        .addMilestone(ChronicleEvent.of(day, "chronicle.event.owner_death", dimId)));
            }
        }
    }

    private static boolean isPassiveOrNeutral(LivingEntity victim) {
        return victim instanceof Animal
                || victim instanceof AbstractVillager
                || victim instanceof Piglin
                || victim instanceof WaterAnimal
                || victim instanceof IronGolem
                || victim instanceof SnowGolem;
    }

    // Read live hand stacks rather than projectile entities so NBT changes persist on the player's actual weapon.
    private static ItemStack resolveLiveWeapon(ServerPlayer player, DamageSource source) {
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

        if (ChronicleEligibility.isEligible(main)) {
            return main;
        }
        if (ChronicleEligibility.isEligible(off)) {
            return off;
        }
        return ItemStack.EMPTY;
    }

    private static boolean isRangedWeapon(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() instanceof ProjectileWeaponItem
                || stack.getItem() instanceof TridentItem
                || stack.is(Tags.Items.TOOLS_BOWS)
                || stack.is(Tags.Items.TOOLS_CROSSBOWS)
                || stack.is(Tags.Items.TOOLS_TRIDENTS));
    }
}
