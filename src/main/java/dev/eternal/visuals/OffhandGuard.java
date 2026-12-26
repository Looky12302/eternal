package dev.eternal.visuals;

import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

/** Lässt nur ausgewählte Items in die Offhand. Blockiert nur, verschiebt nie selbst etwas. */
public final class OffhandGuard {
	public static final Set<String> ALLOWED = new LinkedHashSet<>(Set.of("minecraft:totem_of_undying", "minecraft:shield"));

	public static String id(ItemStack stack) {
		return Registries.ITEM.getId(stack.getItem()).toString();
	}

	/** true = dieser Stack darf nicht in die Offhand. Meldet das direkt über der Hotbar. */
	public static boolean blocks(ItemStack stack) {
		if (!Modules.OFFGUARD.enabled || stack.isEmpty() || ALLOWED.contains(id(stack))) return false;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player != null) {
			mc.player.sendMessage(Text.literal("Offhand Guard: " + stack.getName().getString() + " blockiert"), true);
		}
		return true;
	}
}
