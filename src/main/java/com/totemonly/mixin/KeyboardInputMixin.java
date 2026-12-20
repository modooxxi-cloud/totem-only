package com.totemonly.mixin;

import com.totemonly.TotemOnly;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin {
	@Inject(method = "tick", at = @At("HEAD"))
	private void totemonly$beforeTick(CallbackInfo ci) {
		TotemOnly.movementGate(MinecraftClient.getInstance());
	}
}
