package dev.eternal.visuals;

import java.util.Locale;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** SMP-Helfer: Todespunkt, eigener Wegpunkt, Nether-Rechner und Werkzeug-Warnung. */
final class Smp {
	private static final int BG = 0x90101018, WHITE = 0xFFFFFFFF;

	private record Point(double x, double y, double z, Object dimension) {
	}

	private static Point death, waypoint;
	private static boolean wasDead;

	static void tick(MinecraftClient mc) {
		if (mc.world == null || mc.player == null) {
			// Server oder Welt verlassen
			death = waypoint = null;
			return;
		}
		boolean dead = mc.player.isDead();
		if (dead && !wasDead) death = here(mc);
		wasDead = dead;

		while (EternalVisuals.waypointKey.wasPressed()) {
			if (!Modules.WAYPOINT.enabled) continue;
			boolean remove = waypoint != null && waypoint.dimension == mc.world.getRegistryKey()
					&& distance(mc, waypoint) < 5;
			waypoint = remove ? null : here(mc);
			mc.player.sendMessage(Text.literal(remove ? "Wegpunkt gelöscht" : "Wegpunkt gesetzt"), true);
		}
	}

	private static Point here(MinecraftClient mc) {
		return new Point(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.world.getRegistryKey());
	}

	private static double distance(MinecraftClient mc, Point p) {
		double dx = p.x - mc.player.getX(), dz = p.z - mc.player.getZ();
		return Math.sqrt(dx * dx + dz * dz);
	}

	static void renderWorld(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, int rgb) {
		if (Modules.DEATH.enabled) beacon(mc, buf, m, cam, death, 0xFF4040);
		if (Modules.WAYPOINT.enabled) beacon(mc, buf, m, cam, waypoint, rgb);
	}

	/** Lichtstrahl am gespeicherten Punkt. Liegt er weit weg, wird er näher in seiner Richtung gezeichnet. */
	private static void beacon(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Point p, int rgb) {
		if (p == null || p.dimension != mc.world.getRegistryKey()) return;
		double dx = p.x - cam.x, dz = p.z - cam.z;
		double d = Math.sqrt(dx * dx + dz * dz);
		if (d < 3) return;
		double scale = Math.min(1, 96 / d);
		double x = cam.x + dx * scale, z = cam.z + dz * scale, w = 0.25;
		int bottom = 0xA0000000 | rgb;
		Effects.quad(buf, m, cam, x - w, p.y, z, bottom, x + w, p.y, z, bottom, x + w, p.y + 120, z, rgb, x - w, p.y + 120, z, rgb);
		Effects.quad(buf, m, cam, x, p.y, z - w, bottom, x, p.y, z + w, bottom, x, p.y + 120, z + w, rgb, x, p.y + 120, z - w, rgb);
	}

	static void renderHud(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int accent, boolean editing) {
		point(ctx, mc, tr, Modules.DEATH, "Tod", death, 0xFFFF6060, editing);
		point(ctx, mc, tr, Modules.WAYPOINT, "Wegpunkt", waypoint, accent, editing);

		if (Modules.NETHER.enabled) {
			boolean nether = mc.world.getRegistryKey() == World.NETHER;
			double factor = nether ? 8 : 0.125;
			label(ctx, tr, Modules.NETHER, String.format(Locale.ROOT, "%s: %.0f / %.0f", nether ? "Overworld" : "Nether",
					mc.player.getX() * factor, mc.player.getZ() * factor), accent);
		}
		if (Modules.TOOLWARN.enabled) {
			ItemStack tool = mc.player.getMainHandStack();
			if (tool.isDamageable() && tool.getMaxDamage() - tool.getDamage() < tool.getMaxDamage() * 0.1) {
				ctx.drawCenteredTextWithShadow(tr, "Werkzeug geht gleich kaputt!", ctx.getScaledWindowWidth() / 2,
						ctx.getScaledWindowHeight() / 2 - 42, 0xFFFFAA30);
			}
		}
	}

	private static void point(DrawContext ctx, MinecraftClient mc, TextRenderer tr, Module m, String name, Point p,
			int color, boolean editing) {
		if (!m.enabled) return;
		if (p == null) {
			if (editing) label(ctx, tr, m, name, color);
			return;
		}
		String text = p.dimension == mc.world.getRegistryKey()
				? String.format(Locale.ROOT, "%s: %.0f %.0f %.0f  (%.0f m)", name, p.x, p.y, p.z, distance(mc, p))
				: String.format(Locale.ROOT, "%s: %.0f %.0f %.0f  (andere Welt)", name, p.x, p.y, p.z);
		label(ctx, tr, m, text, color);
	}

	private static void label(DrawContext ctx, TextRenderer tr, Module m, String text, int color) {
		m.w = tr.getWidth(text) + 10;
		m.h = 13;
		int x = Math.round(m.x * Math.max(0, ctx.getScaledWindowWidth() - m.w));
		int y = Math.round(m.y * Math.max(0, ctx.getScaledWindowHeight() - m.h));
		ctx.fill(x, y, x + m.w, y + m.h, BG);
		ctx.drawTextWithShadow(tr, text, x + 5, y + 3, color);
	}
}
