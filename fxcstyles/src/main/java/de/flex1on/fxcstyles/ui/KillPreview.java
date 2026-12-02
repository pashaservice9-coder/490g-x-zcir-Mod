package de.flex1on.fxcstyles.ui;

import net.minecraft.client.gui.GuiGraphics;

import de.flex1on.fxcstyles.effects.KillAnimation;
import de.flex1on.fxcstyles.util.Colors;

/**
 * Live-Vorschau der Kill-Animationen im Menü: eine kleine Spielerfigur plus
 * deterministische 2D-Partikel. Läuft in einer Schleife (~2 s).
 */
public final class KillPreview {
	private KillPreview() {
	}

	private static float rnd(int i, int salt) {
		int h = i * 374761393 + salt * 668265263;
		h = (h ^ (h >>> 13)) * 1274126177;
		return ((h ^ (h >>> 16)) & 0xFFFF) / 65535f;
	}

	/** Mini-Spieler (Steve-Farben), "liegt" nach dem Kill. */
	private static void player(GuiGraphics g, int cx, int ground, boolean dead) {
		if (dead) {
			g.fill(cx - 8, ground - 4, cx - 4, ground, 0xFF7A4F33);   // Kopf
			g.fill(cx - 4, ground - 4, cx + 3, ground, 0xFF2FA7A0);   // Körper
			g.fill(cx + 3, ground - 4, cx + 9, ground, 0xFF3A3F9E);   // Beine
		} else {
			g.fill(cx - 2, ground - 16, cx + 2, ground - 12, 0xFF7A4F33);
			g.fill(cx - 3, ground - 12, cx + 3, ground - 6, 0xFF2FA7A0);
			g.fill(cx - 3, ground - 6, cx + 3, ground, 0xFF3A3F9E);
		}
	}

	private static void dot(GuiGraphics g, float x, float y, int size, int color) {
		int ix = Math.round(x);
		int iy = Math.round(y);
		g.fill(ix, iy, ix + size, iy + size, color);
	}

	/** Herz aus 5 Pixeln */
	private static void heart(GuiGraphics g, int x, int y, int color) {
		g.fill(x, y, x + 1, y + 1, color);
		g.fill(x + 2, y, x + 3, y + 1, color);
		g.fill(x, y + 1, x + 3, y + 2, color);
		g.fill(x + 1, y + 2, x + 2, y + 3, color);
	}

	public static void draw(GuiGraphics g, KillAnimation anim, int x, int y, int w, int h, long millis) {
		int cx = x + w / 2;
		int ground = y + h - 14;
		float p = (millis % 2000) / 2000f; // 0..1 Schleife
		boolean dead = p > 0.15f;

		g.fill(x + 4, ground, x + w - 4, ground + 1, 0x30FFFFFF);
		player(g, cx, ground, dead);

		if (p < 0.12f) {
			return; // kurze Pause vor dem "Kill"
		}

		float q = (p - 0.12f) / 0.88f; // Fortschritt der Animation
		int alpha = Math.round(255 * Math.min(1f, (1f - q) * 2.5f));
		int a = Math.max(0, alpha) << 24;

		switch (anim) {
			case LIGHTNING -> {
				if (q < 0.35f) {
					int col = a | 0xEAF2FF;
					int sx = cx + 1;
					int yy = y + 3;
					int[] zig = {0, 3, -2, 2, -3, 1, 0};
					int seg = Math.max(1, (ground - 6 - yy) / zig.length);

					for (int i = 0; i < zig.length; i++) {
						int nx = cx + zig[i];
						g.fill(Math.min(sx, nx), yy, Math.max(sx, nx) + 1, yy + seg, col);
						sx = nx;
						yy += seg;
					}

					if (q < 0.08f) {
						g.fill(x, y, x + w, y + h, 0x30FFFFFF); // Blitz-Flash
					}
				}
			}
			case EXPLOSION -> {
				for (int i = 0; i < 26; i++) {
					double ang = rnd(i, 1) * Math.PI * 2;
					float dist = q * (10 + rnd(i, 2) * 18);
					int col = a | (rnd(i, 3) > 0.5f ? 0xFFB066 : 0x9A9A9A);
					dot(g, cx + (float) Math.cos(ang) * dist, ground - 6 + (float) Math.sin(ang) * dist * 0.7f, 2, col);
				}
			}
			case HEARTS -> {
				for (int i = 0; i < 6; i++) {
					float t = (q + i / 6f) % 1f;
					float ang = (float) (i * 1.05 + q * 6);
					heart(g, cx + Math.round((float) Math.cos(ang) * 10) - 1, Math.round(ground - 4 - t * (h - 20)), a | 0xFF4D6D);
				}
			}
			case SOULS -> {
				for (int i = 0; i < 8; i++) {
					float t = (q + rnd(i, 4)) % 1f;
					float wob = (float) Math.sin((t * 6 + i) * 2) * 3;
					dot(g, cx - 8 + rnd(i, 5) * 16 + wob, ground - 4 - t * (h - 18), 2, a | 0x7FE3FF);
				}
			}
			case FIREWORK -> {
				int top = y + 10;

				for (int i = 0; i < 22; i++) {
					double ang = i / 22.0 * Math.PI * 2;
					float dist = q * 16;
					int col = a | Colors.hsv(rnd(i, 6) * 0.3f + 0.7f, 0.6f, 1f);
					dot(g, cx + (float) Math.cos(ang) * dist, top + 6 + (float) Math.sin(ang) * dist * 0.8f + q * q * 6, 1, col);
				}
			}
			case TOTEM_RAIN -> {
				for (int i = 0; i < 14; i++) {
					float t = (q * 1.6f + rnd(i, 7)) % 1f;
					int col = a | (rnd(i, 8) > 0.5f ? 0xC6F26B : 0xF2D64B);
					dot(g, cx - 16 + rnd(i, 9) * 32, y + 2 + t * (ground - y - 4), 1, col);
				}
			}
			case FLAME_PILLAR -> {
				for (int i = 0; i < 16; i++) {
					float t = (q * 2 + rnd(i, 10)) % 1f;
					int col = a | Colors.lerp(0xFFE066, 0xFF5A1F, t);
					dot(g, cx - 3 + rnd(i, 11) * 6, ground - 2 - t * (h - 18), 2, col);
				}
			}
			case SPARKS -> {
				for (int i = 0; i < 20; i++) {
					double ang = rnd(i, 12) * Math.PI * 2;
					float dist = q * (6 + rnd(i, 13) * 16);
					dot(g, cx + (float) Math.cos(ang) * dist, ground - 8 + (float) Math.sin(ang) * dist, 1, a | 0xFFE066);
				}
			}
			case ENDER -> {
				for (int i = 0; i < 12; i++) {
					double ang = q * 10 + i * (Math.PI * 2 / 12);
					float r = 4 + q * 10;
					dot(g, cx + (float) Math.cos(ang) * r, ground - 6 - q * 16 + (float) Math.sin(ang) * r * 0.4f, 1, a | 0xC46BFF);
				}
			}
		}
	}
}
