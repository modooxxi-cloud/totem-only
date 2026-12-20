package com.totemonly.mixin;

import com.totemonly.TotemOnly;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {
	@Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
	private void totemonly$freecamLook(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
		if (TotemOnly.freecam && (Object) this instanceof ClientPlayerEntity) {
			TotemOnly.fyaw += (float) cursorDeltaX * 0.15f;
			TotemOnly.fpitch = MathHelper.clamp(TotemOnly.fpitch + (float) cursorDeltaY * 0.15f, -90f, 90f);
			ci.cancel();
		}
	}
}
