package dev.eternal.visuals;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

/** Auswahl, welche Items in die Offhand dürfen. */
public final class OffhandScreen extends Screen {
	private static final Item[] COMMON = {Items.TOTEM_OF_UNDYING, Items.SHIELD, Items.GOLDEN_APPLE,
			Items.ENCHANTED_GOLDEN_APPLE, Items.END_CRYSTAL, Items.OBSIDIAN, Items.RESPAWN_ANCHOR, Items.GLOWSTONE,
			Items.ENDER_PEARL, Items.WIND_CHARGE, Items.FIREWORK_ROCKET, Items.EXPERIENCE_BOTTLE, Items.COOKED_BEEF,
			Items.GOLDEN_CARROT, Items.COBWEB, Items.BOW, Items.CROSSBOW, Items.ARROW};
	private static final int COLUMNS = 9, CELL = 24;

	private final List<ItemStack> items = new ArrayList<>();
	private int mouseX, mouseY;

	public OffhandScreen() {
		super(Text.literal("Offhand Guard"));
	}

	@Override
	protected void init() {
		Map<String, ItemStack> found = new LinkedHashMap<>();
		for (Item item : COMMON) add(found, new ItemStack(item));
		if (client.player != null) {
			// Alles aus deinem Inventar kann auch ausgewählt werden
			for (int slot = 0; slot < 36; slot++) add(found, client.player.getInventory().getStack(slot));
			add(found, client.player.getOffHandStack());
		}
		items.clear();
		items.addAll(found.values());
	}

	private static void add(Map<String, ItemStack> found, ItemStack stack) {
		if (!stack.isEmpty()) found.putIfAbsent(OffhandGuard.id(stack), stack.copy());
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
	}

	private int left() {
		return (width - COLUMNS * CELL) / 2;
	}

	@Override
	public void render(DrawContext ctx, int mx, int my, float delta) {
		mouseX = mx;
		mouseY = my;
		ctx.fill(0, 0, width, height, 0x90000000);
		int accent = Modules.uiAccent();
		ctx.drawCenteredTextWithShadow(textRenderer, "Erlaubte Offhand-Items", width / 2, 18, accent);
		ItemStack hovered = null;
		for (int i = 0; i < items.size(); i++) {
			int x = left() + (i % COLUMNS) * CELL, y = 34 + (i / COLUMNS) * CELL;
			ItemStack stack = items.get(i);
			boolean allowed = OffhandGuard.ALLOWED.contains(OffhandGuard.id(stack));
			boolean hover = mx >= x && mx < x + CELL && my >= y && my < y + CELL;
			ctx.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, allowed ? accent : hover ? 0xFF3A3A4A : 0xFF181822);
			ctx.fill(x + 3, y + 3, x + CELL - 3, y + CELL - 3, 0xFF101018);
			ctx.drawItem(stack, x + 4, y + 4);
			if (hover) hovered = stack;
		}
		String text = hovered == null ? "Klick: erlauben / blockieren   Esc: zurück" : hovered.getName().getString()
				+ (OffhandGuard.ALLOWED.contains(OffhandGuard.id(hovered)) ? " (erlaubt)" : " (blockiert)");
		ctx.drawCenteredTextWithShadow(textRenderer, text, width / 2, height - 14, 0xFFFFFFFF);
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		int mx = mouseX, my = mouseY;
		for (int i = 0; i < items.size(); i++) {
			int x = left() + (i % COLUMNS) * CELL, y = 34 + (i / COLUMNS) * CELL;
			if (mx >= x && mx < x + CELL && my >= y && my < y + CELL) {
				String id = OffhandGuard.id(items.get(i));
				if (!OffhandGuard.ALLOWED.remove(id)) OffhandGuard.ALLOWED.add(id);
				return true;
			}
		}
		return false;
	}

	@Override
	public void close() {
		client.setScreen(new ClickGui());
	}

	@Override
	public void removed() {
		Config.save();
	}
}
