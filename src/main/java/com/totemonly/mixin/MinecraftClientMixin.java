package com.totemonly.mixin;

import com.totemonly.TotemMenuScreen;
import com.totemonly.TotemOnly;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
	@Inject(method = "tick", at = @At("HEAD"))
	private void totemonly$tick(CallbackInfo ci) {
		MinecraftClient mc = MinecraftClient.getInstance();

		TotemOnly.freecamTick(mc);
		TotemOnly.autoTotemTick(mc);
		TotemOnly.extrasTick(mc);
		TotemOnly.clickTick(mc);

		boolean down = mc.player != null
			&& mc.currentScreen == null
			&& GLFW.glfwGetKey(mc.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
		if (down && !TotemOnly.keyWasDown) {
			mc.setScreen(new TotemMenuScreen());
		}
		TotemOnly.keyWasDown = down;
	}
}
