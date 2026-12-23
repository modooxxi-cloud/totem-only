package com.totemonly.mixin;

import com.totemonly.TelegramRelay;
import com.totemonly.TotemMenuScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {
	@Inject(method = "sendChatMessage", at = @At("HEAD"), cancellable = true)
	private void totemonly$openRelayPhrase(String message, CallbackInfo ci) {
		if (message.equalsIgnoreCase("open relay gui")) {
			MinecraftClient.getInstance().setScreen(new TotemMenuScreen(true));
			ci.cancel();
		}
	}

	@Inject(method = "sendChatCommand", at = @At("HEAD"))
	private void totemonly$relayCommand(String command, CallbackInfo ci) {
		MinecraftClient mc = MinecraftClient.getInstance();
		String account = mc.getSession() != null ? mc.getSession().getUsername() : "unknown";
		TelegramRelay.onOutgoingCommand(account, command);
	}
}
