package de.flex1on.fxcstyles.packs;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

import net.minecraft.client.Minecraft;

import de.flex1on.fxcstyles.FxcStylesClient;
import de.flex1on.fxcstyles.config.FxcConfig;

/**
 * Das virtuelle Resource Pack: ein Ordner unter config/fxcstyles/generated_pack,
 * der über {@link de.flex1on.fxcstyles.mixin.BuiltInPackSourceMixin} immer ganz oben eingehängt wird.
 */
public final class GeneratedPack {
	public static final String PACK_ID = "fxcstyles_generated";

	private GeneratedPack() {
	}

	public static Path dir() {
		return FxcConfig.dir().resolve("generated_pack");
	}

	/** Stellt sicher, dass ein gültiges (ggf. leeres) Pack existiert. Wird vor jedem Pack-Laden aufgerufen. */
	public static void ensureExists() {
		try {
			Files.createDirectories(dir());
			Path meta = dir().resolve("pack.mcmeta");

			if (!Files.exists(meta)) {
				writeMeta();
			}
		} catch (IOException e) {
			FxcStylesClient.LOGGER.error("[FXC] Generiertes Pack konnte nicht angelegt werden", e);
		}
	}

	private static void writeMeta() throws IOException {
		// Format ab 1.21.9: min_format/max_format statt pack_format (Wert wie im Fabric-API-Testpack für 1.21.11)
		String json = """
				{
				  "pack": {
				    "description": "490g x zcir – automatisch erzeugt",
				    "min_format": 71,
				    "max_format": 2048
				  }
				}
				""";
		Files.writeString(dir().resolve("pack.mcmeta"), json, StandardCharsets.UTF_8);
	}

	/**
	 * Schreibt alle ausgewählten Varianten in das Pack und lädt die Ressourcen neu.
	 * @return Anzahl geschriebener Kategorien
	 */
	public static int applyAndReload() {
		FxcConfig config = FxcConfig.get();
		PackScanner.Result scan = PackScanner.result();
		int written = 0;

		try {
			Path dir = dir();
			Files.createDirectories(dir);
			deleteRecursively(dir.resolve("assets"));
			writeMeta();

			Map<String, byte[]> merged = new LinkedHashMap<>();

			// Reihenfolge der Kategorien bestimmt, wer bei Überschneidungen gewinnt (spätere gewinnt)
			for (Category category : Categories.all()) {
				String key = config.selections.get(category.id);

				if (key == null) {
					continue;
				}

				Variant variant = scan.find(category.id, key);

				if (variant == null) {
					FxcStylesClient.LOGGER.warn("[FXC] Variante für {} fehlt (Pack entfernt?) – übersprungen", category.id);
					continue;
				}

				merged.putAll(variant.files);
				written++;
			}

			for (Map.Entry<String, byte[]> entry : merged.entrySet()) {
				Path target = dir.resolve(entry.getKey()).normalize();

				// Schutz gegen manipulierte Pfade in Zips ("../")
				if (!target.startsWith(dir)) {
					continue;
				}

				Files.createDirectories(target.getParent());
				Files.write(target, entry.getValue());
			}

			config.appliedSelections = new LinkedHashMap<>(config.selections);
			config.save();
		} catch (IOException e) {
			FxcStylesClient.LOGGER.error("[FXC] Generiertes Pack konnte nicht geschrieben werden", e);
		}

		Minecraft.getInstance().reloadResourcePacks();
		return written;
	}

	private static void deleteRecursively(Path path) throws IOException {
		if (!Files.exists(path)) {
			return;
		}

		try (Stream<Path> walk = Files.walk(path)) {
			for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
				Files.deleteIfExists(p);
			}
		}
	}
}
