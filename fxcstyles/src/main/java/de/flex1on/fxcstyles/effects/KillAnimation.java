package de.flex1on.fxcstyles.effects;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;

/**
 * Die 9 Kill-Animationen. Alles rein clientseitig: Partikel, lokale Sounds und ein
 * nur lokal existierender Blitz. Nichts davon wird an den Server geschickt.
 *
 * Jede Animation läuft {@link #duration} Ticks; {@link #tick} wird pro Tick aufgerufen.
 */
public enum KillAnimation {
	LIGHTNING(2, 0xFFE8F0FF) {
		@Override
		void tick(ClientLevel level, double x, double y, double z, int t, RandomSource r) {
			if (t == 0) {
				LightningBolt bolt = new LightningBolt(EntityType.LIGHTNING_BOLT, level);
				bolt.setPos(x, y, z);
				bolt.setVisualOnly(true);
				bolt.setId(nextClientId());
				level.addEntity(bolt); // Donner spielt der Blitz clientseitig selbst ab
			}

			burst(level, ParticleTypes.ELECTRIC_SPARK, x, y + 1, z, 10, 0.6, r);
		}
	},
	EXPLOSION(6, 0xFFFFB066) {
		@Override
		void tick(ClientLevel level, double x, double y, double z, int t, RandomSource r) {
			if (t == 0) {
				level.addParticle(ParticleTypes.EXPLOSION_EMITTER, x, y + 1, z, 0, 0, 0);
				level.playLocalSound(x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7f, 1.1f, false);
			}

			burst(level, ParticleTypes.SMOKE, x, y + 1, z, 6, 0.8, r);
		}
	},
	HEARTS(20, 0xFFFF5577) {
		@Override
		void tick(ClientLevel level, double x, double y, double z, int t, RandomSource r) {
			double angle = t * 0.6;
			double h = y + 0.2 + t * 0.1;

			for (int i = 0; i < 3; i++) {
				double a = angle + i * (Math.PI * 2 / 3);
				level.addParticle(ParticleTypes.HEART, x + Math.cos(a) * 0.8, h, z + Math.sin(a) * 0.8, 0, 0.05, 0);
			}
		}
	},
	SOULS(24, 0xFF7FE3FF) {
		@Override
		void tick(ClientLevel level, double x, double y, double z, int t, RandomSource r) {
			for (int i = 0; i < 3; i++) {
				level.addParticle(ParticleTypes.SOUL, x + (r.nextDouble() - 0.5), y + 0.3 + r.nextDouble() * 1.5, z + (r.nextDouble() - 0.5), 0, 0.06, 0);
			}

			if (t % 3 == 0) {
				level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.1, z, 0, 0.12, 0);
			}
		}
	},
	FIREWORK(16, 0xFFB98CFF) {
		@Override
		void tick(ClientLevel level, double x, double y, double z, int t, RandomSource r) {
			if (t == 0) {
				level.playLocalSound(x, y, z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.8f, 1.0f, false);
			}

			if (t < 4) {
				sphere(level, ParticleTypes.FIREWORK, x, y + 1.8, z, 40, 0.25, r);
			}
		}
	},
	TOTEM_RAIN(30, 0xFFC6F26B) {
		@Override
		void tick(ClientLevel level, double x, double y, double z, int t, RandomSource r) {
			for (int i = 0; i < 6; i++) {
				level.addParticle(ParticleTypes.TOTEM_OF_UNDYING, x + (r.nextDouble() - 0.5) * 2.5, y + 3.0, z + (r.nextDouble() - 0.5) * 2.5, 0, -0.25, 0);
			}
		}
	},
	FLAME_PILLAR(24, 0xFFFF8A3C) {
		@Override
		void tick(ClientLevel level, double x, double y, double z, int t, RandomSource r) {
			for (int i = 0; i < 6; i++) {
				double a = r.nextDouble() * Math.PI * 2;
				double rad = 0.15 + r.nextDouble() * 0.3;
				level.addParticle(ParticleTypes.FLAME, x + Math.cos(a) * rad, y, z + Math.sin(a) * rad, 0, 0.25 + r.nextDouble() * 0.15, 0);
			}
		}
	},
	SPARKS(10, 0xFFFFE066) {
		@Override
		void tick(ClientLevel level, double x, double y, double z, int t, RandomSource r) {
			sphere(level, ParticleTypes.CRIT, x, y + 1, z, 12, 0.45, r);
			burst(level, ParticleTypes.ELECTRIC_SPARK, x, y + 1, z, 6, 0.5, r);
		}
	},
	ENDER(30, 0xFFC46BFF) {
		@Override
		void tick(ClientLevel level, double x, double y, double z, int t, RandomSource r) {
			double a = t * 0.5;
			double h = y + t * 0.07;

			for (int i = 0; i < 2; i++) {
				double b = a + i * Math.PI;
				level.addParticle(ParticleTypes.REVERSE_PORTAL, x + Math.cos(b) * 0.7, h, z + Math.sin(b) * 0.7, 0, 0, 0);
			}

			burst(level, ParticleTypes.PORTAL, x, y + 1, z, 4, 0.6, r);
		}
	};

	public final int duration;
	/** Farbe für die Live-Vorschau im Menü (ARGB). */
	public final int previewColor;

	KillAnimation(int duration, int previewColor) {
		this.duration = duration;
		this.previewColor = previewColor;
	}

	abstract void tick(ClientLevel level, double x, double y, double z, int t, RandomSource r);

	public static KillAnimation byName(String name) {
		for (KillAnimation animation : values()) {
			if (animation.name().equals(name)) {
				return animation;
			}
		}

		return null;
	}

	private static int clientIds = -1_000_000;

	/** Negative IDs kollidieren nie mit vom Server vergebenen Entity-IDs. */
	private static int nextClientId() {
		return clientIds--;
	}

	static void burst(ClientLevel level, ParticleOptions particle, double x, double y, double z, int count, double speed, RandomSource r) {
		for (int i = 0; i < count; i++) {
			level.addParticle(particle, x, y, z, (r.nextDouble() - 0.5) * speed, (r.nextDouble() - 0.5) * speed, (r.nextDouble() - 0.5) * speed);
		}
	}

	static void sphere(ClientLevel level, ParticleOptions particle, double x, double y, double z, int count, double speed, RandomSource r) {
		for (int i = 0; i < count; i++) {
			double theta = r.nextDouble() * Math.PI * 2;
			double phi = Math.acos(2 * r.nextDouble() - 1);
			double vx = Math.sin(phi) * Math.cos(theta) * speed;
			double vy = Math.cos(phi) * speed;
			double vz = Math.sin(phi) * Math.sin(theta) * speed;
			level.addParticle(particle, x, y, z, vx, vy, vz);
		}
	}
}
