package de.flex1on.fxcstyles.packs;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

import de.flex1on.fxcstyles.FxcStylesClient;
import de.flex1on.fxcstyles.config.FxcConfig;

/**
 * Durchsucht mitgelieferte (FXC) und externe Packs und baut daraus die Varianten pro Kategorie.
 * Läuft in einem eigenen Thread; das Ergebnis wird atomar ersetzt.
 */
public final class PackScanner {
	private static final String MC = "assets/minecraft/";
	/** Findet Strings in JSON, die wie Ressourcen-Referenzen aussehen ("minecraft:item/x", "block/y", "custom:z"). */
	private static final Pattern REF = Pattern.compile("\"(?:([a-z0-9_.-]+):)?([a-z0-9_./-]+)\"");
	private static final long MAX_FILE_BYTES = 8L * 1024 * 1024;

	/** Unveränderliches Scan-Ergebnis. */
	public record Result(Map<String, List<Variant>> byCategory, int bundledPacks, int externalPacks, int variantCount) {
		public static final Result EMPTY = new Result(Map.of(), 0, 0, 0);

		public List<Variant> variants(String categoryId) {
			return byCategory.getOrDefault(categoryId, List.of());
		}

		public Variant find(String categoryId, String key) {
			for (Variant variant : variants(categoryId)) {
				if (variant.key.equals(key)) {
					return variant;
				}
			}

			return null;
		}
	}

	private static volatile Result result = Result.EMPTY;
	private static volatile boolean scanning = false;
	private static volatile Runnable onFinish = null;

	private PackScanner() {
	}

	public static Result result() {
		return result;
	}

	public static boolean isScanning() {
		return scanning;
	}

	/** Startet einen Scan im Hintergrund. callback läuft im Scan-Thread (nur Flags setzen!). */
	public static synchronized void scanAsync(Runnable callback) {
		if (scanning) {
			return;
		}

		scanning = true;
		onFinish = callback;
		Thread thread = new Thread(() -> {
			try {
				result = scan();
			} catch (Throwable t) {
				FxcStylesClient.LOGGER.error("[FXC] Scan fehlgeschlagen", t);
			} finally {
				scanning = false;
				Runnable cb = onFinish;

				if (cb != null) {
					cb.run();
				}
			}
		}, "FXC-Styles-Scanner");
		thread.setDaemon(true);
		thread.start();
	}

	// ------------------------------------------------------------------------------------------

	private static Result scan() {
		long start = System.currentTimeMillis();
		List<Category> categories = Categories.all();
		Map<String, LinkedHashMap<String, Variant>> found = new LinkedHashMap<>();

		for (Category category : categories) {
			found.put(category.id, new LinkedHashMap<>());
		}

		int bundled = 0;
		int external = 0;

		for (Path zip : bundledPacks()) {
			if (scanPack(zip, true, categories, found)) {
				bundled++;
			}
		}

		Path resourcePacks = FabricLoader.getInstance().getGameDir().resolve("resourcepacks");

		if (Files.isDirectory(resourcePacks)) {
			List<Path> entries = new ArrayList<>();

			try (Stream<Path> stream = Files.list(resourcePacks)) {
				stream.forEach(entries::add);
			} catch (IOException e) {
				FxcStylesClient.LOGGER.warn("[FXC] resourcepacks-Ordner nicht lesbar", e);
			}

			entries.sort(Comparator.comparing(p -> p.getFileName().toString().toLowerCase()));

			for (Path entry : entries) {
				String name = entry.getFileName().toString().toLowerCase();
				boolean isZip = Files.isRegularFile(entry) && name.endsWith(".zip");
				boolean isDir = Files.isDirectory(entry) && Files.exists(entry.resolve("pack.mcmeta"));

				if ((isZip || isDir) && scanPack(entry, false, categories, found)) {
					external++;
				}
			}
		}

		Map<String, List<Variant>> byCategory = new LinkedHashMap<>();
		int count = 0;

		for (Map.Entry<String, LinkedHashMap<String, Variant>> entry : found.entrySet()) {
			List<Variant> list = new ArrayList<>(entry.getValue().values());
			// FXC zuerst, dann alphabetisch
			list.sort(Comparator.comparing((Variant v) -> !v.isBundled()).thenComparing(v -> v.name().toLowerCase()));
			byCategory.put(entry.getKey(), Collections.unmodifiableList(list));
			count += list.size();
		}

		FxcStylesClient.LOGGER.info("[FXC] Scan fertig: {} FXC, {} extern, {} Varianten in {} ms", bundled, external, count, System.currentTimeMillis() - start);
		return new Result(Collections.unmodifiableMap(byCategory), bundled, external, count);
	}

	/** Kopiert die in der Jar liegenden FXC-Packs einmalig in den Cache, damit ZipFile sie lesen kann. */
	private static List<Path> bundledPacks() {
		List<Path> result = new ArrayList<>();
		ModContainer container = FabricLoader.getInstance().getModContainer(FxcStylesClient.MOD_ID).orElse(null);

		if (container == null) {
			return result;
		}

		Path cache = FxcConfig.dir().resolve("cache").resolve("bundled");

		for (Path root : container.getRootPaths()) {
			Path dir = root.resolve("assets/fxcstyles/bundled_packs");

			if (!Files.isDirectory(dir)) {
				continue;
			}

			try (Stream<Path> stream = Files.list(dir)) {
				for (Path zip : stream.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".zip")).toList()) {
					Files.createDirectories(cache);
					Path target = cache.resolve(zip.getFileName().toString());

					if (!Files.exists(target) || Files.size(target) != Files.size(zip)) {
						Files.copy(zip, target, StandardCopyOption.REPLACE_EXISTING);
					}

					result.add(target);
				}
			} catch (IOException e) {
				FxcStylesClient.LOGGER.warn("[FXC] Mitgelieferte Packs nicht lesbar", e);
			}
		}

		result.sort(Comparator.comparing(p -> p.getFileName().toString().toLowerCase()));
		return result;
	}

	private static boolean scanPack(Path path, boolean bundled, List<Category> categories, Map<String, LinkedHashMap<String, Variant>> found) {
		String fileName = path.getFileName().toString();
		String packName = cleanName(fileName);

		try (PackReader reader = PackReader.open(path)) {
			Set<String> names = reader.names();
			// Kategorie -> passende Dateien
			Map<String, List<String>> matched = new LinkedHashMap<>();

			for (String name : names) {
				if (!name.startsWith(MC)) {
					continue;
				}

				String rel = name.substring(MC.length());

				for (Category category : categories) {
					if (category.matches(rel)) {
						matched.computeIfAbsent(category.id, k -> new ArrayList<>()).add(name);
						break; // jede Datei gehört genau einer Kategorie
					}
				}
			}

			for (Map.Entry<String, List<String>> entry : matched.entrySet()) {
				Category category = Categories.byId(entry.getKey());
				Map<String, byte[]> files = collectWithDependencies(reader, names, entry.getValue(), category, categories);

				if (files.isEmpty()) {
					continue;
				}

				String key = hash(files);
				LinkedHashMap<String, Variant> variants = found.get(entry.getKey());
				Variant variant = variants.get(key);

				if (variant == null) {
					variant = new Variant(entry.getKey(), key, files, pickIcon(category, files));
					variants.put(key, variant);
				}

				variant.sources.add(new Variant.Source(packName, fileName, bundled));
			}

			return true;
		} catch (Exception e) {
			FxcStylesClient.LOGGER.warn("[FXC] Pack übersprungen (defekt?): {}", fileName, e);
			return false;
		}
	}

	/** Lädt die Dateien und folgt Referenzen in Modellen/Item-Definitionen (eigene Texturen, Eltern-Modelle). */
	private static Map<String, byte[]> collectWithDependencies(PackReader reader, Set<String> names, List<String> start, Category own, List<Category> categories) throws IOException {
		Map<String, byte[]> files = new TreeMap<>();
		Deque<String> queue = new ArrayDeque<>(start);
		Set<String> seen = new HashSet<>(start);

		while (!queue.isEmpty()) {
			String name = queue.poll();
			byte[] data = reader.read(name);

			if (data == null || data.length > MAX_FILE_BYTES) {
				continue;
			}

			files.put(name, data);

			if (name.endsWith(".png")) {
				addIfPresent(name + ".mcmeta", names, seen, queue, own, categories);
			}

			if (!name.endsWith(".json")) {
				continue;
			}

			Matcher matcher = REF.matcher(new String(data, StandardCharsets.UTF_8));

			while (matcher.find()) {
				String namespace = matcher.group(1) == null ? "minecraft" : matcher.group(1);
				String path = matcher.group(2);

				if (path.isEmpty() || path.endsWith("/")) {
					continue;
				}

				String base = "assets/" + namespace + "/";
				addIfPresent(base + "models/" + path + ".json", names, seen, queue, own, categories);
				addIfPresent(base + "textures/" + path + ".png", names, seen, queue, own, categories);
			}
		}

		return files;
	}

	/** Gemeinsame Vanilla-Vorlagen, die viele Items betreffen – nie in eine Variante übernehmen. */
	private static final Pattern SHARED = Pattern.compile(
			"models/(item/(generated|handheld|handheld_rod|handheld_mace|template_.*)|block/(block|cube.*|thin_block|orientable.*|template_.*)|builtin/.*)\\.json");

	private static void addIfPresent(String name, Set<String> names, Set<String> seen, Deque<String> queue, Category own, List<Category> categories) {
		if (!names.contains(name) || !seen.add(name)) {
			return;
		}

		if (name.startsWith(MC)) {
			String rel = name.substring(MC.length());

			if (SHARED.matcher(rel).matches()) {
				return;
			}

			// Dateien, die eindeutig zu einer anderen Kategorie gehören, nicht mitziehen
			for (Category category : categories) {
				if (category != own && category.matches(rel)) {
					return;
				}
			}
		}

		queue.add(name);
	}

	private static String pickIcon(Category category, Map<String, byte[]> files) {
		List<String> preferred = new ArrayList<>();

		for (String item : category.items) {
			preferred.add(MC + "textures/item/" + item + ".png");
		}

		preferred.add(MC + "textures/item/" + category.icon + ".png");

		for (String block : category.blocks) {
			preferred.add(MC + "textures/block/" + block + ".png");
			preferred.add(MC + "textures/block/" + block + "_top.png");
			preferred.add(MC + "textures/block/" + block + "_side0.png");
		}

		for (String path : preferred) {
			if (files.containsKey(path)) {
				return path;
			}
		}

		for (String path : files.keySet()) {
			if (path.endsWith(".png")) {
				return path;
			}
		}

		return null;
	}

	private static String hash(Map<String, byte[]> files) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-1");

			for (Map.Entry<String, byte[]> entry : files.entrySet()) {
				digest.update(entry.getKey().getBytes(StandardCharsets.UTF_8));
				digest.update((byte) 0);
				digest.update(entry.getValue());
			}

			StringBuilder sb = new StringBuilder();

			for (byte b : digest.digest()) {
				sb.append(String.format("%02x", b));
			}

			return sb.substring(0, 16);
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}

	/** "§5C1ni purple 1.zip" -> "C1ni purple 1" */
	public static String cleanName(String fileName) {
		String name = fileName.replaceAll("(?i)§[0-9a-fk-or]", "");

		if (name.toLowerCase().endsWith(".zip")) {
			name = name.substring(0, name.length() - 4);
		}

		name = name.replace('_', ' ').trim();
		return name.isEmpty() ? fileName : name;
	}

	// ------------------------------------------------------------------------------------------

	/** Einheitlicher Lesezugriff auf Zip- und Ordner-Packs. */
	private interface PackReader extends Closeable {
		Set<String> names();

		byte[] read(String name) throws IOException;

		static PackReader open(Path path) throws IOException {
			return Files.isDirectory(path) ? new DirReader(path) : new ZipReader(path);
		}
	}

	private static final class ZipReader implements PackReader {
		private final ZipFile zip;
		private final Map<String, ZipEntry> entries = new HashMap<>();

		ZipReader(Path path) throws IOException {
			this.zip = new ZipFile(path.toFile());
			zip.stream().filter(e -> !e.isDirectory()).forEach(e -> entries.putIfAbsent(e.getName().replace('\\', '/'), e));
		}

		@Override
		public Set<String> names() {
			return entries.keySet();
		}

		@Override
		public byte[] read(String name) throws IOException {
			ZipEntry entry = entries.get(name);

			if (entry == null) {
				return null;
			}

			try (InputStream in = zip.getInputStream(entry)) {
				return in.readAllBytes();
			}
		}

		@Override
		public void close() throws IOException {
			zip.close();
		}
	}

	private static final class DirReader implements PackReader {
		private final Path root;
		private final Set<String> names = new HashSet<>();

		DirReader(Path root) throws IOException {
			this.root = root;

			try (Stream<Path> stream = Files.walk(root.resolve("assets"))) {
				stream.filter(Files::isRegularFile).forEach(p -> names.add(root.relativize(p).toString().replace('\\', '/')));
			} catch (java.nio.file.NoSuchFileException ignored) {
				// Pack ohne assets-Ordner
			}
		}

		@Override
		public Set<String> names() {
			return names;
		}

		@Override
		public byte[] read(String name) throws IOException {
			return names.contains(name) ? Files.readAllBytes(root.resolve(name)) : null;
		}

		@Override
		public void close() {
		}
	}
}
