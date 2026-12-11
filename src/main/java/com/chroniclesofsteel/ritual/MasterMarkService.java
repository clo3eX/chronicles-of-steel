package com.chroniclesofsteel.ritual;

import com.chroniclesofsteel.config.ModCommonConfig;
import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.data.ChronicleEvent;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.MasterSmithSavedData;
import com.chroniclesofsteel.data.ModDataComponents;
import com.chroniclesofsteel.event.ChronicleUpdater;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.player.AnvilRepairEvent;

import java.util.function.Consumer;

public final class MasterMarkService {
    private static final int MAX_MOTTO_LENGTH = 48;

    private MasterMarkService() {
    }

    public static boolean applyStamp(
            ServerLevel level,
            BlockPos soundPos,
            ServerPlayer player,
            ItemStack stampStack,
            ItemStack targetStack,
            Consumer<ItemStack> onUpdated
    ) {
        if (level == null || player == null || stampStack.isEmpty() || targetStack.isEmpty() || onUpdated == null) {
            return false;
        }
        if (!stampStack.has(DataComponents.CUSTOM_NAME)) {
            player.displayClientMessage(Component.translatable("chronicle.message.stamp_needs_name"), true);
            return false;
        }
        MasterSmithSavedData savedData = MasterSmithSavedData.get(level);
        if (!player.isCreative() && !savedData.isMasterSmith(player.getUUID())) {
            player.displayClientMessage(
                    Component.translatable(
                            "chronicle.message.not_master_smith",
                            ModCommonConfig.masterSmithRequiredItems(),
                            savedData.getAwakenedCount(player.getUUID())
                    ),
                    true
            );
            return false;
        }
        if (!ChronicleEligibility.isEligible(targetStack)) {
            return false;
        }

        long day = ChronicleUpdater.currentDay(level);
        String dimId = ChronicleUpdater.dimensionId(level);
        ItemChronicleData existing = targetStack.get(ModDataComponents.CHRONICLE.get());
        ItemChronicleData data = existing != null
                ? existing
                : ItemChronicleData.create(player.getGameProfile().getName(), day, dimId);

        if (!player.isCreative() && !data.creatorName().equalsIgnoreCase(player.getGameProfile().getName())) {
            player.displayClientMessage(Component.translatable("chronicle.message.stamp_not_creator"), true);
            return false;
        }

        String motto = stampStack.getHoverName().getString().trim();
        if (motto.isEmpty()) {
            player.displayClientMessage(Component.translatable("chronicle.message.stamp_needs_name"), true);
            return false;
        }
        if (motto.length() > MAX_MOTTO_LENGTH) {
            motto = motto.substring(0, MAX_MOTTO_LENGTH);
        }

        ItemChronicleData updatedData = data.withMasterMotto(motto)
                .addMilestone(ChronicleEvent.of(
                        day,
                        "chronicle.event.master_stamped",
                        dimId,
                        ChronicleEvent.literalArg(motto)
                ));

        ItemStack updatedStack = targetStack.copy();
        updatedStack.set(ModDataComponents.CHRONICLE.get(), updatedData);
        onUpdated.accept(updatedStack);

        BlockPos effectPos = soundPos != null ? soundPos : player.blockPosition();
        level.playSound(null, effectPos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.55f, 1.6f);
        level.playSound(null, effectPos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.35f);

        double cx = effectPos.getX() + 0.5;
        double cy = effectPos.getY() + 1.15;
        double cz = effectPos.getZ() + 0.5;
        level.sendParticles(ParticleTypes.WAX_ON, cx, cy, cz, 14, 0.3, 0.25, 0.3, 0.05);
        level.sendParticles(ParticleTypes.CRIT, cx, cy, cz, 12, 0.25, 0.25, 0.25, 0.12);

        player.displayClientMessage(
                Component.translatable("chronicle.message.stamp_applied", motto).withStyle(ChatFormatting.GOLD),
                true
        );
        return true;
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (!hasMasterMotto(left)
                || !left.isDamaged()
                || right.isEmpty()
                || !left.getItem().isValidRepairItem(left, right)
                || !event.getOutput().isEmpty()) {
            return;
        }

        int perUnit = Math.max(1, left.getMaxDamage() / 4);
        int dmg = left.getDamageValue();
        int used = 0;
        while (dmg > 0 && used < right.getCount()) {
            dmg -= perUnit;
            used++;
        }
        if (used <= 0) {
            return;
        }

        ItemStack out = left.copy();
        out.setDamageValue(Math.max(0, dmg));
        long baseCost = (long) used + left.getOrDefault(DataComponents.REPAIR_COST, 0);
        long discounted = Math.max(1L, Math.round(baseCost * (1.0 - ModCommonConfig.masterMarkAnvilDiscount())));

        event.setOutput(out);
        event.setCost(discounted);
        event.setMaterialCost(used);
    }

    @SubscribeEvent
    public static void onAnvilRepair(AnvilRepairEvent event) {
        ItemStack output = event.getOutput();
        if (!hasMasterMotto(output)) {
            return;
        }
        int repairCost = output.getOrDefault(DataComponents.REPAIR_COST, 0);
        double discount = ModCommonConfig.masterMarkAnvilDiscount();
        if (repairCost <= 0 || discount <= 0.0) {
            return;
        }
        int reduced = Math.max(0, (int) Math.floor(repairCost * (1.0 - discount)));
        output.set(DataComponents.REPAIR_COST, reduced);
    }

    private static boolean hasMasterMotto(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ItemChronicleData data = stack.get(ModDataComponents.CHRONICLE.get());
        return data != null && data.masterMotto().isPresent() && !data.masterMotto().get().isEmpty();
    }
}
