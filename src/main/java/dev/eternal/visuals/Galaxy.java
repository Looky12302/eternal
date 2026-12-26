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
		for (int i = 0; i < 900; i++) {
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

	private static Sprite sprite(Vec3d dir, double size, int color, double phase) {
		Vec3d a = dir.crossProduct(Math.abs(dir.y) > 0.95 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize();
		return new Sprite(dir, a, a.crossProduct(dir), size, color, phase);
	}

	/** Index der Himmelsart: 5 Galaxie, 6 Nebula, 7 Sonnenuntergang, 8 Aurora Nacht. */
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
		} else {
			curtains(buf, m, cam, far, now);
		}

		if (style != 7) {
			for (Sprite s : stars) {
				int alpha = (int) (170 + 80 * Math.sin(now / 600.0 + s.phase()));
				star(buf, m, cam, s, far * 0.9, (alpha << 24) | s.color());
			}
		}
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
