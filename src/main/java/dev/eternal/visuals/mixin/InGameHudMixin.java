package dev.eternal.visuals.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.eternal.visuals.Modules;

@Mixin(InGameHud.class)
public class InGameHudMixin {
	@Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
	private void eternal$crosshair(DrawContext ctx, RenderTickCounter counter, CallbackInfo ci) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!Modules.CROSSHAIR.enabled || !mc.options.getPerspective().isFirstPerson()
				|| mc.getDebugHud().shouldShowDebugHud()) return;
		ci.cancel();
		int x = ctx.getScaledWindowWidth() / 2, y = ctx.getScaledWindowHeight() / 2;
		int color = Modules.accent();
		int style = Modules.CROSSHAIR.option;
		if (style != 1) {
			ctx.fill(x - 5, y, x - 1, y + 1, color);
			ctx.fill(x + 2, y, x + 6, y + 1, color);
			ctx.fill(x, y - 5, x + 1, y - 1, color);
			ctx.fill(x, y + 2, x + 1, y + 6, color);
		}
		if (style != 0) ctx.fill(x, y, x + 1, y + 1, color);
	}
}
