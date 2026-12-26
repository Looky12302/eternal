package dev.eternal.visuals.mixin;

import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.eternal.visuals.EternalVisuals;

@Mixin(Mouse.class)
public class MouseMixin {
	@Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
	private void eternal$zoomScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
		if (vertical != 0 && EternalVisuals.isZooming()) {
			float factor = EternalVisuals.zoomFactor * (vertical > 0 ? 1.2f : 1f / 1.2f);
			EternalVisuals.zoomFactor = Math.max(1.5f, Math.min(30f, factor));
			ci.cancel();
		}
	}
}
