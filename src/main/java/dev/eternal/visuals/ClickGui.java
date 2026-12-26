package dev.eternal.visuals;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

/** Client-Menü: ein Fenster mit Kategorien links und zwei Spalten Modulen rechts. */
public final class ClickGui extends Screen {
	private static final int W = 362, H = 172, HEADER = 22, SIDE = 84, TAB = 20, MODULE_W = 134, ROW = 18;
	private static final Module.Category[] CATS = Module.Category.values();
	private static int winX = -1, winY, tab = 1;

	private int mouseX, mouseY, offX, offY;
	private boolean dragWindow;
	private Module dragHud;

	public ClickGui() {
		super(Text.literal("Eternal Visuals"));
	}

	@Override
	protected void init() {
		if (winX < 0) {
			winX = (width - W) / 2;
			winY = (height - H) / 2;
		}
		winX = clamp(winX, 0, width - W);
		winY = clamp(winY, 0, height - H);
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

		for (Module m : Modules.ALL) {
			if (m.movable() && m.enabled && m.w > 0) outline(ctx, hudX(m), hudY(m), m.w, m.h, m == dragHud ? accent : 0x80FFFFFF);
		}

		ctx.fill(winX, winY, winX + W, winY + H, 0xF0101018);
		ctx.fill(winX, winY + HEADER - 2, winX + W, winY + HEADER, accent);
		ctx.drawTextWithShadow(textRenderer, "∞ Eternal Client", winX + 8, winY + 6, accent);

		for (int c = 0; c < CATS.length; c++) {
			int y = winY + HEADER + 4 + c * TAB;
			boolean hover = inside(winX + 4, y, SIDE - 8, TAB - 2);
			ctx.fill(winX + 4, y, winX + SIDE - 4, y + TAB - 2, c == tab ? 0xFF2A2A3A : hover ? 0xFF20202C : 0xFF181822);
			if (c == tab) ctx.fill(winX + 4, y, winX + 6, y + TAB - 2, accent);
			ctx.drawTextWithShadow(textRenderer, CATS[c].name(), winX + 11, y + 5, c == tab ? 0xFFFFFFFF : 0xFF9A9AAA);
		}

		Module hovered = null;
		int i = 0;
		for (Module m : Modules.ALL) {
			if (m.category != CATS[tab]) continue;
			int x = moduleX(i), y = moduleY(i);
			i++;
			boolean hover = inside(x, y, MODULE_W, ROW - 2);
			if (hover) hovered = m;
			ctx.fill(x, y, x + MODULE_W, y + ROW - 2, hover ? 0xFF2A2A3A : 0xFF181822);
			if (m.enabled) ctx.fill(x, y, x + 2, y + ROW - 2, accent);
			ctx.drawTextWithShadow(textRenderer, m.name, x + 7, y + 4, m.enabled ? accent : 0xFF9A9AAA);
			String o = m == Modules.OFFGUARD ? "..." : m.optionName();
			ctx.drawTextWithShadow(textRenderer, o, x + MODULE_W - textRenderer.getWidth(o) - 4, y + 4, 0xFFDDDDE8);
		}

		String hint = hovered != null ? hovered.info : "Linksklick: an/aus   Rechtsklick: Option   Ziehen: verschieben";
		ctx.drawCenteredTextWithShadow(textRenderer, hint, width / 2, height - 14, 0xFFFFFFFF);
	}

	private int moduleX(int i) {
		return winX + SIDE + (i % 2) * (MODULE_W + 3);
	}

	private int moduleY(int i) {
		return winY + HEADER + 4 + (i / 2) * ROW;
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
		if (inside(winX, winY, W, H)) {
			if (inside(winX, winY, W, HEADER)) {
				dragWindow = true;
				offX = mouseX - winX;
				offY = mouseY - winY;
				return true;
			}
			for (int c = 0; c < CATS.length; c++) {
				if (inside(winX + 4, winY + HEADER + 4 + c * TAB, SIDE - 8, TAB - 2)) tab = c;
			}
			int i = 0;
			for (Module m : Modules.ALL) {
				if (m.category != CATS[tab]) continue;
				int x = moduleX(i), y = moduleY(i);
				i++;
				if (!inside(x, y, MODULE_W, ROW - 2)) continue;
				if (m.category == Module.Category.CLIENT) m.nextOption(button == 1 ? -1 : 1);
				else if (button != 1) m.enabled = !m.enabled;
				else if (m == Modules.OFFGUARD) client.setScreen(new OffhandScreen());
				else m.nextOption(1);
				return true;
			}
			return true;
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
		// Die Mausposition kommt aus dem letzten render()
		int mx = mouseX, my = mouseY;
		if (dragWindow) {
			winX = clamp(mx - offX, 0, width - W);
			winY = clamp(my - offY, 0, height - H);
		} else if (dragHud != null) {
			dragHud.x = clamp(mx - offX, 0, width - dragHud.w) / (float) Math.max(1, width - dragHud.w);
			dragHud.y = clamp(my - offY, 0, height - dragHud.h) / (float) Math.max(1, height - dragHud.h);
		}
		return true;
	}

	private static int clamp(int v, int min, int max) {
		return Math.max(min, Math.min(v, Math.max(min, max)));
	}

	@Override
	public boolean mouseReleased(Click click) {
		dragWindow = false;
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
