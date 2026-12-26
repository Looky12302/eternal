package dev.eternal.visuals.mixin;

import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import dev.eternal.visuals.EternalVisuals;
import dev.eternal.visuals.Modules;

/** Verhindert, dass Zeit-Pakete vom Server den Time Changer kurz überschreiben. */
@Mixin(ClientWorld.class)
public class ClientWorldMixin {
	@ModifyVariable(method = "setTime", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private long eternal$time(long timeOfDay) {
		return Modules.TIME.enabled ? EternalVisuals.chosenTime() : timeOfDay;
	}
}
