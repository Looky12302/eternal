package dev.eternal.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Zeichnet den Glow-Skin noch einmal selbstleuchtend über das Modell, ohne Schatten und auch nachts hell. */
final class GlowSkinFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
	GlowSkinFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
		super(context);
	}

	@Override
	public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state,
			float limbAngle, float limbDistance) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!Cosmetics.glowSkin() || mc.player == null || state.id != mc.player.getId() || state.invisible) return;
		Identifier texture = Identifier.of("eternalvisuals", "textures/skins/" + Cosmetics.skinName() + ".png");
		int tint = Cosmetics.skinName().equals("glow_tint")
				? 0xFF000000 | Glow.mix(Modules.accent() & 0xFFFFFF, 0xFFFFFF, 0.2) : -1;
		queue.getBatchingQueue(1).submitModel(getContextModel(), state, matrices, RenderLayers.eyes(texture), light,
				OverlayTexture.DEFAULT_UV, tint, null, 0, null);
	}
}
