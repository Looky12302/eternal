package dev.eternal.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

/** Flügel mit Gelenk und einzelnen Federn (Engel, Neon) oder Flughaut (Dämon). */
final class Wings {
	/** Ein Punkt im Flügel: nach aussen, nach oben, nach hinten. */
	private interface Space {
		Vec3d at(double out, double up, double back);
	}

	static void render(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Vec3d feet, long now, int rgb) {
		float tick = mc.getRenderTickCounter().getTickProgress(true);
		float turn = ((mc.player.bodyYaw - mc.player.lastBodyYaw) % 360f + 540f) % 360f - 180f;
		double yaw = Math.toRadians(mc.player.lastBodyYaw + turn * tick);
		Vec3d fwd = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
		Vec3d right = new Vec3d(-fwd.z, 0, fwd.x);
		boolean sneak = mc.player.isInSneakingPose();
		Vec3d back = feet.add(0, sneak ? 1.02 : 1.28, 0).add(fwd.multiply(sneak ? -0.24 : -0.17));

		// In der Luft wird schneller geschlagen
		double speed = mc.player.isOnGround() ? 620.0 : 230.0;
		double beat = Math.sin(now / speed);
		double follow = Math.sin(now / speed - 0.9); // Spitze hängt etwas nach
		double sweep = 0.45 - beat * 0.28;

		for (int side = -1; side <= 1; side += 2) {
			Vec3d across = right.multiply(side * Math.cos(sweep)).add(fwd.multiply(-Math.sin(sweep)));
			Vec3d root = back.add(right.multiply(side * 0.08));
			Space space = (out, up, behind) -> {
				// Je weiter aussen, desto stärker folgt der Flügelschlag
				double bend = out * out * 0.16 * follow;
				return root.add(across.multiply(out)).add(0, up + out * 0.12 * beat + bend, 0).add(fwd.multiply(-behind));
			};
			if (Modules.WINGS.option == 1) demon(buf, m, cam, space, rgb);
			else angel(buf, m, cam, space, rgb, Modules.WINGS.option == 2);
		}
	}

	// Flügelknochen: Schulter, Ellbogen, Handgelenk, Spitze (aussen, oben)
	private static final double[][] ARM = {{0, 0}, {0.38, 0.34}, {0.92, 0.56}, {1.55, 0.38}};

	private static double[] arm(double t) {
		double scaled = Math.min(2.999, t * 3);
		int i = (int) scaled;
		double f = scaled - i;
		return new double[] {ARM[i][0] + (ARM[i + 1][0] - ARM[i][0]) * f, ARM[i][1] + (ARM[i + 1][1] - ARM[i][1]) * f};
	}

	private static void angel(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Space space, int rgb, boolean neon) {
		int base = neon ? 0xF0000000 | rgb : 0xFFF4F4FA;
		int tip = neon ? 0x30000000 | rgb : 0xD0000000 | mix(0xFFFFFF, rgb, 0.55);
		int shade = neon ? 0xC0000000 | rgb : 0xFFD4D6E2;
		// Drei Lagen: lange Schwungfedern hinten, darüber mittlere, vorne kurze Deckfedern
		feathers(buf, m, cam, space, 22, 1.0, 0.13, 0.00, base, tip);
		feathers(buf, m, cam, space, 18, 0.62, 0.12, -0.02, shade, base);
		feathers(buf, m, cam, space, 15, 0.32, 0.11, -0.04, base, shade);
		// Vorderkante
		for (int i = 0; i < 12; i++) {
			double[] a = arm(i / 12.0), b = arm((i + 1) / 12.0);
			double wa = 0.075 * (1 - i / 14.0), wb = 0.075 * (1 - (i + 1) / 14.0);
			quad(buf, m, cam, space.at(a[0], a[1] + wa, -0.05), base, space.at(b[0], b[1] + wb, -0.05), base,
					space.at(b[0], b[1] - wb, -0.05), shade, space.at(a[0], a[1] - wa, -0.05), shade);
		}
	}

	private static void feathers(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Space space, int count,
			double lengthScale, double width, double depth, int rootColor, int tipColor) {
		for (int i = 0; i < count; i++) {
			double t = (i + 0.5) / count;
			double[] from = arm(t);
			// Innen hängen die Federn nach unten, an der Spitze zeigen sie nach aussen
			double angle = Math.toRadians(-96 + 100 * Math.pow(t, 2.4));
			double length = (0.34 + 0.72 * Math.sin(Math.PI * Math.min(1, t * 0.82))) * lengthScale;
			double dx = Math.cos(angle), dy = Math.sin(angle);
			double nx = -dy * width * 0.5, ny = dx * width * 0.5;
			double layer = depth + i * 0.0025;

			// Abgerundete Feder: Ansatz, breite Mitte, runde Spitze
			double[] along = {0, 0.3, 0.82, 1};
			double[] half = {0.25, 1, 0.85, 0.12};
			Vec3d[] left = new Vec3d[4], rightSide = new Vec3d[4];
			for (int k = 0; k < 4; k++) {
				double x = from[0] + dx * length * along[k], y = from[1] + dy * length * along[k];
				double z = layer + 0.04 * along[k];
				left[k] = space.at(x + nx * half[k], y + ny * half[k], z);
				rightSide[k] = space.at(x - nx * half[k], y - ny * half[k], z);
			}
			for (int k = 0; k < 3; k++) {
				int near = blend(rootColor, tipColor, along[k]), farColor = blend(rootColor, tipColor, along[k + 1]);
				quad(buf, m, cam, left[k], near, left[k + 1], farColor, rightSide[k + 1], farColor, rightSide[k], near);
			}
			Vec3d start = space.at(from[0], from[1], layer);
			Vec3d end = space.at(from[0] + dx * length, from[1] + dy * length, layer + 0.04);
			// Federkiel
			Body.line(buf, m, cam, start, end, 0.004, 0x70808898);
		}
	}

	private static void demon(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Space space, int rgb) {
		int bone = 0xFF1A1420;
		int skin = 0xC8000000 | mix(0x120810, rgb, 0.35);
		int edge = 0x90000000 | mix(0x120810, rgb, 0.8);
		double[] wrist = ARM[2];
		double[][] tips = {ARM[3], {1.45, -0.28}, {1.05, -0.62}, {0.6, -0.68}, {0.12, -0.42}};
		for (int i = 0; i + 1 < tips.length; i++) {
			// Zwischen zwei Fingern mit eingezogenem Rand
			double[] a = tips[i], b = tips[i + 1];
			double mx = (a[0] + b[0]) / 2 * 0.85 + wrist[0] * 0.15, my = (a[1] + b[1]) / 2 * 0.85 + wrist[1] * 0.15;
			quad(buf, m, cam, space.at(wrist[0], wrist[1], 0), skin, space.at(a[0], a[1], 0.03), edge,
					space.at(mx, my, 0.03), skin, space.at(b[0], b[1], 0.03), edge);
		}
		quad(buf, m, cam, space.at(0, 0, 0), skin, space.at(wrist[0], wrist[1], 0), skin, space.at(0.6, -0.68, 0.03), skin,
				space.at(0.12, -0.42, 0.03), edge);
		Body.line(buf, m, cam, space.at(0, 0, -0.02), space.at(ARM[1][0], ARM[1][1], -0.02), 0.045, bone);
		Body.line(buf, m, cam, space.at(ARM[1][0], ARM[1][1], -0.02), space.at(wrist[0], wrist[1], -0.02), 0.035, bone);
		for (double[] t : tips) {
			if (t == tips[4]) continue;
			Body.line(buf, m, cam, space.at(wrist[0], wrist[1], -0.02), space.at(t[0], t[1], 0.02), 0.018, bone);
		}
		// Kralle am Handgelenk
		Body.line(buf, m, cam, space.at(wrist[0], wrist[1], -0.02), space.at(wrist[0] + 0.05, wrist[1] + 0.2, -0.02), 0.016, 0xFFE0D8C8);
	}

	private static void quad(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Vec3d a, int ac, Vec3d b, int bc,
			Vec3d c, int cc, Vec3d d, int dc) {
		Effects.quad(buf, m, cam, a.x, a.y, a.z, ac, b.x, b.y, b.z, bc, c.x, c.y, c.z, cc, d.x, d.y, d.z, dc);
	}

	private static int mix(int a, int b, double t) {
		int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return r << 16 | g << 8 | bl;
	}

	/** Mischt zwei Farben samt Deckkraft. */
	private static int blend(int a, int b, double t) {
		int alpha = (int) ((a >>> 24) * (1 - t) + (b >>> 24) * t);
		return alpha << 24 | mix(a & 0xFFFFFF, b & 0xFFFFFF, t);
	}
}
