package dev.eternal.visuals.mixin;

import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ShieldItem;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.eternal.visuals.OffhandGuard;

/** Klicks im Inventar: F über einem Slot, Ablegen in den Offhand-Slot und Shift-Klick. */
@Mixin(ClientPlayerInteractionManager.class)
public class OffhandClickMixin {
	private static final int OFFHAND = 40;

	@Inject(method = "clickSlot", at = @At("HEAD"), cancellable = true)
	private void eternal$guardClick(int syncId, int slotId, int button, SlotActionType type, PlayerEntity player,
			CallbackInfo ci) {
		ScreenHandler handler = player.currentScreenHandler;
		if (slotId < 0 || slotId >= handler.slots.size()) return;
		Slot slot = handler.getSlot(slotId);
		boolean offhandSlot = slot.inventory == player.getInventory() && slot.getIndex() == OFFHAND;

		ItemStack incoming = ItemStack.EMPTY;
		if (type == SlotActionType.SWAP && button == OFFHAND) {
			incoming = slot.getStack();
		} else if (offhandSlot && type == SlotActionType.SWAP) {
			incoming = player.getInventory().getStack(button);
		} else if (offhandSlot && (type == SlotActionType.PICKUP || type == SlotActionType.QUICK_CRAFT)) {
			incoming = handler.getCursorStack();
		} else if (type == SlotActionType.QUICK_MOVE && handler instanceof PlayerScreenHandler && !offhandSlot
				&& slot.getStack().getItem() instanceof ShieldItem && player.getOffHandStack().isEmpty()) {
			incoming = slot.getStack();
		}
		if (OffhandGuard.blocks(incoming)) ci.cancel();
	}
}
