package com.totemonly.mixin;

import com.totemonly.TotemOnly;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
	@Inject(method = "render", at = @At("TAIL"))
	private void totemonly$infoHud(DrawContext ctx, RenderTickCounter tickCounter, CallbackInfo ci) {
		MinecraftClient mc = MinecraftClient.getInstance();
		List<String> lines = TotemOnly.infoHudLines(mc);
		if (lines.isEmpty()) return;

		int x = 6, y = 6;
		int lineH = 10;
		int maxW = 0;
		for (String s : lines) maxW = Math.max(maxW, mc.textRenderer.getWidth(s));

		ctx.fill(x - 3, y - 3, x + maxW + 3, y + lines.size() * lineH + 1, 0xA0000000);
		for (int i = 0; i < lines.size(); i++) {
			ctx.drawText(mc.textRenderer, lines.get(i), x, y + i * lineH, 0xD9B8FF, true);
		}
	}
}
