package dev.eternal.visuals;

import net.minecraft.client.gui.DrawContext;

/** Gemeinsamer Glas-Look für Menü, HUD und Startbildschirm. */
final class Ui {
	/** Rechteck mit abgerundeten Ecken. */
	static void round(DrawContext ctx, int x, int y, int w, int h, int color) {
		ctx.fill(x + 2, y, x + w - 2, y + 1, color);
		ctx.fill(x + 1, y + 1, x + w - 1, y + 2, color);
		ctx.fill(x, y + 2, x + w, y + h - 2, color);
		ctx.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
		ctx.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
	}

	/** Glasscheibe: durchsichtige Füllung, Spiegelung oben und heller Rand. */
	static void glass(DrawContext ctx, int x, int y, int w, int h, int fill) {
		round(ctx, x, y, w, h, fill);
		ctx.fillGradient(x + 2, y + 1, x + w - 2, y + Math.max(2, h / 2), 0x20FFFFFF, 0x00FFFFFF);
		ctx.fill(x + 2, y, x + w - 2, y + 1, 0x50FFFFFF);
		ctx.fill(x + 2, y + h - 1, x + w - 2, y + h, 0x20FFFFFF);
	}

	/** Hintergrund eines HUD-Elements nach den Client-Einstellungen. */
	static void panel(DrawContext ctx, int x, int y, int w, int h) {
		int style = Modules.HUDSTYLE.option;
		if (style == 3) return;
		int fill = Modules.hudBackground();
		boolean round = Modules.HUDCORNERS.option == 0;
		if (!round) ctx.fill(x, y, x + w, y + h, fill);
		else if (style == 0) glass(ctx, x, y, w, h, fill);
		else round(ctx, x, y, w, h, fill);
		if (Modules.HUDEDGE.option != 2) {
			int edge = Modules.HUDEDGE.option == 0 ? Modules.uiAccent() : 0xFFFFFFFF;
			ctx.fill(x, y + 3, x + 1, y + h - 3, edge);
		}
	}
}
