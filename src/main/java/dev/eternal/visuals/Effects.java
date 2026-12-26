package dev.eternal.visuals;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;

/** Effekte in der Welt: China Hat, Sprung-Shockwave, Blitze und Funken. Nur für dich sichtbar. */
public final class Effects {
	private static final Random RANDOM = new Random();
	private static final int SEGMENTS = 32;
	private static final float[] COS = new float[SEGMENTS + 1], SIN = new float[SEGMENTS + 1];

	static {
		for (int i = 0; i <= SEGMENTS; i++) {
			double a = Math.PI * 2 * i / SEGMENTS;
			COS[i] = (float) Math.cos(a);
			SIN[i] = (float) Math.sin(a);
		}
	}

	private record Ring(double x, double y, double z, long start) {
	}

	private record Bolt(double[][] points, long start) {
	}

	private static final List<Ring> rings = new ArrayList<>();
	private static final List<Bolt> bolts = new ArrayList<>();

	private static final int MAX_SPARKS = 180;
	private static final double[][] sparks = new double[MAX_SPARKS][3];
	private static final boolean[] placed = new boolean[MAX_SPARKS];

	private static final List<Bolt> skyBolts = new ArrayList<>();
	private static long nextSkyBolt;

	private static LivingEntity target;
	private static long targetTime, lastBolt, lastFrame;
	private static boolean wasOnGround;
	private static Object lastWorld;

	static void init() {
		WorldRenderEvents.BEFORE_TRANSLUCENT.register(Effects::render);
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			if (world instanceof net.minecraft.client.world.ClientWorld && Modules.LIGHTNING.enabled && entity instanceof LivingEntity living) {
				target = living;
				targetTime = System.currentTimeMillis();
				if (Modules.LIGHTNING.option == 1 && targetTime - lastBolt > 250) strike(living);
			}
			return ActionResult.PASS;
		});
	}

	static void tick(MinecraftClient mc) {
		if (mc.world != lastWorld) {
			lastWorld = mc.world;
			rings.clear();
			bolts.clear();
			skyBolts.clear();
			target = null;
			java.util.Arrays.fill(placed, false);
		}
		if (mc.player == null) return;

		if (Modules.SKY.enabled && System.currentTimeMillis() >= nextSkyBolt) {
			int pause = Modules.SKY.option == 0 ? 2500 : Modules.SKY.option == 1 ? 900 : 7000;
			nextSkyBolt = System.currentTimeMillis() + pause / 2 + RANDOM.nextInt(pause);
			skyStrike(mc);
		}

		boolean onGround = mc.player.isOnGround();
		if (Modules.JUMP.enabled && wasOnGround && !onGround && mc.player.getVelocity().y > 0) {
			rings.add(new Ring(mc.player.getX(), mc.player.getY() + 0.02, mc.player.getZ(), System.currentTimeMillis()));
		}
		wasOnGround = onGround;

		if (target != null) {
			if (System.currentTimeMillis() - targetTime > 5000) {
				target = null;
			} else if (target.isDead()) {
				if (Modules.LIGHTNING.enabled && Modules.LIGHTNING.option == 0) strike(target);
				target = null;
			}
		}
	}

	private static void strike(LivingEntity entity) {
		lastBolt = System.currentTimeMillis();
		double[][] points = new double[13][3];
		double x = entity.getX(), y = entity.getY(), z = entity.getZ();
		for (int i = 0; i < points.length; i++) {
			double spread = i == 0 ? 0 : 0.45;
			points[i][0] = x + (RANDOM.nextDouble() - 0.5) * spread * 2;
			points[i][1] = y + i * 0.9;
			points[i][2] = z + (RANDOM.nextDouble() - 0.5) * spread * 2;
		}
		bolts.add(new Bolt(points, lastBolt));
	}

	/** Ein Blitz weit weg, der von oben herunter zuckt. */
	private static void skyStrike(MinecraftClient mc) {
		double angle = RANDOM.nextDouble() * Math.PI * 2;
		double distance = 35 + RANDOM.nextDouble() * 45;
		double x = mc.player.getX() + Math.cos(angle) * distance;
		double z = mc.player.getZ() + Math.sin(angle) * distance;
		double y = mc.player.getY() + 60 + RANDOM.nextDouble() * 20;
		double[][] points = new double[16][3];
		for (int i = 0; i < points.length; i++) {
			points[i][0] = x;
			points[i][1] = y - i * 3.5;
			points[i][2] = z;
			x += (RANDOM.nextDouble() - 0.5) * 5;
			z += (RANDOM.nextDouble() - 0.5) * 5;
		}
		skyBolts.add(new Bolt(points, System.currentTimeMillis()));
	}

	private static void render(WorldRenderContext context) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.world == null) return;

		long now = System.currentTimeMillis();
		long nanos = System.nanoTime();
		double seconds = Math.min(0.1, (nanos - lastFrame) / 1_000_000_000.0);
		lastFrame = nanos;

		rings.removeIf(r -> now - r.start() > 600);
		bolts.removeIf(b -> now - b.start() > 350);
		skyBolts.removeIf(b -> now - b.start() > 350);
		boolean hat = Modules.HAT.enabled && !mc.options.getPerspective().isFirstPerson() && !mc.player.isInvisible();
		if (!hat && !Modules.SPARKS.enabled && rings.isEmpty() && bolts.isEmpty() && skyBolts.isEmpty()) return;

		Vec3d cam = context.worldState().cameraRenderState.pos;
		MatrixStack.Entry m = context.matrices().peek();
		VertexConsumer buf = context.consumers().getBuffer(RenderLayers.debugQuads());
		int rgb = Modules.accent() & 0x00FFFFFF;

		if (hat) hat(mc, buf, m, cam, rgb);
		for (Ring r : rings) ring(buf, m, cam, r, now, rgb);
		for (Bolt b : bolts) bolt(buf, m, cam, b, 0.04, now, rgb);
		for (Bolt b : skyBolts) bolt(buf, m, cam, b, 0.22, now, rgb);
		if (Modules.SPARKS.enabled) sparks(buf, m, cam, seconds, now, rgb);
	}

	private static void vertex(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, double x, double y, double z, int argb) {
		buf.vertex(m, (float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z)).color(argb);
	}

	/** Zeichnet beide Seiten, damit die Fläche aus jedem Winkel sichtbar ist. */
	private static void quad(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam,
			double ax, double ay, double az, int ac, double bx, double by, double bz, int bc,
			double cx, double cy, double cz, int cc, double dx, double dy, double dz, int dc) {
		vertex(buf, m, cam, ax, ay, az, ac);
		vertex(buf, m, cam, bx, by, bz, bc);
		vertex(buf, m, cam, cx, cy, cz, cc);
		vertex(buf, m, cam, dx, dy, dz, dc);
		vertex(buf, m, cam, dx, dy, dz, dc);
		vertex(buf, m, cam, cx, cy, cz, cc);
		vertex(buf, m, cam, bx, by, bz, bc);
		vertex(buf, m, cam, ax, ay, az, ac);
	}

	private static void hat(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, int rgb) {
		Vec3d p = mc.player.getLerpedPos(mc.getRenderTickCounter().getTickProgress(true));
		double radius = Modules.HAT.option == 0 ? 0.55 : 0.75;
		double base = p.y + mc.player.getHeight() + 0.05;
		double top = base + 0.28;
		int inner = 0xC0000000 | rgb, outer = 0x60000000 | rgb;
		for (int i = 0; i < SEGMENTS; i++) {
			double x1 = p.x + COS[i] * radius, z1 = p.z + SIN[i] * radius;
			double x2 = p.x + COS[i + 1] * radius, z2 = p.z + SIN[i + 1] * radius;
			quad(buf, m, cam, p.x, top, p.z, inner, x1, base, z1, outer, x2, base, z2, outer, p.x, top, p.z, inner);
		}
	}

	private static void ring(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Ring r, long now, int rgb) {
		float t = Math.min(1f, (now - r.start()) / 600f);
		double outer = 0.3 + 1.7 * (1 - (1 - t) * (1 - t));
		double inner = outer - 0.25;
		int edge = ((int) (220 * (1 - t)) << 24) | rgb;
		for (int i = 0; i < SEGMENTS; i++) {
			quad(buf, m, cam,
					r.x() + COS[i] * inner, r.y(), r.z() + SIN[i] * inner, rgb,
					r.x() + COS[i] * outer, r.y(), r.z() + SIN[i] * outer, edge,
					r.x() + COS[i + 1] * outer, r.y(), r.z() + SIN[i + 1] * outer, edge,
					r.x() + COS[i + 1] * inner, r.y(), r.z() + SIN[i + 1] * inner, rgb);
		}
	}

	private static void bolt(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Bolt b, double width, long now, int rgb) {
		int alpha = (int) (255 * Math.max(0f, 1 - (now - b.start()) / 350f));
		beam(buf, m, cam, b.points(), width * 3.5, ((alpha / 3) << 24) | rgb);
		beam(buf, m, cam, b.points(), width, (alpha << 24) | 0xFFFFFF);
	}

	private static void beam(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, double[][] p, double w, int color) {
		for (int i = 0; i + 1 < p.length; i++) {
			double[] a = p[i], b = p[i + 1];
			quad(buf, m, cam, a[0] - w, a[1], a[2], color, a[0] + w, a[1], a[2], color,
					b[0] + w, b[1], b[2], color, b[0] - w, b[1], b[2], color);
			quad(buf, m, cam, a[0], a[1], a[2] - w, color, a[0], a[1], a[2] + w, color,
					b[0], b[1], b[2] + w, color, b[0], b[1], b[2] - w, color);
		}
	}

	private static void sparks(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, double seconds, long now, int rgb) {
		int count = Modules.SPARKS.option == 0 ? 40 : Modules.SPARKS.option == 1 ? 90 : MAX_SPARKS;
		for (int i = 0; i < count; i++) {
			double[] s = sparks[i];
			if (!placed[i] || Math.abs(s[0] - cam.x) > 12 || Math.abs(s[1] - cam.y) > 6 || Math.abs(s[2] - cam.z) > 12) {
				s[0] = cam.x + (RANDOM.nextDouble() - 0.5) * 24;
				s[1] = cam.y + (RANDOM.nextDouble() - 0.5) * 12;
				s[2] = cam.z + (RANDOM.nextDouble() - 0.5) * 24;
				placed[i] = true;
			}
			s[0] += Math.sin(now / 900.0 + i) * 0.15 * seconds;
			s[1] += 0.25 * seconds;
			s[2] += Math.cos(now / 1100.0 + i) * 0.15 * seconds;

			// Quadrat zur Kamera drehen
			double tx = cam.x - s[0], ty = cam.y - s[1], tz = cam.z - s[2];
			double flat = Math.sqrt(tx * tx + tz * tz);
			double distance = Math.sqrt(flat * flat + ty * ty);
			if (distance < 1.2 || flat < 0.01) continue;
			double size = 0.03;
			double rx = tz / flat * size, rz = -tx / flat * size;
			double ux = -ty * tx / (distance * flat) * size;
			double uy = flat / distance * size;
			double uz = -ty * tz / (distance * flat) * size;

			int alpha = 120 + (int) (110 * Math.sin(now / 250.0 + i * 1.7));
			int c = (alpha << 24) | rgb;
			quad(buf, m, cam,
					s[0] - rx, s[1], s[2] - rz, c,
					s[0] - ux, s[1] - uy, s[2] - uz, c,
					s[0] + rx, s[1], s[2] + rz, c,
					s[0] + ux, s[1] + uy, s[2] + uz, c);
		}
	}
}
