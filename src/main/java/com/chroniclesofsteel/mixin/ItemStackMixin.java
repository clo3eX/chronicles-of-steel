package com.chroniclesofsteel.mixin;

import com.chroniclesofsteel.trait.BrokenRelicService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Inject(
            method = "hurt(ILnet/minecraft/util/RandomSource;Lnet/minecraft/server/level/ServerPlayer;)Z",
            at = @At("RETURN"),
            cancellable = true
    )
    private void chroniclesOfSteel$preserveBrokenRelic(
            int damage,
            RandomSource random,
            @Nullable ServerPlayer player,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (cir.getReturnValueZ()) {
            ItemStack self = (ItemStack) (Object) this;
            if (BrokenRelicService.tryProtectFromBreaking(self, player)) {
                cir.setReturnValue(false);
            }
        }
    }
}
