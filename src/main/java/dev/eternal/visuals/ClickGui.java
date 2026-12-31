package dev.eternal.visuals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/** Menü im Karten-Stil: Seitenleiste, Suche und Raster mit Modulkarten. */
public final class ClickGui extends Screen {
	private static final int W = 440, H = 240, SIDE = 96, TOP = 32, CARD_W = 106, CARD_H = 45, GAP = 5, ROWS = 4;
	private static final Module.Category[] CATS = Module.Category.values();
	private static final Item[] CATEGORY_ICONS = {Items.CLOCK, Items.SPYGLASS, Items.BLAZE_POWDER, Items.ARMOR_STAND, Items.DIAMOND_SWORD,
			Items.GRASS_BLOCK, Items.NOTE_BLOCK, Items.NETHER_STAR};
	private static final Map<String, ItemStack> ICONS = new HashMap<>();
	private static final Map<String, Item> SPECIAL = Map.ofEntries(Map.entry("fps", Items.REDSTONE),
			Map.entry("coords", Items.COMPASS), Map.entry("keystrokes", Items.LEVER), Map.entry("armor", Items.DIAMOND_CHESTPLATE),
			Map.entry("potions", Items.POTION), Map.entry("fullbright", Items.GLOWSTONE), Map.entry("lowfire", Items.FLINT_AND_STEEL),
			Map.entry("lowshield", Items.SHIELD), Map.entry("offhandguard", Items.TOTEM_OF_UNDYING), Map.entry("crystal", Items.END_CRYSTAL),
			Map.entry("anchor", Items.RESPAWN_ANCHOR), Map.entry("mace", Items.MACE), Map.entry("skeleton", Items.BONE),
			Map.entry("sunshadow", Items.SUNFLOWER), Map.entry("noshade", Items.WHITE_CONCRETE), Map.entry("chinahat", Items.LEATHER_HELMET),
			Map.entry("wings", Items.ELYTRA), Map.entry("lightning", Items.LIGHTNING_ROD), Map.entry("zoom", Items.SPYGLASS),
			Map.entry("swingspeed", Items.DIAMOND_SWORD),
			Map.entry("blades", Items.NETHERITE_SWORD), Map.entry("knifetricks", Items.IRON_SWORD),
			Map.entry("fogsky", Items.GLASS), Map.entry("foghigh", Items.FEATHER), Map.entry("blindfog", Items.INK_SAC), Map.entry("freelook", Items.ENDER_EYE), Map.entry("freecam", Items.SPYGLASS), Map.entry("shieldoptimizer", Items.SHIELD), Map.entry("sprintmarker", Items.FEATHER), Map.entry("compassbar", Items.COMPASS), Map.entry("day", Items.CLOCK),
			Map.entry("myskin", Items.PLAYER_HEAD), Map.entry("mycape", Items.PURPLE_BANNER), Map.entry("emotes", Items.JUKEBOX),
			Map.entry("bodyglow", Items.GLOWSTONE_DUST), Map.entry("horns", Items.GOAT_HORN), Map.entry("spiraltrail", Items.STRING),
			Map.entry("comets", Items.FIRE_CHARGE), Map.entry("headless", Items.CARVED_PUMPKIN), Map.entry("boneleg", Items.BONE_BLOCK),
			Map.entry("winghelm", Items.GOLDEN_HELMET), Map.entry("automine", Items.IRON_PICKAXE));
	private static int winX = -1, winY, tab = 1, scroll;

	private int mouseX, mouseY, offX, offY;
	private boolean dragWindow;
	private Module dragHud;
	private TextFieldWidget search;
	private final long opened = System.nanoTime();
	private long lastFrame = System.nanoTime();
	private final Map<Module, Float> glow = new HashMap<>();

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
		String old = search == null ? "" : search.getText();
		search = new TextFieldWidget(textRenderer, winX + W - 118, winY + 12, 108, 12, Text.literal("Suche"));
		search.setDrawsBackground(false);
		search.setPlaceholder(Text.literal("Suchen..."));
		search.setText(old);
		search.setChangedListener(text -> scroll = 0);
		addSelectableChild(search);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	/** Milchglas: Unschärfe nur, solange das Menü offen ist. */
	@Override
	public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
		if (Modules.BLUR.option == 0 && client.world != null) applyBlur(ctx);
	}

	/** Module der Kategorie, oder bei einer Suche alle passenden. */
	private List<Module> shown() {
		String text = search.getText().toLowerCase(Locale.ROOT).trim();
		List<Module> result = new ArrayList<>();
		for (Module m : Modules.ALL) {
			if (text.isEmpty() ? m.category == CATS[tab] : m.name.toLowerCase(Locale.ROOT).contains(text)) result.add(m);
		}
		return result;
	}

	private static ItemStack icon(Module m) {
		return ICONS.computeIfAbsent(m.id,
				id -> new ItemStack(SPECIAL.getOrDefault(id, CATEGORY_ICONS[m.category.ordinal()])));
	}

	private int cardX(int i) {
		return winX + SIDE + 8 + (i % 3) * (CARD_W + GAP);
	}

	private int cardY(int i) {
		return winY + TOP + 6 + (i / 3 - scroll) * (CARD_H + GAP);
	}

	private boolean visible(int i) {
		return i / 3 >= scroll && i / 3 < scroll + ROWS;
	}

	/** Funkelnde Sterne, die langsam nach unten treiben. */
	private void stars(DrawContext ctx) {
		long time = System.currentTimeMillis();
		for (int i = 0; i < 90; i++) {
			int x = Math.floorMod(i * 7919, Math.max(1, width));
			int y = Math.floorMod(i * 104729 + (int) (time / (90 + i % 5 * 40)), Math.max(1, height));
			int alpha = 70 + (int) (60 * Math.sin(time / 500.0 + i));
			int size = i % 13 == 0 ? 2 : 1;
			ctx.fill(x, y, x + size, y + size, alpha << 24 | 0xDCD0FF);
		}
	}

	@Override
	public void render(DrawContext ctx, int mx, int my, float delta) {
		mouseX = mx;
		mouseY = my;
		int dim = Modules.DIM.option == 0 ? 0x48000008 : Modules.DIM.option == 1 ? 0x98000008 : 0;
		ctx.fill(0, 0, width, height, dim);
		if (Modules.MENUSTARS.option == 0) stars(ctx);
		int accent = Modules.uiAccent();
		int rgb = accent & 0x00FFFFFF;

		for (Module m : Modules.ALL) {
			if (m.movable() && m.enabled && m.w > 0) outline(ctx, hudX(m), hudY(m), m.w, m.h, m == dragHud ? accent : 0x80FFFFFF);
		}

		long nanos = System.nanoTime();
		boolean animate = Modules.ANIMATIONS.option == 0;
		float step = animate ? Math.min(1f, (nanos - lastFrame) / 130_000_000f) : 1f;
		lastFrame = nanos;
		float t = animate ? Math.min(1f, (nanos - opened) / 220_000_000f) : 1f;
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(0f, (1 - t) * (1 - t) * 26f);

		for (int g = 4; g >= 1; g--) Ui.round(ctx, winX - g * 2, winY - g * 2 + 3, W + g * 4, H + g * 4, 0x14000000);
		Ui.glass(ctx, winX, winY, W, H, 0xD6101218);
		Ui.round(ctx, winX + 2, winY + 2, SIDE - 2, H - 4, 0x70080A10);
		ctx.fill(winX + SIDE, winY + TOP, winX + W - 6, winY + TOP + 1, 0x28FFFFFF);
		ctx.drawTextWithShadow(textRenderer, "∞", winX + 10, winY + 12, accent);
		ctx.drawTextWithShadow(textRenderer, "ETERNAL", winX + 22, winY + 12, 0xFFFFFFFF);
		String title = search.getText().isEmpty() ? CATS[tab].name() : "SUCHE";
		ctx.drawTextWithShadow(textRenderer, title, winX + SIDE + 10, winY + 12, 0xFFFFFFFF);
		Ui.glass(ctx, winX + W - 124, winY + 7, 116, 18, 0x40FFFFFF);

		for (int c = 0; c < CATS.length; c++) {
			int y = winY + 34 + c * 24;
			boolean selected = c == tab && search.getText().isEmpty();
			if (selected) Ui.glass(ctx, winX + 6, y, SIDE - 10, 21, 0xB0000000 | rgb);
			else if (inside(winX + 6, y, SIDE - 10, 21)) Ui.round(ctx, winX + 6, y, SIDE - 10, 21, 0x24FFFFFF);
			ctx.drawItem(new ItemStack(CATEGORY_ICONS[c]), winX + 10, y + 3);
			ctx.drawTextWithShadow(textRenderer, CATS[c].name(), winX + 30, y + 7, selected ? 0xFFFFFFFF : 0xFFAEB2C0);
		}

		List<Module> list = shown();
		int rows = (list.size() + 2) / 3;
		scroll = clamp(scroll, 0, rows - ROWS);
		Module hovered = null;
		for (int i = 0; i < list.size(); i++) {
			if (!visible(i)) continue;
			Module m = list.get(i);
			int x = cardX(i), y = cardY(i);
			boolean hover = inside(x, y, CARD_W, CARD_H);
			if (hover) hovered = m;
			float light = glow.getOrDefault(m, 0f);
			light = hover ? Math.min(1f, light + step) : Math.max(0f, light - step);
			glow.put(m, light);
			boolean on = !m.setting() && m.enabled;

			Ui.glass(ctx, x, y, CARD_W, CARD_H, ((0x18 + (int) (0x20 * light)) << 24) | 0xFFFFFF);
			Ui.round(ctx, x, y + CARD_H - 14, CARD_W, 14, on ? 0xE0000000 | rgb : 0x60000000);
			ctx.drawItem(icon(m), x + CARD_W / 2 - 8, y + 4 - Math.round(light * 2));
			ctx.drawCenteredTextWithShadow(textRenderer, m.name, x + CARD_W / 2, y + 21, on || m.setting() ? 0xFFFFFFFF : 0xFFAEB2C0);

			String value = m == Modules.OFFGUARD || m == Modules.OPENSOUNDS || m == Modules.FPSMODE || m == Modules.EMOTES ? "Öffnen" : m.optionName();
			if (m == Modules.FPSMODE) value = "Anwenden";
			String bar = m.setting() ? value : (m.enabled ? "AN" : "AUS") + (m.options.length > 0 ? "  |  " + value : "");
			if (m == Modules.OFFGUARD) bar = (m.enabled ? "AN" : "AUS") + "  |  Items";
			ctx.drawCenteredTextWithShadow(textRenderer, textRenderer.trimToWidth(bar, CARD_W - 6), x + CARD_W / 2,
					y + CARD_H - 11, 0xFFFFFFFF);
		}
		if (rows > ROWS) {
			int track = ROWS * (CARD_H + GAP) - GAP;
			int thumb = track * ROWS / rows;
			int ty = winY + TOP + 6 + (track - thumb) * scroll / (rows - ROWS);
			Ui.round(ctx, winX + W - 5, ty, 3, thumb, 0x90FFFFFF);
		}
		ctx.getMatrices().popMatrix();

		search.setX(winX + W - 118);
		search.setY(winY + 12);
		search.render(ctx, mx, my, delta);

		String hint = hovered == null ? "Linksklick: an/aus   Rechtsklick: Option   Mausrad: scrollen" : hovered.info;
		ctx.drawCenteredTextWithShadow(textRenderer, hint, width / 2, height - 12, 0xFFFFFFFF);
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
		if (inside(winX + W - 124, winY + 7, 116, 18)) {
			setFocused(search);
			return true;
		}
		setFocused(null);
		if (inside(winX, winY, W, H)) {
			if (inside(winX, winY, W, TOP)) {
				dragWindow = true;
				offX = mouseX - winX;
				offY = mouseY - winY;
				return true;
			}
			for (int c = 0; c < CATS.length; c++) {
				if (inside(winX + 6, winY + 34 + c * 24, SIDE - 10, 21)) {
					tab = c;
					scroll = 0;
					search.setText("");
					return true;
				}
			}
			List<Module> list = shown();
			for (int i = 0; i < list.size(); i++) {
				if (visible(i) && inside(cardX(i), cardY(i), CARD_W, CARD_H)) {
					use(list.get(i), button);
					break;
				}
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

	private void use(Module m, int button) {
		if (m == Modules.OPENSOUNDS) {
			Util.getOperatingSystem().open(Sounds.FOLDER);
		} else if (m == Modules.EMOTES) {
			client.setScreen(new EmoteScreen());
		} else if (m == Modules.FPSMODE) {
			Modules.applyFpsMode();
		} else if (m.setting()) {
			m.nextOption(button == 1 ? -1 : 1);
		} else if (button != 1) {
			m.enabled = !m.enabled;
		} else if (m == Modules.OFFGUARD) {
			client.setScreen(new OffhandScreen());
		} else {
			m.nextOption(1);
			if (m.category == Module.Category.SOUNDS) Sounds.preview(m);
		}
	}

	@Override
	public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
		scroll = Math.max(0, scroll - (int) Math.signum(vertical));
		return true;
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
		if (!search.isFocused() && EternalVisuals.menuKey.matchesKey(input)) {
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
