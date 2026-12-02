package de.flex1on.fxcstyles.util;

/** Farb-Hilfen ohne java.awt (AWT kann auf macOS mit LWJGL Probleme machen). */
public final class Colors {
	private Colors() {
	}

	/** h, s, v jeweils 0..1 -> RGB (ohne Alpha). */
	public static int hsv(float h, float s, float v) {
		h = h - (float) Math.floor(h);
		float c = v * s;
		float x = c * (1 - Math.abs((h * 6) % 2 - 1));
		float m = v - c;
		float r;
		float g;
		float b;

		switch ((int) (h * 6) % 6) {
			case 0 -> { r = c; g = x; b = 0; }
			case 1 -> { r = x; g = c; b = 0; }
			case 2 -> { r = 0; g = c; b = x; }
			case 3 -> { r = 0; g = x; b = c; }
			case 4 -> { r = x; g = 0; b = c; }
			default -> { r = c; g = 0; b = x; }
		}

		return (Math.round((r + m) * 255) << 16) | (Math.round((g + m) * 255) << 8) | Math.round((b + m) * 255);
	}

	/** RGB -> {h, s, v} jeweils 0..1 */
	public static float[] toHsv(int rgb) {
		float r = ((rgb >> 16) & 0xFF) / 255f;
		float g = ((rgb >> 8) & 0xFF) / 255f;
		float b = (rgb & 0xFF) / 255f;
		float max = Math.max(r, Math.max(g, b));
		float min = Math.min(r, Math.min(g, b));
		float d = max - min;
		float h;

		if (d == 0) {
			h = 0;
		} else if (max == r) {
			h = ((g - b) / d) / 6f;
		} else if (max == g) {
			h = ((b - r) / d + 2) / 6f;
		} else {
			h = ((r - g) / d + 4) / 6f;
		}

		if (h < 0) {
			h += 1;
		}

		return new float[] {h, max == 0 ? 0 : d / max, max};
	}

	public static int argb(int alpha, int rgb) {
		return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0xFFFFFF);
	}

	/** Mischt zwei RGB-Farben, t = 0..1 */
	public static int lerp(int a, int b, float t) {
		int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
		int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
		return (Math.round(ar + (br - ar) * t) << 16) | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
	}

	/** Wahrgenommene Helligkeit 0..1 */
	public static float luminance(int rgb) {
		return (0.299f * ((rgb >> 16) & 0xFF) + 0.587f * ((rgb >> 8) & 0xFF) + 0.114f * (rgb & 0xFF)) / 255f;
	}

	public static String hex(int rgb) {
		return String.format("#%06X", rgb & 0xFFFFFF);
	}

	/** "#6B1B1D" oder "6b1b1d" -> RGB, oder -1 bei ungültiger Eingabe */
	public static int parseHex(String text) {
		String s = text.trim();

		if (s.startsWith("#")) {
			s = s.substring(1);
		}

		if (!s.matches("[0-9a-fA-F]{6}")) {
			return -1;
		}

		return Integer.parseInt(s, 16);
	}
}
