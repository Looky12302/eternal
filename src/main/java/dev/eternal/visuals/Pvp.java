package dev.eternal.visuals;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.EntityHitResult;

/** PvP-Anzeigen. Sie zeigen nur Infos an und klicken oder zielen nie für dich. */
public final class Pvp {
	private static final int RED = 0xFFFF5555, GREEN = 0xFF55FF88;
	private static final Item[] ITEMS = {Items.TOTEM_OF_UNDYING, Items.END_CRYSTAL, Items.OBSIDIAN, Items.RESPAWN_ANCHOR,
			Items.GLOWSTONE, Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.WIND_CHARGE};
	private static final ItemStack[] ICONS = new ItemStack[ITEMS.length];
	private static final int[] counts = new int[ITEMS.length];

	private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private static final EquipmentSlot[] GEAR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
			EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
	private static final Item[] COOLDOWN_ITEMS = {Items.ENDER_PEARL, Items.WIND_CHARGE, Items.SHIELD};

	private static LivingEntity attacked;
	private static long attackedAt;
	private static double peakY;
	private static float fall;

	private static final Map<String, Integer> pops = new LinkedHashMap<>();
	private static Object lastWorld, session;
	private static int combo, lastHurt;
	private static long hitAt, comboAt;
	private static double hitDistance;
	private static boolean armorLow;

	private static int kills, deaths;
	private static boolean wasDead;

	public static void ownPop() {
		Sounds.play(Modules.OWNPOPSOUND);
	}

	public static void pop(String name) {
		Sounds.play(Modules.POPSOUND);
		pops.merge(name, 1, Integer::sum);
		if (pops.size() > 5) pops.remove(pops.keySet().iterator().next());
	}

	static void init() {
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			if (world instanceof net.minecraft.client.world.ClientWorld && entity instanceof LivingEntity living) {
				attacked = living;
				attackedAt = System.currentTimeMillis();
				hitAt = comboAt = attackedAt;
				combo++;
				hitDistance = Math.sqrt(living.getBoundingBox().squaredMagnitude(player.getEyePos()));
				if (Modules.HITPARTICLES.enabled) Effects.burst(living);
				Sounds.play(Modules.HITSOUND);
			}
			return ActionResult.PASS;
		});
	}

	/** Der zuletzt geschlagene Gegner (6 Sekunden) oder null. */
	static LivingEntity recentTarget() {
		if (attacked == null || attacked.isDead() || attacked.isRemoved()
				|| System.currentTimeMillis() - attackedAt > 6000) return null;
		return attacked;
	}

	static void tick(MinecraftClient mc) {
		if (mc.player == null) return;

		if (mc.world != lastWorld) {
			lastWorld = mc.world;
			pops.clear();
			combo = 0;
			attacked = null;
		}
		if (mc.world != null && mc.getNetworkHandler() != session) {
			session = mc.getNetworkHandler();
			kills = deaths = 0;
		}
		boolean dead = mc.player.isDead();
		if (dead && !wasDead) deaths++;
		wasDead = dead;
		// Selbst getroffen oder 3 Sekunden Pause beenden die Combo
		if (mc.player.hurtTime > lastHurt || System.currentTimeMillis() - comboAt > 3000) combo = 0;
		lastHurt = mc.player.hurtTime;

		if (attacked != null && attacked.isDead()) {
			if (System.currentTimeMillis() - attackedAt < 6000) {
				if (Modules.KILLFX.enabled) Effects.kill(attacked);
				Sounds.play(Modules.KILLSOUND);
				if (attacked instanceof net.minecraft.entity.player.PlayerEntity) kills++;
				pops.remove(attacked.getName().getString());
			}
			attacked = null;
		}

		armorLow = false;
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			ItemStack piece = mc.player.getEquippedStack(slot);
			if (piece.isDamageable() && piece.getMaxDamage() - piece.getDamage() < piece.getMaxDamage() * 0.15) armorLow = true;
		}

		if (mc.player.isOnGround() || mc.player.isTouchingWater() || mc.player.isGliding() || mc.player.isClimbing()
				|| mc.player.getAbilities().flying || mc.player.getVelocity().y > 0) {
			peakY = mc.player.getY();
		}
		fall = (float) Math.max(0, peakY - mc.player.getY());

		if (!Modules.COUNTER.enabled) return;
		java.util.Arrays.fill(counts, 0);
		for (int slot = 0; slot < 36; slot++) count(mc.player.getInventory().getStack(slot));
		count(mc.player.getOffHandStack());
	}

	private static void count(ItemStack stack) {
		for (int i = 0; i < ITEMS.length; i++) {
			if (stack.isOf(ITEMS[i])) counts[i] += stack.getCount();
		}
	}

	static void render(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int accent, boolean editing) {
		if (Modules.COUNTER.enabled) counter(ctx, tr);
		warnings(ctx, mc, tr, accent, editing);
		extras(ctx, mc, tr, accent, editing);
		if (Modules.CRIT.enabled && recentTarget() != null && fall > 0 && !mc.player.isOnGround() && !mc.player.isSprinting()
				&& !mc.player.isTouchingWater() && !mc.player.isClimbing() && mc.player.getAttackCooldownProgress(0f) > 0.9f) {
			ctx.drawCenteredTextWithShadow(tr, "CRIT", ctx.getScaledWindowWidth() / 2,
					ctx.getScaledWindowHeight() / 2 - 18, accent);
		}
		if (Modules.KD.enabled) {
			Module m = Modules.KD;
			m.w = 82;
			m.h = 13;
			int x = px(ctx, m), y = py(ctx, m);
			Ui.panel(ctx, x, y, m.w, m.h);
			ctx.drawTextWithShadow(tr, "Kills " + kills + "  Tode " + deaths, x + 4, y + 3, Modules.hudText());
		}
		if (Modules.TARGET.enabled) target(ctx, mc, tr, accent, editing);
		if (Modules.MACE.enabled) mace(ctx, mc, tr, accent, editing);
		if (Modules.COOLDOWN.enabled && mc.options.getPerspective().isFirstPerson() && mc.currentScreen == null) {
			float progress = mc.player.getAttackCooldownProgress(0f);
			if (progress < 1f) {
				int x = ctx.getScaledWindowWidth() / 2 - 12, y = ctx.getScaledWindowHeight() / 2 + 10;
				ctx.fill(x, y, x + 24, y + 3, Modules.hudBackground());
				ctx.fill(x, y, x + Math.round(24 * progress), y + 3, accent);
			}
		}
	}

	private static void extras(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int accent, boolean editing) {
		LivingEntity enemy = recentTarget();
		if (enemy == null && mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living) {
			enemy = living;
		}

		if (Modules.SHIELDINFO.enabled && enemy != null && enemy.isBlocking()) {
			ctx.drawCenteredTextWithShadow(tr, "Gegner blockt!", ctx.getScaledWindowWidth() / 2,
					ctx.getScaledWindowHeight() / 2 + 18, 0xFFFFCC33);
		}

		if (Modules.ENEMYGEAR.enabled) {
			Module m = Modules.ENEMYGEAR;
			m.w = 112;
			m.h = 18;
			int x = px(ctx, m), y = py(ctx, m);
			if (enemy != null) {
				Ui.panel(ctx, x, y, m.w, m.h);
				int i = 0;
				for (EquipmentSlot slot : GEAR_SLOTS) {
					ItemStack stack = enemy.getEquippedStack(slot);
					if (!stack.isEmpty()) ctx.drawItem(stack, x + 2 + i * 18, y + 1);
					i++;
				}
			} else if (editing) {
				ctx.drawTextWithShadow(tr, "Gegner Items", x + 4, y + 5, accent);
			}
		}

		if (Modules.ITEMCD.enabled) {
			Module m = Modules.ITEMCD;
			m.w = 60;
			m.h = 21;
			int x = px(ctx, m), y = py(ctx, m), i = 0;
			for (Item item : COOLDOWN_ITEMS) {
				ItemStack stack = item.getDefaultStack();
				float left = mc.player.getItemCooldownManager().getCooldownProgress(stack, 0f);
				if (left > 0f || editing) {
					ctx.drawItem(stack, x + i * 20 + 2, y);
					ctx.fill(x + i * 20 + 2, y + 18, x + i * 20 + 18, y + 20, Modules.hudBackground());
					ctx.fill(x + i * 20 + 2, y + 18, x + i * 20 + 2 + Math.round(16 * left), y + 20, accent);
					i++;
				}
			}
		}

		if (Modules.ELYTRA.enabled) {
			ItemStack chest = mc.player.getEquippedStack(EquipmentSlot.CHEST);
			boolean elytra = chest.isOf(Items.ELYTRA);
			if (elytra || editing) {
				Module m = Modules.ELYTRA;
				int percent = elytra ? 100 * (chest.getMaxDamage() - chest.getDamage()) / chest.getMaxDamage() : 100;
				m.w = 70;
				m.h = 13;
				int x = px(ctx, m), y = py(ctx, m);
				Ui.panel(ctx, x, y, m.w, m.h);
				ctx.drawTextWithShadow(tr, "Elytra " + percent + "%", x + 5, y + 3, percent < 15 ? RED : Modules.hudText());
			}
		}
	}

	private static void warnings(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int accent, boolean editing) {
		int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
		long now = System.currentTimeMillis();

		if (Modules.LOWHP.enabled && mc.player.getHealth() <= 8f && !mc.player.getAbilities().invulnerable) {
			int c = ((60 + (int) (40 * Math.sin(now / 150.0))) << 24) | 0xFF2020;
			ctx.fill(0, 0, w, 6, c);
			ctx.fill(0, h - 6, w, h, c);
			ctx.fill(0, 6, 6, h - 6, c);
			ctx.fill(w - 6, 6, w, h - 6, c);
		}
		if (Modules.TOTEMWARN.enabled && !mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)
				&& mc.player.getInventory().contains(new ItemStack(Items.TOTEM_OF_UNDYING))) {
			ctx.drawCenteredTextWithShadow(tr, "Kein Totem in der Offhand!", w / 2, h / 2 - 54, RED);
		}
		if (Modules.ARMORWARN.enabled && armorLow) {
			ctx.drawCenteredTextWithShadow(tr, "Rüstung fast kaputt!", w / 2, h / 2 - 30, RED);
		}
		if (Modules.HITMARKER.enabled && now - hitAt < 150 && mc.options.getPerspective().isFirstPerson()) {
			int x = w / 2, y = h / 2;
			for (int i = 3; i < 7; i++) {
				ctx.fill(x - i, y - i, x - i + 1, y - i + 1, Modules.hudText());
				ctx.fill(x + i, y - i, x + i + 1, y - i + 1, Modules.hudText());
				ctx.fill(x - i, y + i, x - i + 1, y + i + 1, Modules.hudText());
				ctx.fill(x + i, y + i, x + i + 1, y + i + 1, Modules.hudText());
			}
		}
		if (Modules.COMBO.enabled && (editing || combo > 1)) {
			Module m = Modules.COMBO;
			m.w = 96;
			m.h = 13;
			int x = px(ctx, m), y = py(ctx, m);
			Ui.panel(ctx, x, y, m.w, m.h);
			ctx.drawCenteredTextWithShadow(tr, String.format(Locale.ROOT, "%dx  %.1f m", combo, hitDistance), x + m.w / 2, y + 3, accent);
		}
		if (Modules.POPS.enabled && (editing || !pops.isEmpty())) {
			Module m = Modules.POPS;
			m.w = 110;
			m.h = 11 * (pops.size() + 1) + 2;
			int x = px(ctx, m), y = py(ctx, m);
			Ui.panel(ctx, x, y, m.w, m.h);
			ctx.drawTextWithShadow(tr, "Totem Pops", x + 4, y + 2, accent);
			int row = y + 13;
			for (Map.Entry<String, Integer> e : pops.entrySet()) {
				ctx.drawTextWithShadow(tr, e.getKey() + ": " + e.getValue(), x + 4, row, Modules.hudText());
				row += 11;
			}
		}
	}

	private static int px(DrawContext ctx, Module m) {
		return Math.round(m.x * Math.max(0, ctx.getScaledWindowWidth() - m.w));
	}

	private static int py(DrawContext ctx, Module m) {
		return Math.round(m.y * Math.max(0, ctx.getScaledWindowHeight() - m.h));
	}

	private static void counter(DrawContext ctx, TextRenderer tr) {
		int shown = 1; // Totems werden immer angezeigt
		for (int i = 1; i < ITEMS.length; i++) if (counts[i] > 0) shown++;
		Module m = Modules.COUNTER;
		m.w = shown * 20 + 2;
		m.h = 28;
		Ui.panel(ctx, px(ctx, m), py(ctx, m), m.w, m.h);
		int x = px(ctx, m) + 2, y = py(ctx, m);
		for (int i = 0; i < ITEMS.length; i++) {
			if (i > 0 && counts[i] == 0) continue;
			if (ICONS[i] == null) ICONS[i] = new ItemStack(ITEMS[i]);
			ctx.drawItem(ICONS[i], x, y);
			int color = i == 0 && counts[0] <= 1 ? RED : Modules.hudText();
			ctx.drawCenteredTextWithShadow(tr, Integer.toString(counts[i]), x + 8, y + 18, color);
			x += 20;
		}
	}

	private static void target(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int accent, boolean editing) {
		LivingEntity t = recentTarget();
		if (t == null && mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living) {
			t = living;
		}
		Module m = Modules.TARGET;
		m.w = 130;
		m.h = 32;
		int x = px(ctx, m), y = py(ctx, m);
		if (t == null) {
			if (editing) ctx.drawTextWithShadow(tr, "Target HUD", x + 6, y + 6, accent);
			return;
		}
		float health = t.getHealth() + t.getAbsorptionAmount();
		float part = Math.min(1f, t.getHealth() / Math.max(1f, t.getMaxHealth()));
		double distance = Math.sqrt(t.getBoundingBox().squaredMagnitude(mc.player.getEyePos()));
		boolean spear = Registries.ITEM.getId(mc.player.getMainHandStack().getItem()).getPath().endsWith("spear");
		boolean inSpearRange = spear && distance >= 2.0 && distance <= 4.5;

		Ui.panel(ctx, x, y, m.w, m.h);
		ctx.drawTextWithShadow(tr, t.getName().getString(), x + 7, y + 4, Modules.hudText());
		String info = String.format(Locale.ROOT, "%.1f HP   %.1f m", health, distance);
		ctx.drawTextWithShadow(tr, info, x + 7, y + 15, inSpearRange ? GREEN : Modules.hudText());
		ctx.fill(x + 7, y + 27, x + m.w - 6, y + 29, 0xFF303040);
		ctx.fill(x + 7, y + 27, x + 7 + Math.round((m.w - 13) * part), y + 29, accent);
	}

	private static void mace(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int accent, boolean editing) {
		Module m = Modules.MACE;
		m.w = 96;
		m.h = 13;
		boolean holding = mc.player.getMainHandStack().isOf(Items.MACE);
		if (!editing && (!holding || fall <= 1.5f)) return;
		float bonus = fall <= 1.5f ? 0 : fall <= 3 ? 4 * fall : fall <= 8 ? 12 + 2 * (fall - 3) : 22 + (fall - 8);
		int x = px(ctx, m), y = py(ctx, m);
		Ui.panel(ctx, x, y, m.w, m.h);
		ctx.drawCenteredTextWithShadow(tr, String.format(Locale.ROOT, "Smash +%.0f", bonus), x + m.w / 2, y + 3, accent);
	}
}
