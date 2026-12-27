package dev.eternal.visuals.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.eternal.visuals.FreeView;

/** Eigene Blickrichtung für Free Look und Free Cam, eigene Position nur für die Free Cam. */
@Mixin(Camera.class)
public abstract class FreeViewCameraMixin {
	@Shadow
	protected abstract void setPos(Vec3d pos);

	@ModifyVariable(method = "setRotation", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float eternal$yaw(float yaw) {
		return FreeView.active() ? FreeView.yaw() : yaw;
	}

	@ModifyVariable(method = "setRotation", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private float eternal$pitch(float pitch) {
		return FreeView.active() ? FreeView.pitch() : pitch;
	}

	@Inject(method = "update", at = @At("TAIL"))
	private void eternal$freecam(CallbackInfo ci) {
		if (FreeView.flying()) setPos(FreeView.move());
	}
}
