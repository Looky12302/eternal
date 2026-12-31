package dev.eternal.visuals;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

/**
 * Leuchtskelett, Sonnenschatten, Ziel-Geister und der Leuchteffekt dafür. Alles wird mit Tiefentest gezeichnet,
 * hinter Wänden ist also nichts zu sehen.
 */
final class Body {
	/** Strichmännchen: Knochen als Paare von Punkten, dazu die zwei Augen. */
	private record Figure(LivingEntity entity, Vec3d feet, List<Vec3d[]> bones, Vec3d head, Vec3d leftEye, Vec3d rightEye) {
	}

	private static final List<Figure> figures = new ArrayList<>();

	static void render(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, long now, int rgb) {
		figures.clear();
		if (!Modules.SKELETON.enabled && !Modules.SHADOW.enabled) return;
		float tick = mc.getRenderTickCounter().getTickProgress(true);
		for (PlayerEntity p : mc.world.getPlayers()) {
			if (p.isInvisible() || !p.isAlive() || p.isSleeping() || p.isSwimming() || p.isGliding()) continue;
			if (mc.player.squaredDistanceTo(p) > 32 * 32) continue;
			if (p == mc.player && mc.options.getPerspective().isFirstPerson() && !Modules.SHADOW.enabled) continue;
			figures.add(pose(p, tick));
		}

		for (Figure f : figures) {
			if (Modules.SHADOW.enabled) shadow(mc, buf, m, cam, f);
			if (skeletonFor(mc, f)) {
				for (Vec3d[] bone : f.bones()) line(buf, m, cam, near(cam, bone[0]), near(cam, bone[1]), 0.022, 0xF0FFFFFF);
				dot(buf, m, cam, near(cam, f.leftEye()), 0.05, 0xFF000000 | rgb);
				dot(buf, m, cam, near(cam, f.rightEye()), 0.05, 0xFF000000 | rgb);
			}
		}
	}

	/** Zweiter Durchgang mit additivem Licht. */
	static void glow(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, long now, int rgb) {
		for (Figure f : figures) {
			if (!skeletonFor(mc, f)) continue;
			for (Vec3d[] bone : f.bones()) line(buf, m, cam, near(cam, bone[0]), near(cam, bone[1]), 0.08, 0x38000000 | rgb);
			dot(buf, m, cam, near(cam, f.leftEye()), 0.14, 0xC0000000 | rgb);
			dot(buf, m, cam, near(cam, f.rightEye()), 0.14, 0xC0000000 | rgb);
		}
		if (Modules.GHOSTS.enabled) ghosts(mc, buf, m, cam, now, rgb);
	}

	private static boolean skeletonFor(MinecraftClient mc, Figure f) {
		if (!Modules.SKELETON.enabled) return false;
		if (f.entity() == mc.player) return !mc.options.getPerspective().isFirstPerson();
		return Modules.SKELETON.option == 0;
	}

	/** Holt einen Punkt Richtung Kamera vor die Haut, auf dem Bildschirm bleibt er an derselben Stelle. */
	static Vec3d near(Vec3d cam, Vec3d p) {
		Vec3d to = cam.subtract(p);
		double d = to.length();
		return d < 0.8 ? p : p.add(to.multiply(0.42 / d));
	}

	/** Die Knochen der Figur, für den Leuchtkörper und die Hörner. */
	static List<Vec3d[]> bones(LivingEntity e, float tick) {
		return pose(e, tick).bones();
	}

	private static Figure pose(LivingEntity e, float tick) {
		Vec3d feet = e.getLerpedPos(tick);
		double yaw = Math.toRadians(e.lastBodyYaw + wrap(e.bodyYaw - e.lastBodyYaw) * tick);
		Vec3d fwd = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
		Vec3d right = new Vec3d(-fwd.z, 0, fwd.x);

		double step = e.limbAnimator.getAnimationProgress(tick) * 0.6662;
		double amount = Math.min(1f, e.limbAnimator.getAmplitude(tick));
		boolean sneak = e.isInSneakingPose();

		Vec3d hip = feet.add(0, sneak ? 0.62 : 0.70, 0).add(fwd.multiply(sneak ? -0.22 : 0));
		Vec3d neck = feet.add(0, sneak ? 1.15 : 1.38, 0).add(fwd.multiply(sneak ? 0.06 : 0));
		List<Vec3d[]> bones = new ArrayList<>();
		bones.add(new Vec3d[] {hip, neck});

		for (int side = -1; side <= 1; side += 2) {
			double phase = side > 0 ? 0 : Math.PI;
			// Beine
			double leg = Math.cos(step + phase) * 1.4 * amount;
			Vec3d top = hip.add(right.multiply(side * 0.12));
			Vec3d foot = top.add(fwd.multiply(-Math.sin(leg) * 0.68)).add(0, -Math.cos(leg) * 0.66, 0);
			bones.add(new Vec3d[] {hip, top});
			bones.add(new Vec3d[] {top, foot});
			// Arme schwingen gegengleich zu den Beinen
			double arm = Math.cos(step + phase + Math.PI) * amount;
			if (side > 0) arm -= Math.sin(e.getHandSwingProgress(tick) * Math.PI) * 1.4;
			Vec3d shoulder = neck.add(0, -0.08, 0).add(right.multiply(side * 0.30));
			Vec3d hand = shoulder.add(fwd.multiply(-Math.sin(arm) * 0.6)).add(right.multiply(side * 0.04))
					.add(0, -Math.cos(arm) * 0.6, 0);
			bones.add(new Vec3d[] {neck, shoulder});
			bones.add(new Vec3d[] {shoulder, hand});
		}

		double headYaw = Math.toRadians(e.lastHeadYaw + wrap(e.headYaw - e.lastHeadYaw) * tick);
		double pitch = Math.toRadians(e.getPitch(tick));
		Vec3d look = new Vec3d(-Math.sin(headYaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(headYaw) * Math.cos(pitch));
		Vec3d side = new Vec3d(-Math.cos(headYaw), 0, -Math.sin(headYaw));
		Vec3d head = neck.add(0, 0.24, 0);
		// Kopf als Achteck
		Vec3d up = side.crossProduct(look);
		for (int i = 0; i < 8; i++) {
			double a = Math.PI * 2 * i / 8, b = Math.PI * 2 * (i + 1) / 8;
			bones.add(new Vec3d[] {head.add(side.multiply(Math.cos(a) * 0.19)).add(up.multiply(Math.sin(a) * 0.19)),
					head.add(side.multiply(Math.cos(b) * 0.19)).add(up.multiply(Math.sin(b) * 0.19))});
		}
		Vec3d face = head.add(look.multiply(0.2)).add(0, 0.03, 0);
		return new Figure(e, feet, bones, head, face.add(side.multiply(-0.07)), face.add(side.multiply(0.07)));
	}

	private static float wrap(float degrees) {
		float d = degrees % 360f;
		return d >= 180f ? d - 360f : d < -180f ? d + 360f : d;
	}

	/** Wirft die Figur entlang der Sonne (nachts des Mondes) auf den Boden. */
	private static void shadow(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Figure f) {
		double ground = ground(mc, f.feet());
		if (Double.isNaN(ground)) return;
		double angle = (mc.world.getTimeOfDay() % 24000L) / 24000.0 * Math.PI * 2;
		double sx = Math.cos(angle), sy = Math.sin(angle);
		if (sy < 0) {
			sx = -sx;
			sy = -sy;
		}
		double stretch = sx / Math.max(0.45, sy);
		int color = 0x70000000;
		for (Vec3d[] bone : f.bones()) {
			Vec3d a = flat(bone[0], ground, stretch), b = flat(bone[1], ground, stretch);
			double dx = b.x - a.x, dz = b.z - a.z, length = Math.sqrt(dx * dx + dz * dz);
			if (length < 0.02) continue;
			double px = -dz / length * 0.075, pz = dx / length * 0.075;
			Effects.quad(buf, m, cam, a.x + px, a.y, a.z + pz, color, b.x + px, b.y, b.z + pz, color,
					b.x - px, b.y, b.z - pz, color, a.x - px, a.y, a.z - pz, color);
		}
	}

	private static Vec3d flat(Vec3d p, double ground, double stretch) {
		return new Vec3d(p.x - (p.y - ground) * stretch, ground + 0.015, p.z);
	}

	private static double ground(MinecraftClient mc, Vec3d feet) {
		BlockPos start = BlockPos.ofFloored(feet.x, feet.y - 0.01, feet.z);
		for (int i = 0; i < 4; i++) {
			BlockPos pos = start.down(i);
			VoxelShape shape = mc.world.getBlockState(pos).getCollisionShape(mc.world, pos);
			if (!shape.isEmpty()) return pos.getY() + shape.getBoundingBox().maxY;
		}
		return Double.NaN;
	}

	/** Drei Lichtgeister mit Schweif kreisen um deinen Gegner. */
	private static void ghosts(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, long now, int rgb) {
		LivingEntity target = Pvp.recentTarget();
		if (target == null) return;
		Vec3d p = target.getLerpedPos(mc.getRenderTickCounter().getTickProgress(true));
		for (int ghost = 0; ghost < 3; ghost++) {
			for (int tail = 0; tail < 14; tail++) {
				double t = now / 260.0 - tail * 0.16 + ghost * Math.PI * 2 / 3;
				double y = p.y + target.getHeight() * 0.5 + Math.sin(t * 0.7 + ghost * 2) * target.getHeight() * 0.35;
				Vec3d at = new Vec3d(p.x + Math.cos(t) * 0.75, y, p.z + Math.sin(t) * 0.75);
				dot(buf, m, cam, at, 0.16 * (1 - tail / 16.0), ((230 - tail * 15) << 24) | rgb);
			}
		}
	}

	/** Linie als schmales Band, das immer zur Kamera zeigt. */
	static void line(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Vec3d a, Vec3d b, double width, int color) {
		Vec3d side = b.subtract(a).crossProduct(cam.subtract(a));
		if (side.lengthSquared() < 1.0e-8) return;
		side = side.normalize().multiply(width);
		Effects.quad(buf, m, cam, a.x + side.x, a.y + side.y, a.z + side.z, color, b.x + side.x, b.y + side.y, b.z + side.z, color,
				b.x - side.x, b.y - side.y, b.z - side.z, color, a.x - side.x, a.y - side.y, a.z - side.z, color);
	}

	/** Weicher Lichtpunkt: in der Mitte deckend, zum Rand durchsichtig. */
	static void dot(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Vec3d p, double size, int color) {
		Vec3d view = cam.subtract(p);
		Vec3d right = view.crossProduct(new Vec3d(0, 1, 0));
		if (right.lengthSquared() < 1.0e-8) return;
		right = right.normalize().multiply(size);
		Vec3d up = right.crossProduct(view).normalize().multiply(size);
		int edge = color & 0x00FFFFFF;
		Vec3d[] corners = {p.add(right), p.add(up), p.subtract(right), p.subtract(up)};
		for (int i = 0; i < 4; i++) {
			Vec3d a = corners[i], b = corners[(i + 1) % 4];
			Effects.quad(buf, m, cam, p.x, p.y, p.z, color, a.x, a.y, a.z, edge, b.x, b.y, b.z, edge, p.x, p.y, p.z, color);
		}
	}
}
