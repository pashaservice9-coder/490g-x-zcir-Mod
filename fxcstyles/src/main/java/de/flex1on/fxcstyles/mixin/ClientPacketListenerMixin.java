package de.flex1on.fxcstyles.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;

import de.flex1on.fxcstyles.effects.TotemPop;

/**
 * Warum ein Mixin: Der Totem-Pop (Entity-Event 35) erzeugt die Partikel direkt im Paket-Handler,
 * dafür gibt es kein Fabric-Event. Wir ersetzen nur den Partikel-Emitter; Sound und
 * Totem-Einblendung bleiben vanilla.
 *
 * Läuft mit defaultRequire = 0: Passt die Signatur nicht, bleibt einfach der Vanilla-Totem-Pop.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
	@WrapOperation(
			method = "handleEntityEvent",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/particle/ParticleEngine;createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;I)V"
			)
	)
	private void fxcstyles$customTotemPop(ParticleEngine engine, Entity entity, ParticleOptions particle, int lifetime, Operation<Void> original) {
		if (particle == ParticleTypes.TOTEM_OF_UNDYING && TotemPop.isCustom()) {
			TotemPop.spawn(entity);
			return;
		}

		original.call(engine, entity, particle, lifetime);
	}
}
