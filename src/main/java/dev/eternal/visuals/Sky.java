package dev.eternal.visuals;

import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;

/** Farben und Werte für Custom Sky und Nebel. */
public final class Sky {
	private static final int[] COLORS = {0x5B2A8C, 0xC0508F, 0x0B0B2A, 0x7A1420};

	// Grundfarben für Galaxie, Nebula, Sonnenuntergang, Aurora Nacht
	private static final int[] SPACE = {0x07051A, 0x140A2C, 0x7A4A8C, 0x051826, 0x020208};

	public static int color() {
		int option = Modules.SKYCOLOR.option;
		if (option < COLORS.length) return COLORS[option];
		if (option >= 5) return SPACE[Math.min(option - 5, SPACE.length - 1)];
		int c = Modules.accent();
		// Menüfarbe, etwas abgedunkelt
		return (((c >> 16 & 255) * 3 / 5) << 16) | (((c >> 8 & 255) * 3 / 5) << 8) | ((c & 255) * 3 / 5);
	}

	/** Unter Wasser, in Lava und in Pulverschnee bleibt alles normal. */
	public static boolean inFluid() {
		CameraSubmersionType type = MinecraftClient.getInstance().gameRenderer.getCamera().getSubmersionType();
		return type == CameraSubmersionType.WATER || type == CameraSubmersionType.LAVA
				|| type == CameraSubmersionType.POWDER_SNOW;
	}

	public static float fogStart() {
		return Modules.FOG.option == 0 ? 16f : Modules.FOG.option == 1 ? 6f : 0f;
	}

	public static float fogEnd() {
		return Modules.FOG.option == 0 ? 160f : Modules.FOG.option == 1 ? 90f : 45f;
	}
}
