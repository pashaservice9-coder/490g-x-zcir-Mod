package de.flex1on.fxcstyles;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;

import de.flex1on.fxcstyles.config.FxcConfig;
import de.flex1on.fxcstyles.effects.Effects;
import de.flex1on.fxcstyles.packs.GeneratedPack;
import de.flex1on.fxcstyles.packs.PackScanner;
import de.flex1on.fxcstyles.ui.StylesScreen;

public final class FxcStylesClient implements ClientModInitializer {
	public static final String MOD_ID = "fxcstyles";
	public static final Logger LOGGER = LoggerFactory.getLogger("FXC-Styles");

	private static KeyMapping openKey;

	@Override
	public void onInitializeClient() {
		FxcConfig.get();
		GeneratedPack.ensureExists();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
		openKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.fxcstyles.open",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_O,
				category
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openKey.consumeClick()) {
				if (client.screen == null) {
					client.setScreen(new StylesScreen());
				}
			}

			Effects.tick(client);
		});

		// Feuert auch clientseitig, wenn der eigene Spieler angreift. Wir merken uns nur das Ziel.
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
			if (level.isClientSide()) {
				Effects.onAttack(entity);
			}

			return InteractionResult.PASS;
		});

		// Erster Scan im Hintergrund, damit das Menü beim Öffnen schon Daten hat
		PackScanner.scanAsync(null);
		LOGGER.info("[FXC] 490g x zcir geladen – Menü mit Taste O");
	}
}
