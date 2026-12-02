package de.flex1on.fxcstyles.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.lwjgl.glfw.GLFW;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import de.flex1on.fxcstyles.config.FxcConfig;
import de.flex1on.fxcstyles.config.Lang;
import de.flex1on.fxcstyles.effects.Effects;
import de.flex1on.fxcstyles.effects.KillAnimation;
import de.flex1on.fxcstyles.effects.SoundFilter;
import de.flex1on.fxcstyles.effects.TotemPop;
import de.flex1on.fxcstyles.packs.Categories;
import de.flex1on.fxcstyles.packs.Category;
import de.flex1on.fxcstyles.packs.GeneratedPack;
import de.flex1on.fxcstyles.packs.PackScanner;
import de.flex1on.fxcstyles.packs.Variant;
import de.flex1on.fxcstyles.preset.Presets;
import de.flex1on.fxcstyles.util.Colors;

/**
 * Das Styles-Menü (Taste O). Eigenes, leichtgewichtiges Immediate-Mode-UI:
 * Während render() werden klickbare Bereiche ("Hotspots") registriert, die Maus-Events
 * werden gegen die Hotspots des letzten Frames geprüft. Nur Textfelder sind echte Widgets.
 */
public final class StylesScreen extends Screen {
	private enum Tab { STYLES, PRESETS, EXTRAS, KILLS, SOUNDS, DESIGN }

	private interface Drag {
		void move(double mx, double my);
	}

	private interface Scroll {
		void scroll(double amount);
	}

	private record Hot(int x1, int y1, int x2, int y2, Runnable click, Drag drag, Scroll scroll) {
		boolean contains(double mx, double my) {
			return mx >= x1 && mx < x2 && my >= y1 && my < y2;
		}
	}

	private static final int HEADER = 22;
	private static final int FOOTER = 20;
	private static final int PAD = 8;
	private static final int ORANGE = 0xFFD97757;

	// Zustand, der beim erneuten Öffnen erhalten bleibt
	private static Tab lastTab = Tab.STYLES;
	private static String lastCategory = "totem";

	private Tab tab = lastTab;
	private String categoryId = lastCategory;
	/** Gerade in der Vorschau gezeigte Variante; "" = Zeile "Nicht ändern", null = automatisch. */
	private String previewKey = null;
	private int catScroll = 0;
	private int listScroll = 0;
	private int presetScroll = 0;

	private final List<Hot> hots = new ArrayList<>();
	private final List<Hot> scrolls = new ArrayList<>();
	private Drag activeDrag = null;
	private long lastClickTime = 0;
	private String lastClickKey = "";

	private EditBox search;
	private EditBox hex1;
	private EditBox hex2;
	private EditBox presetName;

	/** Farbwähler-Zustand (HSV), damit der Farbton bei Grau nicht verloren geht. */
	private float[] hsv1;
	private float[] hsv2;

	private boolean updatingHex = false;
	private String toast = null;
	private long toastUntil = 0;
	private volatile boolean scanDone = false;

	// Layout (wird in init berechnet)
	private int px;
	private int py;
	private int pw;
	private int ph;
	private int cx;
	private int cy;
	private int cw;
	private int ch;

	public StylesScreen() {
		super(Component.literal("490g x zcir"));
		FxcConfig c = FxcConfig.get();
		hsv1 = Colors.toHsv(c.customTop);
		hsv2 = Colors.toHsv(c.customBottom);

		if (Categories.byId(categoryId) == null && !Categories.all().isEmpty()) {
			categoryId = Categories.all().get(0).id;
		}
	}

	private static FxcConfig cfg() {
		return FxcConfig.get();
	}

	private void showToast(String message) {
		toast = message;
		toastUntil = System.currentTimeMillis() + 2600;
	}

	// ============================================================================ Lebenszyklus

	@Override
	protected void init() {
		pw = Math.max(320, Math.min(width - 24, 600));
		ph = Math.max(220, Math.min(height - 24, 340));
		pw = Math.min(pw, width);
		ph = Math.min(ph, height);
		px = (width - pw) / 2;
		py = (height - ph) / 2;
		cx = px + PAD;
		cy = py + HEADER + 4;
		cw = pw - PAD * 2;
		ch = ph - HEADER - 4 - FOOTER - 6;

		String oldSearch = search == null ? "" : search.getValue();
		String oldPreset = presetName == null ? "" : presetName.getValue();
		search = null;
		hex1 = null;
		hex2 = null;
		presetName = null;

		switch (tab) {
			case STYLES -> {
				int lw = listWidth();
				search = new EditBox(font, cx + 14, cy + 38, lw - 20, 10, Component.literal(""));
				search.setBordered(false);
				search.setMaxLength(64);
				search.setHint(Component.literal(Lang.t("styles.search")).withStyle(ChatFormatting.GRAY));
				search.setValue(oldSearch);
				search.setResponder(s -> listScroll = 0);
				addRenderableWidget(search);
			}
			case DESIGN -> {
				// Muss zu colorPicker() passen: Picker bei rx+4 bzw. rx+colW+6, Hex-Feld ab Picker-x + 12, y = cy + 30
				int colX = designRightX();
				int colW = (cx + cw - colX - 6) / 2;
				hex1 = hexBox(colX + 4 + 17, cy + 33, colW - 4 - 12 - 10, true);
				hex2 = hexBox(colX + colW + 6 + 17, cy + 33, colW - 4 - 12 - 10, false);
			}
			case PRESETS -> {
				int rx = cx + cw / 2 + 4;
				int rw = cw - cw / 2 - 4;
				presetName = new EditBox(font, rx + 9, cy + 18, Math.max(30, rw - Draw.pillWidth(Lang.t("presets.save")) - 24), 10, Component.literal(""));
				presetName.setBordered(false);
				presetName.setMaxLength(32);
				presetName.setHint(Component.literal(Lang.t("presets.name")).withStyle(ChatFormatting.GRAY));
				presetName.setValue(oldPreset);
				addRenderableWidget(presetName);
			}
			default -> {
			}
		}
	}

	private EditBox hexBox(int x, int y, int w, boolean top) {
		EditBox box = new EditBox(font, x, y, w, 10, Component.literal(""));
		box.setBordered(false);
		box.setMaxLength(7);
		box.setValue(Colors.hex(top ? cfg().customTop : cfg().customBottom));
		box.setResponder(s -> {
			int rgb = Colors.parseHex(s);

			if (rgb >= 0 && !updatingHex) {
				setCustomColor(top, rgb, true);
			}
		});
		addRenderableWidget(box);
		return box;
	}

	private void switchTab(Tab newTab) {
		if (tab != newTab) {
			tab = newTab;
			lastTab = newTab;
			rebuildWidgets();
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void removed() {
		cfg().save();
		super.removed();
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		// Kein Blur/Abdunkeln: Die Welt soll durch das halbtransparente Panel sichtbar bleiben.
	}

	// ============================================================================ Rendern

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		if (scanDone) {
			scanDone = false;
			IconCache.clear();
		}

		hots.clear();
		scrolls.clear();
		Theme t = Theme.current();

		Draw.roundGradient(g, px, py, pw, ph, 8, t.bgTop, t.bgBottom);
		Draw.roundOutline(g, px, py, pw, ph, 8, t.border);

		renderHeader(g, t, mouseX, mouseY);

		switch (tab) {
			case STYLES -> renderStyles(g, t, mouseX, mouseY);
			case PRESETS -> renderPresets(g, t, mouseX, mouseY);
			case EXTRAS -> renderExtras(g, t, mouseX, mouseY);
			case KILLS -> renderKills(g, t, mouseX, mouseY);
			case SOUNDS -> renderSounds(g, t, mouseX, mouseY);
			case DESIGN -> renderDesign(g, t, mouseX, mouseY);
		}

		renderFooter(g, t, mouseX, mouseY);

		// Textfelder (Widgets) zuletzt
		super.render(g, mouseX, mouseY, delta);
	}

	private void renderHeader(GuiGraphics g, Theme t, int mx, int my) {
		int y = py + 5;
		int h = 13;
		int right = px + pw - PAD;

		// Schließen
		Draw.textRight(g, "✕", right, y + 3, t.sub);
		hot(right - 10, y, right + 2, y + h, this::onClose);
		right -= 16;

		// Tabs von rechts nach links
		Tab[] tabs = Tab.values();
		int total = 0;

		for (Tab tb : tabs) {
			total += Draw.pillWidth(Lang.t("tab." + tb.name().toLowerCase(Locale.ROOT))) + 2;
		}

		int tx = right - total;
		Draw.roundOutline(g, tx - 3, y - 2, total + 4, h + 4, (h + 4) / 2, t.border);

		for (Tab tb : tabs) {
			String label = Lang.t("tab." + tb.name().toLowerCase(Locale.ROOT));
			int w = Draw.pillWidth(label);
			boolean active = tb == tab;
			Draw.pill(g, label, tx, y, h, active, t.accent, t.accentText, 0, isHover(mx, my, tx, y, w, h) && !active ? t.text : (active ? t.text : t.sub));
			hot(tx, y, tx + w, y + h, () -> switchTab(tb));
			tx += w + 2;
		}

		// DE/EN
		int langW = Draw.pillWidth("DE") + Draw.pillWidth("EN") + 2;
		int lx = right - total - 10 - langW;
		Draw.roundOutline(g, lx - 3, y - 2, langW + 4, h + 4, (h + 4) / 2, t.border);
		boolean de = Lang.isGerman();
		int dw = Draw.pill(g, "DE", lx, y, h, de, t.accent, t.accentText, 0, t.sub);
		hot(lx, y, lx + dw, y + h, () -> setLanguage("de"));
		int ex = lx + dw + 2;
		int ew = Draw.pill(g, "EN", ex, y, h, !de, t.accent, t.accentText, 0, t.sub);
		hot(ex, y, ex + ew, y + h, () -> setLanguage("en"));

		// Logo, nur wenn Platz ist
		Component logo = Component.literal("490g").withStyle(ChatFormatting.BOLD)
				.append(Component.literal(" x ").withStyle(s -> s.withBold(false)))
				.append(Component.literal("zcir").withStyle(ChatFormatting.BOLD));

		if (px + PAD + font.width(logo) + 8 < lx - 3) {
			Draw.text(g, logo, px + PAD, y + 3, t.text);
		}
	}

	private void setLanguage(String lang) {
		cfg().language = lang;
		cfg().save();
		rebuildWidgets();
	}

	private void renderFooter(GuiGraphics g, Theme t, int mx, int my) {
		int y = py + ph - FOOTER;
		int h = 13;
		g.fill(px + 1, y - 3, px + pw - 1, y - 2, t.border);

		// Buttons rechts
		int right = px + pw - PAD;
		String apply = Lang.t("footer.apply");
		String rescan = Lang.t("footer.rescan");
		String clear = Lang.t("footer.clear");
		boolean changes = cfg().hasUnappliedChanges();

		int aw = Draw.pillWidth(apply);
		int ax = right - aw;
		Draw.pill(g, apply, ax, y, h, changes, t.accent, t.accentText, t.border, t.sub);
		hot(ax, y, ax + aw, y + h, this::apply);

		int rw = Draw.pillWidth(rescan);
		int rx = ax - 4 - rw;
		Draw.pill(g, rescan, rx, y, h, false, 0, 0, t.border, t.text);
		hot(rx, y, rx + rw, y + h, this::rescan);

		int clw = Draw.pillWidth(clear);
		int clx = rx - 4 - clw;
		Draw.pill(g, clear, clx, y, h, false, 0, 0, t.border, t.text);
		hot(clx, y, clx + clw, y + h, () -> {
			cfg().selections.clear();
			cfg().selectionNames.clear();
			cfg().save();
		});

		// Statistik links
		PackScanner.Result scan = PackScanner.result();
		String stats = PackScanner.isScanning() ? Lang.t("footer.scanning")
				: Lang.t("footer.stats", scan.bundledPacks(), scan.externalPacks(), scan.variantCount(), cfg().selections.size());
		float sc = 0.75f;
		int statsW = Draw.widthSmall(stats, sc);
		Draw.textSmall(g, stats, px + PAD, y + 4, t.sub, sc);

		// Mitte: Toast oder Credit
		int midL = px + PAD + statsW + 6;
		int midR = clx - 6;

		if (toast != null && System.currentTimeMillis() < toastUntil) {
			String msg = Draw.ellipsize(toast, midR - midL);
			Draw.textCenter(g, msg, (midL + midR) / 2, y + 3, t.text);
		} else {
			Component credit = Component.literal(Lang.t("footer.credit")).withStyle(s -> s.withColor(t.sub & 0xFFFFFF))
					.append(Component.literal("Flex1on").withStyle(s -> s.withBold(true).withColor(t.text & 0xFFFFFF)))
					.append(Component.literal(" x ").withStyle(s -> s.withColor(t.sub & 0xFFFFFF)))
					.append(Component.literal("Claude").withStyle(s -> s.withColor(ORANGE & 0xFFFFFF)));
			int cwid = font.width(credit);

			if (cwid < midR - midL) {
				g.drawString(font, credit, (midL + midR - cwid) / 2, y + 3, 0xFFFFFFFF, false);
			}
		}
	}

	private void apply() {
		int n = GeneratedPack.applyAndReload();
		showToast(Lang.t("footer.applied") + " (" + n + ")");
	}

	private void rescan() {
		PackScanner.scanAsync(() -> scanDone = true);
	}

	// ============================================================================ Tab: Styles

	private int listWidth() {
		return (int) (cw * 0.6);
	}

	private List<Variant> filteredVariants() {
		List<Variant> all = PackScanner.result().variants(categoryId);
		String q = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);

		if (q.isEmpty()) {
			return all;
		}

		List<Variant> out = new ArrayList<>();

		for (Variant v : all) {
			if (v.name().toLowerCase(Locale.ROOT).contains(q)) {
				out.add(v);
			}
		}

		return out;
	}

	private static ItemStack iconStack(String itemId) {
		var item = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(itemId));
		ItemStack stack = new ItemStack(item);
		return stack.isEmpty() ? new ItemStack(Items.BARRIER) : stack;
	}

	private void renderStyles(GuiGraphics g, Theme t, int mx, int my) {
		Category category = Categories.byId(categoryId);

		if (category == null) {
			return;
		}

		renderCategoryBar(g, t, mx, my);

		int lw = listWidth();
		int top = cy + 22;

		// Titel
		Draw.item(g, iconStack(category.icon), cx, top, 12);
		Draw.text(g, Component.literal(category.name(Lang.isGerman())).withStyle(ChatFormatting.BOLD), cx + 16, top + 2, t.text);
		List<Variant> variants = filteredVariants();
		Draw.textRight(g, Lang.t("styles.variants", PackScanner.result().variants(categoryId).size()), cx + lw, top + 2, t.sub);

		// Suchfeld
		Draw.round(g, cx, top + 13, lw, 14, 7, t.card);
		Draw.roundOutline(g, cx, top + 13, lw, 14, 7, t.border);
		Draw.text(g, "⌕", cx + 5, top + 16, t.sub);

		// Liste
		int listTop = top + 31;
		int listBottom = cy + ch;
		int rowH = 22;
		int rows = variants.size() + 1;
		int maxScroll = Math.max(0, rows * rowH - (listBottom - listTop));
		listScroll = Math.max(0, Math.min(listScroll, maxScroll));
		final int maxS = maxScroll;
		scrollArea(cx, listTop, cx + lw, listBottom, a -> listScroll = Math.max(0, Math.min(maxS, listScroll - (int) (a * 16))));

		String activeKey = cfg().selections.get(categoryId);
		String shown = previewKey != null ? previewKey : (activeKey != null ? activeKey : "");

		g.enableScissor(cx, listTop, cx + lw, listBottom);
		int y = listTop - listScroll;

		for (int i = 0; i < rows; i++, y += rowH) {
			if (y + rowH < listTop || y > listBottom) {
				continue;
			}

			Variant v = i == 0 ? null : variants.get(i - 1);
			String key = v == null ? "" : v.key;
			boolean focused = key.equals(shown);
			boolean active = v == null ? activeKey == null : key.equals(activeKey);
			boolean hover = isHover(mx, my, cx, y, lw, rowH - 2) && my >= listTop && my < listBottom;

			if (focused || hover) {
				Draw.round(g, cx, y, lw, rowH - 2, 5, focused ? t.cardHover : t.card);
			}

			if (focused) {
				Draw.roundOutline(g, cx, y, lw, rowH - 2, 5, t.border);
			}

			// Icon-Box
			Draw.round(g, cx + 3, y + 2, 16, 16, 3, t.card);

			if (v == null) {
				g.fill(cx + 7, y + 9, cx + 15, y + 11, t.text);
				Draw.text(g, Lang.t("styles.none"), cx + 24, y + 2, t.text);
				Draw.textSmall(g, Lang.t("styles.none.sub"), cx + 24, y + 12, t.sub, 0.75f);
			} else {
				IconCache.Icon icon = IconCache.get(v);

				if (icon != null) {
					Draw.icon(g, icon, cx + 3, y + 2, 16);
				} else {
					Draw.item(g, iconStack(category.icon), cx + 3, y + 2, 16);
				}

				int nameMax = lw - 30 - (active ? 34 : 0);
				Draw.text(g, Draw.ellipsize(v.name(), nameMax), cx + 24, y + 2, t.text);
				int bx = cx + 24;
				bx += Draw.badge(g, v.isBundled() ? "FXC" : "EXTERN", bx, y + 11, v.isBundled(), t) + 3;
				String meta = (v.packCount() == 1 ? Lang.t("styles.onepack") : Lang.t("styles.inpacks", v.packCount()))
						+ " · " + Lang.t("styles.files", v.fileCount());
				Draw.textSmall(g, meta, bx, y + 13, t.sub, 0.75f);
			}

			if (active) {
				String label = Lang.t("styles.active");
				int w = Draw.widthSmall(label, 0.75f) + 8;
				Draw.badge(g, label, cx + lw - w - 4, y + 6, true, t);
			}

			final int fy = y;
			hot(cx, Math.max(fy, listTop), cx + lw, Math.min(fy + rowH - 2, listBottom), () -> onRowClick(v));
		}

		g.disableScissor();

		if (variants.isEmpty() && !PackScanner.isScanning()) {
			drawWrapped(g, Lang.t("styles.empty"), cx + 6, listTop + rowH + 6, lw - 12, t.sub);
		}

		renderPreview(g, t, category, variants, shown, activeKey, cx + lw + 6, top, cw - lw - 6, cy + ch - top, mx, my);
	}

	private void onRowClick(Variant v) {
		String key = v == null ? "" : v.key;
		long now = System.currentTimeMillis();
		boolean doubleClick = key.equals(lastClickKey) && now - lastClickTime < 350;
		lastClickKey = key;
		lastClickTime = now;
		previewKey = key;

		if (v == null || doubleClick) {
			use(v);
		}
	}

	private void use(Variant v) {
		if (v == null) {
			cfg().selections.remove(categoryId);
			cfg().selectionNames.remove(categoryId);
		} else {
			cfg().selections.put(categoryId, v.key);
			cfg().selectionNames.put(categoryId, v.name());
		}

		cfg().save();
	}

	private void renderCategoryBar(GuiGraphics g, Theme t, int mx, int my) {
		int x1 = cx;
		int x2 = cx + cw;
		int y = cy;
		int h = 18;
		Draw.round(g, x1, y, cw, h, 6, t.card);

		int innerL = x1 + 12;
		int innerR = x2 - 12;
		List<Category> cats = Categories.all();

		// Gesamtbreite berechnen
		int total = 0;
		boolean sep = false;

		for (Category c : cats) {
			if (!c.gear && !sep) {
				total += Draw.widthSmall(Lang.t("styles.items"), 0.75f) + 14;
				sep = true;
			}

			total += chipWidth(c) + 4;
		}

		int maxScroll = Math.max(0, total - (innerR - innerL));
		catScroll = Math.max(0, Math.min(catScroll, maxScroll));
		final int maxS = maxScroll;
		scrollArea(x1, y, x2, y + h, a -> catScroll = Math.max(0, Math.min(maxS, catScroll - (int) (a * 30))));

		g.enableScissor(innerL, y, innerR, y + h);
		int x = innerL - catScroll;
		sep = false;

		for (Category c : cats) {
			if (!c.gear && !sep) {
				g.fill(x + 2, y + 4, x + 3, y + h - 4, t.border);
				Draw.textSmall(g, Lang.t("styles.items"), x + 8, y + 6, t.sub, 0.75f);
				x += Draw.widthSmall(Lang.t("styles.items"), 0.75f) + 14;
				sep = true;
			}

			int w = chipWidth(c);
			boolean selected = c.id.equals(categoryId);

			if (selected) {
				Draw.round(g, x, y + 2, w, h - 4, (h - 4) / 2, t.cardHover);
				Draw.roundOutline(g, x, y + 2, w, h - 4, (h - 4) / 2, t.text);
			}

			Draw.item(g, iconStack(c.icon), x + 4, y + 3, 12);
			String name = c.name(Lang.isGerman());
			Draw.text(g, name, x + 19, y + 5, selected ? t.text : t.sub);

			if (cfg().selections.containsKey(c.id)) {
				Draw.round(g, x + 19 + font.width(name) + 3, y + 8, 3, 3, 1, t.text);
			}

			if (x + w > innerL && x < innerR) {
				hot(Math.max(x, innerL), y, Math.min(x + w, innerR), y + h, () -> selectCategory(c.id));
			}

			x += w + 4;
		}

		g.disableScissor();

		// Pfeile
		Draw.text(g, "‹", x1 + 4, y + 5, catScroll > 0 ? t.text : t.border);
		hot(x1, y, innerL, y + h, () -> catScroll = Math.max(0, catScroll - 90));
		Draw.textRight(g, "›", x2 - 4, y + 5, catScroll < maxScroll ? t.text : t.border);
		hot(innerR, y, x2, y + h, () -> catScroll = Math.min(maxS, catScroll + 90));
	}

	private int chipWidth(Category c) {
		int w = 19 + font.width(c.name(Lang.isGerman())) + 6;
		return cfg().selections.containsKey(c.id) ? w + 6 : w;
	}

	private void selectCategory(String id) {
		categoryId = id;
		lastCategory = id;
		previewKey = null;
		listScroll = 0;

		if (search != null) {
			search.setValue("");
		}
	}

	private void renderPreview(GuiGraphics g, Theme t, Category category, List<Variant> variants, String shown, String activeKey,
			int x, int y, int w, int h, int mx, int my) {
		Draw.round(g, x, y, w, h, 6, t.card);
		Draw.roundOutline(g, x, y, w, h, 6, t.border);

		Variant v = shown.isEmpty() ? null : PackScanner.result().find(categoryId, shown);
		int centerX = x + w / 2;
		int iconSize = Math.min(48, Math.max(24, h / 3));
		int iconY = y + 8;

		// Pseudo-3D-Drehung: horizontale Skalierung mit cos(t), leichtes Schweben
		double time = System.currentTimeMillis() / 1000.0;
		float sx = (float) Math.max(0.15, Math.abs(Math.cos(time * 1.2)));
		float bob = (float) Math.sin(time * 2.0) * 1.5f;

		g.pose().pushMatrix();
		g.pose().translate(centerX, iconY + iconSize / 2f + bob);
		g.pose().scale(sx, 1f);

		IconCache.Icon icon = v == null ? null : IconCache.get(v);

		if (icon != null) {
			Draw.icon(g, icon, -iconSize / 2, -iconSize / 2, iconSize);
		} else {
			Draw.item(g, iconStack(category.icon), -iconSize / 2, -iconSize / 2, iconSize);
		}

		g.pose().popMatrix();

		int ty = iconY + iconSize + 8;
		String title = v == null ? Lang.t("styles.none") : v.name();
		Draw.textCenter(g, Draw.ellipsize(title, w - 10), centerX, ty, t.text);
		ty += 12;

		if (v != null) {
			Variant.Source first = v.sources.get(0);
			int bw = Draw.widthSmall(v.isBundled() ? "FXC" : "EXTERN", 0.75f) + 8;
			String src = Draw.ellipsize(first.packName(), w - bw - 16);
			int lineW = bw + 3 + font.width(src);
			int lx = centerX - lineW / 2;
			Draw.badge(g, v.isBundled() ? "FXC" : "EXTERN", lx, ty, v.isBundled(), t);
			Draw.text(g, src, lx + bw + 3, ty + 1, t.text);
			ty += 13;

			if (v.packCount() > 1) {
				Draw.textSmall(g, Lang.t("styles.same", v.packCount()), x + 8, ty, t.sub, 0.75f);
				ty += 8;

				for (int i = 0; i < Math.min(4, v.sources.size()); i++) {
					Variant.Source s = v.sources.get(i);
					String line = "• " + (s.bundled() ? "FXC · " : "") + s.fileName();
					Draw.textSmall(g, Draw.ellipsize(line, (int) ((w - 16) / 0.75f)), x + 8, ty, t.sub, 0.75f);
					ty += 8;
				}
			}

			Draw.textSmall(g, Lang.t("styles.files", v.fileCount()) + " · " + Math.max(1, v.totalBytes() / 1024) + " KB", x + 8, ty + 2, t.sub, 0.75f);
		} else {
			Draw.textSmall(g, Lang.t("styles.none.sub"), centerX - Draw.widthSmall(Lang.t("styles.none.sub"), 0.75f) / 2, ty, t.sub, 0.75f);
		}

		// Benutzen-Button
		boolean isActive = v == null ? activeKey == null : v.key.equals(activeKey);
		String label = isActive ? Lang.t("styles.inuse") : Lang.t("styles.use");
		int bh = 14;
		int by = y + h - bh - 6;
		int bx = x + 6;
		int bwid = w - 12;
		Draw.round(g, bx, by, bwid, bh, 7, isActive ? t.card : t.accent);
		Draw.textCenter(g, label, bx + bwid / 2, by + 3, isActive ? t.sub : t.accentText);

		if (!isActive) {
			final Variant fv = v;
			hot(bx, by, bx + bwid, by + bh, () -> use(fv));
		}
	}

	// ============================================================================ Tab: Kills

	private void renderKills(GuiGraphics g, Theme t, int mx, int my) {
		int y = cy;
		Draw.text(g, Component.literal(Lang.t("kills.title")).withStyle(ChatFormatting.BOLD), cx, y + 3, t.text);
		Draw.textSmall(g, Lang.t("kills.sub"), cx + font.width(Lang.t("kills.title")) + 10, y + 4, t.sub, 0.75f);

		int right = cx + cw;
		String test = Lang.t("kills.test");
		int tw = Draw.pillWidth(test);
		Draw.pill(g, test, right - tw, y, 13, false, 0, 0, t.border, t.text);
		hot(right - tw, y, right, y + 13, this::testKill);

		String range = rangeLabel();
		int rw = Draw.pillWidth(range);
		int rx = right - tw - 4 - rw;
		Draw.pill(g, range, rx, y, 13, false, 0, 0, t.text, t.text);
		hot(rx, y, rx + rw, y + 13, this::cycleRange);

		KillAnimation[] anims = KillAnimation.values();
		int cols = 3;
		int gap = 5;
		int gridTop = y + 18;
		int cardW = (cw - gap * (cols - 1)) / cols;
		int rowsN = (anims.length + cols - 1) / cols;
		int cardH = Math.max(36, (cy + ch - gridTop - gap * (rowsN - 1)) / rowsN);
		long now = System.currentTimeMillis();
		List<String> active = cfg().killAnimations;

		for (int i = 0; i < anims.length; i++) {
			KillAnimation a = anims[i];
			int col = i % cols;
			int row = i / cols;
			int x = cx + col * (cardW + gap);
			int yy = gridTop + row * (cardH + gap);
			int idx = active.indexOf(a.name());
			boolean hover = isHover(mx, my, x, yy, cardW, cardH);

			Draw.round(g, x, yy, cardW, cardH, 6, idx >= 0 || hover ? t.cardHover : t.card);
			Draw.roundOutline(g, x, yy, cardW, cardH, 6, idx >= 0 ? t.text : t.border);

			g.enableScissor(x + 1, yy + 1, x + cardW - 1, yy + cardH - 12);
			// Vorschau hinter dunklem "Himmel"
			g.fill(x + 1, yy + 1, x + cardW - 1, yy + cardH - 12, 0x22000000);
			KillPreview.draw(g, a, x, yy, cardW, cardH, now + i * 137L);
			g.disableScissor();

			Draw.text(g, Lang.t("anim." + a.name()), x + 6, yy + cardH - 11, t.text);

			if (idx >= 0) {
				String label = Lang.t("kills.active", idx + 1);
				int bw = Draw.widthSmall(label, 0.75f) + 8;
				Draw.badge(g, label, x + cardW - bw - 4, yy + cardH - 11, true, t);
			}

			hot(x, yy, x + cardW, yy + cardH, () -> toggleKill(a));
		}
	}

	private String rangeLabel() {
		int r = cfg().killRange;
		return r <= 0 ? Lang.t("kills.range.inf") : Lang.t("kills.range", r);
	}

	private void cycleRange() {
		int[] steps = {8, 16, 32, 64, 0};
		int current = cfg().killRange;
		int next = steps[0];

		for (int i = 0; i < steps.length; i++) {
			if (steps[i] == current) {
				next = steps[(i + 1) % steps.length];
				break;
			}
		}

		cfg().killRange = next;
		cfg().save();
	}

	private void toggleKill(KillAnimation a) {
		List<String> list = cfg().killAnimations;

		if (list.contains(a.name())) {
			list.remove(a.name());
		} else {
			if (list.size() >= 2) {
				list.remove(0); // älteste fliegt raus
			}

			list.add(a.name());
		}

		cfg().save();
	}

	private void testKill() {
		onClose();
		Effects.playTest();
	}

	// ============================================================================ Tab: Extras

	private void renderExtras(GuiGraphics g, Theme t, int mx, int my) {
		int gap = 6;
		int lw = (cw - gap) * 55 / 100;
		int rx = cx + lw + gap;
		int rw = cw - lw - gap;
		Draw.round(g, cx, cy, lw, ch, 6, t.card);
		Draw.round(g, rx, cy, rw, ch, 6, t.card);

		// ---- Effekte
		int x = cx + 8;
		int w = lw - 16;
		int y = cy + 6;
		Draw.text(g, Component.literal(Lang.t("extras.effects")).withStyle(ChatFormatting.BOLD), x, y, t.text);
		y += 13;

		Draw.textSmall(g, Lang.t("extras.killanim"), x, y, t.sub, 0.75f);
		y += 8;
		String killText = killSummary();
		selector(g, t, x, y, w, killText, 0, () -> cycleSingleKill(-1), () -> cycleSingleKill(1));
		y += 17;

		String range = rangeLabel();
		int halfW = (w - 4) / 2;
		Draw.round(g, x, y, halfW, 13, 6, 0);
		Draw.roundOutline(g, x, y, halfW, 13, 6, t.text);
		Draw.textCenter(g, range, x + halfW / 2, y + 3, t.text);
		hot(x, y, x + halfW, y + 13, this::cycleRange);
		int tx = x + halfW + 4;
		Draw.roundOutline(g, tx, y, halfW, 13, 6, t.border);
		Draw.textCenter(g, Lang.t("extras.test"), tx + halfW / 2, y + 3, t.sub);
		hot(tx, y, tx + halfW, y + 13, this::testKill);
		y += 20;

		Draw.textSmall(g, Lang.t("extras.totemshape"), x, y, t.sub, 0.75f);
		String testTotem = Lang.t("extras.test");
		int ttw = Draw.widthSmall(testTotem, 0.75f) + 8;
		Draw.badge(g, testTotem, x + w - ttw, y - 1, false, t);
		hot(x + w - ttw, y - 2, x + w, y + 8, this::testTotem);
		y += 8;
		selector(g, t, x, y, w, Lang.t("shape." + cfg().totemShape), 0,
				() -> cfg().totemShape = cycle(TotemPop.SHAPES, cfg().totemShape, -1),
				() -> cfg().totemShape = cycle(TotemPop.SHAPES, cfg().totemShape, 1));
		y += 17;

		Draw.textSmall(g, Lang.t("extras.totemcolor"), x, y, t.sub, 0.75f);
		y += 8;
		int colorDot = "RAINBOW".equals(cfg().totemColor) ? Colors.hsv((System.currentTimeMillis() % 3000) / 3000f, 0.8f, 1f) : TotemPop.rgb(cfg().totemColor);
		selector(g, t, x, y, w, Lang.t("color." + cfg().totemColor), 0xFF000000 | colorDot,
				() -> cfg().totemColor = cycle(TotemPop.COLORS, cfg().totemColor, -1),
				() -> cfg().totemColor = cycle(TotemPop.COLORS, cfg().totemColor, 1));
		y += 17;

		Draw.textSmall(g, Lang.t("extras.totemsize"), x, y, t.sub, 0.75f);
		String pct = cfg().totemSize + " %";
		Draw.textSmall(g, pct, x + w - Draw.widthSmall(pct, 0.75f), y, t.text, 0.75f);
		y += 9;
		final int fx = x;
		final int fw = w;
		Draw.slider(g, x, y, w, (cfg().totemSize - 25) / 175f, t);
		dragArea(x - 4, y - 2, x + w + 4, y + 11, (dx, dy) -> {
			float v = (float) Math.max(0, Math.min(1, (dx - fx) / fw));
			cfg().totemSize = Math.round(25 + v * 175);
		});
		y += 14;

		// Vorschauzeile mit wachsenden Punkten
		if (y + 12 < cy + ch) {
			int n = 8;
			int col = 0xFF000000 | TotemPop.rgb(cfg().totemColor);
			float base = cfg().totemSize / 100f;

			for (int i = 0; i < n; i++) {
				int size = Math.max(1, Math.round((1 + i * 0.6f) * base));
				int px2 = x + (int) ((i + 0.5f) * w / n) - size / 2;
				int c2 = "RAINBOW".equals(cfg().totemColor) ? 0xFF000000 | Colors.hsv(i / (float) n, 0.8f, 1f) : col;
				Draw.round(g, px2, y + 6 - size / 2, size, size, size / 2, c2);
			}
		}

		// ---- Item in der Hand
		x = rx + 8;
		w = rw - 16;
		y = cy + 6;
		Draw.text(g, Component.literal(Lang.t("extras.hand")).withStyle(ChatFormatting.BOLD), x, y, t.text);
		y += 14;
		y = handSlider(g, t, x, y, w, Lang.t("extras.hand.size"), cfg().handScale, 0.3f, 1.7f, v -> cfg().handScale = v, true);
		y = handSlider(g, t, x, y, w, Lang.t("extras.hand.x"), cfg().handX, -0.6f, 0.6f, v -> cfg().handX = v, false);
		y = handSlider(g, t, x, y, w, Lang.t("extras.hand.y"), cfg().handY, -0.6f, 0.6f, v -> cfg().handY = v, false);
		y = handSlider(g, t, x, y, w, Lang.t("extras.hand.z"), cfg().handZ, -0.6f, 0.6f, v -> cfg().handZ = v, false);

		String reset = Lang.t("extras.reset");
		int resetW = Draw.pillWidth(reset);
		Draw.pill(g, reset, x, y + 2, 13, false, 0, 0, t.border, t.text);
		hot(x, y + 2, x + resetW, y + 15, () -> {
			cfg().handScale = 1f;
			cfg().handX = 0f;
			cfg().handY = 0f;
			cfg().handZ = 0f;
		});
	}

	private interface FloatSetter {
		void set(float v);
	}

	private int handSlider(GuiGraphics g, Theme t, int x, int y, int w, String label, float value, float min, float max, FloatSetter setter, boolean percent) {
		Draw.textSmall(g, label, x, y, t.sub, 0.75f);
		String shown = percent ? Math.round(value * 100) + " %" : String.format(Locale.ROOT, "%+.2f", value);
		Draw.textSmall(g, shown, x + w - Draw.widthSmall(shown, 0.75f), y, t.text, 0.75f);
		y += 9;
		Draw.slider(g, x, y, w, (value - min) / (max - min), t);
		dragArea(x - 4, y - 2, x + w + 4, y + 11, (dx, dy) -> {
			float v = (float) Math.max(0, Math.min(1, (dx - x) / w));
			float val = min + v * (max - min);

			// Einrasten bei Standardwert
			float def = percent ? 1f : 0f;

			if (Math.abs(val - def) < (max - min) * 0.03f) {
				val = def;
			}

			setter.set(val);
		});
		return y + 16;
	}

	/** Auswahlfeld "‹ Text ›" mit optionalem Farbpunkt. */
	private void selector(GuiGraphics g, Theme t, int x, int y, int w, String text, int dotColor, Runnable prev, Runnable next) {
		Draw.round(g, x, y, w, 13, 6, t.card);
		Draw.roundOutline(g, x, y, w, 13, 6, t.border);
		Draw.text(g, "‹", x + 5, y + 3, t.text);
		Draw.textRight(g, "›", x + w - 5, y + 3, t.text);
		String shown = Draw.ellipsize(text, w - 34);
		int tw = font.width(shown) + (dotColor != 0 ? 8 : 0);
		int tx = x + w / 2 - tw / 2;

		if (dotColor != 0) {
			Draw.round(g, tx, y + 4, 5, 5, 2, dotColor);
			tx += 8;
		}

		Draw.text(g, shown, tx, y + 3, t.text);
		hot(x, y, x + w / 2, y + 13, () -> {
			prev.run();
			cfg().save();
		});
		hot(x + w / 2, y, x + w, y + 13, () -> {
			next.run();
			cfg().save();
		});
	}

	private static String cycle(String[] values, String current, int dir) {
		int idx = 0;

		for (int i = 0; i < values.length; i++) {
			if (values[i].equals(current)) {
				idx = i;
				break;
			}
		}

		return values[Math.floorMod(idx + dir, values.length)];
	}

	private String killSummary() {
		List<String> parts = new ArrayList<>();

		for (String name : cfg().killAnimations) {
			parts.add(Lang.t("anim." + name));
		}

		return parts.isEmpty() ? Lang.t("anim.none") : String.join(" + ", parts);
	}

	/** Kurzwahl im Extras-Tab: blättert durch einzelne Animationen (Stapeln geht im Kills-Tab). */
	private void cycleSingleKill(int dir) {
		KillAnimation[] all = KillAnimation.values();
		List<String> list = cfg().killAnimations;
		int idx = list.isEmpty() ? -1 : indexOf(all, list.get(list.size() - 1));
		int next = idx + dir;

		list.clear();

		if (next >= 0 && next < all.length) {
			list.add(all[next].name());
		} else if (next < -1) {
			list.add(all[all.length - 1].name());
		}
	}

	private static int indexOf(KillAnimation[] all, String name) {
		for (int i = 0; i < all.length; i++) {
			if (all[i].name().equals(name)) {
				return i;
			}
		}

		return -1;
	}

	private void testTotem() {
		Minecraft mc = Minecraft.getInstance();

		if (mc.player == null) {
			return;
		}

		onClose();

		if (TotemPop.isCustom()) {
			TotemPop.spawn(mc.player);
		} else {
			mc.particleEngine.createTrackingEmitter(mc.player, ParticleTypes.TOTEM_OF_UNDYING, 30);
		}
	}

	// ============================================================================ Tab: Sounds

	private void renderSounds(GuiGraphics g, Theme t, int mx, int my) {
		int y = cy;
		Draw.textSmall(g, Lang.t("sounds.hint"), cx, y + 4, t.sub, 0.75f);

		int right = cx + cw;
		String off = Lang.t("sounds.alloff");
		String on = Lang.t("sounds.allon");
		int offW = Draw.pillWidth(off);
		int onW = Draw.pillWidth(on);
		Draw.pill(g, off, right - offW, y, 13, false, 0, 0, t.border, t.text);
		hot(right - offW, y, right, y + 13, () -> setAllSounds(true));
		Draw.pill(g, on, right - offW - 4 - onW, y, 13, false, 0, 0, t.border, t.text);
		hot(right - offW - 4 - onW, y, right - offW - 4, y + 13, () -> setAllSounds(false));

		int gap = 5;
		int cols = 2;
		int cardW = (cw - gap) / cols;
		int top = y + 18;
		int rows = (SoundFilter.GROUPS.size() + cols - 1) / cols;
		int cardH = Math.max(20, Math.min(30, (cy + ch - top - gap * (rows - 1)) / rows));

		for (int i = 0; i < SoundFilter.GROUPS.size(); i++) {
			SoundFilter.Group group = SoundFilter.GROUPS.get(i);
			int x = cx + (i % cols) * (cardW + gap);
			int yy = top + (i / cols) * (cardH + gap);
			boolean playing = !cfg().isMuted(group.id());
			boolean hover = isHover(mx, my, x, yy, cardW, cardH);

			Draw.round(g, x, yy, cardW, cardH, 6, hover ? t.cardHover : t.card);
			Draw.item(g, iconStack(group.icon()), x + 5, yy + (cardH - 14) / 2, 14);
			int textY = yy + (cardH - 16) / 2;
			Draw.text(g, Lang.t("sound." + group.id()), x + 24, textY, playing ? t.text : t.sub);
			Draw.textSmall(g, Draw.ellipsize(Lang.t("sound." + group.id() + ".sub"), (int) ((cardW - 54) / 0.75f)), x + 24, textY + 10, t.sub, 0.75f);
			Draw.toggle(g, x + cardW - 24, yy + (cardH - 10) / 2, playing, t);

			if (!playing) {
				Draw.text(g, "✕", x + cardW - 34, yy + (cardH - 8) / 2, 0xFFFF6B6B);
			}

			hot(x, yy, x + cardW, yy + cardH, () -> {
				cfg().mutedSounds.put(group.id(), playing);
				cfg().save();
			});
		}
	}

	private void setAllSounds(boolean muted) {
		for (SoundFilter.Group group : SoundFilter.GROUPS) {
			cfg().mutedSounds.put(group.id(), muted);
		}

		cfg().save();
	}

	// ============================================================================ Tab: Design

	private int designRightX() {
		return cx + (int) (cw * 0.36) + 6;
	}

	private void renderDesign(GuiGraphics g, Theme t, int mx, int my) {
		int lw = (int) (cw * 0.36);
		Draw.round(g, cx, cy, lw, ch, 6, t.card);

		int x = cx + 6;
		int w = lw - 12;
		int y = cy + 6;
		Draw.text(g, Component.literal(Lang.t("design.themes")).withStyle(ChatFormatting.BOLD), x, y, t.text);
		y += 13;

		for (String id : Theme.IDS) {
			boolean selected = id.equals(cfg().theme);
			boolean hover = isHover(mx, my, x, y, w, 15);

			if (selected || hover) {
				Draw.round(g, x, y, w, 15, 5, selected ? t.cardHover : t.card);
			}

			int[] sw = Theme.swatch(id);
			Draw.round(g, x + 4, y + 4, 7, 7, 3, 0xFF000000 | sw[0]);
			Draw.round(g, x + 9, y + 4, 7, 7, 3, 0xFF000000 | sw[1]);
			Draw.text(g, Lang.t("theme." + id), x + 21, y + 4, selected ? t.text : t.sub);

			if (selected) {
				Draw.round(g, x + w - 9, y + 5, 5, 5, 2, t.accent);
			}

			hot(x, y, x + w, y + 15, () -> {
				cfg().theme = id;
				cfg().save();
			});
			y += 17;
		}

		y += 4;
		Draw.textSmall(g, Lang.t("design.opacity"), x, y, t.sub, 0.75f);
		String pct = cfg().opacity + " %";
		Draw.textSmall(g, pct, x + w - Draw.widthSmall(pct, 0.75f), y, t.text, 0.75f);
		y += 9;
		Draw.slider(g, x, y, w, (cfg().opacity - 10) / 90f, t);
		dragArea(x - 4, y - 2, x + w + 4, y + 11, (dx, dy) -> {
			float v = (float) Math.max(0, Math.min(1, (dx - x) / w));
			cfg().opacity = Math.round(10 + v * 90);
		});
		y += 13;
		drawWrapped(g, Lang.t("design.opacity.sub"), x, y, w, t.sub);

		// ---- Eigene Farben
		int rx = designRightX();
		int rw = cx + cw - rx;
		Draw.round(g, rx, cy, rw, ch, 6, t.card);
		Draw.text(g, Component.literal(Lang.t("design.custom")).withStyle(ChatFormatting.BOLD), rx + 6, cy + 6, t.text);
		Draw.textSmall(g, Lang.t("design.custom.sub"), rx + 8 + font.width(Lang.t("design.custom")) + 4, cy + 7, t.sub, 0.75f);

		int colW = (rw - 6) / 2;
		colorPicker(g, t, rx + 4, cy + 20, colW - 4, true);
		colorPicker(g, t, rx + colW + 6, cy + 20, colW - 4, false);
	}

	private void colorPicker(GuiGraphics g, Theme t, int x, int y, int w, boolean top) {
		float[] hsv = top ? hsv1 : hsv2;
		int rgb = top ? cfg().customTop : cfg().customBottom;

		Draw.textSmall(g, Lang.t(top ? "design.color1" : "design.color2"), x, y + 1, t.sub, 0.75f);
		y += 10;

		// Farbfeld + Hex-Box (EditBox liegt bei y+2)
		Draw.round(g, x, y, 10, 14, 3, 0xFF000000 | rgb);
		Draw.round(g, x + 12, y, w - 12, 14, 7, t.isDark ? 0x40000000 : 0x20FFFFFF);
		Draw.roundOutline(g, x + 12, y, w - 12, 14, 7, t.border);
		y += 18;

		// Sättigung/Helligkeit-Feld
		int size = Math.max(30, Math.min(w, cy + ch - y - 16));
		int steps = Math.max(8, w / 2);
		int sliceW = Math.max(1, (int) Math.ceil(w / (float) steps));

		for (int i = 0; i < steps; i++) {
			float s = i / (float) (steps - 1);
			int colTop = 0xFF000000 | Colors.hsv(hsv[0], s, 1f);
			int sx = x + i * w / steps;
			g.fillGradient(sx, y, Math.min(x + w, sx + sliceW), y + size, colTop, 0xFF000000);
		}

		Draw.ring(g, x + Math.round(hsv[1] * (w - 1)), y + Math.round((1 - hsv[2]) * (size - 1)), 0xFFFFFFFF);
		final int sqY = y;
		final int sqSize = size;
		dragArea(x, y, x + w, y + size, (mx, my) -> {
			hsv[1] = (float) Math.max(0, Math.min(1, (mx - x) / (w - 1)));
			hsv[2] = 1f - (float) Math.max(0, Math.min(1, (my - sqY) / (sqSize - 1)));
			setCustomColor(top, Colors.hsv(hsv[0], hsv[1], hsv[2]), false);
		});
		y += size + 5;

		// Farbton-Leiste
		int hueSteps = Math.max(12, w / 2);

		for (int i = 0; i < hueSteps; i++) {
			int hx = x + i * w / hueSteps;
			int hx2 = x + (i + 1) * w / hueSteps;
			g.fill(hx, y, hx2, y + 6, 0xFF000000 | Colors.hsv(i / (float) hueSteps, 1f, 1f));
		}

		Draw.round(g, x + Math.round(hsv[0] * (w - 2)) - 1, y - 1, 3, 8, 1, 0xFFFFFFFF);
		dragArea(x, y - 2, x + w, y + 8, (mx, my) -> {
			hsv[0] = (float) Math.max(0, Math.min(0.999, (mx - x) / w));
			setCustomColor(top, Colors.hsv(hsv[0], hsv[1], hsv[2]), false);
		});
	}

	/** fromHex = true, wenn aus dem Textfeld gesetzt (dann HSV neu berechnen, Feld nicht überschreiben). */
	private void setCustomColor(boolean top, int rgb, boolean fromHex) {
		if (top) {
			cfg().customTop = rgb;
		} else {
			cfg().customBottom = rgb;
		}

		cfg().theme = "CUSTOM";

		if (fromHex) {
			if (top) {
				hsv1 = Colors.toHsv(rgb);
			} else {
				hsv2 = Colors.toHsv(rgb);
			}
		} else {
			EditBox box = top ? hex1 : hex2;

			if (box != null) {
				String hex = Colors.hex(rgb);

				if (!hex.equalsIgnoreCase(box.getValue())) {
					updatingHex = true; // Responder soll den HSV-Zustand nicht überschreiben
					box.setValue(hex);
					updatingHex = false;
				}
			}
		}
	}

	// ============================================================================ Tab: Presets

	private void renderPresets(GuiGraphics g, Theme t, int mx, int my) {
		int lw = cw / 2 - 4;
		int rx = cx + cw / 2 + 4;
		int rw = cw - cw / 2 - 4;

		// ---- Links: gespeicherte Presets
		Draw.round(g, cx, cy, lw, ch, 6, t.card);
		Draw.text(g, Component.literal(Lang.t("presets.saved")).withStyle(ChatFormatting.BOLD), cx + 6, cy + 6, t.text);
		List<Presets.Saved> saved = Presets.list();
		int listTop = cy + 20;
		int listBottom = cy + ch - 4;
		int rowH = 17;
		int maxScroll = Math.max(0, saved.size() * rowH - (listBottom - listTop));
		presetScroll = Math.max(0, Math.min(presetScroll, maxScroll));
		final int maxS = maxScroll;
		scrollArea(cx, listTop, cx + lw, listBottom, a -> presetScroll = Math.max(0, Math.min(maxS, presetScroll - (int) (a * 16))));

		if (saved.isEmpty()) {
			drawWrapped(g, Lang.t("presets.none"), cx + 6, listTop + 2, lw - 12, t.sub);
		}

		g.enableScissor(cx, listTop, cx + lw, listBottom);
		int y = listTop - presetScroll;

		for (Presets.Saved preset : saved) {
			if (y + rowH >= listTop && y <= listBottom) {
				Draw.round(g, cx + 4, y, lw - 8, rowH - 2, 5, isHover(mx, my, cx + 4, y, lw - 8, rowH - 2) ? t.cardHover : t.card);
				String load = Lang.t("presets.load");
				int loadW = Draw.pillWidth(load);
				int delX = cx + lw - 16;
				int loadX = delX - 4 - loadW;
				Draw.text(g, Draw.ellipsize(preset.name(), loadX - cx - 14), cx + 9, y + 4, t.text);
				Draw.pill(g, load, loadX, y + 1, 13, true, t.accent, t.accentText, 0, 0);
				Draw.text(g, "✕", delX + 2, y + 4, t.sub);

				if (y >= listTop && y + rowH <= listBottom + 2) {
					hot(loadX, y + 1, loadX + loadW, y + 14, () -> loadPreset(preset));
					hot(delX, y + 1, delX + 10, y + 14, () -> Presets.delete(preset));
				}
			}

			y += rowH;
		}

		g.disableScissor();

		// ---- Rechts: aktuelle Auswahl
		Draw.round(g, rx, cy, rw, ch, 6, t.card);
		Draw.text(g, Component.literal(Lang.t("presets.current")).withStyle(ChatFormatting.BOLD), rx + 6, cy + 4, t.text);
		String count = cfg().selections.size() + " Styles";
		Draw.textSmall(g, count, rx + rw - 6 - Draw.widthSmall(count, 0.75f), cy + 5, t.sub, 0.75f);

		// Namensfeld (EditBox bei cy+18) + Speichern
		int fy = cy + 15;
		String save = Lang.t("presets.save");
		int saveW = Draw.pillWidth(save);
		Draw.round(g, rx + 3, fy, rw - saveW - 12, 14, 7, t.isDark ? 0x40000000 : 0x20FFFFFF);
		Draw.roundOutline(g, rx + 3, fy, rw - saveW - 12, 14, 7, t.border);
		int saveX = rx + rw - 4 - saveW;
		Draw.pill(g, save, saveX, fy + 1, 13, true, t.accent, t.accentText, 0, 0);
		hot(saveX, fy, saveX + saveW, fy + 14, this::savePreset);

		int by = fy + 18;
		int halfW = (rw - 10) / 2;
		buttonOutline(g, t, rx + 3, by, halfW, Lang.t("presets.copy"), this::copyCode);
		buttonOutline(g, t, rx + 3 + halfW + 4, by, halfW, Lang.t("presets.paste"), this::pasteCode);
		by += 16;
		buttonOutline(g, t, rx + 3, by, rw - 6, Lang.t("presets.clear"), () -> {
			cfg().selections.clear();
			cfg().selectionNames.clear();
			cfg().save();
		});
		by += 18;

		// Liste der aktuellen Auswahl
		int noteH = 20;
		int listEnd = cy + ch - noteH - 2;

		if (cfg().selections.isEmpty()) {
			Draw.textSmall(g, Lang.t("presets.empty"), rx + 6, by, t.sub, 0.75f);
		}

		g.enableScissor(rx, by, rx + rw, listEnd);

		for (Category c : Categories.all()) {
			String key = cfg().selections.get(c.id);

			if (key == null) {
				continue;
			}

			Variant v = PackScanner.result().find(c.id, key);
			String name = v != null ? v.name() : cfg().selectionNames.getOrDefault(c.id, key) + " (" + Lang.t("styles.missing") + ")";
			Draw.item(g, iconStack(c.icon), rx + 6, by, 8);
			String line = c.name(Lang.isGerman()) + ": " + name;
			Draw.textSmall(g, Draw.ellipsize(line, (int) ((rw - 24) / 0.75f)), rx + 17, by + 1, v != null ? t.text : 0xFFFF8A8A, 0.75f);
			by += 9;
		}

		g.disableScissor();
		drawWrappedSmall(g, Lang.t("presets.note"), rx + 6, cy + ch - noteH, rw - 12, t.sub);
	}

	private void buttonOutline(GuiGraphics g, Theme t, int x, int y, int w, String label, Runnable action) {
		Draw.roundOutline(g, x, y, w, 13, 6, t.border);
		Draw.textCenter(g, Draw.ellipsize(label, w - 8), x + w / 2, y + 3, t.text);
		hot(x, y, x + w, y + 13, action);
	}

	private void savePreset() {
		String name = presetName == null ? "" : presetName.getValue();

		if (Presets.save(name, cfg())) {
			presetName.setValue("");
			showToast("✔ " + name);
		}
	}

	private void loadPreset(Presets.Saved preset) {
		Presets.Data data = Presets.load(preset);

		if (data == null) {
			showToast(Lang.t("presets.invalid"));
			return;
		}

		int missing = data.applyTo(cfg());
		hsv1 = Colors.toHsv(cfg().customTop);
		hsv2 = Colors.toHsv(cfg().customBottom);
		showToast(missing > 0 ? Lang.t("presets.pasted.missing", missing) : "✔ " + preset.name());
	}

	private void copyCode() {
		Minecraft.getInstance().keyboardHandler.setClipboard(Presets.encode(cfg()));
		showToast(Lang.t("presets.copied"));
	}

	private void pasteCode() {
		Presets.Data data = Presets.decode(Minecraft.getInstance().keyboardHandler.getClipboard());

		if (data == null) {
			showToast(Lang.t("presets.invalid"));
			return;
		}

		int missing = data.applyTo(cfg());
		hsv1 = Colors.toHsv(cfg().customTop);
		hsv2 = Colors.toHsv(cfg().customBottom);
		showToast(missing > 0 ? Lang.t("presets.pasted.missing", missing) : Lang.t("presets.pasted"));
	}

	// ============================================================================ Hilfen

	private void drawWrapped(GuiGraphics g, String text, int x, int y, int w, int color) {
		for (var line : font.split(Component.literal(text), w)) {
			g.drawString(font, line, x, y, color, false);
			y += 10;
		}
	}

	private void drawWrappedSmall(GuiGraphics g, String text, int x, int y, int w, int color) {
		float sc = 0.75f;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(sc, sc);
		int yy = 0;

		for (var line : font.split(Component.literal(text), (int) (w / sc))) {
			g.drawString(font, line, 0, yy, color, false);
			yy += 9;
		}

		g.pose().popMatrix();
	}

	private static boolean isHover(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private void hot(int x1, int y1, int x2, int y2, Runnable click) {
		hots.add(new Hot(x1, y1, x2, y2, click, null, null));
	}

	private void dragArea(int x1, int y1, int x2, int y2, Drag drag) {
		hots.add(new Hot(x1, y1, x2, y2, null, drag, null));
	}

	private void scrollArea(int x1, int y1, int x2, int y2, Scroll scroll) {
		scrolls.add(new Hot(x1, y1, x2, y2, null, null, scroll));
	}

	// ============================================================================ Eingabe

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		// Zuerst Textfelder (Fokus setzen/entfernen)
		boolean handled = super.mouseClicked(event, doubleClick);

		if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			return handled;
		}

		double mx = event.x();
		double my = event.y();

		// Später registrierte Hotspots liegen oben -> rückwärts prüfen
		for (int i = hots.size() - 1; i >= 0; i--) {
			Hot hot = hots.get(i);

			if (!hot.contains(mx, my)) {
				continue;
			}

			if (hot.drag() != null) {
				activeDrag = hot.drag();
				activeDrag.move(mx, my);
			} else if (hot.click() != null) {
				Minecraft.getInstance().getSoundManager().play(
						net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
				hot.click().run();
			}

			return true;
		}

		return handled;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (activeDrag != null) {
			activeDrag.move(event.x(), event.y());
			return true;
		}

		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (activeDrag != null) {
			activeDrag = null;
			cfg().save();
			return true;
		}

		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		for (int i = scrolls.size() - 1; i >= 0; i--) {
			Hot area = scrolls.get(i);

			if (area.contains(mouseX, mouseY)) {
				area.scroll().scroll(scrollY != 0 ? scrollY : -scrollX);
				return true;
			}
		}

		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		// Taste O schließt das Menü wieder – aber nicht beim Tippen in ein Textfeld
		if (event.key() == GLFW.GLFW_KEY_O && !(getFocused() instanceof EditBox)) {
			onClose();
			return true;
		}

		return super.keyPressed(event);
	}
}
