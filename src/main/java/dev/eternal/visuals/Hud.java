package dev.eternal.visuals;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;

/**
 * Alle HUD-Elemente. Texte werden nur 10x pro Sekunde neu gebaut statt in jedem Frame,
 * das spart bei hohen FPS viel Arbeit.
 */
public final class Hud {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private static final Label fps = new Label(), coords = new Label(), ping = new Label(), cps = new Label(),
			speed = new Label(), clock = new Label();
	private static final Label[] armor = {new Label(), new Label(), new Label(), new Label()};
	private static final List<Label> potions = new ArrayList<>();
	private static final List<Label> list = new ArrayList<>();
	private static final Clicks left = new Clicks(), right = new Clicks();
	private static long nextUpdate;
	private static double blocksPerSecond;

	private static final class Label {
		String text = "";
		int width;

		void set(TextRenderer tr, String value) {
			if (!value.equals(text)) {
				text = value;
				width = tr.getWidth(value);
			}
		}
	}

	private static final class Clicks {
		private final long[] times = new long[40];
		private int next;
		private boolean down;

		void poll(boolean pressed, long now) {
			if (pressed && !down) {
				times[next] = now;
				next = (next + 1) % times.length;
			}
			down = pressed;
		}

		int count(long now) {
			int n = 0;
			for (long t : times) if (t != 0 && now - t < 1_000_000_000L) n++;
			return n;
		}
	}

	static void tick(MinecraftClient mc) {
		if (mc.player == null) return;
		double dx = mc.player.getX() - mc.player.lastX;
		double dz = mc.player.getZ() - mc.player.lastZ;
		blocksPerSecond = Math.sqrt(dx * dx + dz * dz) * 20;
	}

	static void render(DrawContext ctx, RenderTickCounter counter) {
		MinecraftClient mc = MinecraftClient.getInstance();
				if (mc.player == null || mc.options.hudHidden || mc.debugHudEntryList.isF3Enabled()) return;
		TextRenderer tr = mc.textRenderer;
		boolean editing = mc.currentScreen instanceof ClickGui;
		long now = System.nanoTime();
		left.poll(mc.options.attackKey.isPressed(), now);
		right.poll(mc.options.useKey.isPressed(), now);
		if (now >= nextUpdate) {
			nextUpdate = now + 100_000_000L;
			update(mc, tr, now);
		}

		int accent = Modules.uiAccent();
		if (Modules.WATERMARK.enabled) {
			String mark = "∞";
			String name = "Eternal Visuals";
			int mw = tr.getWidth(mark);
			box(ctx, Modules.WATERMARK, mw + tr.getWidth(name) + 14, 15, accent);
			int x = px(ctx, Modules.WATERMARK), y = py(ctx, Modules.WATERMARK);
			ctx.drawTextWithShadow(tr, mark, x + 5, y + 4, accent);
			ctx.drawTextWithShadow(tr, name, x + mw + 9, y + 4, Modules.hudText());
		}
		text(ctx, tr, Modules.FPS, fps, accent);
		text(ctx, tr, Modules.COORDS, coords, accent);
		text(ctx, tr, Modules.PING, ping, accent);
		text(ctx, tr, Modules.CPS, cps, accent);
		text(ctx, tr, Modules.SPEED, speed, accent);
		text(ctx, tr, Modules.CLOCK, clock, accent);
		if (Modules.KEYS.enabled) keystrokes(ctx, mc, tr, accent);
		if (Modules.ARMOR.enabled) armor(ctx, mc, tr, editing);
		if (Modules.POTIONS.enabled) lines(ctx, tr, Modules.POTIONS, potions, editing ? "Potion HUD" : null, accent);
		Pvp.render(ctx, mc, tr, accent, editing);
		Combat.render(ctx, mc, tr, accent);
		Info.render(ctx, mc, tr, accent);
		Smp.renderHud(ctx, mc, tr, accent, editing);
		if (Modules.LIST.enabled) lines(ctx, tr, Modules.LIST, list, editing ? "Modulliste" : null, accent);
	}

	private static void update(MinecraftClient mc, TextRenderer tr, long now) {
		int f = mc.getCurrentFps();
		fps.set(tr, f + " FPS  " + String.format(Locale.ROOT, "%.2f ms", 1000.0 / Math.max(1, f)));
		coords.set(tr, String.format(Locale.ROOT, "XYZ %.0f %.0f %.0f  %s", mc.player.getX(), mc.player.getY(),
				mc.player.getZ(), mc.player.getHorizontalFacing().name()));
		PlayerListEntry entry = mc.getNetworkHandler() == null ? null
				: mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
		ping.set(tr, "Ping " + (entry == null ? 0 : entry.getLatency()) + " ms");
		cps.set(tr, "CPS " + left.count(now) + " | " + right.count(now));
		speed.set(tr, String.format(Locale.ROOT, "%.2f B/s", blocksPerSecond));
		LocalTime t = LocalTime.now();
		clock.set(tr, String.format("%02d:%02d", t.getHour(), t.getMinute()));

		for (int i = 0; i < SLOTS.length; i++) {
			ItemStack stack = mc.player.getEquippedStack(SLOTS[i]);
			armor[i].set(tr, stack.isDamageable()
					? (100 * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage()) + "%" : "");
		}

		potions.clear();
		for (StatusEffectInstance e : mc.player.getStatusEffects()) {
			int s = e.getDuration() / 20;
			String time = e.isInfinite() ? "∞" : String.format("%d:%02d", s / 60, s % 60);
			String level = e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "";
			potions.add(label(tr, e.getEffectType().value().getName().getString() + level + "  " + time));
		}

		list.clear();
		for (Module m : Modules.ALL) {
			if (m.enabled && !m.movable() && (m.category == Module.Category.VISUAL || m.category == Module.Category.EFFECTS || m.category == Module.Category.PVP || m.category == Module.Category.SMP)) list.add(label(tr, m.name));
		}
		list.sort(Comparator.comparingInt((Label l) -> l.width).reversed());
		// Nicht länger als der Bildschirm
		if (list.size() > 14) list.subList(14, list.size()).clear();
	}

	private static Label label(TextRenderer tr, String s) {
		Label l = new Label();
		l.set(tr, s);
		return l;
	}

	private static int px(DrawContext ctx, Module m) {
		return Math.round(m.x * Math.max(0, ctx.getScaledWindowWidth() - m.w));
	}

	private static int py(DrawContext ctx, Module m) {
		return Math.round(m.y * Math.max(0, ctx.getScaledWindowHeight() - m.h));
	}

	private static void box(DrawContext ctx, Module m, int w, int h, int accent) {
		m.w = w;
		m.h = h;
		int x = px(ctx, m), y = py(ctx, m);
		Ui.panel(ctx, x, y, w, h);
	}

	private static void text(DrawContext ctx, TextRenderer tr, Module m, Label l, int accent) {
		if (!m.enabled) return;
		box(ctx, m, l.width + 10, 13, accent);
		ctx.drawTextWithShadow(tr, l.text, px(ctx, m) + 6, py(ctx, m) + 3, Modules.hudText());
	}

	private static void lines(DrawContext ctx, TextRenderer tr, Module m, List<Label> items, String sample, int accent) {
		if (items.isEmpty() && sample == null) return;
		int max = sample == null ? 0 : tr.getWidth(sample);
		for (Label l : items) max = Math.max(max, l.width);
		m.w = max + 8;
		m.h = Math.max(1, items.size()) * 11;
		int x = px(ctx, m), y = py(ctx, m);
		boolean alignRight = m.x > 0.5f;
		if (items.isEmpty()) ctx.drawTextWithShadow(tr, sample, x + 4, y + 2, accent);
		for (int i = 0; i < items.size(); i++) {
			Label l = items.get(i);
			int lx = alignRight ? x + m.w - l.width - 8 : x;
			Ui.panel(ctx, lx, y + i * 11, l.width + 8, 11);
			ctx.drawTextWithShadow(tr, l.text, lx + 4, y + i * 11 + 2, accent);
		}
	}

	private static void keystrokes(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int accent) {
		Module m = Modules.KEYS;
		m.w = 62;
		m.h = 77;
		int x = px(ctx, m), y = py(ctx, m);
		key(ctx, tr, "W", x + 21, y, 20, 20, mc.options.forwardKey.isPressed(), accent);
		key(ctx, tr, "A", x, y + 21, 20, 20, mc.options.leftKey.isPressed(), accent);
		key(ctx, tr, "S", x + 21, y + 21, 20, 20, mc.options.backKey.isPressed(), accent);
		key(ctx, tr, "D", x + 42, y + 21, 20, 20, mc.options.rightKey.isPressed(), accent);
		key(ctx, tr, "LMB", x, y + 42, 31, 20, mc.options.attackKey.isPressed(), accent);
		key(ctx, tr, "RMB", x + 32, y + 42, 30, 20, mc.options.useKey.isPressed(), accent);
		key(ctx, tr, "—", x, y + 63, 62, 14, mc.options.jumpKey.isPressed(), accent);
	}

	private static void key(DrawContext ctx, TextRenderer tr, String s, int x, int y, int w, int h, boolean down, int accent) {
		if (down) Ui.round(ctx, x, y, w, h, accent);
		else Ui.panel(ctx, x, y, w, h);
		ctx.drawCenteredTextWithShadow(tr, s, x + w / 2, y + (h - 8) / 2, Modules.hudText());
	}

	private static void armor(DrawContext ctx, MinecraftClient mc, TextRenderer tr, boolean editing) {
		Module m = Modules.ARMOR;
		m.w = 4 * 26;
		m.h = 26;
		int x = px(ctx, m), y = py(ctx, m);
		if (editing) ctx.drawTextWithShadow(tr, "Armor HUD", x + 2, y + 2, Modules.hudText());
		for (int i = 0; i < SLOTS.length; i++) {
			ItemStack stack = mc.player.getEquippedStack(SLOTS[i]);
			if (stack.isEmpty()) continue;
			ctx.drawItem(stack, x + i * 26 + 5, y);
			ctx.drawCenteredTextWithShadow(tr, armor[i].text, x + i * 26 + 13, y + 17, Modules.hudText());
		}
	}
}
