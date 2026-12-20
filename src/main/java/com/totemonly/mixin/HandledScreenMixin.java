package com.totemonly.mixin;

import com.totemonly.TotemOnly;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin {
	@Shadow protected Slot focusedSlot;

	@Inject(method = "handleHotbarKeyPressed", at = @At("HEAD"), cancellable = true)
	private void totemonly$onlyTotem(KeyInput input, CallbackInfoReturnable<Boolean> cir) {
		if (!TotemOnly.enabled) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!mc.options.swapHandsKey.matchesKey(input)) return;

		if (focusedSlot == null || !focusedSlot.getStack().isOf(Items.TOTEM_OF_UNDYING)) {
			cir.setReturnValue(true); // consume F, do nothing
		}
	}
}
