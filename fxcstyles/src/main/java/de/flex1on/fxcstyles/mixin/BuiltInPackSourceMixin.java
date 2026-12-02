package de.flex1on.fxcstyles.mixin;

import java.util.Optional;
import java.util.function.Consumer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.BuiltInPackSource;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;

import de.flex1on.fxcstyles.packs.GeneratedPack;

/**
 * Warum ein Mixin: Fabric API bietet nur Packs aus der Mod-Jar an (statischer Inhalt).
 * Unser Pack wird zur Laufzeit erzeugt und liegt im config-Ordner. Gleicher Einhängepunkt wie
 * Fabric API selbst (BuiltInPackSourceMixin in fabric-resource-loader-v1).
 *
 * required = true + Position.TOP + fixedPosition = immer aktiv und immer ganz oben.
 */
@Mixin(BuiltInPackSource.class)
public abstract class BuiltInPackSourceMixin {
	@Inject(method = "loadPacks", at = @At("RETURN"))
	private void fxcstyles$addGeneratedPack(Consumer<Pack> consumer, CallbackInfo ci) {
		if (!((Object) this instanceof ClientPackSource)) {
			return;
		}

		GeneratedPack.ensureExists();

		PackLocationInfo info = new PackLocationInfo(
				GeneratedPack.PACK_ID,
				Component.literal("490g x zcir"),
				PackSource.BUILT_IN,
				Optional.empty()
		);

		Pack pack = Pack.readMetaAndCreate(
				info,
				new PathPackResources.PathResourcesSupplier(GeneratedPack.dir()),
				PackType.CLIENT_RESOURCES,
				new PackSelectionConfig(true, Pack.Position.TOP, true)
		);

		if (pack != null) {
			consumer.accept(pack);
		}
	}
}
