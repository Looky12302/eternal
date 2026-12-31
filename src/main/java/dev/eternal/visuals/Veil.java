package dev.eternal.visuals;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

/** Schleier-Himmel: ziehende, verwirbelte Lichtschwaden auf einer Kuppel. Die Farben werden nur ~12x pro Sekunde neu berechnet. */
final class Veil {
	private static Vec3d[][] dirs;
	private static int[][] colors;
	private static int columns, rows, lastRgb;
	private static long updated;

	static void render(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, double far, long now, int rgb) {
		int detail = Modules.SKYDETAIL.option;
		int wantColumns = detail == 1 ? 96 : detail == 0 ? 68 : 44;
		if (wantColumns != columns) build(wantColumns);
		if (now - updated > 80 || rgb != lastRgb) {
			updated = now;
			lastRgb = rgb;
			shade((now % 3_600_000L) / 38000.0, rgb);
		}
		for (int i = 0; i < columns; i++) {
			for (int j = 0; j < rows; j++) {
				int a = colors[i][j], b = colors[i + 1][j], c = colors[i + 1][j + 1], d = colors[i][j + 1];
				// Leere Stellen gar nicht erst zeichnen
				if ((a >>> 24) + (b >>> 24) + (c >>> 24) + (d >>> 24) == 0) continue;
				Vec3d p = dirs[i][j], q = dirs[i + 1][j], r = dirs[i + 1][j + 1], s = dirs[i][j + 1];
				Effects.quad(buf, m, cam, cam.x + p.x * far, cam.y + p.y * far, cam.z + p.z * far, a,
						cam.x + q.x * far, cam.y + q.y * far, cam.z + q.z * far, b,
						cam.x + r.x * far, cam.y + r.y * far, cam.z + r.z * far, c,
						cam.x + s.x * far, cam.y + s.y * far, cam.z + s.z * far, d);
			}
		}
	}

	private static void build(int count) {
		columns = count;
		rows = count / 3;
		dirs = new Vec3d[columns + 1][rows + 1];
		colors = new int[columns + 1][rows + 1];
		for (int i = 0; i <= columns; i++) {
			double a = Math.PI * 2 * i / columns;
			for (int j = 0; j <= rows; j++) {
				double e = -0.12 + (Math.PI / 2 + 0.12) * j / rows;
				dirs[i][j] = new Vec3d(Math.cos(a) * Math.cos(e), Math.sin(e), Math.sin(a) * Math.cos(e));
			}
		}
		updated = 0;
	}

	private static void shade(double t, int rgb) {
		for (int i = 0; i <= columns; i++) {
			for (int j = 0; j <= rows; j++) {
				Vec3d d = dirs[i][j];
				// Schräg gekippt und flach gedrückt, damit lange Schwaden entstehen
				double x = d.x * 2.1, y = (d.y + d.x * 0.35) * 5.2, z = d.z * 2.1;
				double wx = noise(x + t, y * 0.5, z), wz = noise(x + 7.3, y * 0.5 - t, z + 3.1);
				double px = x + (wx - 0.5) * 2.6, py = y + (wz - 0.5) * 3.2, pz = z + (wx - wz) * 2.0;
				double v = noise(px, py, pz) * 0.62 + noise(px * 2.3 + t * 2, py * 2.3, pz * 2.3) * 0.38;
				double cloud = smooth((v - 0.47) / 0.3);
				double horizon = smooth((d.y + 0.1) / 0.25);
				int color = Glow.mix(rgb, 0xFFFFFF, smooth((v - 0.66) / 0.18) * 0.85);
				colors[i][j] = Glow.argb(215 * cloud * horizon, color);
			}
		}
	}

	private static double smooth(double v) {
		double c = Math.max(0, Math.min(1, v));
		return c * c * (3 - 2 * c);
	}

	private static double noise(double x, double y, double z) {
		int xi = (int) Math.floor(x), yi = (int) Math.floor(y), zi = (int) Math.floor(z);
		double fx = smooth(x - xi), fy = smooth(y - yi), fz = smooth(z - zi);
		double a = mix(hash(xi, yi, zi), hash(xi + 1, yi, zi), fx), b = mix(hash(xi, yi + 1, zi), hash(xi + 1, yi + 1, zi), fx);
		double c = mix(hash(xi, yi, zi + 1), hash(xi + 1, yi, zi + 1), fx), e = mix(hash(xi, yi + 1, zi + 1), hash(xi + 1, yi + 1, zi + 1), fx);
		return mix(mix(a, b, fy), mix(c, e, fy), fz);
	}

	private static double mix(double a, double b, double t) {
		return a + (b - a) * t;
	}

	private static double hash(int x, int y, int z) {
		int h = x * 374761393 + y * 668265263 + z * 1440662683;
		h = (h ^ (h >>> 13)) * 1274126177;
		return ((h ^ (h >>> 16)) & 0xFFFF) / 65535.0;
	}
}
