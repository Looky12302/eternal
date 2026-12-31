package dev.eternal.visuals;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * AFK-Modus für die eigene Einzelspielerwelt: dreht sich zum nächsten Block in der Fläche, läuft bei Bedarf hin
 * und räumt von oben nach unten ab. Blöcke neben Lava bleiben stehen.
 */
final class AreaBot {
	private static final Set<BlockPos> skipped = new HashSet<>();
	private static BlockPos target;
	private static int ticks;
	private static boolean walking;

	static void reset() {
		skipped.clear();
		target = null;
		ticks = 0;
	}

	/** Lässt Lauf- und Sprungtaste los. */
	static void release(MinecraftClient mc) {
		if (!walking) return;
		walking = false;
		mc.options.forwardKey.setPressed(false);
		mc.options.jumpKey.setPressed(false);
	}

	/** Liefert false, wenn in der Fläche nichts mehr zu tun ist. */
	static boolean tick(MinecraftClient mc, BlockPos min, BlockPos max) {
		if (target != null && !wanted(mc, target)) target = null;
		// Kommt er nach 15 Sekunden nicht ran, ist der Block erstmal egal
		if (target != null && ++ticks > 300) {
			skipped.add(target);
			target = null;
		}
		if (target == null) {
			target = next(mc, min, max);
			ticks = 0;
			if (target == null) return false;
		}

		Vec3d eye = mc.player.getEyePos();
		Vec3d to = Vec3d.ofCenter(target).subtract(eye);
		double flat = Math.sqrt(to.x * to.x + to.z * to.z);
		float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
		float pitch = (float) -Math.toDegrees(Math.atan2(to.y, flat));
		mc.player.setYaw(mc.player.getYaw() + MathHelper.clamp(MathHelper.wrapDegrees(yaw - mc.player.getYaw()), -20f, 20f));
		mc.player.setPitch(mc.player.getPitch() + MathHelper.clamp(pitch - mc.player.getPitch(), -20f, 20f));

		if (to.length() > 4.3 && flat > 0.8 && safeAhead(mc, to.x / flat, to.z / flat)) {
			walking = true;
			mc.options.forwardKey.setPressed(true);
			mc.options.jumpKey.setPressed(mc.player.horizontalCollision);
		} else {
			release(mc);
		}
		return true;
	}

	/** Nicht in Lava oder in tiefe Löcher laufen. */
	private static boolean safeAhead(MinecraftClient mc, double dx, double dz) {
		BlockPos ahead = BlockPos.ofFloored(mc.player.getX() + dx * 0.9, mc.player.getY() + 0.1, mc.player.getZ() + dz * 0.9);
		for (int depth = 0; depth <= 3; depth++) {
			BlockPos pos = ahead.down(depth);
			BlockState state = mc.world.getBlockState(pos);
			if (state.getFluidState().isIn(FluidTags.LAVA)) return false;
			if (depth > 0 && !state.getCollisionShape(mc.world, pos).isEmpty()) return true;
		}
		return false;
	}

	static boolean wanted(MinecraftClient mc, BlockPos pos) {
		BlockState state = mc.world.getBlockState(pos);
		if (state.isAir() || !state.getFluidState().isEmpty() || state.getHardness(mc.world, pos) < 0) return false;
		for (Direction side : Direction.values()) {
			if (mc.world.getBlockState(pos.offset(side)).getFluidState().isIn(FluidTags.LAVA)) return false;
		}
		// Nicht den Boden unter sich wegbauen, wenn darunter nichts kommt
		if (pos.equals(mc.player.getBlockPos().down())) {
			return !mc.world.getBlockState(pos.down()).getCollisionShape(mc.world, pos.down()).isEmpty();
		}
		return true;
	}

	/** Der oberste Block, davon der nächste. */
	private static BlockPos next(MinecraftClient mc, BlockPos min, BlockPos max) {
		BlockPos.Mutable pos = new BlockPos.Mutable();
		for (int y = max.getY(); y >= min.getY(); y--) {
			BlockPos best = null;
			double distance = Double.MAX_VALUE;
			for (int x = min.getX(); x <= max.getX(); x++) {
				for (int z = min.getZ(); z <= max.getZ(); z++) {
					pos.set(x, y, z);
					double d = mc.player.squaredDistanceTo(x + 0.5, y + 0.5, z + 0.5);
					if (d < distance && !skipped.contains(pos) && wanted(mc, pos)) {
						distance = d;
						best = pos.toImmutable();
					}
				}
			}
			if (best != null) return best;
		}
		return null;
	}
}
