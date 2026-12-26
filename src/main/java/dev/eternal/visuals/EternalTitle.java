package dev.eternal.visuals;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

/** Eigener Startbildschirm. */
public final class EternalTitle extends Screen {
	/** true = der Spieler wollte das normale Menü sehen. */
	static boolean useVanilla;
	private static final String[] BUTTONS = {"Singleplayer", "Multiplayer", "Optionen", "Beenden", "Normales Menü"};

	private final float[] hover = new float[BUTTONS.length];
	private int mouseX, mouseY;
	private long lastFrame = System.nanoTime();

	public EternalTitle() {
		super(Text.literal("Eternal Client"));
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
		background(ctx, width, height);
	}

	/** true = Menüs sollen im Eternal-Look erscheinen. */
	public static boolean styled() {
		return Modules.TITLE.option == 0 && !useVanilla;
	}

	public static void button(DrawContext ctx, int x, int y, int w, int h, boolean hover, boolean active) {
		int rgb = Modules.uiAccent() & 0x00FFFFFF;
		Ui.glass(ctx, x, y, w, h, hover ? 0x90000000 | rgb : active ? 0x50000000 | rgb : 0x40202028);
		if (hover) ctx.fill(x + 4, y + h - 2, x + w - 4, y + h - 1, Modules.uiAccent());
	}

	public static void background(DrawContext ctx, int width, int height) {
		long now = System.currentTimeMillis();
		int rgb = Modules.uiAccent() & 0x00FFFFFF;
		ctx.fillGradient(0, 0, width, height, 0xFF07070F, 0xFF12101F);
		// Weiche Lichtwellen
		for (int x = 0; x < width; x += 4) {
			double wave = Math.sin(x / 70.0 + now / 1800.0) + Math.sin(x / 33.0 - now / 2600.0) * 0.5;
			int top = (int) (height * 0.68 + wave * height * 0.07);
			ctx.fillGradient(x, top - 50, x + 4, top, rgb, 0x30000000 | rgb);
			ctx.fillGradient(x, top, x + 4, height, 0x30000000 | rgb, 0x08000000 | rgb);
		}
		// Aufsteigende Lichtpunkte
		for (int i = 0; i < 70; i++) {
			int x = (int) ((i * 137.5 + Math.sin(now / 2000.0 + i) * 12) % width);
			int y = height - (int) ((now / (25.0 + i % 7 * 6) + i * 53) % (height + 10));
			int size = i % 9 == 0 ? 2 : 1;
			ctx.fill(x, y, x + size, y + size, ((60 + i % 5 * 30) << 24) | (i % 3 == 0 ? rgb : 0xFFFFFF));
		}
	}

	private int buttonX(int i) {
		return i < 2 ? width / 2 - 122 + i * 126 : i < 4 ? width / 2 - 122 + (i - 2) * 126 : width / 2 - 55;
	}

	private int buttonY(int i) {
		return height / 2 + (i < 2 ? -6 : i < 4 ? 38 : 68);
	}

	private int buttonW(int i) {
		return i < 4 ? 118 : 110;
	}

	private int buttonH(int i) {
		return i < 2 ? 38 : i < 4 ? 24 : 16;
	}

	private boolean over(int i) {
		return mouseX >= buttonX(i) && mouseX < buttonX(i) + buttonW(i) && mouseY >= buttonY(i) && mouseY < buttonY(i) + buttonH(i);
	}

	@Override
	public void render(DrawContext ctx, int mx, int my, float delta) {
		mouseX = mx;
		mouseY = my;
		long nanos = System.nanoTime();
		float step = Math.min(1f, (nanos - lastFrame) / 140_000_000f);
		lastFrame = nanos;
		int accent = Modules.uiAccent();
		int rgb = accent & 0x00FFFFFF;

		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(width / 2f, height / 2f - 62);
		ctx.getMatrices().scale(4f, 4f);
		ctx.drawCenteredTextWithShadow(textRenderer, "∞", 0, -7, accent);
		ctx.getMatrices().popMatrix();
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(width / 2f, height / 2f - 40);
		ctx.getMatrices().scale(2f, 2f);
		ctx.drawCenteredTextWithShadow(textRenderer, "ETERNAL CLIENT", 0, 0, 0xFFFFFFFF);
		ctx.getMatrices().popMatrix();

		for (int i = 0; i < BUTTONS.length; i++) {
			hover[i] = over(i) ? Math.min(1f, hover[i] + step) : Math.max(0f, hover[i] - step);
			int lift = Math.round(hover[i] * 2);
			int x = buttonX(i), y = buttonY(i) - lift, w = buttonW(i), h = buttonH(i);
			Ui.glass(ctx, x, y, w, h, ((0x30 + (int) (0x40 * hover[i])) << 24) | rgb);
			ctx.fill(x + w / 2 - (int) (w * 0.4f * hover[i]), y + h - 2, x + w / 2 + (int) (w * 0.4f * hover[i]), y + h - 1, accent);
			ctx.drawCenteredTextWithShadow(textRenderer, BUTTONS[i], x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
		}
		ctx.drawTextWithShadow(textRenderer, "Eternal Visuals 1.21.11", 4, height - 11, 0x80FFFFFF);
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() != 0) return false;
		for (int i = 0; i < BUTTONS.length; i++) {
			if (!over(i)) continue;
			switch (i) {
				case 0 -> client.setScreen(new SelectWorldScreen(this));
				case 1 -> client.setScreen(new MultiplayerScreen(this));
				case 2 -> client.setScreen(new OptionsScreen(this, client.options));
				case 3 -> client.scheduleStop();
				default -> {
					useVanilla = true;
					client.setScreen(new TitleScreen(false));
				}
			}
			return true;
		}
		return false;
	}
}
