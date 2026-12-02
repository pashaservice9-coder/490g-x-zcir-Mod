package de.flex1on.fxcstyles.packs;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import de.flex1on.fxcstyles.FxcStylesClient;

/** Lädt die Kategorien aus assets/fxcstyles/categories.json (in der Jar). */
public final class Categories {
	private static List<Category> all;

	private Categories() {
	}

	public static List<Category> all() {
		if (all == null) {
			all = load();
		}

		return all;
	}

	public static Category byId(String id) {
		for (Category category : all()) {
			if (category.id.equals(id)) {
				return category;
			}
		}

		return null;
	}

	private static List<Category> load() {
		List<Category> result = new ArrayList<>();

		try (InputStream in = Categories.class.getResourceAsStream("/assets/fxcstyles/categories.json")) {
			if (in == null) {
				throw new IllegalStateException("categories.json fehlt in der Jar");
			}

			JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();

			for (JsonElement element : root.getAsJsonArray("categories")) {
				JsonObject o = element.getAsJsonObject();
				result.add(new Category(
						o.get("id").getAsString(),
						o.get("de").getAsString(),
						o.get("en").getAsString(),
						o.get("icon").getAsString(),
						o.get("group").getAsString(),
						strings(o.getAsJsonArray("items")),
						strings(o.getAsJsonArray("blocks")),
						strings(o.getAsJsonArray("extra"))
				));
			}
		} catch (Exception e) {
			FxcStylesClient.LOGGER.error("[FXC] categories.json konnte nicht geladen werden", e);
		}

		return Collections.unmodifiableList(result);
	}

	private static List<String> strings(JsonArray array) {
		List<String> list = new ArrayList<>();

		if (array != null) {
			for (JsonElement element : array) {
				list.add(element.getAsString());
			}
		}

		return list;
	}
}
