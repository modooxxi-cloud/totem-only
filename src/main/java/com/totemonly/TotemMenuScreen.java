package com.totemonly;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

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

	private final ItemStack totemStack = new ItemStack(Items.TOTEM_OF_UNDYING);
	private int pickSlot = -1;              // hotbar slot being edited, -1 = none
	private boolean settingsOpen = false;   // Auto Totem timing sub-panel
	private final List<Item> pickItems = new ArrayList<>();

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
		return false;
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

		ctx.fillGradient(0, 0, w, h, col(0x06000F, 0.62f * fade), col(0x1A0838, 0.72f * fade));

		nebula(ctx, w * 0.25f + (float) Math.sin(t * 0.30) * 22, h * 0.35f + (float) Math.cos(t * 0.25) * 12, 150, 0x7A2CFF, fade);
		nebula(ctx, w * 0.78f + (float) Math.cos(t * 0.22) * 20, h * 0.62f + (float) Math.sin(t * 0.28) * 14, 170, 0xFF2CB4, fade);
		nebula(ctx, w * 0.55f + (float) Math.sin(t * 0.18) * 25, h * 0.18f + (float) Math.cos(t * 0.21) * 10, 120, 0x2C6CFF, fade);

		for (int i = 0; i < STARS; i++) {
			float x = ((sx[i] * w - (float) t * spd[i]) % w + w) % w;
			float y = sy[i] * h;
			float tw = 0.35f + 0.65f * Math.abs((float) Math.sin(t * (0.8 + spd[i] * 0.15) + sp[i]));
			ctx.fill((int) x, (int) y, (int) x + sz[i], (int) y + sz[i], col(sc[i], tw * fade));
		}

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

	// ---------- drawing helpers ----------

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

	private void bigItem(DrawContext ctx, ItemStack stack, float x, float y, float scale) {
		var m = ctx.getMatrices();
		m.pushMatrix();
		m.translate(x, y);
		m.scale(scale, scale);
		ctx.drawItem(stack, 0, 0);
		m.popMatrix();
	}

	private void button(DrawContext ctx, int x, int y, int w, int h, String label, boolean on, boolean hover, float fade) {
		ctx.fill(x, y, x + w, y + h, col(hover ? 0x2A0F44 : 0x000000, 0.92f * fade));
		border(ctx, x, y, x + w, y + h, col(hover ? 0xE2BFFF : (on ? PURPLE : PURPLE_DIM), fade));
		glowText(ctx, label, x + w / 2f, y + (h - 9f * 0.8f) / 2f - 1f, 0.8f, on ? PURPLE : PURPLE_DIM, fade);
	}

	private void smallBtn(DrawContext ctx, int x, int y, int s, String glyph, boolean hover, float fade) {
		ctx.fill(x, y, x + s, y + s, col(hover ? 0x2A0F44 : 0x000000, 0.9f * fade));
		border(ctx, x, y, x + s, y + s, col(hover ? 0xE2BFFF : PURPLE, fade));
		glowText(ctx, glyph, x + s / 2f, y + 3, 1.0f, LILAC, fade);
	}

	private static boolean in(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	// ---------- layout ----------

	private static final int PW = 300, PH = 156;
	private static final int TB_W = 54, TB_H = 22, TB_GAP = 5;
	private static final int CELL = 22, STEP = 24;

	private int px() { return (this.width - PW) / 2; }
	private int py() { return Math.max(44, (this.height - PH) / 2 + 16); }
	private int toggleX(int i) { return px() + 10 + i * (TB_W + TB_GAP); }
	private int toggleY() { return py() + 34; }
	private int rowX(int i) { return this.width / 2 - 107 + i * STEP; }
	private int cellY() { return py() + 76; }
	private int applyX() { return (this.width - 130) / 2; }
	private int applyY() { return py() + 104; }
	private int pickY(int row) { return py() + 28 + row * STEP; }
	private int backX() { return (this.width - 80) / 2; }
	private int backY() { return py() + PH - 26; }

	// ---------- render ----------

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		super.render(ctx, mouseX, mouseY, delta);
		float fade = fade();
		float cx = this.width / 2f;

		String credit = "made by DrLogical";
		float cs = 2.2f;
		int tw = textWidth(credit, cs);
		int bx0 = (int) (cx - tw / 2f - 14), bx1 = (int) (cx + tw / 2f + 14);
		ctx.fill(bx0, 8, bx1, 8 + 30, col(0x000000, 0.70f * fade));
		border(ctx, bx0, 8, bx1, 8 + 30, col(PURPLE, 0.85f * fade));
		glowText(ctx, credit, cx, 12, cs, PURPLE, fade);

		int px = px(), py = py();
		ctx.fill(px, py, px + PW, py + PH, col(0x000000, 0.74f * fade));
		border(ctx, px, py, px + PW, py + PH, col(PURPLE, 0.9f * fade));

		if (pickSlot >= 0) {
			renderPicker(ctx, mouseX, mouseY, fade, cx, py);
			return;
		}
		if (settingsOpen) {
			renderSettings(ctx, mouseX, mouseY, fade, cx, py);
			return;
		}

		String title = "Totem Only";
		float ts = 1.6f;
		int tw2 = textWidth(title, ts);
		glowText(ctx, title, cx, py + 7, ts, PURPLE, fade);
		bigItem(ctx, totemStack, cx - tw2 / 2f - 30, py + 5, 1.5f);
		bigItem(ctx, totemStack, cx + tw2 / 2f + 6, py + 5, 1.5f);

		String[] names = {"Totem F", "No Drop", "Freecam", "A.Totem", "W-Tap"};
		boolean[] on = {TotemOnly.enabled, TotemOnly.noDrop, TotemOnly.freecam, TotemOnly.autoTotem, TotemOnly.wTap};
		for (int i = 0; i < names.length; i++) {
			int bx = toggleX(i), by = toggleY();
			boolean hover = in(mouseX, mouseY, bx, by, TB_W, TB_H);
			button(ctx, bx, by, TB_W, TB_H, names[i], on[i], hover, fade);
		}
		glowText(ctx, "right-click A.Totem for speed", cx, toggleY() + TB_H + 3, 0.75f, LILAC, fade * 0.85f);

		glowText(ctx, "Hotbar layout", cx, py + 66, 1.0f, LILAC, fade);
		for (int i = 0; i < 9; i++) {
			int x = rowX(i), y = cellY();
			boolean hover = in(mouseX, mouseY, x, y, CELL, CELL);
			ctx.fill(x, y, x + CELL, y + CELL, col(hover ? 0x2A0F44 : 0x000000, 0.85f * fade));
			border(ctx, x, y, x + CELL, y + CELL, col(hover ? 0xE2BFFF : PURPLE, 0.9f * fade));
			Item it = TotemOnly.layout[i];
			if (it != null) ctx.drawItem(new ItemStack(it), x + 3, y + 3);
			var m = ctx.getMatrices();
			m.pushMatrix();
			m.translate(x + 2, y + 2);
			m.scale(0.6f, 0.6f);
			ctx.drawText(this.textRenderer, String.valueOf(i + 1), 0, 0, col(LILAC, 0.9f * fade), false);
			m.popMatrix();
		}

		boolean hoverApply = in(mouseX, mouseY, applyX(), applyY(), 130, 20);
		button(ctx, applyX(), applyY(), 130, 20, "Apply layout", true, hoverApply, fade);

		glowText(ctx, "click slot = pick block  -  right click clears", cx, py + 130, 0.9f, LILAC, fade * 0.85f);
		glowText(ctx, "esc to close", cx, py + 142, 0.9f, PURPLE_DIM, fade);
	}

	private void renderPicker(DrawContext ctx, int mouseX, int mouseY, float fade, float cx, int py) {
		glowText(ctx, "Pick block for slot " + (pickSlot + 1), cx, py + 6, 1.2f, PURPLE, fade);

		ItemStack hovered = null;
		for (int i = 0; i < pickItems.size(); i++) {
			int col = i % 9, row = i / 9;
			int x = rowX(col), y = pickY(row);
			boolean hover = in(mouseX, mouseY, x, y, CELL, CELL);
			ctx.fill(x, y, x + CELL, y + CELL, col(hover ? 0x2A0F44 : 0x000000, 0.85f * fade));
			border(ctx, x, y, x + CELL, y + CELL, col(hover ? 0xE2BFFF : PURPLE, 0.9f * fade));
			Item it = pickItems.get(i);
			if (it == null) {
				glowText(ctx, "x", x + CELL / 2f, y + 5, 1.2f, PURPLE_DIM, fade);
			} else {
				ItemStack st = new ItemStack(it);
				ctx.drawItem(st, x + 3, y + 3);
				if (hover) hovered = st;
			}
		}

		if (hovered != null && (int) (fade * 255f) >= 4) {
			Text nm = hovered.getName();
			int w = this.textRenderer.getWidth(nm);
			ctx.drawText(this.textRenderer, nm, (int) (cx - w / 2f), py + 19, col(0xFFFFFF, fade), false);
		}

		boolean hoverBack = in(mouseX, mouseY, backX(), backY(), 80, 18);
		button(ctx, backX(), backY(), 80, 18, "Back", true, hoverBack, fade);
	}

	private void renderSettings(DrawContext ctx, int mouseX, int mouseY, float fade, float cx, int py) {
		glowText(ctx, "Auto Totem Speed", cx, py + 8, 1.2f, PURPLE, fade);
		glowText(ctx, "lower = faster, less human-like", cx, py + 24, 0.75f, LILAC, fade * 0.85f);

		drawStepRow(ctx, mouseX, mouseY, fade, cx, py + 46, "Min delay: " + TotemOnly.totemDelayMin + " ms", 0);
		drawStepRow(ctx, mouseX, mouseY, fade, cx, py + 76, "Max delay: " + TotemOnly.totemDelayMax + " ms", 1);

		boolean hoverBack = in(mouseX, mouseY, backX(), backY(), 80, 18);
		button(ctx, backX(), backY(), 80, 18, "Back", true, hoverBack, fade);
	}

	private void drawStepRow(DrawContext ctx, int mouseX, int mouseY, float fade, float cx, int y, String label, int row) {
		int minusX = (int) (cx - 95), plusX = (int) (cx + 80);
		boolean hoverMinus = in(mouseX, mouseY, minusX, y, 16, 16);
		boolean hoverPlus = in(mouseX, mouseY, plusX, y, 16, 16);
		smallBtn(ctx, minusX, y, 16, "-", hoverMinus, fade);
		smallBtn(ctx, plusX, y, 16, "+", hoverPlus, fade);
		glowText(ctx, label, cx, y + 3, 0.95f, LILAC, fade);
	}

	// ---------- actions ----------

	private void openPicker(int slot) {
		pickSlot = slot;
		pickItems.clear();
		pickItems.add(null);
		if (this.client != null && this.client.player != null) {
			Set<Item> seen = new HashSet<>();
			for (int i = 0; i < 36; i++) {
				ItemStack st = this.client.player.getInventory().getStack(i);
				if (!st.isEmpty() && seen.add(st.getItem()) && pickItems.size() < 36) {
					pickItems.add(st.getItem());
				}
			}
		}
	}

	private void choose(Item it) {
		int slot = pickSlot;
		pickSlot = -1;
		TotemOnly.layout[slot] = it;
		TotemOnly.save();
		if (it != null && this.client != null && this.client.player != null) {
			if (TotemOnly.arrange(this.client, slot)) {
				this.client.player.getInventory().setSelectedSlot(slot);
			}
		}
	}

	private void toggle(int i) {
		switch (i) {
			case 0 -> { TotemOnly.enabled = !TotemOnly.enabled; TotemOnly.save(); }
			case 1 -> { TotemOnly.noDrop = !TotemOnly.noDrop; TotemOnly.save(); }
			case 2 -> {
				TotemOnly.freecamToggle(this.client);
				if (TotemOnly.freecam) this.close();
			}
			case 3 -> { TotemOnly.autoTotem = !TotemOnly.autoTotem; TotemOnly.save(); }
			case 4 -> { TotemOnly.wTap = !TotemOnly.wTap; TotemOnly.save(); }
		}
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		double mx = click.x(), my = click.y();
		int btn = click.button();

		if (pickSlot >= 0) {
			for (int i = 0; i < pickItems.size(); i++) {
				if (in(mx, my, rowX(i % 9), pickY(i / 9), CELL, CELL)) {
					choose(pickItems.get(i));
					return true;
				}
			}
			if (in(mx, my, backX(), backY(), 80, 18)) pickSlot = -1;
			return true;
		}

		if (settingsOpen) {
			int cx = this.width / 2;
			int y0 = py() + 46, y1 = py() + 76;
			int minusX = cx - 95, plusX = cx + 80;
			if (in(mx, my, minusX, y0, 16, 16)) { TotemOnly.totemDelayMin = Math.max(0, TotemOnly.totemDelayMin - 1); fixRange(); TotemOnly.save(); return true; }
			if (in(mx, my, plusX, y0, 16, 16)) { TotemOnly.totemDelayMin = Math.min(500, TotemOnly.totemDelayMin + 1); fixRange(); TotemOnly.save(); return true; }
			if (in(mx, my, minusX, y1, 16, 16)) { TotemOnly.totemDelayMax = Math.max(0, TotemOnly.totemDelayMax - 1); fixRange(); TotemOnly.save(); return true; }
			if (in(mx, my, plusX, y1, 16, 16)) { TotemOnly.totemDelayMax = Math.min(500, TotemOnly.totemDelayMax + 1); fixRange(); TotemOnly.save(); return true; }
			if (in(mx, my, backX(), backY(), 80, 18)) settingsOpen = false;
			return true;
		}

		for (int i = 0; i < 5; i++) {
			if (in(mx, my, toggleX(i), toggleY(), TB_W, TB_H)) {
				if (btn == 1 && i == 3) {
					settingsOpen = true;
				} else if (btn != 1) {
					toggle(i);
				}
				return true;
			}
		}
		for (int i = 0; i < 9; i++) {
			if (in(mx, my, rowX(i), cellY(), CELL, CELL)) {
				if (btn == 1) {
					TotemOnly.layout[i] = null;
					TotemOnly.save();
				} else {
					openPicker(i);
				}
				return true;
			}
		}
		if (in(mx, my, applyX(), applyY(), 130, 20)) {
			TotemOnly.arrangeAll(this.client);
			return true;
		}
		return super.mouseClicked(click, doubled);
	}

	private void fixRange() {
		if (TotemOnly.totemDelayMax < TotemOnly.totemDelayMin) TotemOnly.totemDelayMax = TotemOnly.totemDelayMin;
	}
}
