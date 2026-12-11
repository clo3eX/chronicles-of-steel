package com.chroniclesofsteel.data;

import com.chroniclesofsteel.ChroniclesOfSteel;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TridentItem;
import net.neoforged.neoforge.common.Tags;

public final class ChronicleEligibility {
    public static final TagKey<Item> CHRONICLE_ELIGIBLE_TAG = TagKey.create(
            Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "chronicle_eligible")
    );

    private ChronicleEligibility() {
    }

    public static boolean isEligible(ItemStack stack) {
        if (stack.isEmpty() || stack.getMaxStackSize() > 1) {
            return false;
        }
        if (stack.has(ModDataComponents.CHRONICLE.get()) || stack.is(CHRONICLE_ELIGIBLE_TAG)) {
            return true;
        }
        Item item = stack.getItem();
        return item instanceof TieredItem
                || item instanceof ArmorItem
                || item instanceof ProjectileWeaponItem
                || item instanceof ShieldItem
                || item instanceof TridentItem
                || item instanceof MaceItem
                || item instanceof ShearsItem
                || item instanceof FishingRodItem
                || item instanceof FlintAndSteelItem
                || stack.is(Tags.Items.TOOLS)
                || stack.is(Tags.Items.ARMORS)
                || stack.is(Tags.Items.MELEE_WEAPON_TOOLS)
                || stack.is(Tags.Items.RANGED_WEAPON_TOOLS)
                || stack.is(Tags.Items.MINING_TOOL_TOOLS)
                || stack.is(Tags.Items.TOOLS_SHIELD);
    }

    public static boolean isWeapon(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item instanceof SwordItem
                || item instanceof AxeItem
                || item instanceof TridentItem
                || item instanceof MaceItem
                || item instanceof ProjectileWeaponItem
                || stack.is(ItemTags.WEAPON_ENCHANTABLE)
                || stack.is(Tags.Items.MELEE_WEAPON_TOOLS)
                || stack.is(Tags.Items.RANGED_WEAPON_TOOLS);
    }

    public static boolean isMiningTool(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.getItem() instanceof DiggerItem
                || stack.is(ItemTags.MINING_ENCHANTABLE)
                || stack.is(Tags.Items.MINING_TOOL_TOOLS);
    }

    public static boolean isArmor(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.getItem() instanceof ArmorItem
                || stack.is(Tags.Items.ARMORS)
                || stack.is(ItemTags.ARMOR_ENCHANTABLE);
    }

    public static boolean isShield(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.getItem() instanceof ShieldItem || stack.is(Tags.Items.TOOLS_SHIELD);
    }
}
