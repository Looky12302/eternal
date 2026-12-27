package dev.eternal.visuals.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.eternal.visuals.FreeView;

@Mixin(Entity.class)
public class FreeViewMouseMixin {
	@Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
	private void eternal$turn(double dx, double dy, CallbackInfo ci) {
		if (FreeView.active() && (Object) this == MinecraftClient.getInstance().player) {
			FreeView.turn(dx, dy);
			ci.cancel();
		}
	}
}
