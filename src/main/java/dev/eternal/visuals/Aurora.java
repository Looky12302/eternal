package dev.eternal.visuals;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

/** Wehende Polarlicht-Vorhänge mit Lichtstrahlen und Farbverlauf von unten nach oben. */
final class Aurora {
	// Höhenstufen eines Vorhangs: Anteil der Höhe und Deckkraft
	private static final double[] LEVEL = {0, 0.07, 0.34, 0.66, 1};
	private static final double[] ALPHA = {0, 1.0, 0.55, 0.24, 0};

	/**
	 * @param radius Abstand zur Kamera, die Höhen richten sich danach
	 * @param low    Farbe unten, mid in der Mitte, high oben
	 */
	static void render(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, double radius, long now,
			int low, int mid, int high, double strength) {
		if (Sky.skyHidden()) return;
		int columns = Modules.SKYDETAIL.option == 1 ? 120 : Modules.SKYDETAIL.option == 0 ? 80 : 44;
		double time = now / 5200.0;
		int[] colors = {low, low, mid, high, high};
		double[] xs = new double[5], ys = new double[5], zs = new double[5];
		int[] cs = new int[5];
		double[] px = new double[5], py = new double[5], pz = new double[5];
		int[] pc = new int[5];

		for (int band = 0; band < 3; band++) {
			// Jeder Vorhang überspannt nur einen Teil des Himmels
			double from = band * 2.25 + Math.sin(time * 0.3 + band) * 0.3;
			double sweep = 3.0 - band * 0.35;
			double r = radius * (0.82 + band * 0.09);
			for (int i = 0; i <= columns; i++) {
				double s = i / (double) columns;
				double a = from + sweep * s;
				double wave = Math.sin(a * 2.6 + time * 1.7 + band) * 0.13 + Math.sin(a * 6.5 - time * 2.6) * 0.05;
				double base = radius * (0.24 + band * 0.07 + Math.sin(a * 1.9 - time + band * 2) * 0.06);
				double height = radius * (0.34 + Math.sin(a * 3.3 + time * 1.3) * 0.08);
				// Helle senkrechte Strahlen, die durch den Vorhang wandern
				double rays = 0.62 + 0.38 * Math.sin(a * 41 + time * 9 + band * 3) * Math.sin(a * 17 - time * 6);
				double ends = Math.min(1, Math.sin(Math.PI * s) * 2.2);
				for (int k = 0; k < 5; k++) {
					// Oben leicht nach aussen geneigt
					double out = r * (1 + wave + LEVEL[k] * 0.08);
					xs[k] = cam.x + Math.cos(a) * out;
					zs[k] = cam.z + Math.sin(a) * out;
					ys[k] = cam.y + base + height * LEVEL[k];
					cs[k] = Glow.argb(215 * ALPHA[k] * rays * ends * strength, colors[k]);
				}
				if (i > 0) {
					for (int k = 0; k < 4; k++) {
						Effects.quad(buf, m, cam, px[k], py[k], pz[k], pc[k], xs[k], ys[k], zs[k], cs[k],
								xs[k + 1], ys[k + 1], zs[k + 1], cs[k + 1], px[k + 1], py[k + 1], pz[k + 1], pc[k + 1]);
					}
				}
				System.arraycopy(xs, 0, px, 0, 5);
				System.arraycopy(ys, 0, py, 0, 5);
				System.arraycopy(zs, 0, pz, 0, 5);
				System.arraycopy(cs, 0, pc, 0, 5);
			}
		}
	}
}
