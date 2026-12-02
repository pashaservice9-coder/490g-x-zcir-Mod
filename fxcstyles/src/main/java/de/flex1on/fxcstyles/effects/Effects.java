package de.flex1on.fxcstyles.effects;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import de.flex1on.fxcstyles.config.FxcConfig;

/**
 * Kill-Erkennung und Ablauf der Animationen.
 *
 * Kill-Erkennung (rein clientseitig, ohne Server-Pakete):
 * 1. AttackEntityCallback merkt sich, wen der eigene Spieler getroffen hat (+ Zeitpunkt).
 * 2. Jeden Tick wird geprüft, ob ein solches Ziel innerhalb von 3 s gestorben ist.
 * Hinweis: Manche Server verstecken die Lebenspunkte anderer Spieler. Dann greift nur
 * deathTime (Todes-Animation), was bei fast allen Servern funktioniert.
 */
public final class Effects {
	private static final int HIT_WINDOW_TICKS = 60;

	private record Running(KillAnimation animation, double x, double y, double z, int[] tick) {
	}

	private static final List<Running> RUNNING = new ArrayList<>();
	/** Entity-ID -> Tick des letzten eigenen Treffers. */
	private static final Map<Integer, Long> RECENT_HITS = new HashMap<>();
	private static long clientTicks = 0;

	private Effects() {
	}

	public static void onAttack(Entity target) {
		if (target instanceof LivingEntity) {
			RECENT_HITS.put(target.getId(), clientTicks);
		}
	}

	public static void tick(Minecraft client) {
		clientTicks++;
		ClientLevel level = client.level;

		if (level == null || client.player == null) {
			RUNNING.clear();
			RECENT_HITS.clear();
			return;
		}

		checkKills(level, client.player);

		Iterator<Running> it = RUNNING.iterator();

		while (it.hasNext()) {
			Running running = it.next();
			int t = running.tick()[0]++;

			if (t >= running.animation().duration) {
				it.remove();
				continue;
			}

			running.animation().tick(level, running.x(), running.y(), running.z(), t, level.getRandom());
		}
	}

	private static void checkKills(ClientLevel level, LocalPlayer player) {
		if (RECENT_HITS.isEmpty()) {
			return;
		}

		FxcConfig config = FxcConfig.get();
		Iterator<Map.Entry<Integer, Long>> it = RECENT_HITS.entrySet().iterator();

		while (it.hasNext()) {
			Map.Entry<Integer, Long> entry = it.next();

			if (clientTicks - entry.getValue() > HIT_WINDOW_TICKS) {
				it.remove();
				continue;
			}

			Entity entity = level.getEntity(entry.getKey());

			if (!(entity instanceof LivingEntity living)) {
				continue;
			}

			if (living.isDeadOrDying() || living.deathTime > 0) {
				it.remove();

				if (config.killRange <= 0 || living.distanceTo(player) <= config.killRange) {
					play(living.position());
				}
			}
		}
	}

	/** Spielt die aktiven Kill-Animationen (max. 2) an der Position ab. */
	public static void play(Vec3 pos) {
		for (String name : FxcConfig.get().killAnimations) {
			KillAnimation animation = KillAnimation.byName(name);

			if (animation != null) {
				RUNNING.add(new Running(animation, pos.x, pos.y, pos.z, new int[] {0}));
			}
		}
	}

	/** "Im Spiel testen": zwei Blöcke vor dem Spieler. */
	public static void playTest() {
		LocalPlayer player = Minecraft.getInstance().player;

		if (player != null) {
			Vec3 look = player.getLookAngle();
			play(player.position().add(look.x * 2.5, 0, look.z * 2.5));
		}
	}
}
