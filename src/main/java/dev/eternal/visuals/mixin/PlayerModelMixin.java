package dev.eternal.visuals.mixin;

import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.eternal.visuals.Cosmetics;

/** Das Spielermodell macht die Beine selbst wieder sichtbar, deshalb hier noch einmal danach. */
@Mixin(PlayerEntityModel.class)
public class PlayerModelMixin {
	@Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)V", at = @At("TAIL"))
	private void eternal$parts(PlayerEntityRenderState state, CallbackInfo ci) {
		PlayerEntityModel model = (PlayerEntityModel) (Object) this;
		if (Cosmetics.hideLeg(state.id, true)) model.rightLeg.visible = false;
		if (Cosmetics.hideLeg(state.id, false)) model.leftLeg.visible = false;
	}
}
