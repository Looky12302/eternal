package dev.eternal.visuals;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/** Skins, Capes und Schmuck für den eigenen Spieler. Alles nur auf deinem Bildschirm sichtbar. */
public final class Cosmetics {
	private static final String[] SKINS = {"glow_white", "glow_cracks", "glow_cloud", "glow_tint", "void", "frost", "shadow", "demon", "galaxy", "gentle"};
	private static final String[] CAPES = {"nebula", "flame", "ice", "eternal", "moon"};

	private record Point(Vec3d pos, long time) {
	}

	private static final ArrayDeque<Point> path = new ArrayDeque<>();

	public static SkinTextures skin(SkinTextures original) {
		boolean skin = Modules.MYSKIN.enabled, cape = Modules.MYCAPE.enabled;
		if (!skin && !cape) return original;
		Optional<AssetInfo.TextureAssetInfo> body = skin ? asset("skins/" + SKINS[Modules.MYSKIN.option]) : Optional.empty();
		Optional<AssetInfo.TextureAssetInfo> back = cape ? asset("capes/" + CAPES[Modules.MYCAPE.option]) : Optional.empty();
		Optional<PlayerSkinType> model = skin ? Optional.of(PlayerSkinType.WIDE) : Optional.empty();
		return original.withOverride(SkinTextures.SkinOverride.create(body, back, back, model));
	}

	static String skinName() {
		return SKINS[Modules.MYSKIN.option];
	}

	static boolean glowSkin() {
		return Modules.MYSKIN.enabled && skinName().startsWith("glow_");
	}

	/** Weicher Schein um den Körper: die Bänder liegen in der Mitte, sichtbar ist nur, was übersteht. */
	private static void halo(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, List<Vec3d[]> bones, int rgb) {
		int color = skinName().equals("glow_tint") ? rgb : Glow.mix(rgb, 0xFFFFFF, 0.75);
		for (int i = 0; i < 9; i++) {
			// Das ersetzte Knochenbein bekommt keinen Schein
			if (Modules.BONELEG.enabled && i == (Modules.BONELEG.option == 0 ? 6 : 2)) continue;
			double w = i == 0 ? 0.40 : 0.21;
			Body.line(buf, m, cam, bones.get(i)[0], bones.get(i)[1], w, Glow.argb(34, color));
			Body.line(buf, m, cam, bones.get(i)[0], bones.get(i)[1], w * 0.75, Glow.argb(48, color));
			Body.dot(buf, m, cam, bones.get(i)[1], w * 1.5, Glow.argb(38, color));
		}
		if (!Modules.HEADLESS.enabled) Body.dot(buf, m, cam, bones.get(0)[1].add(0, 0.25, 0), 0.62, Glow.argb(105, color));
	}

	private static Optional<AssetInfo.TextureAssetInfo> asset(String name) {
		return Optional.of(new AssetInfo.TextureAssetInfo(Identifier.of("eternalvisuals", name)));
	}

	private static boolean shown(MinecraftClient mc) {
		return !mc.options.getPerspective().isFirstPerson() && !mc.player.isInvisible() && mc.player.isAlive()
				&& !mc.player.isSpectator() && !mc.player.isSleeping() && !mc.player.isSwimming() && !mc.player.isGliding();
	}

	/** Wird vom Modell-Mixin gefragt: Soll dieses Teil beim eigenen Spieler unsichtbar sein? */
	public static boolean hideHead(int entityId) {
		MinecraftClient mc = MinecraftClient.getInstance();
		return Modules.HEADLESS.enabled && mc.player != null && mc.player.getId() == entityId;
	}

	public static boolean hideLeg(int entityId, boolean rightLeg) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!Modules.BONELEG.enabled || mc.player == null || mc.player.getId() != entityId) return false;
		// Nur ausblenden, wenn auch das Ersatzbein gezeichnet wird
		return (Modules.BONELEG.option == 0) == rightLeg && shown(mc) && !Emotes.playing();
	}

	static boolean needsLight() {
		return glowSkin() || Modules.HEADLESS.enabled || Modules.BONELEG.enabled || Modules.BODYGLOW.enabled || Modules.HORNS.enabled || Modules.SPIRAL.enabled || Modules.COMETS.enabled;
	}

	private static int hornColor(int rgb) {
		return Modules.HORNS.option == 1 ? 0xFFFFFF : Modules.HORNS.option == 2 ? 0xFF2838 : rgb;
	}

	/** Kopf: Drehpunkt am Hals und drei Achsen. */
	private record Head(Vec3d neck, Vec3d side, Vec3d up, Vec3d look) {
		Vec3d at(double s, double u, double f) {
			return neck.add(side.multiply(s)).add(up.multiply(u)).add(look.multiply(f));
		}
	}

	private static Head head(MinecraftClient mc, List<Vec3d[]> bones, float tick) {
		float yaw = mc.player.lastHeadYaw + wrap(mc.player.headYaw - mc.player.lastHeadYaw) * tick;
		double y = Math.toRadians(yaw), p = Math.toRadians(mc.player.getPitch(tick));
		Vec3d look = new Vec3d(-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p));
		Vec3d side = new Vec3d(-Math.cos(y), 0, -Math.sin(y));
		return new Head(bones.get(0)[1], side, side.crossProduct(look), look);
	}

	private static float wrap(float degrees) {
		float d = degrees % 360f;
		return d >= 180f ? d - 360f : d < -180f ? d + 360f : d;
	}

	/** Punkte eines gebogenen Horns, side ist -1 oder 1. */
	private static Vec3d[] horn(Head head, int side) {
		Vec3d a = head.at(side * 0.17, 0.42, 0.02), b = head.at(side * 0.55, 0.55, -0.06), c = head.at(side * 0.40, 0.98, 0.14);
		Vec3d[] points = new Vec3d[11];
		for (int i = 0; i <= 10; i++) {
			double t = i / 10.0;
			points[i] = a.multiply((1 - t) * (1 - t)).add(b.multiply(2 * t * (1 - t))).add(c.multiply(t * t));
		}
		return points;
	}

	/** Deckende Teile (die Hörner selbst). */
	static void render(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam) {
		if (!shown(mc) || Emotes.playing()) return;
		if (!Modules.HORNS.enabled && !Modules.BONELEG.enabled && !Modules.HELM.enabled) return;
		float tick = mc.getRenderTickCounter().getTickProgress(true);
		List<Vec3d[]> bones = Body.bones(mc.player, tick);
		if (Modules.BONELEG.enabled) boneLeg(buf, m, cam, bones);
		Head head = head(mc, bones, tick);
		if (Modules.HELM.enabled && !Modules.HEADLESS.enabled) helm(buf, m, cam, head);
		if (Modules.HORNS.enabled && !Modules.HEADLESS.enabled) horns(buf, m, cam, head);
	}

	private static void horns(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Head head) {
		for (int side = -1; side <= 1; side += 2) {
			Vec3d[] p = horn(head, side);
			for (int i = 0; i < 10; i++) {
				tube(buf, m, cam, p[i], p[i + 1], 0.075 * (1 - i / 11.0), 0.075 * (1 - (i + 1) / 11.0), 0x0E0E14, i);
			}
			// Dornen
			for (int i : new int[] {3, 5, 7}) {
				Vec3d out = p[i].add(head.side().multiply(side * 0.13)).add(head.up().multiply(i == 5 ? -0.04 : 0.07));
				tube(buf, m, cam, p[i], out, 0.028, 0.002, 0x0E0E14, i);
			}
		}
	}

	private static void tube(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Vec3d a, Vec3d b, double ra, double rb, int rgb, int step) {
		Vec3d dir = b.subtract(a).normalize();
		Vec3d x = dir.crossProduct(Math.abs(dir.y) > 0.9 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize();
		Vec3d y = dir.crossProduct(x);
		for (int k = 0; k < 6; k++) {
			double p = Math.PI * k / 3, q = Math.PI * (k + 1) / 3;
			Vec3d u = x.multiply(Math.cos(p)).add(y.multiply(Math.sin(p))), v = x.multiply(Math.cos(q)).add(y.multiply(Math.sin(q)));
			// Jede Seite etwas anders hell, damit es räumlich wirkt
			int color = 0xFF000000 | Glow.mix(rgb, 0xFFFFFF, (k % 3) * 0.04 + step * 0.008);
			Vec3d c = a.add(u.multiply(ra)), d = a.add(v.multiply(ra)), e = b.add(v.multiply(rb)), f = b.add(u.multiply(rb));
			Effects.quad(buf, m, cam, c.x, c.y, c.z, color, d.x, d.y, d.z, color, e.x, e.y, e.z, color, f.x, f.y, f.z, color);
		}
	}

	private static void neckFlame(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Vec3d neck, long now, int rgb) {
		for (int i = 0; i < 9; i++) {
			double t = ((now / 700.0) + i / 9.0) % 1.0;
			Vec3d at = neck.add(Math.sin(i * 2.4 + now / 200.0) * 0.08 * (1 - t), 0.04 + t * 0.42, Math.cos(i * 3.1 + now / 230.0) * 0.08 * (1 - t));
			Body.dot(buf, m, cam, at, 0.13 * (1 - t) + 0.02, Glow.argb(170 * (1 - t), rgb));
		}
	}

	/** Oberes und unteres Ende des ersetzten Beins. */
	private static Vec3d[] leg(List<Vec3d[]> bones) {
		Vec3d[] bone = bones.get(Modules.BONELEG.option == 0 ? 6 : 2);
		return new Vec3d[] {bone[0], bone[0].lerp(bone[1], 1.04)};
	}

	/** Dünnes, kantiges Gerippe: Oberschenkel, Knie, zwei Unterschenkelstreben und ein Klotz als Fuss. */
	private static void boneLeg(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, List<Vec3d[]> bones) {
		Vec3d[] leg = leg(bones);
		Vec3d top = leg[0], foot = leg[1];
		Vec3d knee = top.lerp(foot, 0.48);
		int bone = 0xD8D4C4, dark = 0x34323C;
		tube(buf, m, cam, top, top.lerp(foot, 0.08), 0.12, 0.11, dark, 4);
		tube(buf, m, cam, top.lerp(foot, 0.08), knee, 0.075, 0.05, bone, 4);
		tube(buf, m, cam, top.lerp(foot, 0.41), top.lerp(foot, 0.55), 0.095, 0.095, dark, 4);
		Vec3d side = foot.subtract(knee).crossProduct(new Vec3d(1, 0, 1)).normalize().multiply(0.055);
		tube(buf, m, cam, knee.add(side), foot.add(side.multiply(0.5)), 0.036, 0.028, bone, 4);
		tube(buf, m, cam, knee.subtract(side), foot.subtract(side.multiply(0.5)), 0.036, 0.028, bone, 4);
		tube(buf, m, cam, top.lerp(foot, 0.91), foot, 0.11, 0.125, dark, 4);
	}

	private static void helm(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Head head) {
		int metal = Modules.HELM.option == 0 ? 0xE8B83C : Modules.HELM.option == 1 ? 0xD4DCE6 : 0x2A2832;
		// Reif einmal um den Kopf, knapp ausserhalb der Haut
		double r = 0.262;
		double[][] corners = {{-r, -r}, {r, -r}, {r, r}, {-r, r}};
		for (int i = 0; i < 4; i++) {
			double[] a = corners[i], b = corners[(i + 1) % 4];
			Vec3d p = head.at(a[0], 0.33, a[1]), q = head.at(b[0], 0.33, b[1]);
			Vec3d s = head.at(b[0], 0.40, b[1]), t = head.at(a[0], 0.40, a[1]);
			int color = 0xFF000000 | Glow.mix(metal, 0x000000, i % 2 * 0.18);
			Effects.quad(buf, m, cam, p.x, p.y, p.z, color, q.x, q.y, q.z, color, s.x, s.y, s.z, color, t.x, t.y, t.z, color);
		}
		for (int side = -1; side <= 1; side += 2) {
			for (int f = 0; f < 5; f++) {
				Vec3d root = head.at(side * 0.27, 0.36 - f * 0.035, 0.05 - f * 0.03);
				Vec3d tip = head.at(side * (0.42 + f * 0.015), 0.82 - f * 0.13, -0.14 - f * 0.07);
				Vec3d wide = head.up().multiply(-0.055).add(head.look().multiply(-0.05));
				Vec3d mid = root.lerp(tip, 0.55).add(wide);
				int color = 0xFF000000 | Glow.mix(metal, 0xFFFFFF, 0.45 - f * 0.09);
				int base = 0xFF000000 | metal;
				Effects.quad(buf, m, cam, root.x, root.y, root.z, base, mid.x, mid.y, mid.z, color, tip.x, tip.y, tip.z, color,
						root.lerp(tip, 0.6).x, root.lerp(tip, 0.6).y, root.lerp(tip, 0.6).z, base);
			}
		}
	}

	/** Alles Leuchtende, additiv gezeichnet. */
	static void glow(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, long now, int rgb) {
		float tick = mc.getRenderTickCounter().getTickProgress(true);
		Vec3d feet = mc.player.getLerpedPos(tick);
		if (Modules.SPIRAL.enabled) spiral(mc, buf, m, cam, feet, now, rgb);
		else path.clear();
		if (!shown(mc)) return;

		List<Vec3d[]> bones = Body.bones(mc.player, tick);
		if (Modules.HEADLESS.enabled && Modules.HEADLESS.option == 1 && !Emotes.playing()) neckFlame(buf, m, cam, bones.get(0)[1], now, rgb);
		if (Modules.BONELEG.enabled && !Emotes.playing()) {
			Vec3d[] leg = leg(bones);
			Vec3d knee = Body.near(cam, leg[0].lerp(leg[1], 0.48));
			Body.dot(buf, m, cam, knee, 0.17, Glow.argb(130, rgb));
			Body.dot(buf, m, cam, knee, 0.06, 0xC0FFFFFF);
		}
		if (glowSkin() && !Emotes.playing()) halo(buf, m, cam, bones, rgb);
		if (Modules.BODYGLOW.enabled && !glowSkin() && !Emotes.playing()) {
			int bright = Glow.mix(rgb, 0xFFFFFF, 0.6);
			double pulse = 0.85 + 0.15 * Math.sin(now / 350.0);
			for (int i = 0; i < 9; i++) {
				// Rumpf breiter als Arme und Beine
				double w = i == 0 ? 0.24 : 0.11;
				Vec3d a = Body.near(cam, bones.get(i)[0]), b = Body.near(cam, bones.get(i)[1]);
				Body.line(buf, m, cam, a, b, w * 1.7, Glow.argb(26 * pulse, rgb));
				Body.line(buf, m, cam, a, b, w, Glow.argb(60 * pulse, bright));
				Body.dot(buf, m, cam, b, w * 1.6, Glow.argb(55 * pulse, rgb));
			}
			Vec3d skull = Body.near(cam, bones.get(0)[1].add(0, 0.25, 0));
			if (!Modules.HEADLESS.enabled) {
				Body.dot(buf, m, cam, skull, 0.5, Glow.argb(75 * pulse, rgb));
				Body.dot(buf, m, cam, skull, 0.26, Glow.argb(110 * pulse, bright));
			}
		}
		if (Modules.HORNS.enabled && !Modules.HEADLESS.enabled && !Emotes.playing()) {
			Head head = head(mc, bones, tick);
			int color = hornColor(rgb);
			for (int side = -1; side <= 1; side += 2) {
				Vec3d[] p = horn(head, side);
				for (int i = 6; i < 10; i++) Body.line(buf, m, cam, p[i], p[i + 1], 0.045, Glow.argb(40 + (i - 6) * 55, color));
				Body.dot(buf, m, cam, p[10], 0.12, Glow.argb(220, color));
				for (int i : new int[] {3, 5, 7}) {
					Vec3d out = p[i].add(head.side().multiply(side * 0.13)).add(head.up().multiply(i == 5 ? -0.04 : 0.07));
					Body.dot(buf, m, cam, out, 0.045, Glow.argb(170, color));
				}
			}
		}
		if (Modules.COMETS.enabled) comets(buf, m, cam, feet.add(0, mc.player.isInSneakingPose() ? 1.45 : 1.7, 0), now, rgb);
	}

	private static void comets(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Vec3d center, long now, int rgb) {
		for (int c = 0; c < 3; c++) {
			Vec3d last = null;
			for (int k = 0; k < 20; k++) {
				double t = now / 430.0 - k * 0.11 + c * Math.PI * 2 / 3;
				double r = 0.72 + 0.14 * Math.sin(t * 1.7 + c);
				Vec3d at = center.add(Math.cos(t) * r, Math.sin(t * 1.3 + c * 2) * 0.32, Math.sin(t) * r);
				double fade = 1 - k / 20.0;
				if (last != null) Body.line(buf, m, cam, last, at, 0.04 * fade, Glow.argb(210 * fade, rgb));
				else {
					Body.dot(buf, m, cam, at, 0.17, Glow.argb(150, rgb));
					Body.dot(buf, m, cam, at, 0.06, 0xFFFFFFFF);
				}
				last = at;
			}
		}
	}

	private static void spiral(MinecraftClient mc, VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, Vec3d feet, long now, int rgb) {
		Point newest = path.peekLast();
		if (newest != null && newest.pos().squaredDistanceTo(feet) > 36) path.clear();
		if (newest == null || (now - newest.time() > 25 && newest.pos().squaredDistanceTo(feet) > 0.01)) {
			path.addLast(new Point(feet, now));
		}
		while (!path.isEmpty() && now - path.peekFirst().time() > 1100) path.removeFirst();
		List<Point> points = new ArrayList<>(path);
		for (int strand = 0; strand < 2; strand++) {
			Vec3d last = null;
			for (int i = 1; i < points.size(); i++) {
				Vec3d from = points.get(i - 1).pos(), to = points.get(i).pos();
				Vec3d dir = to.subtract(from);
				if (dir.lengthSquared() < 1.0e-6) continue;
				dir = dir.normalize();
				Vec3d x = dir.crossProduct(Math.abs(dir.y) > 0.9 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize();
				Vec3d y = x.crossProduct(dir);
				for (int s = 0; s < 3; s++) {
					double f = s / 3.0;
					double time = points.get(i - 1).time() + (points.get(i).time() - points.get(i - 1).time()) * f;
					double age = (now - time) / 1100.0;
					double phase = time / 55.0 + strand * Math.PI;
					double r = 0.28 + age * 0.22;
					Vec3d at = from.lerp(to, f).add(0, 0.85, 0).add(x.multiply(Math.cos(phase) * r)).add(y.multiply(Math.sin(phase) * r));
					// In der ersten Person nicht direkt vor die Augen
					boolean clear = !mc.options.getPerspective().isFirstPerson() || at.squaredDistanceTo(cam) > 4;
					if (last != null && clear && age < 1) Glow.line(buf, m, cam, last, at, 0.022 * (1 - age) + 0.004, 220 * (1 - age), rgb);
					last = at;
				}
			}
		}
	}
}
