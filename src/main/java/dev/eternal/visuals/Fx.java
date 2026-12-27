package dev.eternal.visuals;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

/** Grosse Kill-Effekte, Heiligenschein, Flügel, Polarlicht und Sternschnuppen. */
final class Fx {
	private static final Random RANDOM = new Random();
	private static final long KILL_TIME = 1600, STAR_TIME = 900;

	private record Kill(double x, double y, double z, int style, long start) {
	}

	private record Star(double x, double y, double z, double dx, double dz, long start) {
	}

	private static final List<Kill> kills = new ArrayList<>();
	private static final List<Star> stars = new ArrayList<>();
	private static long nextStar;

	static void clear() {
		kills.clear();
		stars.clear();
	}

	static void kill(LivingEntity e) {
		int style = Modules.KILLFX.option;
		if (style == 4) style = RANDOM.nextInt(4); // Zufall
		kills.add(new Kill(e.getX(), e.getY(), e.getZ(), style, System.currentTimeMillis()));
	}

	static void render(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, long now, int rgb) {
		kills.removeIf(k -> now - k.start() > KILL_TIME);
		for (Kill k : kills) drawKill(buf, m, cam, k, now, rgb);

		Vec3d p = mc.player.getLerpedPos(mc.getRenderTickCounter().getTickProgress(true));
		if (!mc.options.getPerspective().isFirstPerson() && !mc.player.isInvisible()) {
			if (Modules.HALO.enabled) {
				double y = p.y + mc.player.getHeight() + 0.3 + Math.sin(now / 400.0) * 0.04;
				Glow.ring(buf, m, cam, p.x, y, p.z, 0.32, 0.12, 245, rgb, now);
				Glow.wall(buf, m, cam, p.x, y, p.z, 0.32, 0.14, 130, rgb, now);
				for (int i = 0; i < 4; i++) {
					double a = now / 500.0 + i * Math.PI / 2;
					Glow.sparkle(buf, m, cam, new Vec3d(p.x + Math.cos(a) * 0.32, y, p.z + Math.sin(a) * 0.32), 0.07, 220, rgb);
				}
			}
			if (Modules.WINGS.enabled) Wings.render(mc, buf, m, cam, p, now, rgb);
		}
		if (Modules.AURA.enabled) {
			double pulse = 0.75 + Math.sin(now / 300.0) * 0.08;
			Glow.ring(buf, m, cam, p.x, p.y + 0.03, p.z, pulse, 0.35, 220, rgb, now);
			Glow.ring(buf, m, cam, p.x, p.y + 0.035, p.z, pulse * 0.55, 0.12, 150, Glow.second(rgb), now);
			Glow.wall(buf, m, cam, p.x, p.y + 0.03, p.z, pulse, 0.35, 90, rgb, now);
			// Drehende Strahlen und aufsteigende Funken
			for (int i = 0; i < 6; i++) {
				double a1 = now / 900.0 + i * Math.PI / 3;
				Glow.line(buf, m, cam, new Vec3d(p.x + Math.cos(a1) * pulse * 0.6, p.y + 0.04, p.z + Math.sin(a1) * pulse * 0.6),
						new Vec3d(p.x + Math.cos(a1) * pulse * 0.95, p.y + 0.04, p.z + Math.sin(a1) * pulse * 0.95), 0.012, 200, rgb);
				double rise = (now / 1400.0 + i / 6.0) % 1.0;
				Glow.sparkle(buf, m, cam, new Vec3d(p.x + Math.cos(-a1) * pulse, p.y + rise * 1.6, p.z + Math.sin(-a1) * pulse),
						0.07 * (1 - rise), 230 * (1 - rise), rgb);
			}
		}
		if (Modules.AURORA.enabled) aurora(buf, m, cam, now, rgb);
		if (Modules.STARS.enabled) shootingStars(buf, m, cam, now, rgb);
	}

	private static void circle(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, double x, double y, double z,
			double inner, double outer, int innerColor, int outerColor) {
		for (int i = 0; i < 32; i++) {
			double a = Math.PI * 2 * i / 32, b = Math.PI * 2 * (i + 1) / 32;
			Effects.quad(buf, m, cam,
					x + Math.cos(a) * inner, y, z + Math.sin(a) * inner, innerColor,
					x + Math.cos(a) * outer, y, z + Math.sin(a) * outer, outerColor,
					x + Math.cos(b) * outer, y, z + Math.sin(b) * outer, outerColor,
					x + Math.cos(b) * inner, y, z + Math.sin(b) * inner, innerColor);
		}
	}

	/** Runde Säule, unten kräftig und oben ausgeblendet. */
	private static void column(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Kill k, double radius,
			double height, double turn, int bottom, int top) {
		for (int i = 0; i < 16; i++) {
			double a = turn + Math.PI * 2 * i / 16, b = turn + Math.PI * 2 * (i + 1) / 16;
			double x1 = k.x() + Math.cos(a) * radius, z1 = k.z() + Math.sin(a) * radius;
			double x2 = k.x() + Math.cos(b) * radius, z2 = k.z() + Math.sin(b) * radius;
			Effects.quad(buf, m, cam, x1, k.y(), z1, bottom, x2, k.y(), z2, bottom,
					x2, k.y() + height, z2, top, x1, k.y() + height, z1, top);
		}
	}

	private static void drawKill(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Kill k, long now, int rgb) {
		double t = (now - k.start()) / (double) KILL_TIME;
		int alpha = (int) (255 * (1 - t));
		int solid = (alpha << 24) | rgb, soft = ((alpha / 3) << 24) | rgb, white = (alpha << 24) | 0xFFFFFF;
		double grow = 1 - Math.pow(1 - t, 3);
		Glow.ring(buf, m, cam, k.x(), k.y() + 0.08, k.z(), grow * 4.5, 0.8, alpha, rgb, now);
		for (int i = 0; i < 24; i++) {
			double a = i * 2.4, up = 0.4 + (i % 5) * 0.35;
			double reach = grow * (1.2 + (i % 3) * 0.7);
			Glow.sparkle(buf, m, cam, new Vec3d(k.x() + Math.cos(a) * reach, k.y() + 1 + up * grow - t * t * 2,
					k.z() + Math.sin(a) * reach), 0.16 * (1 - t), alpha, rgb);
		}

		if (k.style() == 0) { // Mega-Blitz: flackernde, dicke Zacken vom Himmel
			Random shape = new Random(k.start() + (now - k.start()) / 90);
			for (int strand = 0; strand < 3; strand++) {
				double x = k.x(), z = k.z(), y = k.y();
				for (int i = 0; i < 20; i++) {
					double nx = x + (shape.nextDouble() - 0.5) * 2.2, nz = z + (shape.nextDouble() - 0.5) * 2.2;
					double w = strand == 0 ? 0.3 : 0.08;
					beam(buf, m, cam, x, y, z, nx, y + 3, nz, w * 2.5, soft);
					beam(buf, m, cam, x, y, z, nx, y + 3, nz, w * 0.6, strand == 0 ? white : solid);
					x = nx;
					z = nz;
					y += 3;
				}
			}
			circle(buf, m, cam, k.x(), k.y() + 0.05, k.z(), grow * 4, grow * 5, rgb, solid);
		} else if (k.style() == 1) { // Lichtturm
			double height = 60 * Math.min(1, t * 4);
			column(buf, m, cam, k, 0.35, height, 0, white, rgb);
			column(buf, m, cam, k, 0.9, height, t * 4, solid, rgb);
			column(buf, m, cam, k, 1.6, height * 0.6, -t * 3, soft, rgb);
			circle(buf, m, cam, k.x(), k.y() + 0.05, k.z(), grow * 3, grow * 3.6, rgb, solid);
		} else if (k.style() == 2) { // Spirale
			for (int i = 0; i < 90; i++) {
				double a = i * 0.28 + t * 9, y = k.y() + i * 0.07 * grow * 1.4, r = 1.3 - i * 0.01;
				for (int side = 0; side < 2; side++) {
					double x = k.x() + Math.cos(a + side * Math.PI) * r, z = k.z() + Math.sin(a + side * Math.PI) * r;
					diamond(buf, m, cam, x, y, z, 0.09, side == 0 ? solid : white);
				}
			}
		} else { // Ringe
			for (int i = 0; i < 4; i++) {
				double r = grow * (2 + i);
				circle(buf, m, cam, k.x(), k.y() + 0.2 + i * 0.5, k.z(), r, r + 0.2, rgb, solid);
			}
		}
	}

	private static void diamond(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, double x, double y, double z,
			double s, int c) {
		Effects.quad(buf, m, cam, x - s, y, z, c, x, y - s, z, c, x + s, y, z, c, x, y + s, z, c);
		Effects.quad(buf, m, cam, x, y, z - s, c, x, y - s, z, c, x, y, z + s, c, x, y + s, z, c);
	}

	private static void beam(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, double x1, double y1, double z1,
			double x2, double y2, double z2, double w, int c) {
		Effects.quad(buf, m, cam, x1 - w, y1, z1, c, x1 + w, y1, z1, c, x2 + w, y2, z2, c, x2 - w, y2, z2, c);
		Effects.quad(buf, m, cam, x1, y1, z1 - w, c, x1, y1, z1 + w, c, x2, y2, z2 + w, c, x2, y2, z2 - w, c);
	}

	private static void aurora(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, long now, int rgb) {
		double time = now / 4000.0;
		for (int band = 0; band < 3; band++) {
			double z = cam.z - 70 + band * 55, y = cam.y + 45 + band * 6;
			for (int i = 0; i < 40; i++) {
				double x1 = cam.x - 100 + i * 5, x2 = x1 + 5;
				double w1 = Math.sin(i * 0.35 + time + band * 2) * 9, w2 = Math.sin((i + 1) * 0.35 + time + band * 2) * 9;
				// An den Enden ausblenden
				int a1 = (int) (110 * Math.sin(Math.PI * i / 40)), a2 = (int) (110 * Math.sin(Math.PI * (i + 1) / 40));
				Effects.quad(buf, m, cam,
						x1, y + w1 * 0.3, z + w1, (a1 << 24) | rgb,
						x2, y + w2 * 0.3, z + w2, (a2 << 24) | rgb,
						x2, y + 16 + w2 * 0.5, z + w2, rgb,
						x1, y + 16 + w1 * 0.5, z + w1, rgb);
			}
		}
	}

	private static void shootingStars(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, long now, int rgb) {
		if (now >= nextStar) {
			nextStar = now + 600 + RANDOM.nextInt(2000);
			double a = RANDOM.nextDouble() * Math.PI * 2;
			stars.add(new Star(cam.x + Math.cos(a) * 60, cam.y + 30 + RANDOM.nextDouble() * 30, cam.z + Math.sin(a) * 60,
					-Math.sin(a), Math.cos(a), now));
		}
		stars.removeIf(s -> now - s.start() > STAR_TIME);
		for (Star s : stars) {
			double t = (now - s.start()) / (double) STAR_TIME;
			double hx = s.x() + s.dx() * t * 40, hy = s.y() - t * 18, hz = s.z() + s.dz() * t * 40;
			int head = ((int) (255 * (1 - t)) << 24) | 0xFFFFFF;
			beam(buf, m, cam, hx, hy, hz, hx - s.dx() * 7, hy + 3.2, hz - s.dz() * 7, 0.12, head);
		}
	}
}
