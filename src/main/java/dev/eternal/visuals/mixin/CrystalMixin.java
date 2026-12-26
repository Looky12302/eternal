package dev.eternal.visuals.mixin;

import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.eternal.visuals.Modules;

/**
 * Entfernt einen geschlagenen Crystal sofort bei dir, statt auf die Antwort des Servers zu warten.
 * Der Angriff wird ganz normal gesendet, es werden keine zusätzlichen Klicks erzeugt.
 */
@Mixin(ClientPlayerInteractionManager.class)
public class CrystalMixin {
	@Inject(method = "attackEntity", at = @At("RETURN"))
	private void eternal$removeCrystal(PlayerEntity player, Entity target, CallbackInfo ci) {
		// Mit Schwäche macht der Schlag eventuell keinen Schaden, dann nichts entfernen
		if (Modules.CRYSTAL.enabled && target instanceof EndCrystalEntity && !player.hasStatusEffect(StatusEffects.WEAKNESS)) {
			target.discard();
		}
	}
}
