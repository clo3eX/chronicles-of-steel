package com.chroniclesofsteel.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

public final class ClientScreenOpener {
    private ClientScreenOpener() {
    }

    public static void openPedestalChronicle(ItemStack stack, BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.45f, 1.15f);
        }
        mc.setScreen(new ChronicleScreen(stack, null, ChronicleScreen.TitleTarget.pedestal(pos)));
    }

    public static void openArmoryScreen(BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.45f, 1.15f);
        }
        mc.setScreen(new ArmoryScreen(pos));
    }
}
