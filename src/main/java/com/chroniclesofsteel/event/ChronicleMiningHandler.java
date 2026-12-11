package com.chroniclesofsteel.event;

import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.data.ChronicleEvent;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.trait.BrokenRelicService;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class ChronicleMiningHandler {
    private ChronicleMiningHandler() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getPlayer() instanceof ServerPlayer player) || player instanceof FakePlayer || player.isCreative()) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = event.getState();
        if (state.getDestroySpeed(level, pos) <= 0.0f) {
            return;
        }
        ItemStack tool = player.getMainHandItem();
        if (!ChronicleEligibility.isEligible(tool) || BrokenRelicService.isBroken(tool)) {
            return;
        }

        boolean deep = pos.getY() < 0;
        boolean ore = state.is(Tags.Blocks.ORES);
        long day = ChronicleUpdater.currentDay(level);
        String dimId = ChronicleUpdater.dimensionId(level);

        ChronicleUpdater.update(tool, player, level, data -> {
            ItemChronicleData next = data.withBlockMined(deep, ore);
            int mined = next.blocksMined();
            if (mined == 1000 || mined == 5000 || (mined >= 10000 && mined % 5000 == 0)) {
                next = next.addMilestone(ChronicleEvent.of(
                        day,
                        "chronicle.event.mine_milestone",
                        dimId,
                        ChronicleEvent.literalArg(Integer.toString(mined))
                ));
            }
            return next;
        });
    }
}
