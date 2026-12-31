package dev.eternal.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Hält die Abbautaste für dich gedrückt. Auf Servern nur, wenn man das selbst einschaltet. */
final class AutoMine {
	private static boolean holding;
	// Die zwei Ecken der Fläche, null = noch nicht gesetzt
	private static BlockPos first, second;

	/** Erste Ecke, zweite Ecke, beim dritten Mal wird die Fläche gelöscht. */
	static void corner(MinecraftClient mc) {
		if (mc.player == null) return;
		if (second != null) {
			first = second = null;
			say(mc, "Fläche gelöscht");
			return;
		}
		BlockPos pos = looking(mc);
		if (pos == null) {
			say(mc, "Schau auf einen Block, um eine Ecke zu setzen");
		} else if (first == null) {
			first = pos;
			say(mc, "Ecke 1 gesetzt");
		} else {
			// Grosse Flächen würden beim Suchen ruckeln
			long size = (long) (Math.abs(pos.getX() - first.getX()) + 1) * (Math.abs(pos.getY() - first.getY()) + 1)
					* (Math.abs(pos.getZ() - first.getZ()) + 1);
			if (size > 20000) {
				say(mc, "Zu groß (höchstens 20000 Blöcke)");
				return;
			}
			second = pos;
			AreaBot.reset();
			say(mc, "Ecke 2 gesetzt, Fläche steht");
		}
	}

	private static BlockPos looking(MinecraftClient mc) {
		return mc.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : null;
	}

	/** Ohne Fläche zählt jeder Block, mit Fläche nur die Blöcke darin. */
	private static boolean allowed(MinecraftClient mc) {
		if (second == null) return true;
		BlockPos p = looking(mc);
		return p != null && between(p.getX(), first.getX(), second.getX()) && between(p.getY(), first.getY(), second.getY())
				&& between(p.getZ(), first.getZ(), second.getZ());
	}

	private static boolean between(int v, int a, int b) {
		return v >= Math.min(a, b) && v <= Math.max(a, b);
	}

	/** Leuchtender Rahmen um die Fläche. */
	static void render(VertexConsumer buf, MatrixStack.Entry m, Vec3d cam, int rgb) {
		if (first == null) return;
		BlockPos other = second == null ? first : second;
		double[] x = {Math.min(first.getX(), other.getX()), Math.max(first.getX(), other.getX()) + 1};
		double[] y = {Math.min(first.getY(), other.getY()), Math.max(first.getY(), other.getY()) + 1};
		double[] z = {Math.min(first.getZ(), other.getZ()), Math.max(first.getZ(), other.getZ()) + 1};
		int color = 0xE0000000 | rgb;
		for (int i = 0; i < 2; i++) {
			for (int j = 0; j < 2; j++) {
				Body.line(buf, m, cam, new Vec3d(x[0], y[i], z[j]), new Vec3d(x[1], y[i], z[j]), 0.025, color);
				Body.line(buf, m, cam, new Vec3d(x[i], y[0], z[j]), new Vec3d(x[i], y[1], z[j]), 0.025, color);
				Body.line(buf, m, cam, new Vec3d(x[i], y[j], z[0]), new Vec3d(x[i], y[j], z[1]), 0.025, color);
			}
		}
	}

	static void toggle(MinecraftClient mc) {
		if (mc.player == null) return;
		Modules.AUTOMINE.enabled = !Modules.AUTOMINE.enabled;
		if (Modules.AUTOMINE.enabled) say(mc, "Auto-Abbauer an");
		else say(mc, "Auto-Abbauer aus");
	}

	static void tick(MinecraftClient mc) {
		if (mc.world == null) first = second = null;
		if (!Modules.AUTOMINE.enabled) AreaBot.reset();
		if (Modules.AUTOMINE.enabled && (mc.world == null || mc.player == null)) {
			// Beim Verlassen der Welt wieder aus, damit er nicht ungefragt weiterläuft
			Modules.AUTOMINE.enabled = false;
		}
		if (Modules.AUTOMINE.enabled && !mc.isInSingleplayer() && Modules.AUTOMINE.option == 0) {
			Modules.AUTOMINE.enabled = false;
			say(mc, "Für Server: im Menü per Rechtsklick auf \"Auch Server\" stellen");
		}
		// Allein laufen und zielen gibt es nur in der eigenen Einzelspielerwelt
		boolean bot = Modules.AUTOMINE.enabled && second != null && mc.isInSingleplayer() && mc.currentScreen == null;
		if (bot && mc.player.hurtTime > 0) {
			Modules.AUTOMINE.enabled = false;
			say(mc, "Auto-Abbauer aus: du nimmst Schaden");
			bot = false;
		}
		if (bot && !AreaBot.tick(mc, BlockPos.min(first, second), BlockPos.max(first, second))) {
			Modules.AUTOMINE.enabled = false;
			say(mc, "Fläche fertig");
			bot = false;
		}
		if (!bot) AreaBot.release(mc);
		BlockPos aim = bot ? looking(mc) : null;
		if (Modules.AUTOMINE.enabled && mc.currentScreen == null && allowed(mc) && (!bot || aim != null && AreaBot.wanted(mc, aim))) {
			ItemStack tool = mc.player.getMainHandStack();
			// Werkzeug nicht kaputt machen
			if (tool.isDamageable() && tool.getMaxDamage() - tool.getDamage() <= 10) {
				Modules.AUTOMINE.enabled = false;
				say(mc, "Auto-Abbauer aus: Werkzeug fast kaputt");
			} else {
				mc.options.attackKey.setPressed(true);
				holding = true;
				return;
			}
		}
		if (holding) {
			holding = false;
			mc.options.attackKey.setPressed(false);
		}
	}

	private static void say(MinecraftClient mc, String text) {
		if (mc.player != null) mc.player.sendMessage(Text.literal(text), true);
	}
}
