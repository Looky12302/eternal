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
import net.minecraft.util.Util;

/** Gläsernes Client-Menü: Kategorien links, zwei Spalten Module rechts. */
public final class ClickGui extends Screen {
	private static final int W = 372, H = 216, HEADER = 26, SIDE = 88, TAB = 22, MODULE_W = 136, ROW = 18;
	private static final Module.Category[] CATS = Module.Category.values();
	private static int winX = -1, winY, tab = 1;

	private int mouseX, mouseY, offX, offY;
	private boolean dragWindow;
	private Module dragHud;
	private final long opened = System.nanoTime();
	private long lastFrame = System.nanoTime();
	/** Stellung der Schalter und Stärke des Hover-Leuchtens von 0 bis 1. */
	private final Map<Module, Float> switches = new HashMap<>(), glow = new HashMap<>();
	private float selection = -1;
	private static ItemStack[] icons;

	public ClickGui() {
		super(Text.literal("Eternal Visuals"));
		Sounds.rescan(); // neue Sound-Dateien sofort anzeigen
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

	/** Milchglas: Unschärfe nur, solange das Menü offen ist. */
	@Override
	public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
		if (Modules.BLUR.option == 0) applyBlur(ctx);
	}

	@Override
	public void render(DrawContext ctx, int mx, int my, float delta) {
		mouseX = mx;
		mouseY = my;
		ctx.fill(0, 0, width, height, 0x38000008);
		int accent = Modules.uiAccent();
		int rgb = accent & 0x00FFFFFF;

		for (Module m : Modules.ALL) {
			if (m.movable() && m.enabled && m.w > 0) outline(ctx, hudX(m), hudY(m), m.w, m.h, m == dragHud ? accent : 0x80FFFFFF);
		}

		long nanos = System.nanoTime();
		float step = Math.min(1f, (nanos - lastFrame) / 120_000_000f);
		lastFrame = nanos;
		if (icons == null) {
			icons = new ItemStack[] {new ItemStack(Items.CLOCK), new ItemStack(Items.SPYGLASS), new ItemStack(Items.BLAZE_POWDER),
					new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.GRASS_BLOCK), new ItemStack(Items.NOTE_BLOCK),
					new ItemStack(Items.NETHER_STAR)};
		}
		float t = Math.min(1f, (nanos - opened) / 220_000_000f);
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(0f, (1 - t) * (1 - t) * 26f);

		// Schatten, Glasscheibe, heller Rand und Spiegelung oben
		for (int g = 4; g >= 1; g--) round(ctx, winX - g * 2, winY - g * 2 + 3, W + g * 4, H + g * 4, 0x12000000);
		round(ctx, winX - 1, winY - 1, W + 2, H + 2, 0x45FFFFFF);
		round(ctx, winX, winY, W, H, 0x9C10101C);
		ctx.fillGradient(winX + 2, winY + 1, winX + W - 2, winY + 44, 0x2CFFFFFF, 0x00FFFFFF);
		ctx.fillGradient(winX + 2, winY + H - 60, winX + W - 2, winY + H - 2, rgb, 0x28000000 | rgb);
		ctx.fillGradient(winX + 8, winY + HEADER - 1, winX + W / 2, winY + HEADER, accent, accent);
		ctx.fill(winX + W / 2, winY + HEADER - 1, winX + W - 8, winY + HEADER, 0x30FFFFFF);
		ctx.drawTextWithShadow(textRenderer, "∞", winX + 10, winY + 9, accent);
		ctx.drawTextWithShadow(textRenderer, "ETERNAL CLIENT", winX + 21, winY + 9, 0xFFFFFFFF);
		ctx.drawTextWithShadow(textRenderer, CATS[tab].name(), winX + W - textRenderer.getWidth(CATS[tab].name()) - 10, winY + 9, 0xFFC8C8D8);

		// Die Markierung der Kategorie gleitet zum neuen Tab
		int target = winY + HEADER + 5 + tab * TAB;
		int relative = tab * TAB;
		selection = selection < 0 ? relative : selection + (relative - selection) * step;
		int selectedY = target - relative + Math.round(selection);
		glass(ctx, winX + 5, selectedY, SIDE - 10, TAB - 2, 0x55000000 | rgb, 0x60FFFFFF);
		for (int c = 0; c < CATS.length; c++) {
			int y = winY + HEADER + 5 + c * TAB;
			if (c != tab && inside(winX + 5, y, SIDE - 10, TAB - 2)) round(ctx, winX + 5, y, SIDE - 10, TAB - 2, 0x20FFFFFF);
			ctx.drawItem(icons[c], winX + 8, y + 2);
			ctx.drawTextWithShadow(textRenderer, CATS[c].name(), winX + 28, y + 6, c == tab ? 0xFFFFFFFF : 0xFFB0B0C0);
		}

		Module hovered = null;
		int i = 0;
		for (Module m : Modules.ALL) {
			if (m.category != CATS[tab]) continue;
			int x = moduleX(i), y = moduleY(i);
			i++;
			boolean hover = inside(x, y, MODULE_W, ROW - 2);
			if (hover) hovered = m;
			float light = approach(glow.getOrDefault(m, 0f), hover ? 1f : 0f, step);
			glow.put(m, light);

			int fill = m.enabled ? (0x2A + (int) (0x20 * light)) << 24 | rgb : (0x14 + (int) (0x1C * light)) << 24 | 0xFFFFFF;
			glass(ctx, x, y, MODULE_W, ROW - 2, fill, (0x22 + (int) (0x30 * light)) << 24 | 0xFFFFFF);
			ctx.drawTextWithShadow(textRenderer, m.name, x + 7, y + 4, m.enabled ? 0xFFFFFFFF : 0xFF9A9AAC);

			boolean toggle = !m.setting();
			String o = m == Modules.OFFGUARD || m == Modules.OPENSOUNDS ? "..." : m.optionName();
			int right = x + MODULE_W - (toggle ? 24 : 5);
			if (textRenderer.getWidth(m.name) + textRenderer.getWidth(o) + 14 < right - x) {
				ctx.drawTextWithShadow(textRenderer, o, right - textRenderer.getWidth(o), y + 4, accent);
			}
			if (toggle) {
				float now = approach(switches.getOrDefault(m, m.enabled ? 1f : 0f), m.enabled ? 1f : 0f, step);
				switches.put(m, now);
				round(ctx, x + MODULE_W - 20, y + 4, 16, 8, m.enabled ? 0xE0000000 | rgb : 0x50FFFFFF);
				round(ctx, x + MODULE_W - 19 + Math.round(now * 8), y + 5, 6, 6, 0xFFFFFFFF);
			}
		}
		ctx.getMatrices().popMatrix();

		String hint = hovered == null ? "Linksklick: an/aus   Rechtsklick: Option   Ziehen: verschieben"
				: hovered.options.length == 0 ? hovered.info : hovered.info + "  [" + hovered.optionName() + "]";
		ctx.drawCenteredTextWithShadow(textRenderer, hint, width / 2, height - 14, 0xFFFFFFFF);
	}

	private static float approach(float value, float goal, float step) {
		return value < goal ? Math.min(goal, value + step) : Math.max(goal, value - step);
	}

	/** Glaskachel: durchsichtige Füllung mit feinem hellem Rand oben. */
	private static void glass(DrawContext ctx, int x, int y, int w, int h, int fill, int edge) {
		round(ctx, x, y, w, h, fill);
		ctx.fill(x + 2, y, x + w - 2, y + 1, edge);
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
		return winX + SIDE + (i % 2) * (MODULE_W + 4);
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
				if (inside(winX + 5, winY + HEADER + 5 + c * TAB, SIDE - 10, TAB - 2)) tab = c;
			}
			int i = 0;
			for (Module m : Modules.ALL) {
				if (m.category != CATS[tab]) continue;
				int x = moduleX(i), y = moduleY(i);
				i++;
				if (!inside(x, y, MODULE_W, ROW - 2)) continue;
				click(m, button);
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

	private void click(Module m, int button) {
		if (m == Modules.OPENSOUNDS) {
			Util.getOperatingSystem().open(Sounds.FOLDER);
		} else if (m.setting()) {
			m.nextOption(button == 1 ? -1 : 1);
		} else if (button != 1) {
			m.enabled = !m.enabled;
		} else if (m == Modules.OFFGUARD) {
			client.setScreen(new OffhandScreen());
		} else {
			m.nextOption(1);
			if (m.category == Module.Category.SOUNDS) Sounds.preview(m); // direkt reinhören
		}
	}

	@Override
	public boolean mouseDragged(Click click, double dx, double dy) {
		// Die Mausposition kommt aus dem letzten render()
		if (dragWindow) {
			winX = clamp(mouseX - offX, 0, width - W);
			winY = clamp(mouseY - offY, 0, height - H);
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
