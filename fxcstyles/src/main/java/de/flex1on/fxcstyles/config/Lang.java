package de.flex1on.fxcstyles.config;

import java.util.HashMap;
import java.util.Map;

/**
 * Eigene, im Menü umschaltbare Übersetzung (DE/EN), unabhängig von der Spielsprache.
 * Platzhalter: %s wird per String.format ersetzt.
 */
public final class Lang {
	private static final Map<String, String[]> TEXT = new HashMap<>();

	private static void put(String key, String de, String en) {
		TEXT.put(key, new String[] {de, en});
	}

	static {
		// Tabs
		put("tab.styles", "Styles", "Styles");
		put("tab.presets", "Presets", "Presets");
		put("tab.extras", "Extras", "Extras");
		put("tab.kills", "Kills", "Kills");
		put("tab.sounds", "Sounds", "Sounds");
		put("tab.design", "Design", "Design");

		// Footer
		put("footer.stats", "%s FXC · %s extern · %s Varianten · %s aktiv", "%s FXC · %s external · %s variants · %s active");
		put("footer.credit", "Fully made by ", "Fully made by ");
		put("footer.clear", "Alles raus", "Clear all");
		put("footer.rescan", "Neu scannen", "Rescan");
		put("footer.apply", "Übernehmen", "Apply");
		put("footer.scanning", "Scanne Packs …", "Scanning packs …");
		put("footer.applied", "Übernommen – Texturen werden neu geladen", "Applied – reloading textures");

		// Styles
		put("styles.items", "ITEMS", "ITEMS");
		put("styles.search", "Packs durchsuchen …", "Search packs …");
		put("styles.variants", "%s Varianten", "%s variants");
		put("styles.none", "Nicht ändern", "Don't change");
		put("styles.none.sub", "Pack darunter / Vanilla bleibt", "Pack below / vanilla stays");
		put("styles.inpacks", "in %s Packs", "in %s packs");
		put("styles.onepack", "1 Pack", "1 pack");
		put("styles.files", "%s Dateien", "%s files");
		put("styles.active", "AKTIV", "ACTIVE");
		put("styles.same", "Gleich in %s Packs", "Same in %s packs");
		put("styles.use", "Benutzen", "Use");
		put("styles.inuse", "Ausgewählt", "Selected");
		put("styles.empty", "Keine Varianten gefunden. Lege Packs in den resourcepacks-Ordner und klicke „Neu scannen“.", "No variants found. Put packs into the resourcepacks folder and click “Rescan”.");
		put("styles.missing", "Fehlt", "Missing");

		// Kills
		put("kills.title", "Kill-Animationen", "Kill animations");
		put("kills.sub", "bis zu 2 gleichzeitig – anklicken zum Stapeln", "up to 2 at once – click to stack");
		put("kills.range", "Bis %s Blöcke", "Up to %s blocks");
		put("kills.range.inf", "Unbegrenzt", "Unlimited");
		put("kills.test", "Im Spiel testen", "Test in game");
		put("kills.active", "%s. AKTIV", "%s. ACTIVE");
		put("anim.LIGHTNING", "Blitz", "Lightning");
		put("anim.EXPLOSION", "Explosion", "Explosion");
		put("anim.HEARTS", "Herzen", "Hearts");
		put("anim.SOULS", "Seelen", "Souls");
		put("anim.FIREWORK", "Feuerwerk", "Firework");
		put("anim.TOTEM_RAIN", "Totem-Regen", "Totem rain");
		put("anim.FLAME_PILLAR", "Flammen-Säule", "Flame pillar");
		put("anim.SPARKS", "Funken", "Sparks");
		put("anim.ENDER", "Ender-Wirbel", "Ender swirl");
		put("anim.none", "Keine", "None");

		// Extras
		put("extras.effects", "Effekte", "Effects");
		put("extras.killanim", "Kill-Animation", "Kill animation");
		put("extras.test", "Testen", "Test");
		put("extras.totemshape", "Totem-Pop Form", "Totem pop shape");
		put("extras.totemcolor", "Totem-Pop Farbe", "Totem pop color");
		put("extras.totemsize", "Totem-Pop Größe", "Totem pop size");
		put("extras.hand", "Item in der Hand", "Item in hand");
		put("extras.hand.size", "Größe", "Size");
		put("extras.hand.x", "Links / Rechts", "Left / Right");
		put("extras.hand.y", "Runter / Hoch", "Down / Up");
		put("extras.hand.z", "Nah / Fern", "Near / Far");
		put("extras.reset", "Zurücksetzen", "Reset");
		put("shape.STANDARD", "Standard", "Standard");
		put("shape.HEARTS", "Herzen", "Hearts");
		put("shape.STARS", "Sterne", "Stars");
		put("shape.RINGS", "Ringe", "Rings");
		put("shape.SPIRAL", "Spirale", "Spiral");
		put("color.LIGHT_BLUE", "Hellblau", "Light blue");
		put("color.RED", "Rot", "Red");
		put("color.PURPLE", "Lila", "Purple");
		put("color.PINK", "Pink", "Pink");
		put("color.GOLD", "Gold", "Gold");
		put("color.GREEN", "Grün", "Green");
		put("color.WHITE", "Weiß", "White");
		put("color.RAINBOW", "Regenbogen", "Rainbow");

		// Sounds
		put("sounds.hint", "✕ = wird im Spiel nicht mehr abgespielt", "✕ = no longer played in game");
		put("sounds.allon", "Alle an", "All on");
		put("sounds.alloff", "Alle aus", "All off");
		put("sound.explosions", "Explosionen", "Explosions");
		put("sound.explosions.sub", "Anker, TNT, Kristall", "Anchor, TNT, crystal");
		put("sound.totem", "Totem-Pop", "Totem pop");
		put("sound.totem.sub", "Wenn ein Totem auslöst", "When a totem triggers");
		put("sound.hits", "Schläge", "Hits");
		put("sound.hits.sub", "Krit, Sweep, Knockback …", "Crit, sweep, knockback …");
		put("sound.hurt", "Spieler getroffen", "Player hurt");
		put("sound.hurt.sub", "Schadens-Sounds von Spielern", "Damage sounds of players");
		put("sound.mace", "Streitkolben", "Mace");
		put("sound.mace.sub", "Smash-Sounds", "Smash sounds");
		put("sound.wind", "Windkugel", "Wind charge");
		put("sound.wind.sub", "Werfen und Platzen", "Throw and burst");
		put("sound.blocks", "Blöcke", "Blocks");
		put("sound.blocks.sub", "Bauen und Brechen", "Placing and breaking");
		put("sound.pearl", "Enderperle", "Ender pearl");
		put("sound.pearl.sub", "Werfen und Teleport", "Throw and teleport");
		put("sound.xp", "XP", "XP");
		put("sound.xp.sub", "Orbs und Level-Up", "Orbs and level-up");

		// Design
		put("design.themes", "Themes", "Themes");
		put("theme.BLACK_GREY", "Schwarz-Grau", "Black-grey");
		put("theme.WHITE_BLUE", "Weiß-Blau", "White-blue");
		put("theme.WHITE_DARKBLUE", "Weiß-Dunkelblau", "White-dark blue");
		put("theme.CUSTOM", "Eigenes", "Custom");
		put("design.opacity", "Transparenz", "Transparency");
		put("design.opacity.sub", "bleibt durchsichtig, egal welches Theme", "stays see-through, whatever the theme");
		put("design.custom", "Eigene Farben", "Custom colors");
		put("design.custom.sub", "Zwei Farben = Verlauf von oben nach unten", "Two colors = gradient top to bottom");
		put("design.color1", "Farbe 1 · oben", "Color 1 · top");
		put("design.color2", "Farbe 2 · unten", "Color 2 · bottom");

		// Presets
		put("presets.saved", "Gespeicherte Presets", "Saved presets");
		put("presets.none", "Noch keine Presets gespeichert.", "No presets saved yet.");
		put("presets.load", "Laden", "Load");
		put("presets.current", "Aktuelle Auswahl", "Current selection");
		put("presets.name", "Name für das Preset", "Preset name");
		put("presets.save", "Speichern", "Save");
		put("presets.copy", "Code kopieren", "Copy code");
		put("presets.paste", "Code einfügen", "Paste code");
		put("presets.clear", "Auswahl leeren", "Clear selection");
		put("presets.copied", "Code in die Zwischenablage kopiert", "Code copied to clipboard");
		put("presets.pasted", "Code geladen", "Code loaded");
		put("presets.pasted.missing", "Code geladen – %s Styles fehlen (Pack nicht im resourcepacks-Ordner)", "Code loaded – %s styles missing (pack not in resourcepacks folder)");
		put("presets.invalid", "Ungültiger Code", "Invalid code");
		put("presets.empty", "Nichts ausgewählt.", "Nothing selected.");
		put("presets.note", "FXC-Styles klappen bei jedem mit der Mod. Externe Styles brauchen die gleichen Packs im resourcepacks-Ordner.", "FXC styles work for everyone with the mod. External styles need the same packs in the resourcepacks folder.");

		put("menu.hint", "Menü öffnen mit Taste O", "Open menu with key O");
	}

	private Lang() {
	}

	public static boolean isGerman() {
		return !"en".equals(FxcConfig.get().language);
	}

	public static String t(String key, Object... args) {
		String[] pair = TEXT.get(key);
		String text = pair == null ? key : pair[isGerman() ? 0 : 1];
		return args.length == 0 ? text : String.format(text, args);
	}
}
