package com.chroniclesofsteel.data;

import com.chroniclesofsteel.config.ModCommonConfig;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MasterSmithSavedData extends SavedData {
    public static final String DATA_NAME = "chronicles_of_steel_master_smiths";
    private static final String TAG_COUNTS = "Counts";

    public static final Factory<MasterSmithSavedData> FACTORY =
            new SavedData.Factory<>(MasterSmithSavedData::new, MasterSmithSavedData::load);

    private final Map<UUID, Integer> awakenedCounts = new HashMap<>();

    public static MasterSmithSavedData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public int getAwakenedCount(UUID playerId) {
        return playerId == null ? 0 : awakenedCounts.getOrDefault(playerId, 0);
    }

    public boolean isMasterSmith(UUID playerId) {
        return getAwakenedCount(playerId) >= ModCommonConfig.masterSmithRequiredItems();
    }

    public int recordAwakenedItem(UUID playerId) {
        int next = getAwakenedCount(playerId) + 1;
        awakenedCounts.put(playerId, next);
        setDirty();
        return next;
    }

    public void grantMasterStatusForTest(UUID playerId) {
        int required = ModCommonConfig.masterSmithRequiredItems();
        awakenedCounts.put(playerId, Math.max(getAwakenedCount(playerId), required));
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag countsTag = new CompoundTag();
        for (Map.Entry<UUID, Integer> entry : awakenedCounts.entrySet()) {
            countsTag.putInt(entry.getKey().toString(), entry.getValue());
        }
        tag.put(TAG_COUNTS, countsTag);
        return tag;
    }

    public static MasterSmithSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        MasterSmithSavedData data = new MasterSmithSavedData();
        if (tag.contains(TAG_COUNTS, Tag.TAG_COMPOUND)) {
            CompoundTag countsTag = tag.getCompound(TAG_COUNTS);
            for (String key : countsTag.getAllKeys()) {
                try {
                    UUID playerId = UUID.fromString(key);
                    int count = countsTag.getInt(key);
                    if (count > 0) {
                        data.awakenedCounts.put(playerId, count);
                    }
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return data;
    }
}
