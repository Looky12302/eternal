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
		GroundFog.render(mc, buf, m, cam, now);
		Mist.render(buf, m, cam, now);
		if (Modules.SKYRING.enabled && !Sky.fogActive()) skyRing(buf, m, cam, now, rgb);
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
			double fall = style == 0 ? -1.2 : style == 1 || style == 3 ? -0.6 : style == 4 ? 0.7 : style == 5 ? 0.3 : Math.sin(now / 700.0 + i) * 0.3;
			double drift = style == 0 ? 0.15 : style == 1 || style == 3 ? 0.7 : 0.45;
			f[0] += Math.sin(now / 900.0 + i) * drift * seconds;
			f[1] += fall * seconds;
			f[2] += Math.cos(now / 1100.0 + i * 1.3) * drift * seconds;

			if (cam.squaredDistanceTo(f[0], f[1], f[2]) < 2) continue;
			Vec3d at = new Vec3d(f[0], f[1], f[2]);
			if (style == 0) {
				if (i % 9 == 0) Glow.sparkle(buf, m, cam, at, 0.08, 220, 0xBFE0FF);
				else Body.dot(buf, m, cam, at, 0.028 + (i % 4) * 0.008, 0xE0FFFFFF);
			} else if (style == 1) {
				petal(buf, m, cam, at, now / 500.0 + i, i);
			} else if (style == 3) {
				leaf(buf, m, cam, at, now / 650.0 + i, i);
			} else if (style == 4) {
				double blink = 0.5 + 0.5 * Math.sin(now / 120.0 + i * 3);
				Body.dot(buf, m, cam, at, 0.09, Glow.argb(90 * blink, 0xFF5A10));
				Body.dot(buf, m, cam, at, 0.022, Glow.argb(150 + 105 * blink, 0xFFD060));
			} else if (style == 5) {
				double size = 0.05 + (i % 5) * 0.012;
				Body.dot(buf, m, cam, at, size * 1.5, 0x30C8E8FF);
				Body.dot(buf, m, cam, at.add(size * 0.4, size * 0.4, 0), size * 0.28, 0xF0FFFFFF);
			} else {
				double blink = 0.5 + 0.5 * Math.sin(now / 260.0 + i * 2);
				Body.dot(buf, m, cam, at, 0.14, Glow.argb(70 * blink, 0xC8FF40));
				Body.dot(buf, m, cam, at, 0.03, Glow.argb(120 + 135 * blink, 0xF8FFC0));
			}
		}
	}

	/** Blütenblatt, das beim Fallen taumelt. */
	private static void petal(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Vec3d p, double turn, int i) {
		double s = 0.07;
		double ax = Math.cos(turn) * s, az = Math.sin(turn) * s, ay = Math.sin(turn * 1.7) * s * 0.7;
		double bx = -Math.sin(turn) * s * 0.55, bz = Math.cos(turn) * s * 0.55, by = Math.cos(turn * 1.3) * s * 0.55;
		int tip = i % 3 == 0 ? 0xE0FFD6EA : 0xE0FF8FC4, root = 0xE0FFF0F8;
		Effects.quad(buf, m, cam, p.x - ax, p.y - ay, p.z - az, root, p.x + bx, p.y + by, p.z + bz, tip,
				p.x + ax, p.y + ay, p.z + az, tip, p.x - bx, p.y - by, p.z - bz, tip);
	}

	private static void leaf(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Vec3d p, double turn, int i) {
		int[] tones = {0xF0E8801C, 0xF0C8401A, 0xF0E8B828, 0xF0A0521E};
		int color = tones[i % tones.length];
		double s = 0.11;
		double ax = Math.cos(turn) * s, az = Math.sin(turn) * s, ay = Math.sin(turn * 1.4) * s * 0.8;
		double bx = -Math.sin(turn) * s * 0.55, bz = Math.cos(turn) * s * 0.55, by = Math.cos(turn * 1.1) * s * 0.55;
		Effects.quad(buf, m, cam, p.x - ax, p.y - ay, p.z - az, color, p.x + bx, p.y + by, p.z + bz, color,
				p.x + ax, p.y + ay, p.z + az, color, p.x - bx, p.y - by, p.z - bz, color);
		Body.line(buf, m, cam, p.add(-ax * 1.35, -ay * 1.35, -az * 1.35), p.add(ax, ay, az), 0.004, 0xF0603010);
	}

	/** Grosser, schräger Ring am Himmel mit Lichtpunkten, die auf ihm laufen. */
	private static void skyRing(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, long now, int rgb) {
		double spin = now / 20000.0;
		int other = Glow.second(rgb);
		double[] size = {0.92, 1.0, 1.1, 1.16};
		double[] strength = {0, 150, 60, 0};
		for (int i = 0; i < 90; i++) {
			double a = spin + Math.PI * 2 * i / 90, b = spin + Math.PI * 2 * (i + 1) / 90;
			double wa = 0.65 + 0.35 * Math.sin(a * 3 - now / 900.0), wb = 0.65 + 0.35 * Math.sin(b * 3 - now / 900.0);
			int ca = Glow.mix(rgb, other, 0.5 + 0.5 * Math.sin(a * 2)), cb = Glow.mix(rgb, other, 0.5 + 0.5 * Math.sin(b * 2));
			for (int k = 0; k < 3; k++) {
				Vec3d p0 = ringPoint(cam, a, size[k]), p1 = ringPoint(cam, b, size[k]);
				Vec3d p2 = ringPoint(cam, b, size[k + 1]), p3 = ringPoint(cam, a, size[k + 1]);
				Effects.quad(buf, m, cam, p0.x, p0.y, p0.z, Glow.argb(strength[k] * wa, ca), p1.x, p1.y, p1.z,
						Glow.argb(strength[k] * wb, cb), p2.x, p2.y, p2.z, Glow.argb(strength[k + 1] * wb, cb), p3.x, p3.y, p3.z,
						Glow.argb(strength[k + 1] * wa, ca));
			}
			Body.line(buf, m, cam, ringPoint(cam, a, 1.0), ringPoint(cam, b, 1.0), 0.12, Glow.argb(200 * wa, 0xFFFFFF));
		}
		for (int i = 0; i < 6; i++) {
			double a = now / 6000.0 + i * Math.PI / 3;
			Glow.sparkle(buf, m, cam, ringPoint(cam, a, 1.0), 2.2, 230, rgb);
		}
	}

	private static Vec3d ringPoint(Vec3d cam, double a, double scale) {
		return new Vec3d(cam.x + Math.cos(a) * 82 * scale, cam.y + 45 + Math.sin(a) * 25 * scale, cam.z + Math.sin(a) * 82 * scale);
	}

	/** Geschliffene Kristalle mit Leuchtschein und Lichtspur. */
	private static void orbit(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, long now, int rgb) {
		if (mc.options.getPerspective().isFirstPerson() || mc.player.isInvisible()) return;
		Vec3d p = mc.player.getLerpedPos(mc.getRenderTickCounter().getTickProgress(true));
		for (int i = 0; i < 5; i++) {
			double a = now / 700.0 + Math.PI * 2 * i / 5;
			Vec3d c = orbitPoint(p, a, now, i);
			Body.dot(buf, m, cam, c, 0.28, Glow.argb(70, rgb));
			Vec3d top = c.add(0, 0.18, 0), bottom = c.add(0, -0.18, 0);
			for (int side = 0; side < 4; side++) {
				double r1 = now / 300.0 + i + side * Math.PI / 2, r2 = r1 + Math.PI / 2;
				Vec3d e1 = c.add(Math.cos(r1) * 0.085, 0, Math.sin(r1) * 0.085);
				Vec3d e2 = c.add(Math.cos(r2) * 0.085, 0, Math.sin(r2) * 0.085);
				// Jede Fläche anders hell, dadurch wirkt der Kristall geschliffen
				double light = 0.5 + 0.5 * Math.cos(r1 + 0.8);
				int face = Glow.argb(235, Glow.mix(rgb, 0xFFFFFF, light * 0.75));
				int dark = Glow.argb(235, Glow.mix(rgb, 0x000000, 0.35 - light * 0.3));
				Effects.quad(buf, m, cam, top.x, top.y, top.z, face, e1.x, e1.y, e1.z, face, e2.x, e2.y, e2.z, face, top.x, top.y, top.z, face);
				Effects.quad(buf, m, cam, bottom.x, bottom.y, bottom.z, dark, e1.x, e1.y, e1.z, dark, e2.x, e2.y, e2.z, dark,
						bottom.x, bottom.y, bottom.z, dark);
			}
			Vec3d last = c;
			for (int k = 1; k <= 7; k++) {
				Vec3d next = orbitPoint(p, a - k * 0.11, now, i);
				Body.line(buf, m, cam, last, next, 0.03 * (1 - k / 8.0), Glow.argb(190 * (1 - k / 8.0), rgb));
				last = next;
			}
		}
	}

	private static Vec3d orbitPoint(Vec3d p, double a, long now, int i) {
		return new Vec3d(p.x + Math.cos(a) * 0.95, p.y + 1.0 + Math.sin(now / 400.0 + i) * 0.25, p.z + Math.sin(a) * 0.95);
	}
}
