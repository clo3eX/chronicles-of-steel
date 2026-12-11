package com.chroniclesofsteel.data;

import com.chroniclesofsteel.trait.AwakenedTrait;
import com.chroniclesofsteel.trait.TraitRegistry;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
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

    private static final Codec<Set<String>> STRING_SET_CODEC =
            Codec.STRING.listOf().xmap(LinkedHashSet::new, ArrayList::new);

    private static final Codec<Set<ResourceLocation>> RESOURCE_LOCATION_SET_CODEC =
            ResourceLocation.CODEC.listOf().xmap(LinkedHashSet::new, ArrayList::new);

    private static final Codec<ResourceLocation> LENIENT_RESOURCE_LOCATION_CODEC = Codec.STRING.comapFlatMap(
            raw -> (raw == null || raw.isBlank())
                    ? DataResult.success(ResourceLocation.fromNamespaceAndPath("minecraft", ""))
                    : Optional.ofNullable(ResourceLocation.tryParse(raw))
                    .map(DataResult::success)
                    .orElseGet(() -> DataResult.error(() -> "Invalid resource location: " + raw)),
            ResourceLocation::toString
    );

    private static final StreamCodec<ByteBuf, Optional<ResourceLocation>> OPTIONAL_RESOURCE_LOCATION_STREAM_CODEC =
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC);

    private static final StreamCodec<ByteBuf, Optional<String>> OPTIONAL_STRING_STREAM_CODEC =
            ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8);

    // DFU RecordCodecBuilder.group() caps at 16 fields; split extra pairs into flat MapCodecs.
    private record ExtraStats(int passiveOrNeutralKills, int ownerDeaths) {
        private static final MapCodec<ExtraStats> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.INT.optionalFieldOf("passive_or_neutral_kills", 0).forGetter(ExtraStats::passiveOrNeutralKills),
                Codec.INT.optionalFieldOf("owner_deaths", 0).forGetter(ExtraStats::ownerDeaths)
        ).apply(instance, ExtraStats::new));
    }

    private record TitleSelection(Set<ResourceLocation> unlockedTitles, Optional<ResourceLocation> activeTitle) {
        private static final MapCodec<TitleSelection> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                RESOURCE_LOCATION_SET_CODEC.optionalFieldOf("unlocked_titles", Set.of()).forGetter(TitleSelection::unlockedTitles),
                LENIENT_RESOURCE_LOCATION_CODEC.optionalFieldOf("active_title").forGetter(TitleSelection::activeTitle)
        ).apply(instance, TitleSelection::new));
    }

    private record LegacyMeta(Optional<String> masterMotto, Optional<ResourceLocation> bossFrame, boolean redeemed, boolean broken) {
        private static final MapCodec<LegacyMeta> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.STRING.optionalFieldOf("master_motto").forGetter(LegacyMeta::masterMotto),
                LENIENT_RESOURCE_LOCATION_CODEC.optionalFieldOf("boss_frame").forGetter(LegacyMeta::bossFrame),
                Codec.BOOL.optionalFieldOf("redeemed", false).forGetter(LegacyMeta::redeemed),
                Codec.BOOL.optionalFieldOf("broken", false).forGetter(LegacyMeta::broken)
        ).apply(instance, LegacyMeta::new));
    }

    public static final Codec<ItemChronicleData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("creator_name", "Unknown").forGetter(ItemChronicleData::creatorName),
            Codec.LONG.optionalFieldOf("created_day", 0L).forGetter(ItemChronicleData::createdDay),
            Codec.INT.optionalFieldOf("total_kills", 0).forGetter(ItemChronicleData::totalKills),
            Codec.INT.optionalFieldOf("undead_kills", 0).forGetter(ItemChronicleData::undeadKills),
            Codec.INT.optionalFieldOf("boss_kills", 0).forGetter(ItemChronicleData::bossKills),
            Codec.INT.optionalFieldOf("blocks_mined", 0).forGetter(ItemChronicleData::blocksMined),
            Codec.INT.optionalFieldOf("deep_blocks_mined", 0).forGetter(ItemChronicleData::deepBlocksMined),
            Codec.INT.optionalFieldOf("ores_mined", 0).forGetter(ItemChronicleData::oresMined),
            Codec.FLOAT.optionalFieldOf("damage_absorbed", 0.0f).forGetter(ItemChronicleData::damageAbsorbed),
            Codec.INT.optionalFieldOf("repair_count", 0).forGetter(ItemChronicleData::repairCount),
            STRING_SET_CODEC.optionalFieldOf("visited_dimensions", Set.of()).forGetter(ItemChronicleData::visitedDimensions),
            ChronicleEvent.CODEC.listOf().optionalFieldOf("milestones", List.of()).forGetter(ItemChronicleData::milestones),
            RESOURCE_LOCATION_SET_CODEC.optionalFieldOf("unlocked_traits", Set.of()).forGetter(ItemChronicleData::unlockedTraits),
            ExtraStats.MAP_CODEC.forGetter(d -> new ExtraStats(d.passiveOrNeutralKills(), d.ownerDeaths())),
            TitleSelection.MAP_CODEC.forGetter(d -> new TitleSelection(d.unlockedTitles(), d.activeTitle())),
            LegacyMeta.MAP_CODEC.forGetter(d -> new LegacyMeta(d.masterMotto(), d.bossFrame(), d.redeemed(), d.broken()))
    ).apply(instance, (
            creatorName,
            createdDay,
            totalKills,
            undeadKills,
            bossKills,
            blocksMined,
            deepBlocksMined,
            oresMined,
            damageAbsorbed,
            repairCount,
            visitedDimensions,
            milestones,
            unlockedTraits,
            extraStats,
            titleSelection,
            legacyMeta
    ) -> new ItemChronicleData(
            creatorName,
            createdDay,
            totalKills,
            undeadKills,
            bossKills,
            extraStats.passiveOrNeutralKills(),
            extraStats.ownerDeaths(),
            blocksMined,
            deepBlocksMined,
            oresMined,
            damageAbsorbed,
            repairCount,
            visitedDimensions,
            milestones,
            unlockedTraits,
            titleSelection.unlockedTitles(),
            titleSelection.activeTitle(),
            legacyMeta.masterMotto(),
            legacyMeta.bossFrame(),
            legacyMeta.redeemed(),
            legacyMeta.broken()
    )));

    public static final StreamCodec<ByteBuf, ItemChronicleData> STREAM_CODEC = StreamCodec.of(
            (buf, data) -> {
                ByteBufCodecs.STRING_UTF8.encode(buf, data.creatorName());
                ByteBufCodecs.VAR_LONG.encode(buf, data.createdDay());
                ByteBufCodecs.VAR_INT.encode(buf, data.totalKills());
                ByteBufCodecs.VAR_INT.encode(buf, data.undeadKills());
                ByteBufCodecs.VAR_INT.encode(buf, data.bossKills());
                ByteBufCodecs.VAR_INT.encode(buf, data.passiveOrNeutralKills());
                ByteBufCodecs.VAR_INT.encode(buf, data.ownerDeaths());
                ByteBufCodecs.VAR_INT.encode(buf, data.blocksMined());
                ByteBufCodecs.VAR_INT.encode(buf, data.deepBlocksMined());
                ByteBufCodecs.VAR_INT.encode(buf, data.oresMined());
                ByteBufCodecs.FLOAT.encode(buf, data.damageAbsorbed());
                ByteBufCodecs.VAR_INT.encode(buf, data.repairCount());
                writeStringSet(buf, data.visitedDimensions());
                writeMilestones(buf, data.milestones());
                writeResourceLocationSet(buf, data.unlockedTraits());
                writeResourceLocationSet(buf, data.unlockedTitles());
                OPTIONAL_RESOURCE_LOCATION_STREAM_CODEC.encode(buf, data.activeTitle());
                OPTIONAL_STRING_STREAM_CODEC.encode(buf, data.masterMotto());
                OPTIONAL_RESOURCE_LOCATION_STREAM_CODEC.encode(buf, data.bossFrame());
                ByteBufCodecs.BOOL.encode(buf, data.redeemed());
                ByteBufCodecs.BOOL.encode(buf, data.broken());
            },
            buf -> new ItemChronicleData(
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.VAR_LONG.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    readStringSet(buf),
                    readMilestones(buf),
                    readResourceLocationSet(buf),
                    readResourceLocationSet(buf),
                    OPTIONAL_RESOURCE_LOCATION_STREAM_CODEC.decode(buf),
                    OPTIONAL_STRING_STREAM_CODEC.decode(buf),
                    OPTIONAL_RESOURCE_LOCATION_STREAM_CODEC.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf)
            )
    );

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

    public int computeLegacyScore() {
        return totalKills * 5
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

    private static void writeStringSet(ByteBuf buf, Set<String> values) {
        ByteBufCodecs.VAR_INT.encode(buf, values.size());
        for (String value : values) {
            ByteBufCodecs.STRING_UTF8.encode(buf, value);
        }
    }

    private static Set<String> readStringSet(ByteBuf buf) {
        int size = ByteBufCodecs.VAR_INT.decode(buf);
        Set<String> result = new LinkedHashSet<>(size);
        for (int i = 0; i < size; i++) {
            result.add(ByteBufCodecs.STRING_UTF8.decode(buf));
        }
        return result;
    }

    private static void writeMilestones(ByteBuf buf, List<ChronicleEvent> events) {
        ByteBufCodecs.VAR_INT.encode(buf, events.size());
        for (ChronicleEvent event : events) {
            ChronicleEvent.STREAM_CODEC.encode(buf, event);
        }
    }

    private static List<ChronicleEvent> readMilestones(ByteBuf buf) {
        int size = ByteBufCodecs.VAR_INT.decode(buf);
        List<ChronicleEvent> result = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            result.add(ChronicleEvent.STREAM_CODEC.decode(buf));
        }
        return result;
    }

    private static void writeResourceLocationSet(ByteBuf buf, Set<ResourceLocation> values) {
        ByteBufCodecs.VAR_INT.encode(buf, values.size());
        for (ResourceLocation value : values) {
            ResourceLocation.STREAM_CODEC.encode(buf, value);
        }
    }

    private static Set<ResourceLocation> readResourceLocationSet(ByteBuf buf) {
        int size = ByteBufCodecs.VAR_INT.decode(buf);
        Set<ResourceLocation> result = new LinkedHashSet<>(size);
        for (int i = 0; i < size; i++) {
            result.add(ResourceLocation.STREAM_CODEC.decode(buf));
        }
        return result;
    }
}
