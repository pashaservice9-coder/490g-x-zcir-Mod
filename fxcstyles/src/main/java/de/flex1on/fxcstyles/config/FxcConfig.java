package de.flex1on.fxcstyles.config;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

import de.flex1on.fxcstyles.FxcStylesClient;

/**
 * Gesamte Konfiguration der Mod. Wird als JSON unter config/fxcstyles.json gespeichert.
 * Alle Felder sind public, damit Gson sie ohne Getter/Setter lesen kann.
 */
public final class FxcConfig {
	public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	// --- Allgemein ---
	public String language = "de";

	// --- Styles: Kategorie-ID -> Varianten-Schlüssel (Hash) ---
	public Map<String, String> selections = new LinkedHashMap<>();
	/** Kategorie-ID -> Anzeigename der gewählten Variante (für Presets/Anzeige, falls Pack fehlt). */
	public Map<String, String> selectionNames = new LinkedHashMap<>();
	/** Stand, der zuletzt per "Übernehmen" ins virtuelle Pack geschrieben wurde. */
	public Map<String, String> appliedSelections = new LinkedHashMap<>();

	// --- Kills ---
	public List<String> killAnimations = new ArrayList<>(List.of("LIGHTNING"));
	public int killRange = 16; // 0 = unbegrenzt

	// --- Totem-Pop ---
	public String totemShape = "STANDARD";
	public String totemColor = "LIGHT_BLUE";
	public int totemSize = 100; // Prozent

	// --- Item in der Hand ---
	public float handScale = 1.0f;
	public float handX = 0.0f;
	public float handY = 0.0f;
	public float handZ = 0.0f;

	// --- Sounds: Gruppen-ID -> stumm? ---
	public Map<String, Boolean> mutedSounds = new LinkedHashMap<>();

	// --- Design ---
	public String theme = "BLACK_GREY";
	public int customTop = 0x6B1B1D;
	public int customBottom = 0x5C0E22;
	public int opacity = 62; // Prozent

	private static FxcConfig instance;

	public static FxcConfig get() {
		if (instance == null) {
			instance = load();
		}

		return instance;
	}

	public static void set(FxcConfig config) {
		instance = config;
	}

	public static Path dir() {
		return FabricLoader.getInstance().getConfigDir().resolve("fxcstyles");
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("fxcstyles.json");
	}

	private static FxcConfig load() {
		Path file = file();

		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				FxcConfig config = GSON.fromJson(reader, FxcConfig.class);

				if (config != null) {
					config.fixNulls();
					return config;
				}
			} catch (Exception e) {
				FxcStylesClient.LOGGER.warn("[FXC] Konfiguration konnte nicht gelesen werden, nutze Standardwerte", e);
			}
		}

		return new FxcConfig();
	}

	/** Gson setzt fehlende Felder in alten Dateien auf null – hier reparieren. */
	public void fixNulls() {
		if (language == null) language = "de";
		if (selections == null) selections = new LinkedHashMap<>();
		if (selectionNames == null) selectionNames = new LinkedHashMap<>();
		if (appliedSelections == null) appliedSelections = new LinkedHashMap<>();
		if (killAnimations == null) killAnimations = new ArrayList<>();
		if (totemShape == null) totemShape = "STANDARD";
		if (totemColor == null) totemColor = "LIGHT_BLUE";
		if (mutedSounds == null) mutedSounds = new LinkedHashMap<>();
		if (theme == null) theme = "BLACK_GREY";
		totemSize = Math.max(25, Math.min(200, totemSize));
		opacity = Math.max(10, Math.min(100, opacity));
	}

	public void save() {
		try {
			Files.createDirectories(file().getParent());

			try (Writer writer = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
				GSON.toJson(this, writer);
			}
		} catch (Exception e) {
			FxcStylesClient.LOGGER.error("[FXC] Konfiguration konnte nicht gespeichert werden", e);
		}
	}

	public boolean isMuted(String group) {
		return mutedSounds.getOrDefault(group, false);
	}

	public boolean hasUnappliedChanges() {
		return !selections.equals(appliedSelections);
	}
}
