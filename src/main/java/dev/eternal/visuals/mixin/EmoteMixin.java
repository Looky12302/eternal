package dev.eternal.visuals.mixin;

import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.eternal.visuals.Cosmetics;
import dev.eternal.visuals.Emotes;

@Mixin(BipedEntityModel.class)
public class EmoteMixin {
	@Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V", at = @At("TAIL"))
	private void eternal$emote(BipedEntityRenderState state, CallbackInfo ci) {
		BipedEntityModel<?> model = (BipedEntityModel<?>) (Object) this;
		if (!(state instanceof PlayerEntityRenderState player)) return;
		Emotes.pose(model, player.id);
		// Die Modelle werden von allen Spielern geteilt, deshalb jedes Mal neu setzen
		model.head.visible = !Cosmetics.hideHead(player.id);
		model.rightLeg.visible = !Cosmetics.hideLeg(player.id, true);
		model.leftLeg.visible = !Cosmetics.hideLeg(player.id, false);
	}
}
