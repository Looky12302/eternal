package dev.eternal.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.entity.model.BipedEntityModel;

/** Emotes: reine Animationen am eigenen Modell, andere Spieler sehen davon nichts. */
public final class Emotes {
	static final String[] NAMES = {"Winken", "Dab", "T-Pose", "Klatschen", "Tanzen", "Kreisel"};

	private static int current = -1;
	private static long start;
	private static double x, y, z;
	private static Perspective before;

	static boolean playing() {
		return current >= 0;
	}

	static void play(MinecraftClient mc, int emote) {
		if (mc.player == null) return;
		if (current < 0) before = mc.options.getPerspective();
		current = emote;
		start = System.currentTimeMillis();
		x = mc.player.getX();
		y = mc.player.getY();
		z = mc.player.getZ();
		mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
	}

	static void stop(MinecraftClient mc) {
		if (current < 0) return;
		current = -1;
		if (before != null && mc.options.getPerspective() == Perspective.THIRD_PERSON_FRONT) mc.options.setPerspective(before);
	}

	/** Bewegen, Schlagen, Benutzen, Schleichen oder Schaden beendet das Emote sofort. */
	static void tick(MinecraftClient mc) {
		if (current < 0) return;
		if (mc.player == null) {
			stop(mc);
			return;
		}
		double dx = mc.player.getX() - x, dy = mc.player.getY() - y, dz = mc.player.getZ() - z;
		boolean input = mc.currentScreen == null && (mc.options.attackKey.isPressed() || mc.options.useKey.isPressed()
				|| mc.options.sneakKey.isPressed() || mc.options.jumpKey.isPressed());
		if (input || mc.player.hurtTime > 0 || !mc.player.isAlive() || dx * dx + dy * dy + dz * dz > 0.04) stop(mc);
	}

	public static void pose(BipedEntityModel<?> model, int entityId) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (current < 0 || mc.player == null || mc.player.getId() != entityId) return;
		float t = (System.currentTimeMillis() - start) / 1000f;
		ModelPart right = model.rightArm, left = model.leftArm, head = model.head;
		switch (current) {
			case 0 -> set(right, 0, 0, 2.6f + sin(t * 9) * 0.35f);
			case 1 -> {
				set(left, 0, 0, -2.1f);
				set(right, -1.9f, -0.9f, 0);
				head.pitch = 0.55f;
				head.yaw = 0.35f;
			}
			case 2 -> {
				set(right, 0, 0, 1.5708f);
				set(left, 0, 0, -1.5708f);
			}
			case 3 -> {
				float open = Math.abs(sin(t * 8)) * 0.4f;
				set(right, -1.4f, -0.55f + open, 0);
				set(left, -1.4f, 0.55f - open, 0);
			}
			case 4 -> {
				float beat = sin(t * 6.5f);
				set(right, -2.5f + beat * 0.6f, 0, 0.3f);
				set(left, -2.5f - beat * 0.6f, 0, -0.3f);
				model.rightLeg.pitch = Math.max(0, beat) * -0.5f;
				model.leftLeg.pitch = Math.max(0, -beat) * -0.5f;
				head.roll = beat * 0.18f;
				model.getRootPart().yaw = sin(t * 3.25f) * 0.5f;
			}
			default -> {
				set(right, 0, 0, 1.6f);
				set(left, 0, 0, -1.6f);
				model.getRootPart().yaw = t * 8;
			}
		}
	}

	private static float sin(float v) {
		return (float) Math.sin(v);
	}

	private static void set(ModelPart part, float pitch, float yaw, float roll) {
		part.pitch = pitch;
		part.yaw = yaw;
		part.roll = roll;
	}
}
