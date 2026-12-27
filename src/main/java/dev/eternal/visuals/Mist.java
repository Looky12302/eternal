package dev.eternal.visuals;

import java.util.Random;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

/** Nebelschwaden, die langsam um dich herum ziehen. */
final class Mist {
	private static final Random RANDOM = new Random();
	private static final int MAX = 56;
	private static final double[][] puffs = new double[MAX][3];
	private static final boolean[] placed = new boolean[MAX];

	static void render(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, long now) {
		if (!Sky.distanceFog() || Modules.BLIND.enabled) return;
		int count = Modules.SKYDETAIL.option == 1 ? MAX : Modules.SKYDETAIL.option == 0 ? 36 : 18;
		int color = Glow.mix(Sky.mistColor(), 0xFFFFFF, 0.18);
		// Je dichter der Nebel, desto näher und kräftiger die Schwaden
		double reach = Math.max(10, Math.min(26, Sky.fogEnd() * 0.7));
		double strength = 26 + Math.min(4, Modules.FOG.option) * 7;
		double wind = (now % 100_000_000L) / 1000.0 * 0.45;

		for (int i = 0; i < count; i++) {
			double[] p = puffs[i];
			// Fester Punkt in der Welt plus Wind
			double x = p[0] + wind, z = p[2] + Math.sin(now / 4000.0 + i) * 1.5;
			if (!placed[i] || Math.abs(x - cam.x) > reach || Math.abs(z - cam.z) > reach || Math.abs(p[1] - cam.y) > 7) {
				p[0] = cam.x - wind + (RANDOM.nextDouble() - 0.5) * reach * 2;
				p[1] = cam.y - 1.6 + RANDOM.nextDouble() * RANDOM.nextDouble() * 4;
				p[2] = cam.z + (RANDOM.nextDouble() - 0.5) * reach * 2;
				placed[i] = true;
				continue;
			}
			double dx = x - cam.x, dy = p[1] - cam.y, dz = z - cam.z;
			double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
			// Direkt vor den Augen und am Rand weich ausblenden
			double fade = Math.min(1, Math.max(0, (distance - 2.5) / 4)) * Math.min(1, Math.max(0, (reach - distance) / 5));
			if (fade <= 0) continue;
			puff(buf, m, cam, new Vec3d(x, p[1], z), 2.2 + (i % 5) * 0.55, Glow.argb(strength * fade, color));
		}
	}

	/** Flache, runde Wolke zur Kamera gedreht: innen sichtbar, am Rand durchsichtig. */
	private static void puff(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Vec3d p, double size, int color) {
		Vec3d view = cam.subtract(p);
		Vec3d right = view.crossProduct(new Vec3d(0, 1, 0));
		if (right.lengthSquared() < 1.0e-8) return;
		right = right.normalize().multiply(size);
		Vec3d up = right.crossProduct(view).normalize().multiply(size * 0.45);
		int edge = color & 0x00FFFFFF;
		Vec3d last = p.add(right);
		for (int i = 1; i <= 10; i++) {
			double a = Math.PI * 2 * i / 10;
			Vec3d next = p.add(right.multiply(Math.cos(a))).add(up.multiply(Math.sin(a)));
			Effects.quad(buf, m, cam, p.x, p.y, p.z, color, last.x, last.y, last.z, edge, next.x, next.y, next.z, edge,
					p.x, p.y, p.z, color);
			last = next;
		}
	}
}
