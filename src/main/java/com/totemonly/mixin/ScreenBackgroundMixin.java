package com.totemonly.mixin;

import com.totemonly.GalaxyBg;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenBackgroundMixin {
	@Shadow protected int width;
	@Shadow protected int height;
	@Shadow protected TextRenderer textRenderer;

	@Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
	private void totemonly$galaxyBg(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		Object self = this;
		if (self instanceof TitleScreen || self instanceof GameMenuScreen) {
			GalaxyBg.render(ctx, this.width, this.height);
			GalaxyBg.credit(ctx, this.textRenderer, this.width);
			ci.cancel();
		} else if (self instanceof HandledScreen<?>) {
			// Any inventory-type screen: same theme, cheap draw to avoid lag
			// since these open constantly during normal play.
			GalaxyBg.render(ctx, this.width, this.height, true);
			ci.cancel();
		}
	}
}
