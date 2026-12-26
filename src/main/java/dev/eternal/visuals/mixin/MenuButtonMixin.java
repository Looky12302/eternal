package dev.eternal.visuals.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.eternal.visuals.EternalTitle;

/** Glas-Knöpfe in den Menüs ausserhalb einer Welt. */
@Mixin(PressableWidget.class)
public class MenuButtonMixin {
	@Inject(method = "drawButton", at = @At("HEAD"), cancellable = true)
	private void eternal$glass(DrawContext ctx, CallbackInfo ci) {
		if (MinecraftClient.getInstance().world != null || !EternalTitle.styled()) return;
		ClickableWidget button = (ClickableWidget) (Object) this;
		EternalTitle.button(ctx, button.getX(), button.getY(), button.getWidth(), button.getHeight(),
				button.active && button.isSelected(), button.active);
		ci.cancel();
	}
}
