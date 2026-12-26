package dev.eternal.visuals.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.eternal.visuals.Modules;

/** Swing Speed: nur die Animation deines Arms. Angriffs-Cooldown und Schaden bleiben gleich. */
@Mixin(LivingEntity.class)
public class SwingMixin {
	@Inject(method = "getHandSwingDuration", at = @At("RETURN"), cancellable = true)
	private void eternal$swingSpeed(CallbackInfoReturnable<Integer> cir) {
		if (Modules.SWING.enabled && (Object) this == MinecraftClient.getInstance().player) {
			cir.setReturnValue(Modules.SWING.option == 0 ? 10 : Modules.SWING.option == 1 ? 16 : 4);
		}
	}
}
