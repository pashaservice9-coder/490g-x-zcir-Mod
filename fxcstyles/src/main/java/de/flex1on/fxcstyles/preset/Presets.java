package de.flex1on.fxcstyles.preset;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import de.flex1on.fxcstyles.FxcStylesClient;
import de.flex1on.fxcstyles.config.FxcConfig;
import de.flex1on.fxcstyles.packs.PackScanner;

/**
 * Presets (gespeichert unter config/fxcstyles/presets/*.json) und Share-Codes ("FXC1:...").
 * Ein Preset/Code enthält: Styles, Kill-Animationen, Totem-Pop, Item-in-Hand, Sounds und Design.
 */
public final class Presets {
	public static final String PREFIX = "FXC1:";

	/** Der eigentliche Inhalt eines Presets. Felder public für Gson. */
	public static final class Data {
		public Map<String, String> selections = new LinkedHashMap<>();
		public Map<String, String> names = new LinkedHashMap<>();
		public List<String> kills = new ArrayList<>();
		public int killRange = 16;
		public String totemShape = "STANDARD";
		public String totemColor = "LIGHT_BLUE";
		public int totemSize = 100;
		public float handScale = 1f;
		public float handX;
		public float handY;
		public float handZ;
		public Map<String, Boolean> muted = new LinkedHashMap<>();
		public String theme = "BLACK_GREY";
		public int customTop = 0x6B1B1D;
		public int customBottom = 0x5C0E22;
		public int opacity = 62;

		public static Data fromConfig(FxcConfig c) {
			Data d = new Data();
			d.selections = new LinkedHashMap<>(c.selections);
			d.names = new LinkedHashMap<>(c.selectionNames);
			d.kills = new ArrayList<>(c.killAnimations);
			d.killRange = c.killRange;
			d.totemShape = c.totemShape;
			d.totemColor = c.totemColor;
			d.totemSize = c.totemSize;
			d.handScale = c.handScale;
			d.handX = c.handX;
			d.handY = c.handY;
			d.handZ = c.handZ;
			d.muted = new LinkedHashMap<>(c.mutedSounds);
			d.theme = c.theme;
			d.customTop = c.customTop;
			d.customBottom = c.customBottom;
			d.opacity = c.opacity;
			return d;
		}

		/** Übernimmt das Preset in die Konfiguration. @return Anzahl Styles, deren Pack lokal fehlt */
		public int applyTo(FxcConfig c) {
			c.selections = new LinkedHashMap<>(selections == null ? Map.of() : selections);
			c.selectionNames = new LinkedHashMap<>(names == null ? Map.of() : names);
			c.killAnimations = new ArrayList<>(kills == null ? List.of() : kills);
			c.killRange = killRange;
			c.totemShape = totemShape;
			c.totemColor = totemColor;
			c.totemSize = totemSize;
			c.handScale = handScale;
			c.handX = handX;
			c.handY = handY;
			c.handZ = handZ;
			c.mutedSounds = new LinkedHashMap<>(muted == null ? Map.of() : muted);
			c.theme = theme;
			c.customTop = customTop;
			c.customBottom = customBottom;
			c.opacity = opacity;
			c.fixNulls();
			c.save();

			int missing = 0;
			PackScanner.Result scan = PackScanner.result();

			for (Map.Entry<String, String> entry : c.selections.entrySet()) {
				if (scan.find(entry.getKey(), entry.getValue()) == null) {
					missing++;
				}
			}

			return missing;
		}
	}

	public record Saved(String name, Path file) {
	}

	private Presets() {
	}

	private static Path dir() {
		return FxcConfig.dir().resolve("presets");
	}

	public static List<Saved> list() {
		List<Saved> result = new ArrayList<>();

		if (!Files.isDirectory(dir())) {
			return result;
		}

		try (Stream<Path> stream = Files.list(dir())) {
			stream.filter(p -> p.getFileName().toString().endsWith(".json"))
					.sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase()))
					.forEach(p -> {
						String file = p.getFileName().toString();
						result.add(new Saved(file.substring(0, file.length() - 5), p));
					});
		} catch (Exception e) {
			FxcStylesClient.LOGGER.warn("[FXC] Presets nicht lesbar", e);
		}

		return result;
	}

	public static boolean save(String name, FxcConfig config) {
		String safe = name.trim().replaceAll("[^A-Za-z0-9 _\\-äöüÄÖÜß]", "").trim();

		if (safe.isEmpty()) {
			return false;
		}

		try {
			Files.createDirectories(dir());
			Files.writeString(dir().resolve(safe + ".json"), FxcConfig.GSON.toJson(Data.fromConfig(config)), StandardCharsets.UTF_8);
			return true;
		} catch (Exception e) {
			FxcStylesClient.LOGGER.error("[FXC] Preset konnte nicht gespeichert werden", e);
			return false;
		}
	}

	public static Data load(Saved saved) {
		try {
			return FxcConfig.GSON.fromJson(Files.readString(saved.file(), StandardCharsets.UTF_8), Data.class);
		} catch (Exception e) {
			FxcStylesClient.LOGGER.warn("[FXC] Preset defekt: {}", saved.file(), e);
			return null;
		}
	}

	public static void delete(Saved saved) {
		try {
			Files.deleteIfExists(saved.file());
		} catch (Exception e) {
			FxcStylesClient.LOGGER.warn("[FXC] Preset konnte nicht gelöscht werden", e);
		}
	}

	// ---------------------------------------------------------------- Share-Code

	public static String encode(FxcConfig config) {
		byte[] json = FxcConfig.GSON.toJson(Data.fromConfig(config)).getBytes(StandardCharsets.UTF_8);
		Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
		deflater.setInput(json);
		deflater.finish();
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		byte[] buffer = new byte[1024];

		while (!deflater.finished()) {
			out.write(buffer, 0, deflater.deflate(buffer));
		}

		deflater.end();
		return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
	}

	/** @return null bei ungültigem Code */
	public static Data decode(String code) {
		if (code == null) {
			return null;
		}

		String trimmed = code.trim();

		if (!trimmed.startsWith(PREFIX)) {
			return null;
		}

		try {
			byte[] compressed = Base64.getUrlDecoder().decode(trimmed.substring(PREFIX.length()));
			Inflater inflater = new Inflater();
			inflater.setInput(compressed);
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buffer = new byte[1024];

			while (!inflater.finished()) {
				int n = inflater.inflate(buffer);

				if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
					break;
				}

				out.write(buffer, 0, n);

				if (out.size() > 1_000_000) {
					return null; // Schutz vor "Zip-Bomben"
				}
			}

			inflater.end();
			String json = out.toString(StandardCharsets.UTF_8);
			JsonObject check = JsonParser.parseString(json).getAsJsonObject();

			if (!check.has("selections")) {
				return null;
			}

			return FxcConfig.GSON.fromJson(json, Data.class);
		} catch (Exception e) {
			return null;
		}
	}
}
