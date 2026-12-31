package dev.eternal.visuals;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

/** Kleine Auswahl für die Emotes. */
public final class EmoteScreen extends Screen {
	private static final int CELL_W = 90, CELL_H = 34, GAP = 6;
	private int mouseX, mouseY;

	public EmoteScreen() {
		super(Text.literal("Emotes"));
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
	}

	private int cellX(int i) {
		return width / 2 - (3 * CELL_W + 2 * GAP) / 2 + (i % 3) * (CELL_W + GAP);
	}

	private int cellY(int i) {
		return height / 2 - CELL_H - GAP / 2 + (i / 3) * (CELL_H + GAP);
	}

	private boolean over(int i) {
		return mouseX >= cellX(i) && mouseX < cellX(i) + CELL_W && mouseY >= cellY(i) && mouseY < cellY(i) + CELL_H;
	}

	@Override
	public void render(DrawContext ctx, int mx, int my, float delta) {
		mouseX = mx;
		mouseY = my;
		ctx.fill(0, 0, width, height, 0x60000000);
		ctx.drawCenteredTextWithShadow(textRenderer, "Emotes", width / 2, cellY(0) - 16, Modules.uiAccent());
		for (int i = 0; i < Emotes.NAMES.length; i++) {
			Ui.glass(ctx, cellX(i), cellY(i), CELL_W, CELL_H, over(i) ? 0xE0000000 | (Modules.uiAccent() & 0xFFFFFF) : 0xD6101218);
			ctx.drawCenteredTextWithShadow(textRenderer, Emotes.NAMES[i], cellX(i) + CELL_W / 2, cellY(i) + 13, 0xFFFFFFFF);
		}
		ctx.drawCenteredTextWithShadow(textRenderer, "Bewegen, Schleichen oder Schlagen beendet das Emote", width / 2,
				cellY(3) + 8, 0xFFAEB2C0);
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		for (int i = 0; i < Emotes.NAMES.length; i++) {
			if (over(i)) {
				close();
				Emotes.play(client, i);
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		if (EternalVisuals.emoteKey.matchesKey(input)) {
			close();
			return true;
		}
		return super.keyPressed(input);
	}
}
