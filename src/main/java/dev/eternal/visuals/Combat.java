package dev.eternal.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Reine Anzeigen rund um Schild und Sprint. Nichts davon klickt oder drückt für dich. */
final class Combat {
	// Der Server blockt erst, wenn der Schild 5 Ticks lang oben ist
	private static final int RAISE_TICKS = 5;

	static void render(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int accent) {
		if (mc.currentScreen != null) return;
		int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
		if (Modules.SHIELDOPT.enabled) shield(ctx, mc, tr, cx, cy + 18);
		if (Modules.SPRINT.enabled && mc.player.isSprinting()) {
			ctx.drawTextWithShadow(tr, "»", cx + 9, cy - 4, accent);
		}
	}

	private static void shield(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int cx, int y) {
		ItemStack shield = mc.player.getOffHandStack();
		if (!shield.isOf(Items.SHIELD)) shield = mc.player.getMainHandStack();
		if (!shield.isOf(Items.SHIELD)) return;

		float cooldown = mc.player.getItemCooldownManager().getCooldownProgress(shield, 0f);
		boolean up = mc.player.isUsingItem() && mc.player.getActiveItem().isOf(Items.SHIELD);
		int durability = shield.getMaxDamage() - shield.getDamage();

		if (cooldown > 0) {
			// Von der Axt deaktiviert
			bar(ctx, cx, y, cooldown, 0xFFFF4455);
			ctx.drawCenteredTextWithShadow(tr, "SCHILD AUS", cx, y + 6, 0xFFFF4455);
		} else if (up) {
			int time = mc.player.getItemUseTime();
			boolean ready = time >= RAISE_TICKS;
			int color = ready ? 0xFF4DEB8C : 0xFFFFC233;
			bar(ctx, cx, y, Math.min(1f, time / (float) RAISE_TICKS), color);
			ctx.drawCenteredTextWithShadow(tr, ready ? "BLOCKT" : "...", cx, y + 6, color);
		}
		if ((up || cooldown > 0) && durability < 60) {
			ctx.drawCenteredTextWithShadow(tr, "Haltbarkeit " + durability, cx, y + 16, 0xFFFFC233);
		}
	}

	private static void bar(DrawContext ctx, int cx, int y, float progress, int color) {
		ctx.fill(cx - 17, y - 1, cx + 17, y + 4, 0x90000000);
		ctx.fill(cx - 16, y, cx - 16 + Math.round(32 * progress), y + 3, color);
	}
}
