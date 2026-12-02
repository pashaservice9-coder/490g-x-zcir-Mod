package de.flex1on.fxcstyles.effects;

import java.util.List;
import java.util.regex.Pattern;

import de.flex1on.fxcstyles.config.FxcConfig;

/** Sound-Gruppen des Sounds-Tabs und die zugehörigen Sound-IDs (minecraft:...). */
public final class SoundFilter {
	public record Group(String id, String icon, Pattern pattern) {
	}

	public static final List<Group> GROUPS = List.of(
			new Group("explosions", "tnt", Pattern.compile("entity\\.generic\\.explode|block\\.respawn_anchor\\.(deplete|charge)|entity\\.dragon_fireball\\.explode")),
			new Group("totem", "totem_of_undying", Pattern.compile("item\\.totem\\.use")),
			new Group("hits", "iron_sword", Pattern.compile("entity\\.player\\.attack\\.[a-z_]+")),
			new Group("hurt", "red_dye", Pattern.compile("entity\\.player\\.hurt[a-z_]*")),
			new Group("mace", "mace", Pattern.compile("item\\.mace\\.[a-z_]+")),
			new Group("wind", "wind_charge", Pattern.compile("entity\\.wind_charge\\.[a-z_]+|entity\\.breeze\\.wind_burst")),
			new Group("blocks", "obsidian", Pattern.compile("block\\.[a-z_]+\\.(place|break)")),
			new Group("pearl", "ender_pearl", Pattern.compile("entity\\.ender_pearl\\.throw|entity\\.player\\.teleport|entity\\.enderman\\.teleport")),
			new Group("xp", "experience_bottle", Pattern.compile("entity\\.experience_orb\\.pickup|entity\\.player\\.levelup"))
	);

	private SoundFilter() {
	}

	/** @param namespace z. B. "minecraft"  @param path z. B. "entity.generic.explode" */
	public static boolean isMuted(String namespace, String path) {
		if (!"minecraft".equals(namespace)) {
			return false;
		}

		FxcConfig config = FxcConfig.get();

		for (Group group : GROUPS) {
			if (config.isMuted(group.id()) && group.pattern().matcher(path).matches()) {
				return true;
			}
		}

		return false;
	}
}
