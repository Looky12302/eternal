package dev.eternal.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.option.Perspective;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * Free Look: beim Halten der Taste um dich herum schauen, ohne die Laufrichtung zu ändern.
 * Free Cam: Kamera fliegt im Freien, nur in der eigenen Einzelspielerwelt.
 */
public final class FreeView {
	private static boolean looking, flying;
	private static float yaw, pitch;
	private static Vec3d position = Vec3d.ZERO;
	private static Perspective before;
	private static Input savedInput;
	private static Object world;
	private static boolean cullingBefore;
	private static long lastFrame;

	/** Die Kamera benutzt gerade eine eigene Blickrichtung. */
	public static boolean active() {
		return looking || flying;
	}

	public static boolean flying() {
		return flying;
	}

	public static float yaw() {
		return yaw;
	}

	public static float pitch() {
		return pitch;
	}

	/** Mausbewegung geht an die Kamera statt an den Spieler. */
	public static void turn(double dx, double dy) {
		yaw += (float) dx * 0.15f;
		pitch = Math.max(-90f, Math.min(90f, pitch + (float) dy * 0.15f));
	}

	static void tick(MinecraftClient mc, boolean lookHeld, boolean toggleCam) {
		if (mc.player == null || mc.world != world) {
			stopLook(mc);
			stopCam(mc);
			world = mc.world;
			if (mc.player == null) return;
		}

		if (toggleCam) {
			if (flying) stopCam(mc);
			else startCam(mc);
		}
		// Bei Schaden, Tod oder geöffneter LAN-Welt sofort zurück
		if (flying && (!Modules.FREECAM.enabled || !mc.isInSingleplayer() || !mc.player.isAlive() || mc.player.hurtTime > 0)) {
			stopCam(mc);
		}
		if (flying) {
			// Aus der freien Kamera heraus nichts abbauen oder benutzen
			while (mc.options.attackKey.wasPressed()) {
			}
			while (mc.options.useKey.wasPressed()) {
			}
			mc.options.attackKey.setPressed(false);
			mc.options.useKey.setPressed(false);
		}

		boolean wantLook = lookHeld && !flying && Modules.FREELOOK.enabled && mc.currentScreen == null;
		if (wantLook && !looking) {
			looking = true;
			yaw = mc.player.getYaw();
			pitch = mc.player.getPitch();
			before = mc.options.getPerspective();
			mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
		} else if (!wantLook) {
			stopLook(mc);
		}
	}

	private static void startCam(MinecraftClient mc) {
		if (!Modules.FREECAM.enabled) return;
		if (!mc.isInSingleplayer()) {
			mc.player.sendMessage(Text.literal("Free Cam gibt es nur im Einzelspieler."), true);
			return;
		}
		stopLook(mc);
		flying = true;
		yaw = mc.player.getYaw();
		pitch = mc.player.getPitch();
		position = mc.player.getEyePos();
		lastFrame = System.nanoTime();
		before = mc.options.getPerspective();
		// Dritte Person, damit man die eigene Figur sieht
		mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
		savedInput = mc.player.input;
		mc.player.input = new Input();
		cullingBefore = mc.chunkCullingEnabled;
		mc.chunkCullingEnabled = false;
	}

	private static void stopCam(MinecraftClient mc) {
		if (!flying) return;
		flying = false;
		if (mc.player != null && savedInput != null) mc.player.input = savedInput;
		savedInput = null;
		mc.chunkCullingEnabled = cullingBefore;
		if (before != null) mc.options.setPerspective(before);
	}

	private static void stopLook(MinecraftClient mc) {
		if (!looking) return;
		looking = false;
		if (before != null) mc.options.setPerspective(before);
	}

	/** Nur durch freie Luft: nicht in Blöcke und nicht vom freien Himmel unter ein Dach oder in eine Höhle. */
	private static void tryMove(MinecraftClient mc, double dx, double dy, double dz) {
		Vec3d next = position.add(dx, dy, dz);
		Box space = new Box(next.x - 0.25, next.y - 0.25, next.z - 0.25, next.x + 0.25, next.y + 0.25, next.z + 0.25);
		if (!mc.world.isSpaceEmpty(space)) return;
		// Wer drinnen startet, darf raus; einmal draussen, geht es nicht mehr zurück unter ein Dach
		if (mc.world.isSkyVisible(BlockPos.ofFloored(position)) && !mc.world.isSkyVisible(BlockPos.ofFloored(next))) return;
		position = next;
	}

	/** Bewegt die freie Kamera in jedem Frame: WASD, Leertaste hoch, Schleichen runter, Sprinten schneller. */
	public static Vec3d move() {
		MinecraftClient mc = MinecraftClient.getInstance();
		long now = System.nanoTime();
		double seconds = Math.min(0.1, (now - lastFrame) / 1_000_000_000.0);
		lastFrame = now;
		if (mc.currentScreen != null) return position;

		double forward = (mc.options.forwardKey.isPressed() ? 1 : 0) - (mc.options.backKey.isPressed() ? 1 : 0);
		double side = (mc.options.rightKey.isPressed() ? 1 : 0) - (mc.options.leftKey.isPressed() ? 1 : 0);
		double up = (mc.options.jumpKey.isPressed() ? 1 : 0) - (mc.options.sneakKey.isPressed() ? 1 : 0);
		double speed = (mc.options.sprintKey.isPressed() ? 30 : 11) * seconds;
		double angle = Math.toRadians(yaw);
		double dx = (-Math.sin(angle) * forward - Math.cos(angle) * side) * speed;
		double dz = (Math.cos(angle) * forward - Math.sin(angle) * side) * speed;
		// In kleinen Schritten, damit man auch bei Lag nicht durch dünne Wände rutscht
		int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.max(Math.abs(up * speed), Math.abs(dz))) / 0.2));
		for (int i = 0; i < steps; i++) {
			// Jede Richtung einzeln, so gleitet die Kamera an Wänden entlang
			tryMove(mc, dx / steps, 0, 0);
			tryMove(mc, 0, up * speed / steps, 0);
			tryMove(mc, 0, 0, dz / steps);
		}
		return position;
	}
}
