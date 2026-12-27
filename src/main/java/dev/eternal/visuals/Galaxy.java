package dev.eternal.visuals;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Sterne, Milchstrasse, Nebelwolken und Polarlicht-Vorhänge hinter der Welt. */
final class Galaxy {
	/** Richtung am Himmel, zwei Achsen quer dazu, Grösse und Farbe. */
	private record Sprite(Vec3d dir, Vec3d a, Vec3d b, double size, int color, double phase) {
	}

	private static final List<Sprite> stars = new ArrayList<>(), band = new ArrayList<>(), clouds = new ArrayList<>();

	static {
		Random r = new Random(1234);
		// Ebene der Milchstrasse, schräg über den Himmel
		Vec3d u = new Vec3d(1, 0.15, 0.3).normalize();
		Vec3d v = new Vec3d(-0.2, 0.85, 0.5).normalize();
		v = v.subtract(u.multiply(u.dotProduct(v))).normalize();
		Vec3d n = u.crossProduct(v);

		int[] tints = {0xFFFFFF, 0xFFFFFF, 0xBFD4FF, 0xFFE4C0, 0xE0C8FF};
		for (int i = 0; i < 2100; i++) {
			boolean inBand = i % 2 == 0;
			Vec3d dir;
			if (inBand) {
				double angle = r.nextDouble() * Math.PI * 2;
				dir = u.multiply(Math.cos(angle)).add(v.multiply(Math.sin(angle))).add(n.multiply(r.nextGaussian() * 0.11)).normalize();
			} else {
				dir = new Vec3d(r.nextGaussian(), Math.abs(r.nextGaussian()), r.nextGaussian()).normalize();
			}
			if (dir.y < -0.05) continue;
			double size = i % 41 == 0 ? 0.0042 : 0.0008 + r.nextDouble() * 0.0012;
			stars.add(sprite(dir, size, tints[r.nextInt(tints.length)], r.nextDouble() * 6.28));
		}

		int[] bandColors = {0x8A4DFF, 0x3D6BFF, 0xFF5FC8, 0xB0A0FF};
		for (int i = 0; i < 110; i++) {
			double angle = Math.PI * 2 * i / 110 + r.nextDouble() * 0.05;
			Vec3d dir = u.multiply(Math.cos(angle)).add(v.multiply(Math.sin(angle))).add(n.multiply(r.nextGaussian() * 0.06)).normalize();
			if (dir.y < -0.1) continue;
			band.add(sprite(dir, 0.07 + r.nextDouble() * 0.11, bandColors[r.nextInt(bandColors.length)], 0));
		}

		int[] cloudColors = {0xC23BFF, 0x2F8CFF, 0xFF3D8A, 0x23D6C0};
		// Wenige Gruppen aus mehreren weichen Flecken
		for (int group = 0; group < 6; group++) {
			Vec3d center = new Vec3d(r.nextGaussian(), 0.2 + r.nextDouble(), r.nextGaussian()).normalize();
			int color = cloudColors[group % cloudColors.length];
			for (int i = 0; i < 12; i++) {
				Vec3d dir = center.add(r.nextGaussian() * 0.14, r.nextGaussian() * 0.08, r.nextGaussian() * 0.14).normalize();
				clouds.add(sprite(dir, 0.08 + r.nextDouble() * 0.13, color, 0));
			}
		}
	}

	private static final List<Sprite> core = new ArrayList<>(), dust = new ArrayList<>(), spiral = new ArrayList<>();
	private static final Sprite spiralCore = sprite(new Vec3d(-0.6, 0.62, -0.5).normalize(), 0.035, 0xFFE8D0, 0);
	private static final Sprite planetAt = sprite(new Vec3d(0.62, 0.42, -0.66).normalize(), 0.075, 0xFFFFFF, 0);

	static {
		Random r = new Random(99);
		Vec3d u = new Vec3d(1, 0.15, 0.3).normalize();
		Vec3d v = new Vec3d(-0.2, 0.85, 0.5).normalize();
		v = v.subtract(u.multiply(u.dotProduct(v))).normalize();
		Vec3d n = u.crossProduct(v);
		// Der Kern sitzt an einer Stelle des Bandes, das Band läuft mitten hindurch
		double middle = 1.1;
		int[] warm = {0xFFD9A0, 0xFF9AD0, 0xC79BFF};
		for (int i = 0; i < 45; i++) {
			double angle = middle + r.nextGaussian() * 0.22;
			Vec3d dir = u.multiply(Math.cos(angle)).add(v.multiply(Math.sin(angle))).add(n.multiply(r.nextGaussian() * 0.05)).normalize();
			core.add(sprite(dir, 0.04 + r.nextDouble() * 0.09, warm[r.nextInt(warm.length)], 0));
		}
		for (int i = 0; i < 40; i++) {
			double angle = middle + (r.nextDouble() - 0.5) * 1.6;
			Vec3d dir = u.multiply(Math.cos(angle)).add(v.multiply(Math.sin(angle))).add(n.multiply(r.nextGaussian() * 0.018)).normalize();
			dust.add(sprite(dir, 0.018 + r.nextDouble() * 0.035, 0x080310, 0));
		}
		Sprite c = sprite(new Vec3d(-0.6, 0.62, -0.5).normalize(), 0.035, 0xFFE8D0, 0);
		for (int i = 0; i < 240; i++) {
			double d = r.nextDouble();
			double angle = d * 7 + (i % 2) * Math.PI + r.nextGaussian() * 0.22;
			Vec3d dir = c.dir().add(c.a().multiply(Math.cos(angle) * d * 0.17)).add(c.b().multiply(Math.sin(angle) * d * 0.09)).normalize();
			spiral.add(sprite(dir, 0.0009 + r.nextDouble() * 0.0012, d < 0.35 ? 0xFFE8D0 : d < 0.7 ? 0xC0A8FF : 0x80B8FF, 0));
		}
	}

	private static Sprite sprite(Vec3d dir, double size, int color, double phase) {
		Vec3d a = dir.crossProduct(Math.abs(dir.y) > 0.95 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize();
		return new Sprite(dir, a, a.crossProduct(dir), size, color, phase);
	}

	/** Index der Himmelsart: 5 Galaxie, 6 Nebula, 7 Sonnenuntergang, 8 Aurora Nacht, 9 Deep Space. */
	static void render(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, long now) {
		if (!Modules.SKYCOLOR.enabled || Sky.inFluid() || mc.world.getRegistryKey() == World.NETHER) return;
		int style = Modules.SKYCOLOR.option;
		if (style < 5) return;
		// Weiter weg als alle geladenen Chunks, damit Berge davor liegen
		double far = Math.max(96, mc.options.getClampedViewDistance() * 16 * 2.0);

		if (style == 5) {
			int n = 0;
			for (Sprite s : band) blob(buf, m, cam, s, far * (1 - n++ * 0.0004), 0x1E);
			for (int i = 0; i < clouds.size(); i += 3) blob(buf, m, cam, clouds.get(i), far * (1 - n++ * 0.0004), 0x12);
		} else if (style == 6) {
			int n = 0;
			for (Sprite s : clouds) blob(buf, m, cam, s, far * (1 - n++ * 0.0004), 0x26);
			for (int i = 0; i < band.size(); i += 2) blob(buf, m, cam, band.get(i), far * (1 - n++ * 0.0004), 0x12);
		} else if (style == 7) {
			horizon(buf, m, cam, far);
		} else if (style == 8) {
			curtains(buf, m, cam, far, now);
		} else {
			deepSpace(buf, m, cam, far, now);
		}

		if (style != 7) {
			// Hoch: alle Sterne, Mittel: jeder zweite, Niedrig: jeder vierte
			int step = Modules.SKYDETAIL.option == 1 ? 1 : Modules.SKYDETAIL.option == 0 ? 2 : 4;
			for (int k = 0; k < stars.size(); k += step) {
				// Jeder zweite Durchlauf versetzt, damit Band und Rest gleich verteilt bleiben
				Sprite s = stars.get(Math.min(stars.size() - 1, k + (k / step) % 2));
				int alpha = (int) (170 + 80 * Math.sin(now / 600.0 + s.phase()));
				star(buf, m, cam, s, far * 0.9, (alpha << 24) | s.color());
			}
		}
	}

	/** Heller Kern mit Staubbändern, Spiralgalaxie, Ringplanet und Sternschnuppen. */
	private static void deepSpace(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, double far, long now) {
		int n = 0;
		for (Sprite s : band) blob(buf, m, cam, s, far * (1 - n++ * 0.0004), 0x24);
		for (Sprite s : core) blob(buf, m, cam, s, far * (1 - n++ * 0.0004), 0x20);
		for (Sprite s : dust) blob(buf, m, cam, s, far * (1 - n++ * 0.0004), 0x58);
		if (Modules.SKYDETAIL.option != 2) {
			for (int i = 0; i < clouds.size(); i += 2) blob(buf, m, cam, clouds.get(i), far * (1 - n++ * 0.0004), 0x12);
		}
		for (Sprite s : spiral) star(buf, m, cam, s, far * 0.88, 0xC0000000 | s.color());
		blob(buf, m, cam, spiralCore, far * 0.87, 0xA0);
		planet(buf, m, cam, far * 0.86);
		meteor(buf, m, cam, far * 0.85, now, 0);
		meteor(buf, m, cam, far * 0.85, now, 1);
	}

	private static void planet(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, double far) {
		Sprite p = planetAt;
		double size = p.size() * far;
		Vec3d center = cam.add(p.dir().multiply(far));
		Vec3d light = p.a().multiply(-0.45 * size).add(p.b().multiply(0.45 * size));
		for (int i = 0; i < 28; i++) {
			double a = Math.PI * 2 * i / 28, b = Math.PI * 2 * (i + 1) / 28;
			Vec3d one = center.add(p.a().multiply(Math.cos(a) * size)).add(p.b().multiply(Math.sin(a) * size));
			Vec3d two = center.add(p.a().multiply(Math.cos(b) * size)).add(p.b().multiply(Math.sin(b) * size));
			Vec3d bright = center.add(light);
			Effects.quad(buf, m, cam, bright.x, bright.y, bright.z, 0xFFFFC48A, one.x, one.y, one.z, 0xFF3A1A5A,
					two.x, two.y, two.z, 0xFF3A1A5A, bright.x, bright.y, bright.z, 0xFFFFC48A);
		}
		// Ring: nur die vordere Hälfte läuft vor dem Planeten durch
		for (int i = 0; i < 48; i++) {
			double a = Math.PI * 2 * i / 48, b = Math.PI * 2 * (i + 1) / 48;
			if (Math.sin(a) > 0 && Math.abs(Math.cos(a)) < 0.55) continue;
			Vec3d[] edge = new Vec3d[4];
			double[][] points = {{a, 1.45}, {b, 1.45}, {b, 2.05}, {a, 2.05}};
			for (int k = 0; k < 4; k++) {
				double x = Math.cos(points[k][0]) * points[k][1] * size;
				double y = Math.sin(points[k][0]) * points[k][1] * size * 0.28;
				edge[k] = cam.add(p.dir().multiply(far * 0.995)).add(p.a().multiply(x)).add(p.b().multiply(y + x * 0.18));
			}
			Effects.quad(buf, m, cam, edge[0].x, edge[0].y, edge[0].z, 0xB0E8D0FF, edge[1].x, edge[1].y, edge[1].z, 0xB0E8D0FF,
					edge[2].x, edge[2].y, edge[2].z, 0x308A60FF, edge[3].x, edge[3].y, edge[3].z, 0x308A60FF);
		}
	}

	private static void meteor(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, double far, long now, int which) {
		long period = which == 0 ? 3700 : 5900;
		long round = now / period;
		double t = (now % period) / 900.0;
		if (t > 1) return;
		Random r = new Random(round * 31 + which);
		Vec3d start = new Vec3d(r.nextGaussian(), 0.6 + r.nextDouble(), r.nextGaussian()).normalize();
		Vec3d move = new Vec3d(r.nextDouble() - 0.5, -0.25, r.nextDouble() - 0.5).normalize().multiply(0.35);
		Vec3d head = cam.add(start.add(move.multiply(t)).normalize().multiply(far));
		Vec3d tail = cam.add(start.add(move.multiply(Math.max(0, t - 0.3))).normalize().multiply(far));
		Vec3d side = head.subtract(tail).crossProduct(head.subtract(cam)).normalize().multiply(far * 0.0022);
		int alpha = (int) (255 * Math.sin(Math.PI * t));
		Effects.quad(buf, m, cam, head.x + side.x, head.y + side.y, head.z + side.z, alpha << 24 | 0xFFFFFF,
				head.x - side.x, head.y - side.y, head.z - side.z, alpha << 24 | 0xFFFFFF,
				tail.x, tail.y, tail.z, 0x008A60FF, tail.x, tail.y, tail.z, 0x008A60FF);
	}

	/** Weicher runder Fleck. */
	private static void blob(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Sprite s, double far, int alpha) {
		double x = cam.x + s.dir().x * far, y = cam.y + s.dir().y * far, z = cam.z + s.dir().z * far;
		double size = s.size() * far;
		int center = (alpha << 24) | s.color(), edge = s.color();
		for (int i = 0; i < 8; i++) {
			double p = Math.PI * i / 4, q = Math.PI * (i + 1) / 4;
			Vec3d a = s.a().multiply(Math.cos(p) * size).add(s.b().multiply(Math.sin(p) * size));
			Vec3d b = s.a().multiply(Math.cos(q) * size).add(s.b().multiply(Math.sin(q) * size));
			Effects.quad(buf, m, cam, x, y, z, center, x + a.x, y + a.y, z + a.z, edge, x + b.x, y + b.y, z + b.z, edge, x, y, z, center);
		}
	}

	private static void star(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Sprite s, double far, int color) {
		double x = cam.x + s.dir().x * far, y = cam.y + s.dir().y * far, z = cam.z + s.dir().z * far;
		double size = s.size() * far;
		Vec3d a = s.a().multiply(size), b = s.b().multiply(size);
		Effects.quad(buf, m, cam, x + a.x, y + a.y, z + a.z, color, x + b.x, y + b.y, z + b.z, color,
				x - a.x, y - a.y, z - a.z, color, x - b.x, y - b.y, z - b.z, color);
	}

	private static void horizon(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, double far) {
		double[] height = {-0.12, 0.04, 0.2, 0.45};
		int[] colors = {0x00FF9A40, 0xC8FFB050, 0x80FF4F7A, 0x008A3AD0};
		for (int i = 0; i < 40; i++) {
			double a = Math.PI * 2 * i / 40, b = Math.PI * 2 * (i + 1) / 40;
			for (int h = 0; h + 1 < height.length; h++) {
				Effects.quad(buf, m, cam,
						cam.x + Math.cos(a) * far, cam.y + height[h] * far, cam.z + Math.sin(a) * far, colors[h],
						cam.x + Math.cos(b) * far, cam.y + height[h] * far, cam.z + Math.sin(b) * far, colors[h],
						cam.x + Math.cos(b) * far, cam.y + height[h + 1] * far, cam.z + Math.sin(b) * far, colors[h + 1],
						cam.x + Math.cos(a) * far, cam.y + height[h + 1] * far, cam.z + Math.sin(a) * far, colors[h + 1]);
			}
		}
	}

	private static void curtains(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, double far, long now) {
		double time = now / 3500.0;
		for (int band = 0; band < 3; band++) {
			int rgb = band == 0 ? 0x30FF9A : band == 1 ? 0x30D0FF : 0x9A50FF;
			for (int i = 0; i < 64; i++) {
				double a = Math.PI * 2 * i / 64, b = Math.PI * 2 * (i + 1) / 64;
				double ha = 0.18 + band * 0.12 + Math.sin(a * 3 + time + band * 2) * 0.08;
				double hb = 0.18 + band * 0.12 + Math.sin(b * 3 + time + band * 2) * 0.08;
				int ca = ((int) (75 + 55 * Math.sin(a * 7 - time * 2 + band)) << 24) | rgb;
				int cb = ((int) (75 + 55 * Math.sin(b * 7 - time * 2 + band)) << 24) | rgb;
				Effects.quad(buf, m, cam,
						cam.x + Math.cos(a) * far, cam.y + ha * far, cam.z + Math.sin(a) * far, ca,
						cam.x + Math.cos(b) * far, cam.y + hb * far, cam.z + Math.sin(b) * far, cb,
						cam.x + Math.cos(b) * far * 0.9, cam.y + (hb + 0.22) * far, cam.z + Math.sin(b) * far * 0.9, rgb,
						cam.x + Math.cos(a) * far * 0.9, cam.y + (ha + 0.22) * far, cam.z + Math.sin(a) * far * 0.9, rgb);
			}
		}
	}
}
