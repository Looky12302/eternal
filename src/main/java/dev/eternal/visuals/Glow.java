package dev.eternal.visuals;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

/** Bausteine für moderne Effekte: Farbverläufe, weiche Ringe, leuchtende Linien und Funkelsterne. */
final class Glow {
	private static final int N = 48;
	private static final double[] COS = new double[N + 1], SIN = new double[N + 1];

	static {
		for (int i = 0; i <= N; i++) {
			COS[i] = Math.cos(Math.PI * 2 * i / N);
			SIN[i] = Math.sin(Math.PI * 2 * i / N);
		}
	}

	/** Zweite Farbe zum Verlauf: die Menüfarbe mit vertauschten Kanälen, heller gemischt. */
	static int second(int rgb) {
		int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
		return ((b + 255) / 2) << 16 | ((r + g) / 2) << 8 | Math.min(255, g / 2 + 190);
	}

	static int mix(int a, int b, double t) {
		int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return r << 16 | g << 8 | bl;
	}

	static int argb(double alpha, int rgb) {
		return (int) Math.max(0, Math.min(255, alpha)) << 24 | (rgb & 0xFFFFFF);
	}

	/** Verlauf, der um den Kreis wandert. */
	private static int flow(int rgb, int i, long now) {
		return mix(rgb, second(rgb), 0.5 + 0.5 * Math.sin(i * Math.PI * 4 / N + now / 320.0));
	}

	/** Flacher Ring mit heller Kante und weichem Auslauf nach innen und aussen. */
	static void ring(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, double x, double y, double z, double radius,
			double soft, double alpha, int rgb, long now) {
		for (int i = 0; i < N; i++) {
			int a = flow(rgb, i, now), b = flow(rgb, i + 1, now);
			band(buf, m, cam, x, y, z, i, radius - soft, 0, a, b, radius, alpha, a, b);
			band(buf, m, cam, x, y, z, i, radius, alpha, a, b, radius + soft * 0.4, 0, a, b);
			// Weisser Kern
			band(buf, m, cam, x, y, z, i, radius - 0.012, alpha, 0xFFFFFF, 0xFFFFFF, radius + 0.012, alpha, 0xFFFFFF, 0xFFFFFF);
		}
	}

	private static void band(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, double x, double y, double z, int i,
			double r1, double a1, int c1, int d1, double r2, double a2, int c2, int d2) {
		Effects.quad(buf, m, cam,
				x + COS[i] * r1, y, z + SIN[i] * r1, argb(a1, c1),
				x + COS[i] * r2, y, z + SIN[i] * r2, argb(a2, c2),
				x + COS[i + 1] * r2, y, z + SIN[i + 1] * r2, argb(a2, d2),
				x + COS[i + 1] * r1, y, z + SIN[i + 1] * r1, argb(a1, d1));
	}

	/** Senkrechter Vorhang im Kreis, unten kräftig und oben ausgeblendet (negative Höhe geht nach unten). */
	static void wall(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, double x, double y, double z, double radius,
			double height, double alpha, int rgb, long now) {
		for (int i = 0; i < N; i++) {
			int a = flow(rgb, i, now), b = flow(rgb, i + 1, now);
			Effects.quad(buf, m, cam,
					x + COS[i] * radius, y, z + SIN[i] * radius, argb(alpha, a),
					x + COS[i + 1] * radius, y, z + SIN[i + 1] * radius, argb(alpha, b),
					x + COS[i + 1] * radius, y + height, z + SIN[i + 1] * radius, argb(0, b),
					x + COS[i] * radius, y + height, z + SIN[i] * radius, argb(0, a));
		}
	}

	/** Leuchtende Linie: breiter Schein, Farbe, weisser Kern. */
	static void line(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Vec3d a, Vec3d b, double width, double alpha, int rgb) {
		Body.line(buf, m, cam, a, b, width * 3.2, argb(alpha * 0.22, rgb));
		Body.line(buf, m, cam, a, b, width * 1.4, argb(alpha * 0.75, rgb));
		Body.line(buf, m, cam, a, b, width * 0.45, argb(alpha, 0xFFFFFF));
	}

	/** Vierzackiger Funkelstern, zur Kamera gedreht. */
	static void sparkle(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Vec3d p, double size, double alpha, int rgb) {
		Vec3d view = cam.subtract(p);
		Vec3d right = view.crossProduct(new Vec3d(0, 1, 0));
		if (right.lengthSquared() < 1.0e-8) return;
		right = right.normalize();
		Vec3d up = right.crossProduct(view).normalize();
		Body.dot(buf, m, cam, p, size * 0.7, argb(alpha * 0.8, rgb));
		Body.line(buf, m, cam, p.subtract(right.multiply(size)), p.add(right.multiply(size)), size * 0.07, argb(alpha, 0xFFFFFF));
		Body.line(buf, m, cam, p.subtract(up.multiply(size)), p.add(up.multiply(size)), size * 0.07, argb(alpha, 0xFFFFFF));
	}
}
