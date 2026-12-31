package dev.eternal.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import dev.eternal.visuals.mixin.SimpleOptionAccessor;

public final class EternalVisuals implements ClientModInitializer {
	public static KeyBinding menuKey, zoomKey, waypointKey, inspectKey, lookKey, camKey, emoteKey, mineKey, areaKey;
	public static float zoomFactor = 3f;
	private static boolean zooming, smoothBefore, gammaApplied, first = true;

	@Override
	public void onInitializeClient() {
		Sounds.rescan();
		Config.load();
		Blades.register();
		KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("eternalvisuals", "main"));
		menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.eternalvisuals.menu",
				InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
		zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.eternalvisuals.zoom",
				InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, category));

		waypointKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.eternalvisuals.waypoint",
				InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, category));

		inspectKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.eternalvisuals.inspect",
				InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, category));

		lookKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.eternalvisuals.freelook",
				InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, category));
		camKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.eternalvisuals.freecam",
				InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F6, category));

		emoteKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.eternalvisuals.emote",
				InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, category));

		mineKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.eternalvisuals.automine",
				InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, category));

		areaKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.eternalvisuals.minearea",
				InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, category));

		HudElementRegistry.addFirst(Identifier.of("eternalvisuals", "backdrop"), Extra::renderBackdrop);
		HudElementRegistry.addLast(Identifier.of("eternalvisuals", "hud"), Hud::render);
		Effects.init();
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof PlayerEntityRenderer<?> player) helper.register(new GlowSkinFeature(player));
		});
		Pvp.init();
		ClientTickEvents.END_CLIENT_TICK.register(EternalVisuals::tick);
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
			if (gammaApplied) setGamma(client, Config.originalGamma);
			Config.save();
		});
	}

	private static void tick(MinecraftClient mc) {
		while (menuKey.wasPressed()) {
			if (mc.currentScreen == null) mc.setScreen(new ClickGui());
		}
		boolean toggleCam = false;
		while (camKey.wasPressed()) toggleCam = !toggleCam;
		FreeView.tick(mc, lookKey.isPressed(), toggleCam && mc.currentScreen == null);
		while (inspectKey.wasPressed()) {
			if (mc.currentScreen == null) Knife.play();
		}
		while (emoteKey.wasPressed()) {
			if (mc.currentScreen == null) mc.setScreen(new EmoteScreen());
		}
		Emotes.tick(mc);
		while (mineKey.wasPressed()) {
			if (mc.currentScreen == null) AutoMine.toggle(mc);
		}
		while (areaKey.wasPressed()) {
			if (mc.currentScreen == null) AutoMine.corner(mc);
		}
		AutoMine.tick(mc);
		if (first) {
			first = false;
			// Falls das Spiel mit aktivem Fullbright abgestürzt ist
			if (!Modules.FULLBRIGHT.enabled && mc.options.getGamma().getValue() > 1.0) setGamma(mc, Config.originalGamma);
		}
		updateFullbright(mc);
		if (Modules.TIME.enabled && mc.world != null) {
			mc.world.setTime(mc.world.getTime(), chosenTime(), false);
		}
		Hud.tick(mc);
		Effects.tick(mc);
		Pvp.tick(mc);
		Smp.tick(mc);
		Extra.tick(mc);
		Blades.tick(mc);
		if (Modules.TITLE.option == 0 && !EternalTitle.useVanilla && mc.currentScreen != null
				&& mc.currentScreen.getClass() == net.minecraft.client.gui.screen.TitleScreen.class) {
			mc.setScreen(new EternalTitle());
		}
	}

	public static long chosenTime() {
		return switch (Modules.TIME.option) {
			case 0 -> 6000L;
			case 1 -> 12800L;
			case 2 -> 18000L;
			default -> 23500L;
		};
	}

	private static void updateFullbright(MinecraftClient mc) {
		boolean want = Modules.FULLBRIGHT.enabled;
		if (want == gammaApplied) return;
		if (want) {
			double current = mc.options.getGamma().getValue();
			if (current <= 1.0) Config.originalGamma = current;
			setGamma(mc, 16.0);
		} else {
			setGamma(mc, Config.originalGamma);
		}
		gammaApplied = want;
		Config.save();
	}

	/** Setzt den Wert direkt, weil der normale Setter nur 0 bis 1 erlaubt. */
	private static void setGamma(MinecraftClient mc, double value) {
		((SimpleOptionAccessor) (Object) mc.options.getGamma()).eternal$setRawValue(value);
	}

	/** Wird pro Frame aus dem FOV-Mixin aufgerufen. */
	public static boolean isZooming() {
		MinecraftClient mc = MinecraftClient.getInstance();
		boolean now = Modules.ZOOM.enabled && mc.currentScreen == null && zoomKey != null && zoomKey.isPressed();
		if (now != zooming) {
			zooming = now;
			if (now) {
				zoomFactor = new float[] {3f, 4f, 6f}[Modules.ZOOM.option];
				smoothBefore = mc.options.smoothCameraEnabled;
				mc.options.smoothCameraEnabled = smoothBefore || Modules.ZOOMSMOOTH.option == 0;
			} else {
				mc.options.smoothCameraEnabled = smoothBefore;
			}
		}
		return now;
	}
}
