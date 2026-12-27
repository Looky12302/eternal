package dev.eternal.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

/**
 * Bodennebel in mehreren Schichten: folgt dem Gelände, hat dichte und dünne Stellen und zieht mit dem Wind.
 * Die Berechnung läuft nur 20-mal pro Sekunde, gezeichnet wird in jedem Frame.
 */
final class GroundFog {
	private static double cell = 2.0; // unten fein, oben weiter auseinander
	private static boolean high;
	private static final int MAX = 25; // Punkte pro Seite
	private static final double[] HEIGHT = {0.25, 0.7, 1.25, 1.9, 2.7, 3.7};
	private static final double[] STRENGTH = {0.9, 1.0, 0.82, 0.62, 0.42, 0.25};

	private static final double[][] ground = new double[MAX][MAX];
	private static final double[][][] lift = new double[6][MAX][MAX];
	private static final int[][][] colors = new int[6][MAX][MAX];
	private static int points, layers;
	private static double originX, originZ;
	private static long lastBuild;
	private static Object lastWorld;

	static void render(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, long now) {
		if (!Sky.fogActive() || Modules.BLIND.enabled) return;
		boolean wantHigh = Modules.FOGHIGH.enabled;
		boolean switched = wantHigh != high;
		high = wantHigh;
		cell = high ? 4.0 : 2.0;
		double snapX = (Math.floor(cam.x / cell) - MAX / 2) * cell, snapZ = (Math.floor(cam.z / cell) - MAX / 2) * cell;
		if (switched || now - lastBuild >= 50 || mc.world != lastWorld || Math.abs(snapX - originX) > cell * 3
				|| Math.abs(snapZ - originZ) > cell * 3) {
			build(mc, cam, snapX, snapZ, now);
		}

		for (int layer = 0; layer < layers; layer++) {
			int[][] c = colors[layer];
			double[][] h = lift[layer];
			for (int i = 0; i + 1 < points; i++) {
				for (int k = 0; k + 1 < points; k++) {
					// Ganz durchsichtige Felder gar nicht erst zeichnen
					if (((c[i][k] | c[i + 1][k] | c[i][k + 1] | c[i + 1][k + 1]) >>> 24) == 0) continue;
					double x = originX + i * cell, z = originZ + k * cell;
					Effects.quad(buf, m, cam,
							x, h[i][k], z, c[i][k], x + cell, h[i + 1][k], z, c[i + 1][k],
							x + cell, h[i + 1][k + 1], z + cell, c[i + 1][k + 1], x, h[i][k + 1], z + cell, c[i][k + 1]);
				}
			}
		}
	}

	private static void build(MinecraftClient mc, Vec3d cam, double snapX, double snapZ, long now) {
		lastBuild = now;
		lastWorld = mc.world;
		originX = snapX;
		originZ = snapZ;
		// Himmel Details bestimmt, wie viele Schichten und wie weit
		int detail = Modules.SKYDETAIL.option;
		layers = detail == 1 ? 6 : detail == 0 ? 4 : 3;
		points = detail == 2 ? 17 : MAX;
		int offset = (MAX - points) / 2;
		originX += offset * cell;
		originZ += offset * cell;

		for (int i = 0; i < points; i++) {
			for (int k = 0; k < points; k++) {
				int top = mc.world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
						(int) Math.floor(originX + i * cell), (int) Math.floor(originZ + k * cell));
				// In Höhlen und unter Dächern liegt der Nebel auf Fusshöhe
				ground[i][k] = !high && top > cam.y + 4 ? cam.y - 1.6 : Math.max(top, cam.y - 14);
			}
		}

		int mist = Glow.mix(Sky.mistColor(), 0xFFFFFF, 0.14 * daylight(mc));
		double thickness = 0.55 + Math.min(4, Modules.FOG.option) * 0.19;
		double time = (now % 10_000_000L) / 1000.0;
		double half = (points - 1) * cell / 2;

		for (int i = 0; i < points; i++) {
			for (int k = 0; k < points; k++) {
				// Geglättete Höhe, damit die Schichten weich über Stufen fliessen
				double sum = 0;
				int n = 0;
				for (int a = Math.max(0, i - 1); a <= Math.min(points - 1, i + 1); a++) {
					for (int b = Math.max(0, k - 1); b <= Math.min(points - 1, k + 1); b++) {
						sum += ground[a][b];
						n++;
					}
				}
				double base = sum / n;
				double x = originX + i * cell, z = originZ + k * cell;
				double dx = x - cam.x, dz = z - cam.z;
				double flat = Math.sqrt(dx * dx + dz * dz);
				// Am Rand weich auslaufen
				double border = Math.max(0, Math.min(1, (half - flat) / (half * 0.35)));
				for (int layer = 0; layer < layers; layer++) {
					double windX = time * (0.35 + layer * 0.11), windZ = time * (0.12 - layer * 0.04);
					double cloud = noise((x + windX) * 0.13 + layer * 17, (z + windZ) * 0.13) * 0.68
							+ noise((x - windZ) * 0.37, (z + windX) * 0.37 + layer * 31) * 0.32;
					double dense = Math.max(0, Math.min(1, (cloud - 0.33) * 2.4));
					double y = base + (high ? 11 + HEIGHT[layer] * 1.7 : HEIGHT[layer]) + (noise(x * 0.09 + time * 0.15, z * 0.09 + layer * 7) - 0.5) * 0.9;
					// Schichten auf Augenhöhe ausdünnen, sonst sieht man harte Kanten
					double eye = Math.min(1, 0.15 + Math.abs(y - cam.y) * 0.8);
					double near = high ? 1 : Math.min(1, 0.25 + flat / 6);
					lift[layer][i][k] = y;
					colors[layer][i][k] = Glow.argb(92 * thickness * STRENGTH[layer] * dense * border * eye * near, mist);
				}
			}
		}
	}

	/** Nachts ist Nebel dunkel, bei Tag hell, dazwischen weich. */
	static double daylight(MinecraftClient mc) {
		long time = Math.floorMod(mc.world.getTimeOfDay(), 24000L);
		double sun = Math.sin(Math.PI * 2 * time / 24000.0);
		return 0.4 + 0.6 * Math.max(0, Math.min(1, (sun + 0.25) * 2.2));
	}

	/** Weiches Rauschen zwischen 0 und 1. */
	private static double noise(double x, double y) {
		int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
		double fx = x - xi, fy = y - yi;
		fx = fx * fx * (3 - 2 * fx);
		fy = fy * fy * (3 - 2 * fy);
		double top = hash(xi, yi) * (1 - fx) + hash(xi + 1, yi) * fx;
		double bottom = hash(xi, yi + 1) * (1 - fx) + hash(xi + 1, yi + 1) * fx;
		return top * (1 - fy) + bottom * fy;
	}

	private static double hash(int x, int y) {
		int h = x * 374761393 + y * 668265263;
		h = (h ^ (h >>> 13)) * 1274126177;
		return ((h ^ (h >>> 16)) & 0xFFFF) / 65535.0;
	}
}
