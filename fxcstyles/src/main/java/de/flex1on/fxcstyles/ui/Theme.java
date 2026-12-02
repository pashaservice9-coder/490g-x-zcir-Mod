package de.flex1on.fxcstyles.ui;

import de.flex1on.fxcstyles.config.FxcConfig;
import de.flex1on.fxcstyles.util.Colors;

/** Aktuelle Menü-Farben, berechnet aus Theme, eigenen Farben und Transparenz. Alle Werte ARGB. */
public final class Theme {
	public static final String[] IDS = {"BLACK_GREY", "WHITE_BLUE", "WHITE_DARKBLUE", "CUSTOM"};

	public final int bgTop;
	public final int bgBottom;
	public final int text;
	public final int sub;
	public final int card;
	public final int cardHover;
	public final int border;
	public final int accent;
	public final int accentText;
	public final int dark; // true = dunkler Hintergrund
	public final boolean isDark;

	private Theme(int top, int bottom, int alpha, int accentRgb) {
		float lum = (Colors.luminance(top) + Colors.luminance(bottom)) / 2f;
		this.isDark = lum < 0.55f;
		this.dark = isDark ? 1 : 0;
		this.bgTop = Colors.argb(alpha, top);
		this.bgBottom = Colors.argb(alpha, bottom);
		this.text = isDark ? 0xFFF3F5F8 : 0xFF141A26;
		this.sub = isDark ? 0xFFA7AFBC : 0xFF4D5870;
		this.card = isDark ? 0x1FFFFFFF : 0x14000000;
		this.cardHover = isDark ? 0x33FFFFFF : 0x26000000;
		this.border = isDark ? 0x40FFFFFF : 0x33000000;
		this.accent = 0xFF000000 | accentRgb;
		this.accentText = Colors.luminance(accentRgb) > 0.6f ? 0xFF14181F : 0xFFFFFFFF;
	}

	public static Theme current() {
		FxcConfig c = FxcConfig.get();
		int alpha = Math.round(c.opacity / 100f * 255f);

		return switch (c.theme) {
			case "WHITE_BLUE" -> new Theme(0xF4F7FF, 0xBFD3FF, alpha, 0x2F6BFF);
			case "WHITE_DARKBLUE" -> new Theme(0x2A3E68, 0x0D1730, alpha, 0xF2F5FB);
			case "CUSTOM" -> {
				float[] hsv = Colors.toHsv(c.customTop);
				int accent = Colors.hsv(hsv[0], Math.max(hsv[1], 0.55f), 1.0f);
				yield new Theme(c.customTop, c.customBottom, alpha, accent);
			}
			default -> new Theme(0x1C2028, 0x2B303A, alpha, 0xE9EDF3);
		};
	}

	/** Vorschau-Farben (oben/unten) eines Themes für die Liste im Design-Tab. */
	public static int[] swatch(String id) {
		FxcConfig c = FxcConfig.get();
		return switch (id) {
			case "WHITE_BLUE" -> new int[] {0xF4F7FF, 0x2F6BFF};
			case "WHITE_DARKBLUE" -> new int[] {0xF2F5FB, 0x0D1730};
			case "CUSTOM" -> new int[] {c.customTop, c.customBottom};
			default -> new int[] {0x6B717C, 0x1C2028};
		};
	}
}
