package dev.eternal.visuals;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

/** Vignette, Kinobalken, Speed Lines, Fussspuren und Landering. */
final class Extra {
	private static final long STEP_TIME = 3000;

	private record Step(double x, double y, double z, long start) {
	}

	private static final List<Step> steps = new ArrayList<>();
	private static final Random RANDOM = new Random();
	private static Object lastWorld;
	private static int airTicks;
	private static boolean leftFoot, fast;

	private static boolean shadeWasOff;

	static void tick(MinecraftClient mc) {
		// Die Welt muss neu gebaut werden, wenn No Shading umgeschaltet wird
		if (Modules.NOSHADE.enabled != shadeWasOff) {
			shadeWasOff = Modules.NOSHADE.enabled;
			if (mc.world != null) mc.worldRenderer.reload();
		}
		if (mc.world != lastWorld) {
			lastWorld = mc.world;
			steps.clear();
		}
		if (mc.player == null) return;
		double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();
		double dx = x - mc.player.lastX, dz = z - mc.player.lastZ;
		double speed = Math.sqrt(dx * dx + dz * dz) * 20;
		fast = speed > 8.5 || mc.player.isGliding();

		boolean ground = mc.player.isOnGround();
		if (Modules.LANDRING.enabled && ground && airTicks > 8) Effects.ringAt(x, y + 0.03, z);
		airTicks = ground ? 0 : airTicks + 1;

		if (!Modules.FOOTSTEPS.enabled) {
			steps.clear();
		} else if (ground && speed > 1) {
			Step last = steps.isEmpty() ? null : steps.get(steps.size() - 1);
			if (last == null || Math.hypot(x - last.x(), z - last.z()) > 0.75) {
				// Abwechselnd links und rechts neben der Laufrichtung
				double side = (leftFoot ? 0.14 : -0.14) / Math.max(0.01, speed / 20);
				leftFoot = !leftFoot;
				steps.add(new Step(x - dz * side, y + 0.02, z + dx * side, System.currentTimeMillis()));
			}
		}
		steps.removeIf(s -> System.currentTimeMillis() - s.start() > STEP_TIME);
	}

	static void renderWorld(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, long now, int rgb) {
		for (Step s : steps) {
			double left = 1 - Math.min(1, (now - s.start()) / (double) STEP_TIME);
			double age = 1 - left;
			Glow.ring(buf, m, cam, s.x(), s.y(), s.z(), 0.08 + age * 0.22, 0.07, 210 * left, rgb, now);
			Body.dot(buf, m, cam, new Vec3d(s.x(), s.y() + 0.03, s.z()), 0.13 * left, Glow.argb(200 * left, rgb));
			if (left > 0.4) {
				Glow.sparkle(buf, m, cam, new Vec3d(s.x(), s.y() + 0.08 + age * 0.6, s.z()), 0.06 * left, 220 * left, rgb);
			}
		}
	}

	/** Weicher dunkler Rand, der leicht pulsiert. */
	private static void blindEdges(DrawContext ctx, int w, int h) {
		int rgb = Sky.mistColor();
		double pulse = 0.9 + 0.1 * Math.sin(System.currentTimeMillis() / 900.0);
		int strong = Glow.argb(225 * pulse, rgb);
		ctx.fillGradient(0, 0, w, h * 2 / 5, strong, rgb);
		ctx.fillGradient(0, h - h * 2 / 5, w, h, rgb, strong);
		int steps = 24, band = Math.max(1, w / 4 / steps);
		for (int i = 0; i < steps; i++) {
			double left = 1 - i / (double) steps;
			int color = Glow.argb(150 * pulse * left * left, rgb);
			ctx.fill(i * band, 0, (i + 1) * band, h, color);
			ctx.fill(w - (i + 1) * band, 0, w - i * band, h, color);
		}
	}

	/** Liegt hinter dem normalen HUD, damit Hotbar und Herzen sichtbar bleiben. */
	static void renderBackdrop(DrawContext ctx, RenderTickCounter counter) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.options.hudHidden) return;
		int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
		int rgb = Modules.accent() & 0x00FFFFFF;

		if (Modules.BLIND.enabled && Sky.fogActive()) blindEdges(ctx, w, h);
		if (Modules.VIGNETTE.enabled) {
			int alpha = Modules.VIGNETTE.option == 0 ? 0x38 : Modules.VIGNETTE.option == 1 ? 0x60 : 0x90;
			int edge = (alpha << 24) | rgb;
			ctx.fillGradient(0, 0, w, h / 5, edge, rgb);
			ctx.fillGradient(0, h - h / 5, w, h, rgb, edge);
			for (int i = 0; i < 8; i++) {
				int c = ((alpha * (8 - i) / 16) << 24) | rgb;
				ctx.fill(i * 3, h / 5, i * 3 + 3, h - h / 5, c);
				ctx.fill(w - i * 3 - 3, h / 5, w - i * 3, h - h / 5, c);
			}
		}
		if (Modules.BARS.enabled) {
			int bar = h * (Modules.BARS.option == 0 ? 6 : 11) / 100;
			ctx.fill(0, 0, w, bar, 0xFF000000);
			ctx.fill(0, h - bar, w, h, 0xFF000000);
		}
		if (Modules.SPEEDLINES.enabled && fast && mc.options.getPerspective().isFirstPerson()) {
			RANDOM.setSeed(System.currentTimeMillis() / 60);
			for (int i = 0; i < 18; i++) {
				int y = RANDOM.nextInt(h), length = 20 + RANDOM.nextInt(w / 8);
				int color = ((30 + RANDOM.nextInt(60)) << 24) | 0xFFFFFF;
				if (i % 2 == 0) ctx.fill(0, y, length, y + 1, color);
				else ctx.fill(w - length, y, w, y + 1, color);
			}
		}
	}
}
