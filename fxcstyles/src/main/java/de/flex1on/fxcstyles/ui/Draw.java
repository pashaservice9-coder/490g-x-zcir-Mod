package de.flex1on.fxcstyles.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import de.flex1on.fxcstyles.util.Colors;

/** Zeichen-Hilfen: abgerundete Rechtecke, Pillen, Text mit Kürzung, skaliertes Zeichnen. */
public final class Draw {
	private Draw() {
	}

	public static Font font() {
		return Minecraft.getInstance().font;
	}

	/** Einzug pro Zeile für abgerundete Ecken. */
	private static int inset(int r, int row) {
		double dy = r - row - 0.5;
		return (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
	}

	public static void round(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
		if (w <= 0 || h <= 0) {
			return;
		}

		r = Math.min(r, Math.min(w, h) / 2);

		if (r <= 0) {
			g.fill(x, y, x + w, y + h, color);
			return;
		}

		for (int i = 0; i < r; i++) {
			int in = inset(r, i);
			g.fill(x + in, y + i, x + w - in, y + i + 1, color);
			g.fill(x + in, y + h - i - 1, x + w - in, y + h - i, color);
		}

		g.fill(x, y + r, x + w, y + h - r, color);
	}

	/** Abgerundetes Rechteck mit vertikalem Verlauf (top -> bottom). */
	public static void roundGradient(GuiGraphics g, int x, int y, int w, int h, int r, int top, int bottom) {
		r = Math.min(r, Math.min(w, h) / 2);

		for (int i = 0; i < r; i++) {
			int in = inset(r, i);
			g.fill(x + in, y + i, x + w - in, y + i + 1, mixArgb(top, bottom, i / (float) h));
			g.fill(x + in, y + h - i - 1, x + w - in, y + h - i, mixArgb(top, bottom, (h - i - 1) / (float) h));
		}

		g.fillGradient(x, y + r, x + w, y + h - r, mixArgb(top, bottom, r / (float) h), mixArgb(top, bottom, (h - r) / (float) h));
	}

	/** 1-px-Rahmen mit abgerundeten Ecken. */
	public static void roundOutline(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
		r = Math.min(r, Math.min(w, h) / 2);

		if (r <= 0) {
			g.renderOutline(x, y, w, h, color);
			return;
		}

		g.fill(x + r, y, x + w - r, y + 1, color);
		g.fill(x + r, y + h - 1, x + w - r, y + h, color);
		g.fill(x, y + r, x + 1, y + h - r, color);
		g.fill(x + w - 1, y + r, x + w, y + h - r, color);

		for (int i = 0; i < r; i++) {
			int in = inset(r, i);
			int next = i + 1 < r ? inset(r, i + 1) : 0;
			int from = Math.min(in, next);
			int to = Math.max(in, next) + 1;
			// links/rechts oben
			g.fill(x + from, y + i, x + to, y + i + 1, color);
			g.fill(x + w - to, y + i, x + w - from, y + i + 1, color);
			// links/rechts unten
			g.fill(x + from, y + h - i - 1, x + to, y + h - i, color);
			g.fill(x + w - to, y + h - i - 1, x + w - from, y + h - i, color);
		}
	}

	public static int mixArgb(int a, int b, float t) {
		int aa = (a >>> 24) & 0xFF;
		int ba = (b >>> 24) & 0xFF;
		int alpha = Math.round(aa + (ba - aa) * t);
		return (alpha << 24) | Colors.lerp(a & 0xFFFFFF, b & 0xFFFFFF, t);
	}

	public static void text(GuiGraphics g, String s, int x, int y, int color) {
		g.drawString(font(), s, x, y, color, false);
	}

	public static void text(GuiGraphics g, Component c, int x, int y, int color) {
		g.drawString(font(), c, x, y, color, false);
	}

	public static void textRight(GuiGraphics g, String s, int right, int y, int color) {
		g.drawString(font(), s, right - font().width(s), y, color, false);
	}

	public static void textCenter(GuiGraphics g, String s, int cx, int y, int color) {
		g.drawString(font(), s, cx - font().width(s) / 2, y, color, false);
	}

	/** Text kleiner zeichnen (scale z. B. 0.75). */
	public static void textSmall(GuiGraphics g, String s, int x, int y, int color, float scale) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		g.drawString(font(), s, 0, 0, color, false);
		g.pose().popMatrix();
	}

	public static int widthSmall(String s, float scale) {
		return Math.round(font().width(s) * scale);
	}

	/** Kürzt Text mit "…" auf maxWidth. */
	public static String ellipsize(String s, int maxWidth) {
		if (maxWidth <= 0) {
			return "";
		}

		if (font().width(s) <= maxWidth) {
			return s;
		}

		String dots = "…";
		return font().plainSubstrByWidth(s, Math.max(0, maxWidth - font().width(dots))) + dots;
	}

	/** Item skaliert zeichnen (size = Kantenlänge in GUI-Pixeln). */
	public static void item(GuiGraphics g, ItemStack stack, int x, int y, int size) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(size / 16f, size / 16f);
		g.renderItem(stack, 0, 0);
		g.pose().popMatrix();
	}

	/** Erstes Frame einer (ggf. animierten) Textur in size x size zeichnen. */
	public static void icon(GuiGraphics g, IconCache.Icon icon, int x, int y, int size) {
		g.blit(RenderPipelines.GUI_TEXTURED, icon.id(), x, y, 0f, 0f, size, size, icon.size(), icon.size(), icon.texW(), icon.texH());
	}

	/**
	 * Pille mit Text. filled = gefüllt (aktiv), sonst nur Rahmen.
	 * @return Breite der Pille
	 */
	public static int pill(GuiGraphics g, String s, int x, int y, int h, boolean filled, int fill, int fillText, int outline, int textColor) {
		int w = font().width(s) + 12;

		if (filled) {
			round(g, x, y, w, h, h / 2, fill);
			text(g, s, x + 6, y + (h - 8) / 2, fillText);
		} else {
			if (outline != 0) {
				roundOutline(g, x, y, w, h, h / 2, outline);
			}

			text(g, s, x + 6, y + (h - 8) / 2, textColor);
		}

		return w;
	}

	public static int pillWidth(String s) {
		return font().width(s) + 12;
	}

	/** Kleine Badge-Pille ("FXC", "EXTERN", "AKTIV") in kleiner Schrift. @return Breite */
	public static int badge(GuiGraphics g, String s, int x, int y, boolean filled, Theme t) {
		float sc = 0.75f;
		int w = widthSmall(s, sc) + 8;
		int h = 9;

		if (filled) {
			round(g, x, y, w, h, 4, t.accent);
			textSmall(g, s, x + 4, y + 2, t.accentText, sc);
		} else {
			roundOutline(g, x, y, w, h, 4, t.sub);
			textSmall(g, s, x + 4, y + 2, t.sub, sc);
		}

		return w;
	}

	/** iOS-artiger Schalter. */
	public static void toggle(GuiGraphics g, int x, int y, boolean on, Theme t) {
		int w = 18;
		int h = 10;
		round(g, x, y, w, h, 5, on ? t.accent : (t.isDark ? 0x40FFFFFF : 0x30000000));
		int knob = on ? x + w - 9 : x + 1;
		round(g, knob, y + 1, 8, 8, 4, on ? t.accentText : 0xFFFFFFFF);
	}

	/** Schieberegler. value 0..1 */
	public static void slider(GuiGraphics g, int x, int y, int w, float value, Theme t) {
		round(g, x, y + 3, w, 3, 1, t.isDark ? 0x40FFFFFF : 0x30000000);
		int filled = Math.round(w * value);
		round(g, x, y + 3, filled, 3, 1, t.accent);
		int kx = x + filled - 4;
		round(g, kx, y, 9, 9, 4, 0xFFFFFFFF);
		roundOutline(g, kx, y, 9, 9, 4, 0x55000000);
	}

	/** Kreis-Markierung (Farbwähler). */
	public static void ring(GuiGraphics g, int cx, int cy, int color) {
		roundOutline(g, cx - 3, cy - 3, 7, 7, 3, 0xFF000000);
		roundOutline(g, cx - 2, cy - 2, 5, 5, 2, color);
	}
}
