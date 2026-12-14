package com.auramod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** All settings, saved to config/auramod.json. */
public class Config {
	public static Config I = new Config();

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("auramod.json");
	}

	public List<Aura> auras = new ArrayList<>();
	public Companion companion = new Companion();
	public boolean hideInFirstPerson = false;
	public int accent = 0xFFFFA64D;

	// ---------- enums ----------

	public enum AuraType {
		RING("Ring"), HALO("Halo"), HELIX("Double helix"), ORBIT("Orbiting orbs"), SPHERE("Sphere"),
		WINGS("Wings"), TORNADO("Tornado"), RAIN("Rain"), FEET_RINGS("Ground pulse");
		public final String label;
		AuraType(String label) { this.label = label; }
	}

	public enum ParticleKind {
		DUST("Dust (colored)", null),
		END_ROD("End rod", () -> ParticleTypes.END_ROD),
		FLAME("Flame", () -> ParticleTypes.FLAME),
		SOUL_FLAME("Soul flame", () -> ParticleTypes.SOUL_FIRE_FLAME),
		HEART("Heart", () -> ParticleTypes.HEART),
		ENCHANT("Enchant glyphs", () -> ParticleTypes.ENCHANT),
		HAPPY("Happy villager", () -> ParticleTypes.HAPPY_VILLAGER),
		SPARK("Electric spark", () -> ParticleTypes.ELECTRIC_SPARK),
		SNOW("Snowflake", () -> ParticleTypes.SNOWFLAKE),
		WITCH("Witch", () -> ParticleTypes.WITCH),
		CLOUD("Cloud", () -> ParticleTypes.CLOUD),
		GLOW("Glow", () -> ParticleTypes.GLOW),
		FIREWORK("Firework", () -> ParticleTypes.FIREWORK),
		TOTEM("Totem", () -> ParticleTypes.TOTEM_OF_UNDYING),
		CRIT("Crit", () -> ParticleTypes.CRIT),
		PORTAL("Portal", () -> ParticleTypes.PORTAL);

		public final String label;
		private final Supplier<ParticleEffect> effect;
		ParticleKind(String label, Supplier<ParticleEffect> effect) {
			this.label = label;
			this.effect = effect;
		}
		public ParticleEffect effect() { return effect == null ? null : effect.get(); }
	}

	public enum FollowMode {
		BESIDE("Beside me"), ORBIT("Orbit me"), ABOVE("Above my head");
		public final String label;
		FollowMode(String label) { this.label = label; }
	}

	public enum Facing {
		WITH_ME("Same way as me"), TOWARD_ME("Looks at me"), SPIN("Spinning");
		public final String label;
		Facing(String label) { this.label = label; }
	}

	public enum PoseKind {
		STANDING("Standing"), CROUCHING("Crouching"), SWIMMING("Swimming / flying");
		public final String label;
		PoseKind(String label) { this.label = label; }
	}

	// ---------- data ----------

	public static class Aura {
		public String name = "Aura";
		public boolean enabled = true;
		public AuraType type = AuraType.RING;
		public ParticleKind particle = ParticleKind.DUST;
		public boolean rainbow = false;
		public float hue = 0.55f;
		public float radius = 0.8f;
		/** Height as a multiple of your body height (0.5 = waist, 1 = head). */
		public float height = 0.5f;
		public int count = 8;
		public float speed = 1.0f;
		public float size = 1.0f;

		public Aura() {}
		public Aura(String name, AuraType type, ParticleKind particle, boolean rainbow, float hue) {
			this.name = name;
			this.type = type;
			this.particle = particle;
			this.rainbow = rainbow;
			this.hue = hue;
		}
		public Aura copy() {
			Aura a = GSON.fromJson(GSON.toJson(this), Aura.class);
			a.name = name + " 2";
			return a;
		}
	}

	public static class Companion {
		public boolean enabled = false;
		public String username = "Notch";
		public float scale = 1.0f;
		public FollowMode mode = FollowMode.BESIDE;
		public float sideOffset = 1.2f;
		public float forwardOffset = 0.0f;
		public float heightOffset = 0.0f;
		public float orbitDistance = 2.0f;
		public float orbitSpeed = 1.0f;
		public float smoothing = 0.3f;
		public PoseKind pose = PoseKind.STANDING;
		public Facing facing = Facing.WITH_ME;
		public float spinSpeed = 8.0f;
		public float bob = 0.0f;
		public boolean showName = true;
	}

	// ---------- io ----------

	public static void load() {
		try {
			Path f = file();
			if (Files.exists(f)) {
				Config c = GSON.fromJson(Files.readString(f), Config.class);
				if (c != null) {
					I = c;
					if (I.auras == null) I.auras = new ArrayList<>();
					if (I.companion == null) I.companion = new Companion();
					return;
				}
			}
		} catch (Exception e) {
			AuraMod.LOGGER.warn("Could not read config, using defaults", e);
		}
		I = new Config();
		I.auras.add(new Aura("Halo", AuraType.HALO, ParticleKind.END_ROD, false, 0.12f));
		I.auras.add(new Aura("Rainbow helix", AuraType.HELIX, ParticleKind.DUST, true, 0f));
		I.auras.get(1).enabled = false;
		save();
	}

	public static void save() {
		try {
			Files.writeString(file(), GSON.toJson(I));
		} catch (Exception e) {
			AuraMod.LOGGER.warn("Could not save config", e);
		}
	}
}
