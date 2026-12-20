package com.totemonly.mixin;

import com.totemonly.TotemOnly;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow protected abstract void setPos(double x, double y, double z);
	@Shadow protected abstract void setRotation(float yaw, float pitch);

	@Inject(method = "update", at = @At("TAIL"))
	private void totemonly$freecam(World area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci) {
		if (!TotemOnly.freecam) return;
		double x = MathHelper.lerp((double) tickDelta, TotemOnly.pfx, TotemOnly.fx);
		double y = MathHelper.lerp((double) tickDelta, TotemOnly.pfy, TotemOnly.fy);
		double z = MathHelper.lerp((double) tickDelta, TotemOnly.pfz, TotemOnly.fz);
		this.setRotation(TotemOnly.fyaw, TotemOnly.fpitch);
		this.setPos(x, y, z);
	}

	@Inject(method = "isThirdPerson", at = @At("HEAD"), cancellable = true)
	private void totemonly$showBody(CallbackInfoReturnable<Boolean> cir) {
		if (TotemOnly.freecam) cir.setReturnValue(true);
	}
}
