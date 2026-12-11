package com.chroniclesofsteel.title;

import com.chroniclesofsteel.data.ChronicleEvent;
import com.chroniclesofsteel.data.ItemChronicleData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class TitleUnlockService {
    private TitleUnlockService() {
    }

    public static ItemChronicleData evaluateAndUnlock(
            ItemChronicleData data,
            ServerPlayer player,
            ServerLevel level,
            long day,
            String dimId
    ) {
        if (data == null) {
            return null;
        }
        ItemChronicleData current = data;
        for (ChronicleTitle title : ChronicleTitle.values()) {
            if (!current.hasTitle(title.getId()) && title.isConditionMet(current)) {
                current = unlockSpecific(current, title, day, dimId);
            }
        }
        return current;
    }

    public static ItemChronicleData unlockSpecific(
            ItemChronicleData data,
            ChronicleTitle title,
            long day,
            String dimId
    ) {
        if (data == null || title == null || data.hasTitle(title.getId())) {
            return data;
        }
        return data.withUnlockedTitle(title.getId())
                .addMilestone(ChronicleEvent.of(
                        day,
                        "chronicle.event.title_unlocked",
                        dimId,
                        ChronicleEvent.translatableArg(title.getNameKey())
                ));
    }
}
