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
		MinecraftClient mc = MinecraftClient.getInstance();
		// Beim Spielstart gibt es noch keine Kamera
		if (mc.gameRenderer == null || mc.gameRenderer.getCamera() == null) return false;
		CameraSubmersionType type = mc.gameRenderer.getCamera().getSubmersionType();
		return type == CameraSubmersionType.WATER || type == CameraSubmersionType.LAVA
				|| type == CameraSubmersionType.POWDER_SNOW;
	}

	/** Nebel nur in der Welt und nicht unter Wasser. */
	public static boolean fogActive() {
		return Modules.FOG.enabled && MinecraftClient.getInstance().world != null && !inFluid();
	}

	/** Nur wenn "Himmel im Nebel" aus ist, verschluckt der Nebel auch den Himmel. */
	public static boolean skyHidden() {
		return fogActive() && !Modules.FOGSKY.enabled;
	}

	/** Die Menüfarbe, leicht mit Grau gemischt, damit es wie Nebel aussieht. */
	public static int mistColor() {
		int color = Glow.mix(Modules.accent() & 0xFFFFFF, 0x9C9EA8, 0.22);
		MinecraftClient mc = MinecraftClient.getInstance();
		return mc.world == null ? color : Glow.mix(0x000000, color, GroundFog.daylight(mc));
	}

	// Leicht, Mittel, Dicht, Sehr dicht, Extrem (negativ heisst: schon direkt vor dir etwas Nebel)
	private static final float[] START = {10f, 0f, -4f, -6f, -5f};
	private static final float[] END = {120f, 60f, 34f, 22f, 13f};

	public static float fogStart() {
		return START[Math.min(Modules.FOG.option, START.length - 1)];
	}

	public static float fogEnd() {
		return END[Math.min(Modules.FOG.option, END.length - 1)];
	}
}
