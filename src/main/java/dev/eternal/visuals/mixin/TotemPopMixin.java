package dev.eternal.visuals.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.eternal.visuals.Pvp;

@Mixin(ClientPlayNetworkHandler.class)
public class TotemPopMixin {
	// TAIL: läuft sicher im Spiel-Thread
	@Inject(method = "onEntityStatus", at = @At("TAIL"))
	private void eternal$pop(EntityStatusS2CPacket packet, CallbackInfo ci) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || packet.getStatus() != EntityStatuses.USE_TOTEM_OF_UNDYING) return;
		Entity entity = packet.getEntity(mc.world);
		if (!(entity instanceof PlayerEntity)) return;
		if (entity == mc.player) Pvp.ownPop();
		else Pvp.pop(entity.getName().getString());
	}
}
