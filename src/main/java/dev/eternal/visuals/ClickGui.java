package dev.eternal.visuals;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

/** Client-Menü: ein Fenster mit Kategorien links und zwei Spalten Modulen rechts. */
public final class ClickGui extends Screen {
	private static final int W = 362, H = 196, HEADER = 24, SIDE = 84, TAB = 20, MODULE_W = 134, ROW = 18;
	private static final Module.Category[] CATS = Module.Category.values();
	private static int winX = -1, winY, tab = 1;

	private int mouseX, mouseY, offX, offY;
	private boolean dragWindow;
	private Module dragHud;
	private final long opened = System.nanoTime();
	/** Stellung der Schalter von 0 bis 1, für die Animation. */
	private final Map<Module, Float> switches = new HashMap<>();
	private long lastFrame = System.nanoTime();
	private static ItemStack[] icons;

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
		int accent = Modules.uiAccent();

		for (Module m : Modules.ALL) {
			if (m.movable() && m.enabled && m.w > 0) outline(ctx, hudX(m), hudY(m), m.w, m.h, m == dragHud ? accent : 0x80FFFFFF);
		}

		long nanos = System.nanoTime();
		float step = Math.min(1f, (nanos - lastFrame) / 120_000_000f);
		lastFrame = nanos;
		if (icons == null) {
			icons = new ItemStack[] {new ItemStack(Items.CLOCK), new ItemStack(Items.SPYGLASS), new ItemStack(Items.BLAZE_POWDER),
					new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.GRASS_BLOCK), new ItemStack(Items.NETHER_STAR)};
		}
		// Beim Öffnen kurz von unten hereingleiten
		float t = Math.min(1f, (nanos - opened) / 200_000_000f);
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(0f, (1 - t) * (1 - t) * 24f);

		int rgb = accent & 0x00FFFFFF;
		for (int g = 3; g >= 1; g--) round(ctx, winX - g * 2, winY - g * 2, W + g * 4, H + g * 4, 0x18000000 | rgb);
		round(ctx, winX, winY, W, H, 0xF40E0E16);
		ctx.fillGradient(winX + 2, winY + 2, winX + W - 2, winY + HEADER, 0x70000000 | rgb, 0x10000000 | rgb);
		ctx.fill(winX + 2, winY + HEADER, winX + W - 2, winY + HEADER + 1, accent);
		ctx.drawTextWithShadow(textRenderer, "∞", winX + 9, winY + 8, accent);
		ctx.drawTextWithShadow(textRenderer, "ETERNAL CLIENT", winX + 20, winY + 8, 0xFFFFFFFF);
		ctx.drawTextWithShadow(textRenderer, CATS[tab].name(), winX + W - textRenderer.getWidth(CATS[tab].name()) - 9, winY + 8, 0xFFB0B0C0);

		for (int c = 0; c < CATS.length; c++) {
			int y = winY + HEADER + 5 + c * TAB;
			boolean hover = inside(winX + 4, y, SIDE - 8, TAB - 2);
			if (c == tab) round(ctx, winX + 4, y, SIDE - 8, TAB - 2, 0x60000000 | rgb);
			else if (hover) round(ctx, winX + 4, y, SIDE - 8, TAB - 2, 0x30FFFFFF);
			ctx.drawItem(icons[c], winX + 7, y + 1);
			ctx.drawTextWithShadow(textRenderer, CATS[c].name(), winX + 27, y + 5, c == tab ? 0xFFFFFFFF : 0xFF9A9AAA);
		}

		Module hovered = null;
		int i = 0;
		for (Module m : Modules.ALL) {
			if (m.category != CATS[tab]) continue;
			int x = moduleX(i), y = moduleY(i);
			i++;
			boolean hover = inside(x, y, MODULE_W, ROW - 2);
			if (hover) hovered = m;
			round(ctx, x, y, MODULE_W, ROW - 2, hover ? 0xFF2C2C3E : 0xFF191924);
			if (m.enabled) ctx.fillGradient(x + 1, y + 2, x + 3, y + ROW - 4, accent, 0x80000000 | rgb);
			ctx.drawTextWithShadow(textRenderer, m.name, x + 7, y + 4, m.enabled ? 0xFFFFFFFF : 0xFF8A8A9A);

			boolean toggle = m.category != Module.Category.CLIENT;
			String o = m == Modules.OFFGUARD ? "..." : m.optionName();
			int right = x + MODULE_W - (toggle ? 24 : 5);
			// Passt die Option nicht neben den Namen, steht sie nur in der Hilfezeile
			if (textRenderer.getWidth(m.name) + textRenderer.getWidth(o) + 14 < right - x) {
				ctx.drawTextWithShadow(textRenderer, o, right - textRenderer.getWidth(o), y + 4, accent);
			}
			if (toggle) {
				float now = switches.getOrDefault(m, m.enabled ? 1f : 0f);
				now = m.enabled ? Math.min(1f, now + step) : Math.max(0f, now - step);
				switches.put(m, now);
				round(ctx, x + MODULE_W - 20, y + 4, 16, 8, m.enabled ? 0xFF000000 | rgb : 0xFF3A3A4A);
				round(ctx, x + MODULE_W - 19 + Math.round(now * 8), y + 5, 6, 6, 0xFFFFFFFF);
			}
		}
		ctx.getMatrices().popMatrix();

		String hint = hovered == null ? "Linksklick: an/aus   Rechtsklick: Option   Ziehen: verschieben"
				: hovered.options.length == 0 ? hovered.info : hovered.info + "  [" + hovered.optionName() + "]";
		ctx.drawCenteredTextWithShadow(textRenderer, hint, width / 2, height - 14, 0xFFFFFFFF);
	}

	/** Rechteck mit abgerundeten Ecken. */
	private static void round(DrawContext ctx, int x, int y, int w, int h, int color) {
		ctx.fill(x + 2, y, x + w - 2, y + 1, color);
		ctx.fill(x + 1, y + 1, x + w - 1, y + 2, color);
		ctx.fill(x, y + 2, x + w, y + h - 2, color);
		ctx.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
		ctx.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
	}

	private int moduleX(int i) {
		return winX + SIDE + (i % 2) * (MODULE_W + 3);
	}

	private int moduleY(int i) {
		return winY + HEADER + 5 + (i / 2) * ROW;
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
				if (inside(winX + 4, winY + HEADER + 5 + c * TAB, SIDE - 8, TAB - 2)) tab = c;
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
