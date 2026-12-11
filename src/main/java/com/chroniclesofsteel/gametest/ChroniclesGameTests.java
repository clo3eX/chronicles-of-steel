package com.chroniclesofsteel.gametest;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.block.ArmoryStandBlockEntity;
import com.chroniclesofsteel.block.ChroniclerPedestalBlockEntity;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.MasterSmithSavedData;
import com.chroniclesofsteel.data.ModDataComponents;
import com.chroniclesofsteel.registry.ModBlocks;
import com.chroniclesofsteel.registry.ModItems;
import com.chroniclesofsteel.ritual.MasterMarkService;
import com.chroniclesofsteel.ritual.RedemptionRitualService;
import com.chroniclesofsteel.ritual.TomeExportService;
import com.chroniclesofsteel.trait.AwakenedTrait;
import com.chroniclesofsteel.trait.BrokenRelicService;
import com.chroniclesofsteel.trait.TraitEffectsHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChroniclesOfSteel.MOD_ID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = ChroniclesOfSteel.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ChroniclesGameTests {
    private ChroniclesGameTests() {
    }

    @SubscribeEvent
    public static void onRegisterGameTests(RegisterGameTestsEvent event) {
        event.register(ChroniclesGameTests.class);
    }

    @GameTest(template = "empty")
    public static void armoryStandForgedUnityTest(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.ARMORY_STAND.get());
        ArmoryStandBlockEntity armory = helper.getBlockEntity(pos);

        ItemChronicleData armorData = ItemChronicleData.create("MasterForge", 10L, "minecraft:overworld")
                .withUnlockedTrait(AwakenedTrait.BATTLE_HARDENED.getId());
        Item[] armorPieces = {
                Items.DIAMOND_HELMET,
                Items.DIAMOND_CHESTPLATE,
                Items.DIAMOND_LEGGINGS,
                Items.DIAMOND_BOOTS
        };
        for (Item armorItem : armorPieces) {
            ItemStack piece = new ItemStack(armorItem);
            piece.set(ModDataComponents.CHRONICLE.get(), armorData);
            helper.assertTrue(armory.placeItem(piece), "Failed to place armor piece on armory stand");
        }

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(
                ModDataComponents.CHRONICLE.get(),
                ItemChronicleData.create("MasterForge", 10L, "minecraft:overworld")
                        .withUnlockedTrait(AwakenedTrait.RADIANCE_OF_THE_WARDEN.getId())
        );
        helper.assertTrue(armory.placeItem(sword), "Failed to place sword on armory stand");

        helper.assertTrue(armory.hasForgedUnity(), "Expected forged unity to be active");
        helper.assertTrue(
                "MasterForge".equals(armory.getUnityMasterName().orElse("")),
                "Expected unity master name MasterForge"
        );
        helper.assertTrue(armory.computeTotalLegacyScore() > 0, "Expected positive total legacy score");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void smithingStampMottoTest(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.CHRONICLER_PEDESTAL.get());
        ChroniclerPedestalBlockEntity pedestal = helper.getBlockEntity(pos);

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(
                ModDataComponents.CHRONICLE.get(),
                ItemChronicleData.create(player.getGameProfile().getName(), 1L, "minecraft:overworld")
        );
        pedestal.setDisplayedItem(sword);

        MasterSmithSavedData.get(helper.getLevel()).grantMasterStatusForTest(player.getUUID());

        ItemStack stamp = new ItemStack(ModItems.SMITHING_STAMP.get());
        stamp.set(DataComponents.CUSTOM_NAME, Component.literal("Forged in Nether Flame"));

        boolean applied = MasterMarkService.applyStamp(
                helper.getLevel(),
                helper.absolutePos(pos),
                player,
                stamp,
                pedestal.getDisplayedItem(),
                pedestal::setDisplayedItem
        );
        helper.assertTrue(applied, "Expected smithing stamp to apply");

        ItemChronicleData updated = pedestal.getDisplayedItem().get(ModDataComponents.CHRONICLE.get());
        helper.assertTrue(updated != null, "Expected chronicle data after stamping");
        helper.assertTrue(
                "Forged in Nether Flame".equals(updated.masterMotto().orElse("")),
                "Expected master motto to match stamped name"
        );
        boolean hasStampedMilestone = updated.milestones().stream()
                .anyMatch(event -> "chronicle.event.master_stamped".equals(event.translationKey()));
        helper.assertTrue(hasStampedMilestone, "Expected master_stamped milestone");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chroniclerTomeExportTest(GameTestHelper helper) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        ItemChronicleData data = ItemChronicleData.create("Chronicler", 5L, "minecraft:overworld")
                .withKill(true, false)
                .withUnlockedTrait(AwakenedTrait.RADIANCE_OF_THE_WARDEN.getId());
        sword.set(ModDataComponents.CHRONICLE.get(), data);

        ItemStack book = TomeExportService.exportItemToBook(sword, "Chronicler");
        helper.assertTrue(book.is(Items.WRITTEN_BOOK), "Expected exported tome to be a written book");

        WrittenBookContent content = book.get(DataComponents.WRITTEN_BOOK_CONTENT);
        helper.assertTrue(content != null, "Expected WRITTEN_BOOK_CONTENT component");
        helper.assertTrue("Chronicler".equals(content.author()), "Expected book author Chronicler");
        helper.assertTrue(content.pages().size() >= 2, "Expected at least 2 pages in exported tome");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void redemptionRitualTest(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.CHRONICLER_PEDESTAL.get());
        ChroniclerPedestalBlockEntity pedestal = helper.getBlockEntity(pos);

        ItemChronicleData data = ItemChronicleData.create("Redeemer", 5L, "minecraft:overworld");
        for (int i = 0; i < 35; i++) {
            data = data.withKill(false, false, true);
        }
        data = data.withUnlockedTrait(AwakenedTrait.BLOODLUST.getId())
                .withUnlockedTrait(AwakenedTrait.RADIANCE_OF_THE_WARDEN.getId());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(ModDataComponents.CHRONICLE.get(), data);
        pedestal.setDisplayedItem(sword);

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.experienceLevel = 20;

        ItemStack mainHand = new ItemStack(Items.ENCHANTED_GOLDEN_APPLE);
        ItemStack offHand = ItemStack.EMPTY;

        boolean redeemed = RedemptionRitualService.performRedemption(
                helper.getLevel(),
                helper.absolutePos(pos),
                player,
                mainHand,
                offHand,
                pedestal.getDisplayedItem(),
                pedestal::setDisplayedItem
        );
        helper.assertTrue(redeemed, "Expected redemption ritual to succeed");

        ItemChronicleData updated = pedestal.getDisplayedItem().get(ModDataComponents.CHRONICLE.get());
        helper.assertTrue(updated != null, "Expected chronicle data after redemption");
        helper.assertFalse(updated.hasTrait(AwakenedTrait.BLOODLUST.getId()), "Expected BLOODLUST trait to be purged");
        helper.assertTrue(
                updated.hasTrait(AwakenedTrait.RADIANCE_OF_THE_WARDEN.getId()),
                "Expected RADIANCE_OF_THE_WARDEN trait to remain"
        );
        helper.assertTrue(updated.passiveOrNeutralKills() == 0, "Expected passiveOrNeutralKills reset to 0");
        helper.assertTrue(updated.redeemed(), "Expected redeemed flag to be true");
        boolean hasRedemptionMilestone = updated.milestones().stream()
                .anyMatch(event -> "chronicle.event.redemption".equals(event.translationKey()));
        helper.assertTrue(hasRedemptionMilestone, "Expected redemption milestone");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void brokenRelicSavesAndRestores(GameTestHelper helper) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(sword.getMaxDamage() - 1);
        ItemChronicleData data = ItemChronicleData.create("TestSmith", 1L, "minecraft:overworld")
                .withUnlockedTrait(AwakenedTrait.RADIANCE_OF_THE_WARDEN.getId());
        sword.set(ModDataComponents.CHRONICLE.get(), data);

        sword.hurtAndBreak(5, helper.getLevel(), null, item -> {});

        helper.assertFalse(sword.isEmpty(), "Expected awakened relic to survive lethal durability loss");
        helper.assertTrue(BrokenRelicService.isBroken(sword), "Expected relic to enter broken state");
        helper.assertTrue(sword.getDamageValue() == sword.getMaxDamage() - 1, "Expected durability clamped to 1");
        helper.assertFalse(
                TraitEffectsHandler.hasTrait(sword, AwakenedTrait.RADIANCE_OF_THE_WARDEN),
                "Expected trait to be inactive while relic is broken"
        );

        sword.setDamageValue(0);
        boolean restored = BrokenRelicService.restoreIfRepaired(sword, null, helper.getLevel());
        helper.assertTrue(restored, "Expected broken relic to restore when repaired");
        helper.assertFalse(BrokenRelicService.isBroken(sword), "Expected broken flag cleared after repair");
        helper.assertTrue(
                TraitEffectsHandler.hasTrait(sword, AwakenedTrait.RADIANCE_OF_THE_WARDEN),
                "Expected trait to reactivate after repair"
        );
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shortFormCodecDecodingTest(GameTestHelper helper) {
        CompoundTag minimal = new CompoundTag();
        minimal.putString("creator_name", "clo3eX");
        ListTag traits = new ListTag();
        traits.add(StringTag.valueOf("chronicles_of_steel:bloodlust"));
        minimal.put("unlocked_traits", traits);

        ItemChronicleData parsedMinimal = ItemChronicleData.CODEC.parse(NbtOps.INSTANCE, minimal)
                .getOrThrow(msg -> new AssertionError("Failed to decode minimal ItemChronicleData: " + msg));
        helper.assertTrue("clo3eX".equals(parsedMinimal.creatorName()), "Expected creatorName clo3eX");
        helper.assertTrue(parsedMinimal.createdDay() == 0L, "Expected default createdDay 0");
        helper.assertTrue(parsedMinimal.hasTrait(AwakenedTrait.BLOODLUST.getId()), "Expected BLOODLUST trait");
        helper.assertTrue(parsedMinimal.activeTitle().isEmpty(), "Expected empty activeTitle");
        helper.assertTrue(parsedMinimal.bossFrame().isEmpty(), "Expected empty bossFrame");

        CompoundTag emptyOptional = new CompoundTag();
        emptyOptional.put("unlocked_traits", traits.copy());
        emptyOptional.putString("active_title", "");
        emptyOptional.putString("boss_frame", "");

        ItemChronicleData parsedEmpty = ItemChronicleData.CODEC.parse(NbtOps.INSTANCE, emptyOptional)
                .getOrThrow(msg -> new AssertionError("Failed to decode empty optional fields: " + msg));
        helper.assertTrue("Unknown".equals(parsedEmpty.creatorName()), "Expected default creatorName Unknown");
        helper.assertTrue(parsedEmpty.activeTitle().isEmpty(), "Expected blank active_title to normalize to empty");
        helper.assertTrue(parsedEmpty.bossFrame().isEmpty(), "Expected blank boss_frame to normalize to empty");
        helper.succeed();
    }
}
