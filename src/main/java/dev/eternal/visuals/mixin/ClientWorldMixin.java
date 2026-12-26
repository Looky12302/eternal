package dev.eternal.visuals.mixin;

import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.eternal.visuals.EternalVisuals;
import dev.eternal.visuals.Modules;

/** Verhindert, dass Zeit-Pakete vom Server den Time Changer kurz überschreiben. */
@Mixin(ClientWorld.class)
public class ClientWorldMixin {
	@Inject(method = "getBrightness", at = @At("HEAD"), cancellable = true)
	private void eternal$noShade(Direction direction, boolean shaded, CallbackInfoReturnable<Float> cir) {
		if (Modules.NOSHADE.enabled) cir.setReturnValue(1f);
	}

	@ModifyVariable(method = "setTime", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private long eternal$time(long timeOfDay) {
		return Modules.TIME.enabled ? EternalVisuals.chosenTime() : timeOfDay;
	}
}
