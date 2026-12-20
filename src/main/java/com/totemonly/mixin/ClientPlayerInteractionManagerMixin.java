package com.totemonly.mixin;

import com.totemonly.TotemOnly;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.SwordItem;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class ClientPlayerInteractionManagerMixin {
	@Inject(method = "clickSlot", at = @At("HEAD"), cancellable = true)
	private void totemonly$noDrop(int syncId, int slotId, int button, SlotActionType actionType, PlayerEntity player, CallbackInfo ci) {
		if (!TotemOnly.noDrop) return;
		if (!(MinecraftClient.getInstance().currentScreen instanceof HandledScreen<?>)) return;
		if (actionType == SlotActionType.THROW || slotId == ScreenHandler.EMPTY_SPACE_SLOT_INDEX) {
			ci.cancel();
		}
	}

	@Inject(method = "attackEntity", at = @At("HEAD"))
	private void totemonly$wTapOnHit(PlayerEntity player, Entity target, CallbackInfo ci) {
		if (player.getMainHandStack().getItem() instanceof SwordItem) {
			TotemOnly.onSwordHit();
		}
	}
}
