package com.totemonly;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Random;

public class TotemMenuScreen extends Screen {
	private static final Style GANG = Style.EMPTY.withFont(
		new StyleSpriteSource.Font(Identifier.of("totemonly", "gang")));

	private static final int PURPLE = 0xB44CFF;
	private static final int PURPLE_DIM = 0x7A5C99;
	private static final int LILAC = 0xD9B8FF;

	private static final int STARS = 140;
	private final float[] sx = new float[STARS];
	private final float[] sy = new float[STARS];
	private final float[] sp = new float[STARS];
	private final float[] spd = new float[STARS];
	private final int[] sz = new int[STARS];
	private final int[] sc = new int[STARS];

	private final long openedMs = System.currentTimeMillis();

	public TotemMenuScreen() {
		super(Text.literal("Totem Menu"));
		Random r = new Random(1337);
		int[] palette = {0xFFFFFF, 0xE6D4FF, 0xBFD8FF, 0xFFD6F5};
		for (int i = 0; i < STARS; i++) {
			sx[i] = r.nextFloat();
			sy[i] = r.nextFloat();
			sp[i] = r.nextFloat() * 6.28f;
			spd[i] = 1f + r.nextFloat() * 5f;
			sz[i] = r.nextFloat() < 0.15f ? 2 : 1;
			sc[i] = palette[r.nextInt(palette.length)];
		}
	}

	@Override
	public boolean shouldPause() {
		return false; // game keeps running behind the menu
	}

	private static float smooth(float t) {
		t = Math.max(0f, Math.min(1f, t));
		return t * t * (3f - 2f * t);
	}

	private float fade() {
		return smooth((System.currentTimeMillis() - openedMs) / 350f);
	}

	private static int col(int rgb, float a) {
		int ai = Math.max(0, Math.min(255, (int) (a * 255f)));
		return (ai << 24) | (rgb & 0xFFFFFF);
	}

	// ---------- background: galaxy over the live game ----------

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		float fade = fade();
		int w = this.width, h = this.height;
		double t = (System.currentTimeMillis() - openedMs) / 1000.0;

		// translucent deep-space tint, the game stays visible
		ctx.fillGradient(0, 0, w, h, col(0x06000F, 0.62f * fade), col(0x1A0838, 0.72f * fade));

		// nebula clouds
		nebula(ctx, w * 0.25f + (float) Math.sin(t * 0.30) * 22, h * 0.35f + (float) Math.cos(t * 0.25) * 12, 150, 0x7A2CFF, fade);
		nebula(ctx, w * 0.78f + (float) Math.cos(t * 0.22) * 20, h * 0.62f + (float) Math.sin(t * 0.28) * 14, 170, 0xFF2CB4, fade);
		nebula(ctx, w * 0.55f + (float) Math.sin(t * 0.18) * 25, h * 0.18f + (float) Math.cos(t * 0.21) * 10, 120, 0x2C6CFF, fade);

		// twinkling, slowly drifting stars
		for (int i = 0; i < STARS; i++) {
			float x = ((sx[i] * w - (float) t * spd[i]) % w + w) % w;
			float y = sy[i] * h;
			float tw = 0.35f + 0.65f * Math.abs((float) Math.sin(t * (0.8 + spd[i] * 0.15) + sp[i]));
			ctx.fill((int) x, (int) y, (int) x + sz[i], (int) y + sz[i], col(sc[i], tw * fade));
		}

		// shooting star every few seconds
		double cyc = t % 6.0;
		if (cyc < 1.0) {
			Random rr = new Random((long) (t / 6.0) * 7919L + 13L);
			float x0 = w * (0.4f + 0.6f * rr.nextFloat());
			float y0 = h * (0.05f + 0.35f * rr.nextFloat());
			float dx = -w * 0.35f, dy = h * 0.30f;
			float p = (float) cyc;
			for (int k = 0; k < 14; k++) {
				float f = p - k * 0.025f;
				if (f < 0) continue;
				float a = (1f - k / 14f) * (1f - p * 0.5f);
				int x = (int) (x0 + dx * f), y = (int) (y0 + dy * f);
				ctx.fill(x, y, x + 2, y + 2, col(0xFFFFFF, a * fade));
			}
		}
	}

	private void nebula(DrawContext ctx, float cx, float cy, float radius, int rgb, float fade) {
		final int layers = 9;
		int color = col(rgb, 0.055f * fade);
		for (int i = 0; i < layers; i++) {
			float r = radius * (1f - i / (float) layers);
			for (float dy = -r; dy < r; dy += 4f) {
				float half = (float) Math.sqrt(Math.max(0f, r * r - dy * dy));
				int y = (int) (cy + dy);
				ctx.fill((int) (cx - half), y, (int) (cx + half), y + 4, color);
			}
		}
	}

	// ---------- text helper: gang font, purple, soft black halo ----------

	private void glowText(DrawContext ctx, String s, float cx, float y, float scale, int rgb, float a) {
		if ((int) (a * 255f) < 4) return;
		Text t = Text.literal(s).setStyle(GANG);
		int w = this.textRenderer.getWidth(t);
		var m = ctx.getMatrices();
		m.pushMatrix();
		m.translate(cx, y);
		m.scale(scale, scale);
		int x = -w / 2;
		for (int dx = -2; dx <= 2; dx++) {
			for (int dy = -2; dy <= 2; dy++) {
				if (dx == 0 && dy == 0) continue;
				int d = Math.max(Math.abs(dx), Math.abs(dy));
				float ha = a * (d == 1 ? 0.75f : 0.35f);
				if ((int) (ha * 255f) < 4) continue;
				ctx.drawText(this.textRenderer, t, x + dx, dy, col(0x000000, ha), false);
			}
		}
		ctx.drawText(this.textRenderer, t, x, 0, col(rgb, a), false);
		m.popMatrix();
	}

	private int textWidth(String s, float scale) {
		return (int) (this.textRenderer.getWidth(Text.literal(s).setStyle(GANG)) * scale);
	}

	private void border(DrawContext ctx, int x0, int y0, int x1, int y1, int color) {
		ctx.fill(x0, y0, x1, y0 + 1, color);
		ctx.fill(x0, y1 - 1, x1, y1, color);
		ctx.fill(x0, y0, x0 + 1, y1, color);
		ctx.fill(x1 - 1, y0, x1, y1, color);
	}

	// ---------- layout ----------

	private static final int PW = 230, PH = 108, BW = 170, BH = 26;

	private int panelX() { return (this.width - PW) / 2; }
	private int panelY() { return this.height / 2 - PH / 2 + 14; }
	private int btnX() { return (this.width - BW) / 2; }
	private int btnY() { return panelY() + 62; }

	private boolean overButton(double mx, double my) {
		return mx >= btnX() && mx < btnX() + BW && my >= btnY() && my < btnY() + BH;
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		super.render(ctx, mouseX, mouseY, delta); // draws our galaxy background
		float fade = fade();
		float cx = this.width / 2f;

		// ----- top banner: made by DrLogical -----
		String credit = "made by DrLogical";
		float cs = 2.2f;
		int tw = textWidth(credit, cs);
		int bx0 = (int) (cx - tw / 2f - 14), bx1 = (int) (cx + tw / 2f + 14);
		ctx.fill(bx0, 8, bx1, 8 + 30, col(0x000000, 0.70f * fade));
		border(ctx, bx0, 8, bx1, 8 + 30, col(PURPLE, 0.85f * fade));
		glowText(ctx, credit, cx, 12, cs, PURPLE, fade);

		// ----- center panel -----
		int px = panelX(), py = panelY();
		ctx.fill(px, py, px + PW, py + PH, col(0x000000, 0.74f * fade));
		border(ctx, px, py, px + PW, py + PH, col(PURPLE, 0.9f * fade));

		glowText(ctx, "Totem Only", cx, py + 8, 1.9f, PURPLE, fade);
		glowText(ctx, "F in inventory = totem only", cx, py + 40, 1.0f, LILAC, fade * 0.9f);

		// ----- toggle button -----
		int bx = btnX(), by = btnY();
		boolean hover = overButton(mouseX, mouseY);
		ctx.fill(bx, by, bx + BW, by + BH, col(hover ? 0x2A0F44 : 0x000000, 0.92f * fade));
		border(ctx, bx, by, bx + BW, by + BH, col(hover ? 0xE2BFFF : PURPLE, fade));
		String label = "Totem F : " + (TotemOnly.enabled ? "ON" : "OFF");
		glowText(ctx, label, cx, by + 6, 1.35f, TotemOnly.enabled ? PURPLE : PURPLE_DIM, fade);

		// ----- footer -----
		glowText(ctx, "esc to close", cx, py + PH + 8, 1.0f, PURPLE_DIM, fade);
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() == 0 && overButton(click.x(), click.y())) {
			TotemOnly.enabled = !TotemOnly.enabled;
			return true;
		}
		return super.mouseClicked(click, doubled);
	}
}
