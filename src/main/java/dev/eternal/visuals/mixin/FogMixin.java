package dev.eternal.visuals.mixin;

import java.nio.ByteBuffer;

import net.minecraft.client.render.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.eternal.visuals.Modules;
import dev.eternal.visuals.Sky;

@Mixin(FogRenderer.class)
public class FogMixin {
	private static final String WRITE = "applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V";

	@Inject(method = "getFogColor", at = @At("RETURN"))
	private void eternal$color(CallbackInfoReturnable<Vector4f> cir) {
		Vector4f fog = cir.getReturnValue();
		if (Sky.distanceFog()) {
			int mist = Sky.mistColor();
			fog.x = ((mist >> 16) & 255) / 255f;
			fog.y = ((mist >> 8) & 255) / 255f;
			fog.z = (mist & 255) / 255f;
			return;
		}
		if (!Modules.SKYCOLOR.enabled || Sky.inFluid()) return;
		int c = Sky.color();
		// Etwas heller als der Himmel, damit der Horizont neblig wirkt
		fog.x = Math.min(1f, ((c >> 16) & 255) / 255f * 1.25f);
		fog.y = Math.min(1f, ((c >> 8) & 255) / 255f * 1.25f);
		fog.z = Math.min(1f, (c & 255) / 255f * 1.25f);
	}

	// Reihenfolge der Werte: Nebel-Start (0), Nebel-Ende (1)
	@ModifyVariable(method = WRITE, at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float eternal$start(float start, ByteBuffer buffer) {
		return Sky.distanceFog() ? Math.min(start, Sky.fogStart()) : start;
	}

	@ModifyVariable(method = WRITE, at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private float eternal$end(float end, ByteBuffer buffer) {
		return Sky.distanceFog() ? Math.min(end, Sky.fogEnd()) : end;
	}

	// Auch Himmel (4) und Wolken (5) verschwinden im Nebel
	@ModifyVariable(method = WRITE, at = @At("HEAD"), argsOnly = true, ordinal = 4)
	private float eternal$skyEnd(float end, ByteBuffer buffer) {
		return Sky.skyHidden() ? Math.min(end, Sky.fogEnd()) : end;
	}

	@ModifyVariable(method = WRITE, at = @At("HEAD"), argsOnly = true, ordinal = 5)
	private float eternal$cloudEnd(float end, ByteBuffer buffer) {
		return Sky.skyHidden() ? Math.min(end, Sky.fogEnd() * 1.5f) : end;
	}
}
