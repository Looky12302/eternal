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
		int rgb = Modules.uiAccent() & 0x00FFFFFF;
		if (style == 4) {
			// Neon: leuchtender Rand
			frame(ctx, x, y, w, h, 0xFF000000 | rgb);
			frame(ctx, x - 1, y - 1, w + 2, h + 2, 0x60000000 | rgb);
			frame(ctx, x - 2, y - 2, w + 4, h + 4, 0x28000000 | rgb);
		} else if (style == 5) {
			// Galaxie: violetter Schimmer mit funkelnden Sternen
			ctx.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, 0x503A6BFF, 0x50C23BFF);
			long time = System.currentTimeMillis() / 90;
			for (int i = 0; i < w / 9; i++) {
				int sx = x + 2 + (i * 37 + x) % Math.max(1, w - 4);
				int sy = y + 2 + (i * 17 + y) % Math.max(1, h - 4);
				int alpha = 60 + (int) Math.abs((time + i * 13) % 40 - 20) * 9;
				ctx.fill(sx, sy, sx + 1, sy + 1, alpha << 24 | 0xFFFFFF);
			}
		} else if (style == 6) {
			ctx.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, 0x10000000 | rgb, 0x90000000 | rgb);
		} else if (style == 7) {
			frame(ctx, x, y, w, h, 0xC0000000 | rgb);
		}
		int mode = Modules.HUDEDGE.option;
		if (mode == 2) return;
		int edge = mode == 1 ? 0xFFFFFFFF : Modules.uiAccent();
		if (mode == 3) ctx.fill(x + 3, y, x + w - 3, y + 1, edge);
		else if (mode == 4) ctx.fill(x + 3, y + h - 1, x + w - 3, y + h, edge);
		else ctx.fill(x, y + 3, x + 1, y + h - 3, edge);
	}

	private static void frame(DrawContext ctx, int x, int y, int w, int h, int color) {
		ctx.fill(x + 1, y, x + w - 1, y + 1, color);
		ctx.fill(x + 1, y + h - 1, x + w - 1, y + h, color);
		ctx.fill(x, y + 1, x + 1, y + h - 1, color);
		ctx.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}
}
