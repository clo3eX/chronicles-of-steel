package com.chroniclesofsteel.event;

import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.data.ChronicleEvent;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.trait.BrokenRelicService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.AnvilRepairEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ChronicleDefenseHandler {
    private static final int MENDING_COOLDOWN_TICKS = 100;
    private static final int SNAPSHOT_TTL_TICKS = 5;

    private static final Map<UUID, Float> PRE_ARMOR_DAMAGE = new HashMap<>();
    private static final Map<UUID, EnumMap<EquipmentSlot, MendingSnapshot>> PENDING_MENDING = new HashMap<>();
    private static final Map<UUID, EnumMap<EquipmentSlot, Integer>> LAST_MENDING_TICK = new HashMap<>();

    private record MendingSnapshot(Item item, int damageValue, int expireTick) {
    }

    private ChronicleDefenseHandler() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        if (event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) {
            PRE_ARMOR_DAMAGE.remove(player.getUUID());
            return;
        }
        PRE_ARMOR_DAMAGE.put(player.getUUID(), event.getAmount());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        Float preArmor = PRE_ARMOR_DAMAGE.remove(player.getUUID());
        if (event.isCanceled() || preArmor == null || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        float absorbed = preArmor - event.getAmount();
        if (absorbed <= 0.0f) {
            return;
        }

        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.ARMOR) {
                continue;
            }
            ItemStack armor = player.getItemBySlot(slot);
            if (ChronicleEligibility.isArmor(armor) && !BrokenRelicService.isBroken(armor)) {
                ChronicleUpdater.update(armor, player, level, data -> data.withDamageAbsorbed(absorbed));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onShieldBlock(ShieldBlockEvent event) {
        if (event.isCanceled()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        float blocked = event.getBlockedDamage();
        if (blocked <= 0.0f) {
            return;
        }
        ItemStack shield = resolveActiveShield(player);
        if (!shield.isEmpty() && !BrokenRelicService.isBroken(shield)) {
            ChronicleUpdater.update(shield, player, level, data -> data.withDamageAbsorbed(blocked));
        }
    }

    @SubscribeEvent
    public static void onAnvilRepair(AnvilRepairEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        ItemStack left = event.getLeft();
        ItemStack output = event.getOutput();
        if (!ChronicleEligibility.isEligible(output) || !left.isDamaged() || output.getDamageValue() >= left.getDamageValue()) {
            return;
        }

        long day = ChronicleUpdater.currentDay(level);
        String dimId = ChronicleUpdater.dimensionId(level);
        BrokenRelicService.restoreIfRepaired(output, player, level);
        ChronicleUpdater.update(output, player, level, data -> {
            ItemChronicleData next = data.withRepair();
            return next.addMilestone(ChronicleEvent.of(
                    day,
                    "chronicle.event.repair_anvil",
                    dimId,
                    ChronicleEvent.literalArg(Integer.toString(next.repairCount()))
            ));
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPickupXp(PlayerXpEvent.PickupXp event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        int expireTick = player.tickCount + SNAPSHOT_TTL_TICKS;
        EnumMap<EquipmentSlot, MendingSnapshot> snapshots = PENDING_MENDING.computeIfAbsent(
                player.getUUID(),
                id -> new EnumMap<>(EquipmentSlot.class)
        );
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (ChronicleEligibility.isEligible(stack) && stack.isDamaged()) {
                snapshots.put(slot, new MendingSnapshot(stack.getItem(), stack.getDamageValue(), expireTick));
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
        EnumMap<EquipmentSlot, MendingSnapshot> snapshots = PENDING_MENDING.get(player.getUUID());
        if (snapshots == null || snapshots.isEmpty()) {
            return;
        }

        EnumMap<EquipmentSlot, Integer> cooldowns = LAST_MENDING_TICK.computeIfAbsent(
                player.getUUID(),
                id -> new EnumMap<>(EquipmentSlot.class)
        );
        int currentTick = player.tickCount;
        long day = ChronicleUpdater.currentDay(level);
        String dimId = ChronicleUpdater.dimensionId(level);

        var iterator = snapshots.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<EquipmentSlot, MendingSnapshot> entry = iterator.next();
            EquipmentSlot slot = entry.getKey();
            MendingSnapshot snapshot = entry.getValue();
            ItemStack current = player.getItemBySlot(slot);

            if (!current.isEmpty() && current.getItem() == snapshot.item() && current.getDamageValue() < snapshot.damageValue()) {
                int lastTick = cooldowns.getOrDefault(slot, -MENDING_COOLDOWN_TICKS);
                if (currentTick - lastTick >= MENDING_COOLDOWN_TICKS) {
                    cooldowns.put(slot, currentTick);
                    BrokenRelicService.restoreIfRepaired(current, player, level);
                    ChronicleUpdater.update(current, player, level, data -> {
                        ItemChronicleData next = data.withRepair();
                        int count = next.repairCount();
                        if (count == 1 || count % 5 == 0) {
                            next = next.addMilestone(ChronicleEvent.of(
                                    day,
                                    "chronicle.event.repair_mending",
                                    dimId,
                                    ChronicleEvent.literalArg(Integer.toString(count))
                            ));
                        }
                        return next;
                    });
                }
                iterator.remove();
            } else if (currentTick > snapshot.expireTick()) {
                iterator.remove();
            }
        }

        if (snapshots.isEmpty()) {
            PENDING_MENDING.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        PRE_ARMOR_DAMAGE.remove(id);
        PENDING_MENDING.remove(id);
        LAST_MENDING_TICK.remove(id);
    }

    private static ItemStack resolveActiveShield(ServerPlayer player) {
        ItemStack useItem = player.getUseItem();
        if (ChronicleEligibility.isShield(useItem)) {
            return useItem;
        }
        ItemStack off = player.getOffhandItem();
        if (ChronicleEligibility.isShield(off)) {
            return off;
        }
        ItemStack main = player.getMainHandItem();
        if (ChronicleEligibility.isShield(main)) {
            return main;
        }
        return ItemStack.EMPTY;
    }
}
