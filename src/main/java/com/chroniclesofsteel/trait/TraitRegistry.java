package com.chroniclesofsteel.trait;

import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.ModDataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TraitRegistry {
    private static final Map<ResourceLocation, AwakenedTrait> BY_ID = new HashMap<>();

    static {
        for (AwakenedTrait trait : AwakenedTrait.values()) {
            BY_ID.put(trait.getId(), trait);
        }
    }

    private TraitRegistry() {
    }

    public static AwakenedTrait byId(ResourceLocation id) {
        return BY_ID.get(id);
    }

    public static List<AwakenedTrait> getApplicableTraits(ItemStack stack) {
        ItemChronicleData data = stack.get(ModDataComponents.CHRONICLE.get());
        List<AwakenedTrait> result = new ArrayList<>();
        for (AwakenedTrait trait : AwakenedTrait.values()) {
            boolean alreadyUnlocked = data != null && data.hasTrait(trait.getId());
            if (alreadyUnlocked || (trait.isEnabled() && trait.isApplicableTo(stack))) {
                result.add(trait);
            }
        }
        return result;
    }
}
