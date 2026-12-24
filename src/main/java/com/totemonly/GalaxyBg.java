package com.totemonly;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Random;

/** Shared purple/black galaxy background + "made by DrLogical" banner,
 *  used behind the title screen, the pause menu, and the Right Shift menu. */
public class GalaxyBg {
	private static final Style GANG = Style.EMPTY.withFont(
		new StyleSpriteSource.Font(Identifier.of("totemonly", "gang")));

	public static final int PURPLE = 0xB44CFF;

	private static final int STARS = 140;
	private static final float[] SX = new float[STARS];
	private static final float[] SY = new float[STARS];
	private static final float[] SP = new float[STARS];
	private static final float[] SPD = new float[STARS];
	private static final int[] SZ = new int[STARS];
	private static final int[] SC = new int[STARS];

	static {
		Random r = new Random(1337);
		int[] palette = {0xFFFFFF, 0xE6D4FF, 0xBFD8FF, 0xFFD6F5};
		for (int i = 0; i < STARS; i++) {
			SX[i] = r.nextFloat();
			SY[i] = r.nextFloat();
			SP[i] = r.nextFloat() * 6.28f;
			SPD[i] = 1f + r.nextFloat() * 5f;
			SZ[i] = r.nextFloat() < 0.15f ? 2 : 1;
			SC[i] = palette[r.nextInt(palette.length)];
		}
	}

	public static int col(int rgb, float a) {
		int ai = Math.max(0, Math.min(255, (int) (a * 255f)));
		return (ai << 24) | (rgb & 0xFFFFFF);
	}

	/** Draws the galaxy scene (tint, nebulae, stars, shooting star).
	 *  cheap=true uses far fewer draw calls, for screens like the inventory
	 *  that get opened constantly and shouldn't cost noticeable FPS. */
	public static void render(DrawContext ctx, int w, int h) {
		render(ctx, w, h, false);
	}

	public static void render(DrawContext ctx, int w, int h, boolean cheap) {
		double t = System.currentTimeMillis() / 1000.0;

		ctx.fillGradient(0, 0, w, h, col(0x06000F, 0.86f), col(0x1A0838, 0.92f));

		if (cheap) {
			nebula(ctx, w * 0.3f, h * 0.35f, 150, 0x7A2CFF, 3, 10f);
			nebula(ctx, w * 0.75f, h * 0.6f, 150, 0xFF2CB4, 3, 10f);
		} else {
			nebula(ctx, w * 0.25f + (float) Math.sin(t * 0.30) * 22, h * 0.35f + (float) Math.cos(t * 0.25) * 12, 170, 0x7A2CFF, 9, 4f);
			nebula(ctx, w * 0.78f + (float) Math.cos(t * 0.22) * 20, h * 0.62f + (float) Math.sin(t * 0.28) * 14, 190, 0xFF2CB4, 9, 4f);
			nebula(ctx, w * 0.55f + (float) Math.sin(t * 0.18) * 25, h * 0.18f + (float) Math.cos(t * 0.21) * 10, 140, 0x2C6CFF, 9, 4f);
		}

		int starCount = cheap ? 35 : STARS;
		for (int i = 0; i < starCount; i++) {
			float x = ((SX[i] * w - (float) t * SPD[i]) % w + w) % w;
			float y = SY[i] * h;
			float tw = cheap ? 0.7f : 0.35f + 0.65f * Math.abs((float) Math.sin(t * (0.8 + SPD[i] * 0.15) + SP[i]));
			ctx.fill((int) x, (int) y, (int) x + SZ[i], (int) y + SZ[i], col(SC[i], tw));
		}

		if (cheap) return; // no shooting star on the cheap path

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
				ctx.fill(x, y, x + 2, y + 2, col(0xFFFFFF, a));
			}
		}
	}

	private static void nebula(DrawContext ctx, float cx, float cy, float radius, int rgb, int layers, float step) {
		int color = col(rgb, 0.06f);
		for (int i = 0; i < layers; i++) {
			float r = radius * (1f - i / (float) layers);
			for (float dy = -r; dy < r; dy += step) {
				float half = (float) Math.sqrt(Math.max(0f, r * r - dy * dy));
				int y = (int) (cy + dy);
				ctx.fill((int) (cx - half), y, (int) (cx + half), y + (int) step, color);
			}
		}
	}

	/** The "made by DrLogical" banner at the top of the screen. */
	public static void credit(DrawContext ctx, TextRenderer textRenderer, int w) {
		String credit = "made by DrLogical";
		float cs = 2.2f;
		Text t = Text.literal(credit).setStyle(GANG);
		int tw = (int) (textRenderer.getWidth(t) * cs);
		float cx = w / 2f;
		int bx0 = (int) (cx - tw / 2f - 14), bx1 = (int) (cx + tw / 2f + 14);
		ctx.fill(bx0, 8, bx1, 8 + 30, col(0x000000, 0.70f));
		border(ctx, bx0, 8, bx1, 8 + 30, col(PURPLE, 0.85f));

		var m = ctx.getMatrices();
		m.pushMatrix();
		m.translate(cx, 12);
		m.scale(cs, cs);
		int x = -textRenderer.getWidth(t) / 2;
		for (int dx = -2; dx <= 2; dx++) {
			for (int dy = -2; dy <= 2; dy++) {
				if (dx == 0 && dy == 0) continue;
				int d = Math.max(Math.abs(dx), Math.abs(dy));
				ctx.drawText(textRenderer, t, x + dx, dy, col(0x000000, d == 1 ? 0.75f : 0.35f), false);
			}
		}
		ctx.drawText(textRenderer, t, x, 0, col(PURPLE, 1f), false);
		m.popMatrix();
	}

	private static void border(DrawContext ctx, int x0, int y0, int x1, int y1, int color) {
		ctx.fill(x0, y0, x1, y0 + 1, color);
		ctx.fill(x0, y1 - 1, x1, y1, color);
		ctx.fill(x0, y0, x0 + 1, y1, color);
		ctx.fill(x1 - 1, y0, x1, y1, color);
	}
}
