package dev.eternal.visuals;

import java.util.Random;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.math.RotationAxis;

/** Messer-Tricks in der eigenen Ansicht: Ziehen, Drehen, Werfen, Ansehen. Nur Optik. */
public final class Knife {
	private static final Random RANDOM = new Random();
	private static final int DRAW = 0, SPIN = 1, TOSS = 2, INSPECT = 3;
	private static final long[] LENGTH = {420, 900, 1100, 2200};

	private static Item held;
	private static int trick;
	private static long start;

	/** Taste V: startet einen Trick. */
	static void play() {
		if (!active()) return;
		int option = Modules.TRICKS.option;
		trick = option == 0 ? SPIN + RANDOM.nextInt(3) : option;
		start = System.currentTimeMillis();
	}

	private static boolean active() {
		return Modules.BLADES.enabled && Modules.TRICKS.enabled;
	}

	/** Wird für das Item in der Haupthand in jedem Frame aufgerufen. */
	public static void apply(MatrixStack matrices, ItemStack item, float side, float swingProgress) {
		boolean sword = item.isIn(ItemTags.SWORDS);
		if (item.getItem() != held) {
			held = item.getItem();
			trick = DRAW;
			start = sword ? System.currentTimeMillis() : 0;
		}
		if (!sword || !active() || start == 0) return;
		float t = (System.currentTimeMillis() - start) / (float) LENGTH[trick];
		// Ein Schlag bricht den Trick sofort ab
		if (t >= 1f || (swingProgress > 0f && trick != DRAW)) {
			start = 0;
			return;
		}
		float ease = t * t * (3f - 2f * t);

		// Um die Mitte des Messers drehen
		matrices.translate(side * 0.56f, -0.42f, -0.72f);
		if (trick == DRAW) {
			float left = (1f - t) * (1f - t);
			matrices.translate(0f, -0.25f * left, 0f);
			matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -360f * left));
		} else if (trick == SPIN) {
			// Butterfly-Flip: zweimal um sich selbst, dabei leicht kippen
			float lift = (float) Math.sin(Math.PI * t);
			matrices.translate(-side * 0.12f * lift, 0.1f * lift, 0f);
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) Math.sin(Math.PI * 4 * t) * 35f));
			matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 720f * ease));
		} else if (trick == TOSS) {
			float height = 4f * t * (1f - t);
			matrices.translate(-side * 0.2f * height, 0.55f * height, 0f);
			matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -1080f * ease));
		} else {
			// Ansehen: zur Mitte holen, beide Seiten zeigen, zurück
			float in = smooth(Math.min(1f, t / 0.18f)) * smooth(Math.min(1f, (1f - t) / 0.18f));
			matrices.translate(-side * 0.3f * in, 0.14f * in, 0.05f * in);
			float turn = (float) Math.sin(Math.PI * 2 * Math.max(0f, Math.min(1f, (t - 0.15f) / 0.7f)));
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (55f + 65f * turn) * in));
			matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 18f * in));
		}
		matrices.translate(-side * 0.56f, 0.42f, 0.72f);
	}

	private static float smooth(float x) {
		return x * x * (3f - 2f * x);
	}
}
