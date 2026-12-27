package dev.eternal.visuals.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ShieldItem;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.eternal.visuals.Knife;
import dev.eternal.visuals.Modules;

/** Low Shield und Small Items: verändert nur die eigene Ansicht. */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
	@Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
	private void eternal$before(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
			float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
			OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
		matrices.push();
		if (Modules.HANDPOS.enabled) {
			float towards = (hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite()) == Arm.RIGHT ? -1f : 1f;
			if (Modules.HANDPOS.option == 0) matrices.translate(0f, -0.1f, 0f);
			else if (Modules.HANDPOS.option == 1) matrices.translate(0f, 0f, -0.2f);
			else matrices.translate(towards * 0.12f, 0f, 0f);
		}
		if (hand == Hand.MAIN_HAND) {
			Knife.apply(matrices, item, player.getMainArm() == Arm.RIGHT ? 1f : -1f, swingProgress);
		}
		if (item.isEmpty()) return;

		if (item.getItem() instanceof ShieldItem) {
			if (Modules.LOWSHIELD.enabled) {
				matrices.translate(0f, Modules.LOWSHIELD.option == 0 ? -0.2f : -0.35f, 0f);
			}
		} else if (Modules.SMALLITEMS.enabled) {
			Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
			float side = arm == Arm.RIGHT ? 1f : -1f;
			float scale = Modules.SMALLITEMS.option == 0 ? 0.75f : 0.55f;
			// Um die Handposition verkleinern, damit das Item an seinem Platz bleibt
			matrices.translate(side * 0.56f, -0.52f, -0.72f);
			matrices.scale(scale, scale, scale);
			matrices.translate(-side * 0.56f, 0.52f, 0.72f);
		}
	}

	@Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
	private void eternal$after(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
			float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
			OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
		matrices.pop();
	}
}
