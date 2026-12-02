package de.flex1on.fxcstyles.ui;

import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import de.flex1on.fxcstyles.FxcStylesClient;
import de.flex1on.fxcstyles.packs.Variant;

/** Lädt die Icon-PNG einer Variante einmalig als GPU-Textur. Nur im Render-Thread benutzen. */
public final class IconCache {
	/** id = Textur, size = Breite eines Frames (quadratisch), texW/texH = Gesamtgröße (bei Animationen ist texH größer). */
	public record Icon(Identifier id, int size, int texW, int texH) {
	}

	private static final Icon FAILED = new Icon(null, 0, 0, 0);
	private static final Map<String, Icon> CACHE = new HashMap<>();
	private static int counter = 0;

	private IconCache() {
	}

	public static Icon get(Variant variant) {
		if (variant == null || variant.iconPath == null) {
			return null;
		}

		String cacheKey = variant.categoryId + "/" + variant.key;
		Icon icon = CACHE.get(cacheKey);

		if (icon == null) {
			icon = load(variant);
			CACHE.put(cacheKey, icon);
		}

		return icon == FAILED ? null : icon;
	}

	private static Icon load(Variant variant) {
		byte[] data = variant.files.get(variant.iconPath);

		if (data == null) {
			return FAILED;
		}

		try {
			NativeImage image = NativeImage.read(new ByteArrayInputStream(data));
			int w = image.getWidth();
			int h = image.getHeight();
			Identifier id = Identifier.fromNamespaceAndPath(FxcStylesClient.MOD_ID, "dynamic/icon_" + (counter++));
			Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "fxcstyles icon " + variant.iconPath, image));
			return new Icon(id, Math.min(w, h), w, h);
		} catch (Exception e) {
			FxcStylesClient.LOGGER.debug("[FXC] Icon nicht ladbar: {}", variant.iconPath, e);
			return FAILED;
		}
	}

	/** Nach einem neuen Scan alle Texturen freigeben. */
	public static void clear() {
		for (Icon icon : CACHE.values()) {
			if (icon.id() != null) {
				Minecraft.getInstance().getTextureManager().release(icon.id());
			}
		}

		CACHE.clear();
	}
}
