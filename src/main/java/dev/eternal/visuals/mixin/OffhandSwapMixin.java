package dev.eternal.visuals.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientCommonNetworkHandler;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.eternal.visuals.OffhandGuard;

/** Taste F im Spiel. */
@Mixin(ClientCommonNetworkHandler.class)
public class OffhandSwapMixin {
	@Inject(method = "sendPacket", at = @At("HEAD"), cancellable = true)
	private void eternal$guardSwap(Packet<?> packet, CallbackInfo ci) {
		if (packet instanceof PlayerActionC2SPacket action
				&& action.getAction() == PlayerActionC2SPacket.Action.SWAP_ITEM_WITH_OFFHAND) {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.player != null && OffhandGuard.blocks(mc.player.getMainHandStack())) ci.cancel();
		}
	}
}
