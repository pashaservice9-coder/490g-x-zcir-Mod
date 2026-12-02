package de.flex1on.fxcstyles.packs;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Eine Style-Variante einer Kategorie. Identische Inhalte aus mehreren Packs
 * werden über den Schlüssel (Hash) zu einer Variante zusammengefasst.
 */
public final class Variant {
	public record Source(String packName, String fileName, boolean bundled) {
	}

	public final String categoryId;
	public final String key;
	/** Voller Pfad in der Pack-Struktur ("assets/minecraft/...") -> Inhalt. */
	public final Map<String, byte[]> files;
	public final List<Source> sources = new ArrayList<>();
	/** Pfad der PNG, die als Icon/Vorschau genutzt wird (kann null sein). */
	public final String iconPath;

	public Variant(String categoryId, String key, Map<String, byte[]> files, String iconPath) {
		this.categoryId = categoryId;
		this.key = key;
		this.files = new TreeMap<>(files);
		this.iconPath = iconPath;
	}

	/** Anzeigename: mitgeliefertes FXC-Pack bevorzugt, sonst der kürzeste Packname (meist das Original, nicht "Kopie"). */
	public String name() {
		Source best = null;

		for (Source source : sources) {
			if (best == null
					|| (source.bundled() && !best.bundled())
					|| (source.bundled() == best.bundled() && source.packName().length() < best.packName().length())) {
				best = source;
			}
		}

		return best == null ? key : best.packName();
	}

	public boolean isBundled() {
		for (Source source : sources) {
			if (source.bundled()) {
				return true;
			}
		}

		return false;
	}

	/** Anzahl unterschiedlicher Packs (FXC- und externe Kopie desselben Packs zählen doppelt, wie im Original-Menü). */
	public int packCount() {
		return sources.size();
	}

	public int fileCount() {
		return files.size();
	}

	public long totalBytes() {
		long sum = 0;

		for (byte[] data : files.values()) {
			sum += data.length;
		}

		return sum;
	}
}
