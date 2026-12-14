package com.auramod;

import com.auramod.Config.Aura;
import com.auramod.Config.ParticleKind;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;

import java.util.ArrayList;
import java.util.Random;

/** Spawns client-side particles for every enabled aura. Nobody else can see them. */
public final class AuraManager {
	private static final Random R = new Random();
	private static int ticks;

	private AuraManager() {}

	public static void tick(MinecraftClient mc) {
		ClientPlayerEntity p = mc.player;
		if (p == null || mc.world == null) return;
		ticks++;
		if (Config.I.hideInFirstPerson && mc.options.getPerspective().isFirstPerson()) return;
		for (Aura a : new ArrayList<>(Config.I.auras)) {
			if (a.enabled) run(mc, p, a);
		}
	}

	public static int hsv(float h, float s, float v) {
		h = h - (float) Math.floor(h);
		float c = v * s;
		float x = c * (1 - Math.abs((h * 6) % 2 - 1));
		float m = v - c;
		float r, g, b;
		int sector = (int) (h * 6);
		switch (sector) {
			case 0 -> { r = c; g = x; b = 0; }
			case 1 -> { r = x; g = c; b = 0; }
			case 2 -> { r = 0; g = c; b = x; }
			case 3 -> { r = 0; g = x; b = c; }
			case 4 -> { r = x; g = 0; b = c; }
			default -> { r = c; g = 0; b = x; }
		}
		int ri = (int) ((r + m) * 255), gi = (int) ((g + m) * 255), bi = (int) ((b + m) * 255);
		return (ri << 16) | (gi << 8) | bi;
	}

	private static void emit(MinecraftClient mc, Aura a, double x, double y, double z,
							 double vx, double vy, double vz, int i, int n) {
		ParticleEffect effect;
		if (a.particle == ParticleKind.DUST) {
			float h = a.rainbow ? (ticks * 0.01f + (float) i / n) : a.hue;
			effect = new DustParticleEffect(hsv(h, 0.9f, 1f), a.size);
		} else {
			effect = a.particle.effect();
		}
		mc.particleManager.addParticle(effect, x, y, z, vx, vy, vz);
	}

	private static void run(MinecraftClient mc, ClientPlayerEntity p, Aura a) {
		double px = p.getX(), py = p.getY(), pz = p.getZ();
		double sc = p.getScale();
		double bodyH = p.getHeight();
		double yaw = Math.toRadians(p.bodyYaw);
		// MC: forward = (-sin yaw, cos yaw), right = (-cos yaw, -sin yaw)
		double fx = -Math.sin(yaw), fz = Math.cos(yaw);
		double rx = -Math.cos(yaw), rz = -Math.sin(yaw);

		double r = a.radius * sc;
		double y0 = py + a.height * bodyH;
		double column = Math.max(0.2, a.height * 2.0) * bodyH;
		double sp = a.speed;
		int n = Math.max(1, a.count);
		double t = ticks;
		double TAU = Math.PI * 2;

		switch (a.type) {
			case RING -> {
				for (int i = 0; i < n; i++) {
					double ang = t * 0.1 * sp + i * TAU / n;
					emit(mc, a, px + Math.cos(ang) * r, y0, pz + Math.sin(ang) * r, 0, 0, 0, i, n);
				}
			}
			case HALO -> {
				double hr = r * 0.4;
				double hy = py + bodyH + 0.2 * sc;
				for (int i = 0; i < n; i++) {
					double ang = t * 0.1 * sp + i * TAU / n;
					emit(mc, a, px + Math.cos(ang) * hr, hy, pz + Math.sin(ang) * hr, 0, 0, 0, i, n);
				}
			}
			case HELIX -> {
				for (int i = 0; i < n; i++) {
					int strand = i % 2;
					double u = (t * 0.03 * sp + (double) i / n) % 1.0;
					double ang = u * TAU * 3 + strand * Math.PI + t * 0.05 * sp;
					emit(mc, a, px + Math.cos(ang) * r, py + u * column, pz + Math.sin(ang) * r, 0, 0, 0, i, n);
				}
			}
			case TORNADO -> {
				for (int i = 0; i < n; i++) {
					double u = (t * 0.02 * sp + (double) i / n) % 1.0;
					double rad = r * (0.2 + 0.8 * u);
					double ang = u * TAU * 4 + t * 0.15 * sp;
					emit(mc, a, px + Math.cos(ang) * rad, py + u * column, pz + Math.sin(ang) * rad, 0, 0, 0, i, n);
				}
			}
			case ORBIT -> {
				for (int i = 0; i < n; i++) {
					double ang = t * 0.12 * sp + i * TAU / n;
					double tilt = i * 0.9;
					double x = Math.cos(ang) * r;
					double zz = Math.sin(ang) * r * Math.cos(tilt);
					double yy = Math.sin(ang) * r * Math.sin(tilt);
					emit(mc, a, px + x, y0 + yy, pz + zz, 0, 0, 0, i, n);
				}
			}
			case SPHERE -> {
				for (int i = 0; i < n; i++) {
					double z = 2 * R.nextDouble() - 1;
					double phi = R.nextDouble() * TAU;
					double s = Math.sqrt(1 - z * z);
					emit(mc, a, px + s * Math.cos(phi) * r, y0 + z * r, pz + s * Math.sin(phi) * r, 0, 0, 0, i, n);
				}
			}
			case RAIN -> {
				for (int i = 0; i < n; i++) {
					double ang = R.nextDouble() * TAU;
					double d = Math.sqrt(R.nextDouble()) * r;
					emit(mc, a, px + Math.cos(ang) * d, py + column, pz + Math.sin(ang) * d, 0, -0.15 * sp, 0, i, n);
				}
			}
			case FEET_RINGS -> {
				double k = (t * 0.05 * sp) % 1.0;
				double rad = r * k;
				for (int i = 0; i < n; i++) {
					double ang = i * TAU / n;
					emit(mc, a, px + Math.cos(ang) * rad, py + 0.05, pz + Math.sin(ang) * rad, 0, 0.01, 0, i, n);
				}
			}
			case WINGS -> {
				double wy = py + a.height * bodyH * 1.4;
				double flap = 1 + 0.12 * Math.sin(t * 0.2 * sp);
				for (int side = -1; side <= 1; side += 2) {
					for (int k = 0; k < n; k++) {
						double u = (k + 0.5) / n;
						double lat = side * (0.2 + u * 1.5) * r * flap;
						double back = -0.25 * sc - u * 0.2 * r;
						double upper = Math.sin(u * Math.PI * 0.85) * 0.55 * r + u * 0.2 * r;
						double lower = upper * 0.35 - u * 0.5 * r;
						double bx = rx * lat + fx * back;
						double bz = rz * lat + fz * back;
						emit(mc, a, px + bx, wy + upper, pz + bz, 0, 0, 0, k, n);
						emit(mc, a, px + bx, wy + lower, pz + bz, 0, 0, 0, k, n);
					}
				}
			}
		}
	}
}
