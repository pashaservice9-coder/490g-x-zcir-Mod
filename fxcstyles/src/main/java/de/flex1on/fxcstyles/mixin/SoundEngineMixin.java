package de.flex1on.fxcstyles.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.resources.Identifier;

import de.flex1on.fxcstyles.effects.SoundFilter;

/**
 * Warum ein Mixin: Fabric API hat kein Event, um das Abspielen eines Sounds zu verhindern.
 * Zielmethode wie in Fabric API (fabric-sound-api-v1 SoundEngineMixin, 1.21.11):
 * play(SoundInstance) -> SoundEngine.PlayResult
 */
@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {
	@Inject(
			method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;",
			at = @At("HEAD"),
			cancellable = true
	)
	private void fxcstyles$filterSound(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
		// ANPASSUNGSSTELLE: Falls der Build hier meckert, heißt die Methode in 1.21.11 evtl. getLocation()
		Identifier id = sound.getIdentifier();

		if (id != null && SoundFilter.isMuted(id.getNamespace(), id.getPath())) {
			cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
		}
	}
}
