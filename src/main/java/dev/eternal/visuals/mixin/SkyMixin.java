package dev.eternal.visuals.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.eternal.visuals.Modules;
import dev.eternal.visuals.Sky;

@Mixin(SkyRendering.class)
public class SkyMixin {
	@Inject(method = "updateRenderState", at = @At("TAIL"))
	private void eternal$sky(ClientWorld world, float tickProgress, Camera camera, SkyRenderState state, CallbackInfo ci) {
		if (Sky.fogActive()) {
			// Sonne, Mond und Sterne sollen nicht durch den Nebel leuchten
			state.skyColor = 0xFF000000 | Sky.mistColor();
			state.sunriseAndSunsetColor = 0;
			state.starBrightness = 0f;
			state.rainGradient = 1f;
			return;
		}
		if (!Modules.SKYCOLOR.enabled) return;
		state.skyColor = 0xFF000000 | Sky.color();
		state.sunriseAndSunsetColor = 0;
		state.starBrightness = Math.max(state.starBrightness, 0.6f);
	}
}
