package com.totemonly.mixin;

import com.totemonly.GalaxyBg;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DeathScreen.class)
public abstract class DeathScreenMixin {
	@Shadow private ClientPlayerEntity decedent;

	@Inject(method = "render", at = @At("TAIL"))
	private void totemonly$deathCoords(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (decedent == null) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		String msg = String.format("died at: %.0f, %.0f, %.0f",
			decedent.getX(), decedent.getY(), decedent.getZ());
		int w = mc.textRenderer.getWidth(msg);
		int x = (mc.getWindow().getScaledWidth() - w) / 2;
		int y = mc.getWindow().getScaledHeight() - 24;
		ctx.drawText(mc.textRenderer, msg, x, y, GalaxyBg.col(0xD9B8FF, 1f), true);
	}
}
