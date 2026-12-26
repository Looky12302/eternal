package dev.eternal.visuals.mixin;

import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.eternal.visuals.Modules;

@Mixin(InGameOverlayRenderer.class)
public class OverlayMixin {
	@Inject(method = "renderFireOverlay", at = @At("HEAD"))
	private static void eternal$lowerFire(MatrixStack matrices, VertexConsumerProvider consumers, Sprite sprite, CallbackInfo ci) {
		matrices.push();
		if (Modules.LOWFIRE.enabled) matrices.translate(0f, Modules.LOWFIRE.option == 0 ? -0.2f : -0.35f, 0f);
	}

	@Inject(method = "renderFireOverlay", at = @At("RETURN"))
	private static void eternal$restore(MatrixStack matrices, VertexConsumerProvider consumers, Sprite sprite, CallbackInfo ci) {
		matrices.pop();
	}
}
