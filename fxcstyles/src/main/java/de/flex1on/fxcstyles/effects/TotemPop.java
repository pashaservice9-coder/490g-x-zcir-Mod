package de.flex1on.fxcstyles.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import de.flex1on.fxcstyles.config.FxcConfig;
import de.flex1on.fxcstyles.util.Colors;

/** Eigene Totem-Pop-Partikel: Form, Farbe und Größe aus dem Extras-Tab. */
public final class TotemPop {
	public static final String[] SHAPES = {"STANDARD", "HEARTS", "STARS", "RINGS", "SPIRAL"};
	public static final String[] COLORS = {"LIGHT_BLUE", "RED", "PURPLE", "PINK", "GOLD", "GREEN", "WHITE", "RAINBOW"};

	private TotemPop() {
	}

	/** RGB ohne Alpha. RAINBOW liefert einen Platzhalter, echte Farbe pro Partikel. */
	public static int rgb(String color) {
		return switch (color) {
			case "RED" -> 0xFF3B3B;
			case "PURPLE" -> 0xA64DFF;
			case "PINK" -> 0xFF6EC7;
			case "GOLD" -> 0xFFC531;
			case "GREEN" -> 0x5CFF6B;
			case "WHITE" -> 0xFFFFFF;
			case "RAINBOW" -> 0xFF8800;
			default -> 0x6FD3FF;
		};
	}

	public static boolean isCustom() {
		return !"STANDARD".equals(FxcConfig.get().totemShape);
	}

	/** Wird vom Mixin statt der Vanilla-Partikel aufgerufen, wenn eine eigene Form gewählt ist. */
	public static void spawn(Entity entity) {
		ClientLevel level = Minecraft.getInstance().level;

		if (level == null) {
			return;
		}

		FxcConfig config = FxcConfig.get();
		float size = config.totemSize / 100f;
		boolean rainbow = "RAINBOW".equals(config.totemColor);
		int baseColor = rgb(config.totemColor);
		float dustScale = Math.min(4.0f, 1.2f * size);

		Vec3 center = entity.position().add(0, entity.getBbHeight() * 0.6, 0);
		// Formen in der Ebene quer zur Blickrichtung zeichnen, damit man sie immer sieht
		float yaw = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getYRot() : 0f;
		double rad = Math.toRadians(yaw);
		double rightX = Math.cos(rad);
		double rightZ = Math.sin(rad);

		switch (config.totemShape) {
			case "HEARTS" -> {
				int n = 60;

				for (int i = 0; i < n; i++) {
					double t = i / (double) n * Math.PI * 2;
					double hx = 16 * Math.pow(Math.sin(t), 3) / 17.0;
					double hy = (13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t)) / 17.0;
					dot(level, center.add(rightX * hx * size, hy * size, rightZ * hx * size), rainbow, baseColor, i, n, dustScale, 0, 0.02, 0);
				}
			}
			case "STARS" -> {
				int points = 5;
				int perEdge = 10;
				double[][] corners = new double[points * 2][2];

				for (int i = 0; i < points * 2; i++) {
					double a = Math.PI / 2 + i * Math.PI / points;
					double r = (i % 2 == 0 ? 1.0 : 0.42) * size;
					corners[i][0] = Math.cos(a) * r;
					corners[i][1] = Math.sin(a) * r;
				}

				int total = corners.length * perEdge;
				int index = 0;

				for (int i = 0; i < corners.length; i++) {
					double[] a = corners[i];
					double[] b = corners[(i + 1) % corners.length];

					for (int s = 0; s < perEdge; s++) {
						double f = s / (double) perEdge;
						double sx = a[0] + (b[0] - a[0]) * f;
						double sy = a[1] + (b[1] - a[1]) * f;
						dot(level, center.add(rightX * sx, sy, rightZ * sx), rainbow, baseColor, index++, total, dustScale, 0, 0.02, 0);
					}
				}
			}
			case "RINGS" -> {
				int n = 40;

				for (int ring = 0; ring < 3; ring++) {
					double h = (ring - 1) * 0.5 * size;

					for (int i = 0; i < n; i++) {
						double a = i / (double) n * Math.PI * 2;
						double vx = Math.cos(a) * 0.12 * size;
						double vz = Math.sin(a) * 0.12 * size;
						dot(level, center.add(Math.cos(a) * 0.3, h, Math.sin(a) * 0.3), rainbow, baseColor, i, n, dustScale, vx, 0, vz);
					}
				}
			}
			case "SPIRAL" -> {
				int n = 70;

				for (int i = 0; i < n; i++) {
					double f = i / (double) n;
					double a = f * Math.PI * 6;
					double r = 0.7 * size;
					dot(level, center.add(Math.cos(a) * r, (f - 0.5) * 2.2 * size, Math.sin(a) * r), rainbow, baseColor, i, n, dustScale, 0, 0.03, 0);
				}
			}
			default -> {
				// STANDARD wird im Mixin mit den Vanilla-Partikeln behandelt
			}
		}
	}

	private static void dot(ClientLevel level, Vec3 pos, boolean rainbow, int base, int i, int n, float scale, double vx, double vy, double vz) {
		int color = rainbow ? Colors.hsv(i / (float) n, 0.85f, 1.0f) : base;
		level.addParticle(new DustParticleOptions(color, scale), pos.x, pos.y, pos.z, vx, vy, vz);
	}
}
