package dev.eternal.visuals;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

public final class ClickGui extends Screen {
	private static final int W = 112, HEADER = 20, ROW = 16;
	private static final Module.Category[] CATS = Module.Category.values();
	private static final int[] panelX = {10, 126, 242, 358, 358};
	private static final int[] panelY = {40, 40, 40, 40, 90};

	private final long opened = System.nanoTime();
	private int mouseX, mouseY, dragPanel = -1, offX, offY;
	private Module dragHud;

	public ClickGui() {
		super(Text.literal("Eternal Visuals"));
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	/** Kein Blur: der kostet viele FPS. */
	@Override
	public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
	}

	@Override
	public void render(DrawContext ctx, int mx, int my, float delta) {
		mouseX = mx;
		mouseY = my;
		ctx.fill(0, 0, width, height, 0x60000000);
		int accent = Modules.accent();
		float t = Math.min(1f, (System.nanoTime() - opened) / 180_000_000f);
		int slide = Math.round((1 - t) * (1 - t) * -30);
		Module hovered = null;

		for (int c = 0; c < CATS.length; c++) {
			int x = panelX[c], y = panelY[c] + slide;
			ctx.fill(x, y, x + W, y + HEADER, 0xF0181822);
			ctx.fill(x, y + HEADER - 2, x + W, y + HEADER, accent);
			ctx.drawCenteredTextWithShadow(textRenderer, CATS[c].name(), x + W / 2, y + 5, 0xFFFFFFFF);
			int ry = y + HEADER;
			for (Module m : Modules.ALL) {
				if (m.category != CATS[c]) continue;
				boolean hover = inside(x, ry, W, ROW);
				if (hover) hovered = m;
				ctx.fill(x, ry, x + W, ry + ROW, hover ? 0xF02A2A3A : 0xE0101018);
				if (m.enabled) ctx.fill(x, ry, x + 2, ry + ROW, accent);
				ctx.drawTextWithShadow(textRenderer, m.name, x + 7, ry + 4, m.enabled ? accent : 0xFF9A9AAA);
				if (m.options.length > 0) {
					String o = m.optionName();
					ctx.drawTextWithShadow(textRenderer, o, x + W - textRenderer.getWidth(o) - 4, ry + 4, 0xFFDDDDE8);
				}
				ry += ROW;
			}
		}

		for (Module m : Modules.ALL) {
			if (m.movable() && m.enabled && m.w > 0) outline(ctx, hudX(m), hudY(m), m.w, m.h, m == dragHud ? accent : 0x80FFFFFF);
		}

		String hint = hovered != null ? hovered.info
				: "Linksklick: an/aus   Rechtsklick: Option   HUD und Fenster mit der Maus ziehen";
		ctx.drawCenteredTextWithShadow(textRenderer, hint, width / 2, height - 14, 0xFFFFFFFF);
	}

	private void outline(DrawContext ctx, int x, int y, int w, int h, int color) {
		ctx.fill(x - 1, y - 1, x + w + 1, y, color);
		ctx.fill(x - 1, y + h, x + w + 1, y + h + 1, color);
		ctx.fill(x - 1, y, x, y + h, color);
		ctx.fill(x + w, y, x + w + 1, y + h, color);
	}

	private int hudX(Module m) {
		return Math.round(m.x * Math.max(0, width - m.w));
	}

	private int hudY(Module m) {
		return Math.round(m.y * Math.max(0, height - m.h));
	}

	private boolean inside(int x, int y, int w, int h) {
		return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		int button = click.button();
		for (int c = CATS.length - 1; c >= 0; c--) {
			int x = panelX[c], y = panelY[c];
			if (inside(x, y, W, HEADER)) {
				dragPanel = c;
				offX = mouseX - x;
				offY = mouseY - y;
				return true;
			}
			int ry = y + HEADER;
			for (Module m : Modules.ALL) {
				if (m.category != CATS[c]) continue;
				if (inside(x, ry, W, ROW)) {
					if (m.category == Module.Category.CLIENT) m.nextOption(button == 1 ? -1 : 1);
					else if (button == 1) m.nextOption(1);
					else m.enabled = !m.enabled;
					return true;
				}
				ry += ROW;
			}
		}
		for (Module m : Modules.ALL) {
			if (m.movable() && m.enabled && inside(hudX(m), hudY(m), m.w, m.h)) {
				dragHud = m;
				offX = mouseX - hudX(m);
				offY = mouseY - hudY(m);
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseDragged(Click click, double dx, double dy) {
		if (dragPanel >= 0) {
			panelX[dragPanel] = clamp(mouseX - offX, 0, width - W);
			panelY[dragPanel] = clamp(mouseY - offY, 0, height - HEADER);
		} else if (dragHud != null) {
			dragHud.x = clamp(mouseX - offX, 0, width - dragHud.w) / (float) Math.max(1, width - dragHud.w);
			dragHud.y = clamp(mouseY - offY, 0, height - dragHud.h) / (float) Math.max(1, height - dragHud.h);
		}
		return true;
	}

	private static int clamp(int v, int min, int max) {
		return Math.max(min, Math.min(v, Math.max(min, max)));
	}

	@Override
	public boolean mouseReleased(Click click) {
		dragPanel = -1;
		dragHud = null;
		return true;
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		if (EternalVisuals.menuKey.matchesKey(input)) {
			close();
			return true;
		}
		return super.keyPressed(input);
	}

	@Override
	public void removed() {
		Config.save();
	}
}
