package dev.eternal.visuals;

import java.util.Random;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Herzen über Köpfen, Atmosphäre, Himmelsring und kreisende Splitter. */
final class World3d {
	private static final Random RANDOM = new Random();
	private static final int FLAKES = 140;
	private static final double[][] flakes = new double[FLAKES][3];
	private static final boolean[] placed = new boolean[FLAKES];
	private static long lastFrame;

	/** Herz als Pixelbild: Zeile, linke Kante, rechte Kante (7 breit, 6 hoch). */
	private static final int[][] HEART = {{0, 1, 3}, {0, 4, 6}, {1, 0, 7}, {2, 0, 7}, {3, 1, 6}, {4, 2, 5}, {5, 3, 4}};

	static void render(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, long now, int rgb) {
		long nanos = System.nanoTime();
		double seconds = Math.min(0.1, (nanos - lastFrame) / 1_000_000_000.0);
		lastFrame = nanos;

		if (Modules.HEARTS.enabled) hearts(mc, buf, m, cam);
		if (Modules.ATMOSPHERE.enabled) atmosphere(buf, m, cam, now, seconds, rgb);
		if (Modules.SKYRING.enabled) skyRing(buf, m, cam, now, rgb);
		if (Modules.ORBIT.enabled) orbit(mc, buf, m, cam, now, rgb);
	}

	/** Wird mit Tiefentest gezeichnet, hinter Wänden sieht man also nichts. */
	private static void hearts(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam) {
		if (Modules.HEARTS.option == 0) {
			for (PlayerEntity player : mc.world.getPlayers()) bar(mc, buf, m, cam, player);
		} else {
			for (Entity e : mc.world.getEntities()) {
				if (e instanceof LivingEntity living && !(e instanceof ArmorStandEntity)) bar(mc, buf, m, cam, living);
			}
		}
	}

	private static void bar(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, LivingEntity e) {
		if (e == mc.player || e.isInvisible() || !e.isAlive() || mc.player.squaredDistanceTo(e) > 32 * 32) return;
		Vec3d p = e.getLerpedPos(mc.getRenderTickCounter().getTickProgress(true));
		double tx = cam.x - p.x, tz = cam.z - p.z;
		double flat = Math.sqrt(tx * tx + tz * tz);
		if (flat < 0.1) return;
		double rx = tz / flat, rz = -tx / flat; // nach rechts auf dem Bildschirm
		double fx = tx / flat * 0.004, fz = tz / flat * 0.004; // Füllung minimal vor den Hintergrund

		double pixel = 0.018;
		double base = p.y + e.getHeight() + 0.8;
		// Höchstens 10 Herzen pro Reihe; bei sehr starken Mobs wird umgerechnet
		float max = Math.max(1f, e.getMaxHealth());
		float perHeart = Math.max(2f, max / 10f);
		int total = (int) Math.ceil(max / perHeart);
		row(buf, m, cam, p, base, rx, rz, fx, fz, pixel, total, e.getHealth() / perHeart, 0xFFFF2A3C);
		float extra = e.getAbsorptionAmount() / 2f;
		if (extra > 0) {
			int gold = Math.min(10, (int) Math.ceil(extra));
			row(buf, m, cam, p, base + pixel * 8, rx, rz, fx, fz, pixel, gold, extra, 0xFFFFC83C);
		}
	}

	private static void row(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Vec3d p, double base, double rx,
			double rz, double fx, double fz, double pixel, int count, float filled, int color) {
		double width = count * 8 - 1;
		for (int i = 0; i < count; i++) {
			double start = i * 8 - width / 2;
			heart(buf, m, cam, p.x, base, p.z, rx, rz, start, pixel, 7, 0xC0202028);
			double part = Math.max(0, Math.min(1, filled - i));
			if (part > 0) heart(buf, m, cam, p.x + fx, base, p.z + fz, rx, rz, start, pixel, part * 7, color);
		}
	}

	private static void heart(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, double x, double y, double z,
			double rx, double rz, double start, double pixel, double limit, int color) {
		for (int[] line : HEART) {
			double left = line[1], right = Math.min(line[2], limit);
			if (right <= left) continue;
			double a = (start + left) * pixel, b = (start + right) * pixel;
			double top = y + (6 - line[0]) * pixel, bottom = top - pixel;
			Effects.quad(buf, m, cam, x + rx * a, bottom, z + rz * a, color, x + rx * b, bottom, z + rz * b, color,
					x + rx * b, top, z + rz * b, color, x + rx * a, top, z + rz * a, color);
		}
	}

	private static void atmosphere(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, long now, double seconds, int rgb) {
		int style = Modules.ATMOSPHERE.option;
		for (int i = 0; i < FLAKES; i++) {
			double[] f = flakes[i];
			if (!placed[i] || Math.abs(f[0] - cam.x) > 14 || Math.abs(f[1] - cam.y) > 9 || Math.abs(f[2] - cam.z) > 14) {
				f[0] = cam.x + (RANDOM.nextDouble() - 0.5) * 28;
				f[1] = cam.y + (RANDOM.nextDouble() - 0.5) * 18;
				f[2] = cam.z + (RANDOM.nextDouble() - 0.5) * 28;
				placed[i] = true;
			}
			// Schnee fällt, Blüten fallen und treiben, Glühwürmchen schwirren
			double fall = style == 0 ? -1.2 : style == 1 ? -0.6 : Math.sin(now / 700.0 + i) * 0.3;
			double drift = style == 0 ? 0.15 : style == 1 ? 0.7 : 0.45;
			f[0] += Math.sin(now / 900.0 + i) * drift * seconds;
			f[1] += fall * seconds;
			f[2] += Math.cos(now / 1100.0 + i * 1.3) * drift * seconds;

			if (cam.squaredDistanceTo(f[0], f[1], f[2]) < 2) continue;
			double s = style == 1 ? 0.06 : 0.03;
			int color = style == 0 ? 0xD0FFFFFF : style == 1 ? 0xD0FFA8D0
					: ((int) (130 + 100 * Math.sin(now / 200.0 + i * 2)) << 24) | 0xD8FF60;
			double turn = now / 400.0 + i;
			double ax = Math.cos(turn) * s, az = Math.sin(turn) * s;
			Effects.quad(buf, m, cam, f[0] - ax, f[1], f[2] - az, color, f[0], f[1] - s, f[2], color,
					f[0] + ax, f[1], f[2] + az, color, f[0], f[1] + s, f[2], color);
		}
	}

	/** Grosser, schräger Ring am Himmel, der sich langsam dreht. */
	private static void skyRing(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, long now, int rgb) {
		double spin = now / 20000.0;
		for (int i = 0; i < 72; i++) {
			double a = spin + Math.PI * 2 * i / 72, b = spin + Math.PI * 2 * (i + 1) / 72;
			int ca = ((int) (90 + 70 * Math.sin(a * 3)) << 24) | rgb, cb = ((int) (90 + 70 * Math.sin(b * 3)) << 24) | rgb;
			Effects.quad(buf, m, cam,
					cam.x + Math.cos(a) * 80, cam.y + 45 + Math.sin(a) * 25, cam.z + Math.sin(a) * 80, ca,
					cam.x + Math.cos(b) * 80, cam.y + 45 + Math.sin(b) * 25, cam.z + Math.sin(b) * 80, cb,
					cam.x + Math.cos(b) * 88, cam.y + 48 + Math.sin(b) * 27, cam.z + Math.sin(b) * 88, rgb,
					cam.x + Math.cos(a) * 88, cam.y + 48 + Math.sin(a) * 27, cam.z + Math.sin(a) * 88, rgb);
		}
	}

	private static void orbit(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, long now, int rgb) {
		if (mc.options.getPerspective().isFirstPerson() || mc.player.isInvisible()) return;
		Vec3d p = mc.player.getLerpedPos(mc.getRenderTickCounter().getTickProgress(true));
		int c = 0xE0000000 | rgb;
		for (int i = 0; i < 5; i++) {
			double a = now / 700.0 + Math.PI * 2 * i / 5;
			double x = p.x + Math.cos(a) * 0.95, z = p.z + Math.sin(a) * 0.95;
			double y = p.y + 1.0 + Math.sin(now / 400.0 + i) * 0.25;
			Effects.quad(buf, m, cam, x - 0.07, y, z, c, x, y - 0.16, z, c, x + 0.07, y, z, c, x, y + 0.16, z, c);
			Effects.quad(buf, m, cam, x, y, z - 0.07, c, x, y - 0.16, z, c, x, y, z + 0.07, c, x, y + 0.16, z, c);
		}
	}
}
