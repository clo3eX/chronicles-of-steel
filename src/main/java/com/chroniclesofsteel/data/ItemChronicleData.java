package com.chroniclesofsteel.data;

import com.chroniclesofsteel.trait.AwakenedTrait;
import com.chroniclesofsteel.trait.TraitRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public record ItemChronicleData(
        String creatorName,
        long createdDay,
        int totalKills,
        int undeadKills,
        int bossKills,
        int passiveOrNeutralKills,
        int ownerDeaths,
        int blocksMined,
        int deepBlocksMined,
        int oresMined,
        float damageAbsorbed,
        int repairCount,
        Set<String> visitedDimensions,
        List<ChronicleEvent> milestones,
        Set<ResourceLocation> unlockedTraits,
        Set<ResourceLocation> unlockedTitles,
        Optional<ResourceLocation> activeTitle,
        Optional<String> masterMotto,
        Optional<ResourceLocation> bossFrame,
        boolean redeemed,
        boolean broken
) {
    public static final int MAX_MILESTONES = 25;

    public ItemChronicleData {
        creatorName = (creatorName == null || creatorName.isBlank()) ? "Unknown" : creatorName;
        visitedDimensions = Collections.unmodifiableSet(new LinkedHashSet<>(visitedDimensions));
        unlockedTraits = Collections.unmodifiableSet(new LinkedHashSet<>(unlockedTraits));
        unlockedTitles = Collections.unmodifiableSet(new LinkedHashSet<>(unlockedTitles));
        activeTitle = activeTitle == null ? Optional.empty() : activeTitle.filter(id -> !id.getPath().isBlank());
        masterMotto = masterMotto == null ? Optional.empty() : masterMotto.filter(m -> !m.isBlank());
        bossFrame = bossFrame == null ? Optional.empty() : bossFrame.filter(id -> !id.getPath().isBlank());
        if (milestones.size() > MAX_MILESTONES) {
            milestones = List.copyOf(milestones.subList(milestones.size() - MAX_MILESTONES, milestones.size()));
        } else {
            milestones = List.copyOf(milestones);
        }
    }

    public static ItemChronicleData create(String creatorName, long createdDay, String initialDimension) {
        Set<String> dims = new LinkedHashSet<>();
        dims.add(initialDimension);
        List<ChronicleEvent> initialEvents = List.of(
                ChronicleEvent.of(createdDay, "chronicle.event.forged", initialDimension, ChronicleEvent.literalArg(creatorName))
        );
        return new ItemChronicleData(
                creatorName,
                createdDay,
                0,
                0,
                0,
                0,
                0,
                0,
                0,
                0,
                0.0f,
                0,
                dims,
                initialEvents,
                Set.of(),
                Set.of(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                false,
                false
        );
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("CreatorName", creatorName);
        tag.putLong("CreatedDay", createdDay);
        tag.putInt("TotalKills", totalKills);
        tag.putInt("UndeadKills", undeadKills);
        tag.putInt("BossKills", bossKills);
        tag.putInt("PassiveOrNeutralKills", passiveOrNeutralKills);
        tag.putInt("OwnerDeaths", ownerDeaths);
        tag.putInt("BlocksMined", blocksMined);
        tag.putInt("DeepBlocksMined", deepBlocksMined);
        tag.putInt("OresMined", oresMined);
        tag.putFloat("DamageAbsorbed", damageAbsorbed);
        tag.putInt("RepairCount", repairCount);

        ListTag dimsTag = new ListTag();
        for (String dim : visitedDimensions) {
            dimsTag.add(StringTag.valueOf(dim));
        }
        tag.put("VisitedDimensions", dimsTag);

        ListTag milestonesTag = new ListTag();
        for (ChronicleEvent event : milestones) {
            milestonesTag.add(event.toTag());
        }
        tag.put("Milestones", milestonesTag);

        ListTag traitsTag = new ListTag();
        for (ResourceLocation trait : unlockedTraits) {
            traitsTag.add(StringTag.valueOf(trait.toString()));
        }
        tag.put("UnlockedTraits", traitsTag);

        ListTag titlesTag = new ListTag();
        for (ResourceLocation title : unlockedTitles) {
            titlesTag.add(StringTag.valueOf(title.toString()));
        }
        tag.put("UnlockedTitles", titlesTag);

        activeTitle.ifPresent(title -> tag.putString("ActiveTitle", title.toString()));
        masterMotto.ifPresent(motto -> tag.putString("MasterMotto", motto));
        bossFrame.ifPresent(frame -> tag.putString("BossFrame", frame.toString()));
        if (redeemed) {
            tag.putBoolean("Redeemed", true);
        }
        if (broken) {
            tag.putBoolean("Broken", true);
        }

        return tag;
    }

    public static ItemChronicleData fromTag(CompoundTag tag) {
        String creatorName = tag.getString("CreatorName");
        long createdDay = tag.getLong("CreatedDay");
        int totalKills = tag.getInt("TotalKills");
        int undeadKills = tag.getInt("UndeadKills");
        int bossKills = tag.getInt("BossKills");
        int passiveOrNeutralKills = tag.getInt("PassiveOrNeutralKills");
        int ownerDeaths = tag.getInt("OwnerDeaths");
        int blocksMined = tag.getInt("BlocksMined");
        int deepBlocksMined = tag.getInt("DeepBlocksMined");
        int oresMined = tag.getInt("OresMined");
        float damageAbsorbed = tag.getFloat("DamageAbsorbed");
        int repairCount = tag.getInt("RepairCount");

        ListTag dimsTag = tag.getList("VisitedDimensions", Tag.TAG_STRING);
        Set<String> dims = new LinkedHashSet<>(dimsTag.size());
        for (int i = 0; i < dimsTag.size(); i++) {
            dims.add(dimsTag.getString(i));
        }

        ListTag milestonesTag = tag.getList("Milestones", Tag.TAG_COMPOUND);
        List<ChronicleEvent> events = new ArrayList<>(milestonesTag.size());
        for (int i = 0; i < milestonesTag.size(); i++) {
            events.add(ChronicleEvent.fromTag(milestonesTag.getCompound(i)));
        }

        Set<ResourceLocation> traits = readResourceLocationSet(tag.getList("UnlockedTraits", Tag.TAG_STRING));
        Set<ResourceLocation> titles = readResourceLocationSet(tag.getList("UnlockedTitles", Tag.TAG_STRING));

        Optional<ResourceLocation> activeTitle = Optional.empty();
        if (tag.contains("ActiveTitle", Tag.TAG_STRING)) {
            String rawTitle = tag.getString("ActiveTitle");
            if (!rawTitle.isBlank()) {
                ResourceLocation parsed = ResourceLocation.tryParse(rawTitle);
                if (parsed != null && !parsed.getPath().isBlank()) {
                    activeTitle = Optional.of(parsed);
                }
            }
        }

        Optional<String> masterMotto = tag.contains("MasterMotto", Tag.TAG_STRING) && !tag.getString("MasterMotto").isBlank()
                ? Optional.of(tag.getString("MasterMotto"))
                : Optional.empty();
        Optional<ResourceLocation> bossFrame = Optional.empty();
        if (tag.contains("BossFrame", Tag.TAG_STRING)) {
            String rawFrame = tag.getString("BossFrame");
            if (!rawFrame.isBlank()) {
                ResourceLocation parsed = ResourceLocation.tryParse(rawFrame);
                if (parsed != null && !parsed.getPath().isBlank()) {
                    bossFrame = Optional.of(parsed);
                }
            }
        }
        boolean redeemed = tag.getBoolean("Redeemed");
        boolean broken = tag.getBoolean("Broken");

        return new ItemChronicleData(
                creatorName,
                createdDay,
                totalKills,
                undeadKills,
                bossKills,
                passiveOrNeutralKills,
                ownerDeaths,
                blocksMined,
                deepBlocksMined,
                oresMined,
                damageAbsorbed,
                repairCount,
                dims,
                events,
                traits,
                titles,
                activeTitle,
                masterMotto,
                bossFrame,
                redeemed,
                broken
        );
    }

    private static Set<ResourceLocation> readResourceLocationSet(ListTag listTag) {
        Set<ResourceLocation> result = new LinkedHashSet<>(listTag.size());
        for (int i = 0; i < listTag.size(); i++) {
            ResourceLocation parsed = ResourceLocation.tryParse(listTag.getString(i));
            if (parsed != null) {
                result.add(parsed);
            }
        }
        return result;
    }

    public boolean hasTrait(ResourceLocation traitId) {
        return unlockedTraits.contains(traitId);
    }

    public boolean hasTitle(ResourceLocation titleId) {
        return unlockedTitles.contains(titleId);
    }

    public ItemChronicleData withKill(boolean undead, boolean boss) {
        return withKill(undead, boss, false);
    }

    public ItemChronicleData withKill(boolean undead, boolean boss, boolean passiveOrNeutral) {
        return new ItemChronicleData(
                creatorName,
                createdDay,
                totalKills + 1,
                undeadKills + (undead ? 1 : 0),
                bossKills + (boss ? 1 : 0),
                passiveOrNeutralKills + (passiveOrNeutral ? 1 : 0),
                ownerDeaths,
                blocksMined,
                deepBlocksMined,
                oresMined,
                damageAbsorbed,
                repairCount,
                visitedDimensions,
                milestones,
                unlockedTraits,
                unlockedTitles,
                activeTitle,
                masterMotto,
                bossFrame,
                redeemed,
                broken
        );
    }

    public ItemChronicleData withOwnerDeath() {
        return new ItemChronicleData(
                creatorName,
                createdDay,
                totalKills,
                undeadKills,
                bossKills,
                passiveOrNeutralKills,
                ownerDeaths + 1,
                blocksMined,
                deepBlocksMined,
                oresMined,
                damageAbsorbed,
                repairCount,
                visitedDimensions,
                milestones,
                unlockedTraits,
                unlockedTitles,
                activeTitle,
                masterMotto,
                bossFrame,
                redeemed,
                broken
        );
    }

    public ItemChronicleData withBlockMined(boolean deep, boolean ore) {
        return new ItemChronicleData(
                creatorName,
                createdDay,
                totalKills,
                undeadKills,
                bossKills,
                passiveOrNeutralKills,
                ownerDeaths,
                blocksMined + 1,
                deepBlocksMined + (deep ? 1 : 0),
                oresMined + (ore ? 1 : 0),
                damageAbsorbed,
                repairCount,
                visitedDimensions,
                milestones,
                unlockedTraits,
                unlockedTitles,
                activeTitle,
                masterMotto,
                bossFrame,
                redeemed,
                broken
        );
    }

    public ItemChronicleData withDamageAbsorbed(float amount) {
        return new ItemChronicleData(
                creatorName,
                createdDay,
                totalKills,
                undeadKills,
                bossKills,
                passiveOrNeutralKills,
                ownerDeaths,
                blocksMined,
                deepBlocksMined,
                oresMined,
                damageAbsorbed + amount,
                repairCount,
                visitedDimensions,
                milestones,
                unlockedTraits,
                unlockedTitles,
                activeTitle,
                masterMotto,
                bossFrame,
                redeemed,
                broken
        );
    }

    public ItemChronicleData withRepair() {
        return new ItemChronicleData(
                creatorName,
                createdDay,
                totalKills,
                undeadKills,
                bossKills,
                passiveOrNeutralKills,
                ownerDeaths,
                blocksMined,
                deepBlocksMined,
                oresMined,
                damageAbsorbed,
                repairCount + 1,
                visitedDimensions,
                milestones,
                unlockedTraits,
                unlockedTitles,
                activeTitle,
                masterMotto,
                bossFrame,
                redeemed,
                broken
        );
    }

    public ItemChronicleData withVisitedDimension(String dimensionId) {
        if (visitedDimensions.contains(dimensionId)) {
            return this;
        }
        Set<String> dims = new LinkedHashSet<>(visitedDimensions);
        dims.add(dimensionId);
        return new ItemChronicleData(
                creatorName,
                createdDay,
                totalKills,
                undeadKills,
                bossKills,
                passiveOrNeutralKills,
                ownerDeaths,
                blocksMined,
                deepBlocksMined,
                oresMined,
                damageAbsorbed,
                repairCount,
                dims,
                milestones,
                unlockedTraits,
                unlockedTitles,
                activeTitle,
                masterMotto,
                bossFrame,
                redeemed,
                broken
        );
    }

    public ItemChronicleData addMilestone(ChronicleEvent event) {
        List<ChronicleEvent> next = new ArrayList<>(milestones.size() + 1);
        next.addAll(milestones);
        next.add(event);
        return new ItemChronicleData(
                creatorName,
                createdDay,
                totalKills,
                undeadKills,
                bossKills,
                passiveOrNeutralKills,
                ownerDeaths,
                blocksMined,
                deepBlocksMined,
                oresMined,
                damageAbsorbed,
                repairCount,
                visitedDimensions,
                next,
                unlockedTraits,
                unlockedTitles,
                activeTitle,
                masterMotto,
                bossFrame,
                redeemed,
                broken
        );
    }

    public ItemChronicleData withUnlockedTrait(ResourceLocation traitId) {
        if (unlockedTraits.contains(traitId)) {
            return this;
        }
        Set<ResourceLocation> nextTraits = new LinkedHashSet<>(unlockedTraits);
        nextTraits.add(traitId);
        return new ItemChronicleData(
                creatorName,
                createdDay,
                totalKills,
                undeadKills,
                bossKills,
                passiveOrNeutralKills,
                ownerDeaths,
                blocksMined,
                deepBlocksMined,
                oresMined,
                damageAbsorbed,
                repairCount,
                visitedDimensions,
                milestones,
                nextTraits,
                unlockedTitles,
                activeTitle,
                masterMotto,
                bossFrame,
                redeemed,
                broken
        );
    }

    public ItemChronicleData withUnlockedTitle(ResourceLocation titleId) {
        if (unlockedTitles.contains(titleId)) {
            return this;
        }
        Set<ResourceLocation> nextTitles = new LinkedHashSet<>(unlockedTitles);
        nextTitles.add(titleId);
        return new ItemChronicleData(
                creatorName,
                createdDay,
                totalKills,
                undeadKills,
                bossKills,
                passiveOrNeutralKills,
                ownerDeaths,
                blocksMined,
                deepBlocksMined,
                oresMined,
                damageAbsorbed,
                repairCount,
                visitedDimensions,
                milestones,
                unlockedTraits,
                nextTitles,
                activeTitle,
                masterMotto,
                bossFrame,
                redeemed,
                broken
        );
    }

    public ItemChronicleData withActiveTitle(Optional<ResourceLocation> titleId) {
        Optional<ResourceLocation> next = titleId == null ? Optional.empty() : titleId.filter(unlockedTitles::contains);
        if (next.equals(activeTitle)) {
            return this;
        }
        return new ItemChronicleData(
                creatorName,
                createdDay,
                totalKills,
                undeadKills,
                bossKills,
                passiveOrNeutralKills,
                ownerDeaths,
                blocksMined,
                deepBlocksMined,
                oresMined,
                damageAbsorbed,
                repairCount,
                visitedDimensions,
                milestones,
                unlockedTraits,
                unlockedTitles,
                next,
                masterMotto,
                bossFrame,
                redeemed,
                broken
        );
    }

    public ItemChronicleData withTransferredSoul(ItemStack targetStack, String sourceItemName, long day, String dimensionId) {
        Set<ResourceLocation> filteredTraits = new LinkedHashSet<>();
        for (ResourceLocation id : unlockedTraits) {
            AwakenedTrait trait = TraitRegistry.byId(id);
            if (trait != null && trait.isApplicableTo(targetStack)) {
                filteredTraits.add(id);
            }
        }
        List<ChronicleEvent> nextMilestones = new ArrayList<>(milestones.size() + 1);
        nextMilestones.addAll(milestones);
        nextMilestones.add(ChronicleEvent.of(
                day,
                "chronicle.event.soul_transfer",
                dimensionId,
                ChronicleEvent.literalArg(sourceItemName)
        ));
        return new ItemChronicleData(
                creatorName,
                createdDay,
                totalKills,
                undeadKills,
                bossKills,
                passiveOrNeutralKills,
                ownerDeaths,
                blocksMined,
                deepBlocksMined,
                oresMined,
                damageAbsorbed,
                repairCount,
                visitedDimensions,
                nextMilestones,
                filteredTraits,
                unlockedTitles,
                activeTitle,
                masterMotto,
                bossFrame,
                redeemed,
                false
        );
    }

    public ItemChronicleData withMasterMotto(String motto) {
        Optional<String> next = (motto == null || motto.isEmpty()) ? Optional.empty() : Optional.of(motto);
        if (next.equals(masterMotto)) {
            return this;
        }
        return new ItemChronicleData(
                creatorName,
                createdDay,
                totalKills,
                undeadKills,
                bossKills,
                passiveOrNeutralKills,
                ownerDeaths,
                blocksMined,
                deepBlocksMined,
                oresMined,
                damageAbsorbed,
                repairCount,
                visitedDimensions,
                milestones,
                unlockedTraits,
                unlockedTitles,
                activeTitle,
                next,
                bossFrame,
                redeemed,
                broken
        );
    }

    public ItemChronicleData withBossFrame(ResourceLocation frameId) {
        Optional<ResourceLocation> next = Optional.ofNullable(frameId);
        if (next.equals(bossFrame)) {
            return this;
        }
        return new ItemChronicleData(
                creatorName,
                createdDay,
                totalKills,
                undeadKills,
                bossKills,
                passiveOrNeutralKills,
                ownerDeaths,
                blocksMined,
                deepBlocksMined,
                oresMined,
                damageAbsorbed,
                repairCount,
                visitedDimensions,
                milestones,
                unlockedTraits,
                unlockedTitles,
                activeTitle,
                masterMotto,
                next,
                redeemed,
                broken
        );
    }

    public ItemChronicleData withRedemptionPurge() {
        Set<ResourceLocation> purifiedTraits = new LinkedHashSet<>();
        for (ResourceLocation id : unlockedTraits) {
            AwakenedTrait trait = TraitRegistry.byId(id);
            if (trait == null || !trait.isCursed()) {
                purifiedTraits.add(id);
            }
        }
        return new ItemChronicleData(
                creatorName,
                createdDay,
                totalKills,
                undeadKills,
                bossKills,
                0,
                0,
                blocksMined,
                deepBlocksMined,
                oresMined,
                damageAbsorbed,
                repairCount,
                visitedDimensions,
                milestones,
                purifiedTraits,
                unlockedTitles,
                activeTitle,
                masterMotto,
                bossFrame,
                true,
                broken
        );
    }

    public ItemChronicleData withBroken(boolean nextBroken) {
        if (this.broken == nextBroken) {
            return this;
        }
        return new ItemChronicleData(
                creatorName,
                createdDay,
                totalKills,
                undeadKills,
                bossKills,
                passiveOrNeutralKills,
                ownerDeaths,
                blocksMined,
                deepBlocksMined,
                oresMined,
                damageAbsorbed,
                repairCount,
                visitedDimensions,
                milestones,
                unlockedTraits,
                unlockedTitles,
                activeTitle,
                masterMotto,
                bossFrame,
                redeemed,
                nextBroken
        );
    }

    public int computeLegacyScore() {        return totalKills * 5
                + undeadKills * 2
                + bossKills * 250
                + blocksMined / 20
                + deepBlocksMined / 10
                + oresMined * 3
                + Math.round(damageAbsorbed)
                + repairCount * 25
                + visitedDimensions.size() * 100
                + unlockedTraits.size() * 300
                + unlockedTitles.size() * 150;
    }
}
