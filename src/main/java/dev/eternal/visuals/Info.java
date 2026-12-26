package dev.eternal.visuals;

import java.util.Locale;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.item.ItemStack;

/** Weitere HUD-Anzeigen: Maus, Kompass und kleine Infos. */
final class Info {
	private static final String[] COMPASS = {"S", "SW", "W", "NW", "N", "NO", "O", "SO"};
	private static final long joined = System.currentTimeMillis();
	private static float lastYaw, lastPitch, dotX, dotY;
	private static long lastFrame;

	static void render(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int accent) {
		if (Modules.MOUSE.enabled) mouse(ctx, mc, tr, accent);
		if (Modules.COMPASSBAR.enabled) compass(ctx, mc, tr, accent);

		if (Modules.BIOME.enabled) {
			String biome = mc.world.getBiome(mc.player.getBlockPos()).getKey()
					.map(key -> key.getValue().getPath().replace('_', ' ')).orElse("?");
			text(ctx, tr, Modules.BIOME, "Biom: " + biome);
		}
		if (Modules.DAY.enabled) {
			long time = mc.world.getTimeOfDay();
			long hour = (time / 1000 + 6) % 24, minute = (time % 1000) * 60 / 1000;
			text(ctx, tr, Modules.DAY, String.format(Locale.ROOT, "Tag %d  %02d:%02d", time / 24000 + 1, hour, minute));
		}
		if (Modules.RAM.enabled) {
			Runtime runtime = Runtime.getRuntime();
			long used = (runtime.totalMemory() - runtime.freeMemory()) / 1048576;
			text(ctx, tr, Modules.RAM, "RAM " + used + " / " + runtime.maxMemory() / 1048576 + " MB");
		}
		if (Modules.SERVER.enabled) {
			ServerInfo server = mc.getCurrentServerEntry();
			text(ctx, tr, Modules.SERVER, server == null ? "Einzelspieler" : server.address);
		}
		if (Modules.PLAYTIME.enabled) {
			long seconds = (System.currentTimeMillis() - joined) / 1000;
			text(ctx, tr, Modules.PLAYTIME, String.format(Locale.ROOT, "Spielzeit %d:%02d:%02d", seconds / 3600,
					seconds / 60 % 60, seconds % 60));
		}
		if (Modules.SATURATION.enabled) {
			text(ctx, tr, Modules.SATURATION, String.format(Locale.ROOT, "Sättigung %.1f",
					mc.player.getHungerManager().getSaturationLevel()));
		}
		if (Modules.HELD.enabled) held(ctx, mc, tr);
	}

	private static int px(DrawContext ctx, Module m) {
		return Math.round(m.x * Math.max(0, ctx.getScaledWindowWidth() - m.w));
	}

	private static int py(DrawContext ctx, Module m) {
		return Math.round(m.y * Math.max(0, ctx.getScaledWindowHeight() - m.h));
	}

	private static void text(DrawContext ctx, TextRenderer tr, Module m, String text) {
		m.w = tr.getWidth(text) + 10;
		m.h = 13;
		int x = px(ctx, m), y = py(ctx, m);
		Ui.panel(ctx, x, y, m.w, m.h);
		ctx.drawTextWithShadow(tr, text, x + 6, y + 3, Modules.hudText());
	}

	/** Feld mit Punkt, der deiner Mausbewegung folgt, plus beide Maustasten. */
	private static void mouse(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int accent) {
		long now = System.nanoTime();
		float seconds = Math.min(0.1f, (now - lastFrame) / 1_000_000_000f);
		lastFrame = now;
		float yaw = mc.player.getYaw(), pitch = mc.player.getPitch();
		float goalX = clamp((yaw - lastYaw) * 4f), goalY = clamp((pitch - lastPitch) * 4f);
		lastYaw = yaw;
		lastPitch = pitch;
		float blend = Math.min(1f, seconds * 14f);
		dotX += (goalX - dotX) * blend;
		dotY += (goalY - dotY) * blend;

		Module m = Modules.MOUSE;
		m.w = 48;
		m.h = 64;
		int x = px(ctx, m), y = py(ctx, m);
		Ui.panel(ctx, x, y, 48, 48);
		int cx = x + 24, cy = y + 24;
		ctx.fill(cx, y + 6, cx + 1, y + 42, 0x30FFFFFF);
		ctx.fill(x + 6, cy, x + 42, cy + 1, 0x30FFFFFF);
		Ui.round(ctx, cx - 3 + Math.round(dotX), cy - 3 + Math.round(dotY), 7, 7, accent);
		button(ctx, tr, "L", x, y + 50, mc.options.attackKey.isPressed(), accent);
		button(ctx, tr, "R", x + 25, y + 50, mc.options.useKey.isPressed(), accent);
	}

	private static float clamp(float v) {
		return Math.max(-18f, Math.min(18f, v));
	}

	private static void button(DrawContext ctx, TextRenderer tr, String label, int x, int y, boolean down, int accent) {
		if (down) Ui.round(ctx, x, y, 23, 14, accent);
		else Ui.panel(ctx, x, y, 23, 14);
		ctx.drawCenteredTextWithShadow(tr, label, x + 12, y + 3, 0xFFFFFFFF);
	}

	private static void compass(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int accent) {
		Module m = Modules.COMPASSBAR;
		m.w = 160;
		m.h = 16;
		int x = px(ctx, m), y = py(ctx, m);
		Ui.panel(ctx, x, y, m.w, m.h);
		float yaw = ((mc.player.getYaw() % 360f) + 360f) % 360f;
		for (int i = 0; i < 8; i++) {
			float diff = ((i * 45f - yaw + 540f) % 360f) - 180f;
			if (Math.abs(diff) > 75f) continue;
			ctx.drawCenteredTextWithShadow(tr, COMPASS[i], x + 80 + Math.round(diff), y + 4,
					i == 4 ? accent : Modules.hudText());
		}
		ctx.fill(x + 80, y + 13, x + 81, y + 16, accent);
	}

	private static void held(DrawContext ctx, MinecraftClient mc, TextRenderer tr) {
		ItemStack stack = mc.player.getMainHandStack();
		if (stack.isEmpty()) return;
		int total = 0;
		for (int slot = 0; slot < 36; slot++) {
			ItemStack other = mc.player.getInventory().getStack(slot);
			if (other.isOf(stack.getItem())) total += other.getCount();
		}
		Module m = Modules.HELD;
		m.w = 56;
		m.h = 20;
		int x = px(ctx, m), y = py(ctx, m);
		Ui.panel(ctx, x, y, m.w, m.h);
		ctx.drawItem(stack, x + 4, y + 2);
		String value = stack.isDamageable() ? String.valueOf(stack.getMaxDamage() - stack.getDamage()) : "x" + total;
		ctx.drawTextWithShadow(tr, value, x + 24, y + 6, Modules.hudText());
	}
}
