package com.totemonly.mixin;

import com.totemonly.TotemOnly;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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

		// ---- corner info readout (coords/fps/health/etc, toggled in Extras) ----
		List<String> lines = TotemOnly.infoHudLines(mc);
		if (!lines.isEmpty()) {
			int x = 6, y = 6;
			int lineH = 10;
			int maxW = 0;
			for (String s : lines) maxW = Math.max(maxW, mc.textRenderer.getWidth(s));
			ctx.fill(x - 3, y - 3, x + maxW + 3, y + lines.size() * lineH + 1, 0xA0000000);
			for (int i = 0; i < lines.size(); i++) {
				ctx.drawText(mc.textRenderer, lines.get(i), x, y + i * lineH, 0xD9B8FF, true);
			}
		}

		// ---- top-center bar: CPS | Totem count | FPS (always on) ----
		if (mc.player == null) return;
		int screenW = ctx.getScaledWindowWidth();
		int cx = screenW / 2;
		float scale = 1.8f;

		var m = ctx.getMatrices();

		String cps = String.valueOf(TotemOnly.getCps());
		String fps = String.valueOf(mc.getCurrentFps());
		String count = String.valueOf(TotemOnly.getTotemCount(mc));

		int countW = (int) (mc.textRenderer.getWidth(count) * scale);
		int iconGap = 20;
		int halfCenter = countW / 2 + iconGap / 2;

		// totem icon + count, centered
		m.pushMatrix();
		m.translate(cx - halfCenter - 18, 8);
		ctx.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), 0, 0);
		m.popMatrix();

		drawBig(ctx, m, count, cx, 8, scale, 0xFFFFFF);

		// CPS to the left, FPS to the right
		drawBig(ctx, m, "CPS " + cps, cx - halfCenter - 70, 12, 1.1f, 0xD9B8FF);
		drawBig(ctx, m, "FPS " + fps, cx + halfCenter + 2, 12, 1.1f, 0xD9B8FF);
	}

	private void drawBig(DrawContext ctx, net.minecraft.client.util.math.MatrixStack m, String text, int centerX, int y, float scale, int color) {
		MinecraftClient mc = MinecraftClient.getInstance();
		int w = mc.textRenderer.getWidth(text);
		m.pushMatrix();
		m.translate(centerX - (w * scale) / 2f, y);
		m.scale(scale, scale);
		ctx.drawText(mc.textRenderer, text, 0, 0, color, true);
		m.popMatrix();
	}
}
