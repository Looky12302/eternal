package dev.eternal.visuals.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.eternal.visuals.Modules;

/**
 * Entfernt einen gezündeten Respawn Anchor sofort bei dir, statt auf den Server zu warten.
 * Der Klick wird ganz normal gesendet; der Server korrigiert den Block, falls er nicht explodiert ist.
 */
@Mixin(ClientPlayerInteractionManager.class)
public class AnchorMixin {
	@Unique
	private BlockPos eternal$detonating;

	@Inject(method = "interactBlock", at = @At("HEAD"))
	private void eternal$check(ClientPlayerEntity player, Hand hand, BlockHitResult hit,
			CallbackInfoReturnable<ActionResult> cir) {
		eternal$detonating = null;
		// Nur die Haupthand zündet; im Nether explodiert ein Anchor nicht
		if (!Modules.ANCHOR.enabled || hand != Hand.MAIN_HAND || player.getEntityWorld().getRegistryKey() == World.NETHER) return;

		BlockState state = player.getEntityWorld().getBlockState(hit.getBlockPos());
		if (!state.isOf(Blocks.RESPAWN_ANCHOR)) return;
		int charges = state.get(RespawnAnchorBlock.CHARGES);
		boolean glowstone = player.getMainHandStack().isOf(Items.GLOWSTONE) || player.getOffHandStack().isOf(Items.GLOWSTONE);
		boolean sneakSkips = player.shouldCancelInteraction()
				&& !(player.getMainHandStack().isEmpty() && player.getOffHandStack().isEmpty());

		if (charges > 0 && !(glowstone && charges < 4) && !sneakSkips) {
			eternal$detonating = hit.getBlockPos().toImmutable();
		}
	}

	@Inject(method = "interactBlock", at = @At("RETURN"))
	private void eternal$remove(ClientPlayerEntity player, Hand hand, BlockHitResult hit,
			CallbackInfoReturnable<ActionResult> cir) {
		if (eternal$detonating != null && cir.getReturnValue().isAccepted()) {
			player.getEntityWorld().setBlockState(eternal$detonating, Blocks.AIR.getDefaultState());
		}
		eternal$detonating = null;
	}
}
