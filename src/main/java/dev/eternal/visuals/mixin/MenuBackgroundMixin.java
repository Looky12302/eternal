package dev.eternal.visuals.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.eternal.visuals.EternalTitle;

/** Serverliste, Weltauswahl und Optionen bekommen den Hintergrund des Startbildschirms. */
@Mixin(Screen.class)
public class MenuBackgroundMixin {
	@Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
	private void eternal$background(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (MinecraftClient.getInstance().world == null && EternalTitle.styled()) {
			Screen screen = (Screen) (Object) this;
			EternalTitle.background(ctx, screen.width, screen.height);
			ci.cancel();
		}
	}
}
