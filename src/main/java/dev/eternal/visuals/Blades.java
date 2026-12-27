package dev.eternal.visuals;

import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Animierte Galaxie-Klingen als eingebaute Ressourcenpakete: kostet keine FPS,
 * beim Umschalten lädt Minecraft einmal die Texturen neu.
 */
final class Blades {
	private static final int COUNT = 6;
	private static int ticks;

	static void register() {
		FabricLoader.getInstance().getModContainer("eternalvisuals").ifPresent(container -> {
			for (int i = 0; i < COUNT; i++) {
				ResourceLoader.registerBuiltinPack(Identifier.of("eternalvisuals", "klinge" + i), container,
						Text.literal("Eternal Klingen " + (i + 1)), PackActivationType.NORMAL);
			}
		});
	}

	/** Gleicht einmal pro Sekunde das aktive Paket mit dem Modul ab, aber nie bei offenem Menü. */
	static void tick(MinecraftClient mc) {
		if (++ticks % 20 != 0 || mc.currentScreen != null || mc.getOverlay() != null) return;
		ResourcePackManager manager = mc.getResourcePackManager();
		int wanted = Modules.BLADES.enabled ? Math.min(Modules.BLADES.option, COUNT - 1) : -1;
		boolean changed = false;
		for (int i = 0; i < COUNT; i++) {
			String id = "eternalvisuals:klinge" + i;
			boolean active = manager.getEnabledIds().contains(id);
			if (active == (i == wanted)) continue;
			changed |= active ? manager.disable(id) : manager.enable(id);
		}
		if (changed) mc.options.refreshResourcePacks(manager);
	}
}
