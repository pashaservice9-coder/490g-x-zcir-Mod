package de.flex1on.fxcstyles.packs;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Eine Kategorie aus categories.json (z. B. "totem").
 * Die Muster werden gegen den Pfad relativ zu "assets/minecraft/" geprüft.
 */
public final class Category {
	public final String id;
	public final String nameDe;
	public final String nameEn;
	public final String icon;
	public final boolean gear;
	public final List<String> items;
	public final List<String> blocks;
	private final List<Pattern> patterns = new ArrayList<>();

	public Category(String id, String nameDe, String nameEn, String icon, String group, List<String> items, List<String> blocks, List<String> extra) {
		this.id = id;
		this.nameDe = nameDe;
		this.nameEn = nameEn;
		this.icon = icon;
		this.gear = "gear".equals(group);
		this.items = items;
		this.blocks = blocks;

		// Erlaubt Varianten wie bow_pulling_0, crossbow_arrow, respawn_anchor_side3 usw.
		String suffix = "(?:_[a-z0-9_]+)?";

		for (String item : items) {
			String q = Pattern.quote(item);
			patterns.add(Pattern.compile("textures/item/" + q + suffix + "\\.png(?:\\.mcmeta)?"));
			patterns.add(Pattern.compile("models/item/" + q + suffix + "\\.json"));
			patterns.add(Pattern.compile("items/" + q + "\\.json"));
		}

		for (String block : blocks) {
			String q = Pattern.quote(block);
			patterns.add(Pattern.compile("textures/block/" + q + suffix + "\\.png(?:\\.mcmeta)?"));
			patterns.add(Pattern.compile("models/block/" + q + suffix + "\\.json"));
			patterns.add(Pattern.compile("models/item/" + q + "\\.json"));
			patterns.add(Pattern.compile("items/" + q + "\\.json"));
			patterns.add(Pattern.compile("blockstates/" + q + "\\.json"));
		}

		for (String regex : extra) {
			patterns.add(Pattern.compile(regex));
		}
	}

	/** @param minecraftRelPath Pfad relativ zu assets/minecraft/, z. B. "textures/item/totem_of_undying.png" */
	public boolean matches(String minecraftRelPath) {
		for (Pattern pattern : patterns) {
			if (pattern.matcher(minecraftRelPath).matches()) {
				return true;
			}
		}

		return false;
	}

	public String name(boolean german) {
		return german ? nameDe : nameEn;
	}
}
