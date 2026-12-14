package com.auramod;

import com.auramod.Config.Companion;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.util.math.MathHelper;

/** Spawns, moves and removes the username companion. */
public final class CompanionManager {
	private static final int FAKE_ID = Integer.MIN_VALUE + 4242;

	private static CompanionEntity ent;
	private static ClientWorld entWorld;
	private static String entName = "";
	private static int ticks;

	private CompanionManager() {}

	public static boolean validName(String s) {
		return s != null && s.matches("[A-Za-z0-9_]{1,16}");
	}

	public static void despawn() {
		if (ent != null) {
			try {
				if (entWorld != null) entWorld.removeEntity(ent.getId(), Entity.RemovalReason.DISCARDED);
			} catch (Exception ignored) {}
			ent = null;
			entWorld = null;
		}
	}

	public static void tick(MinecraftClient mc) {
		ClientWorld w = mc.world;
		ClientPlayerEntity p = mc.player;
		Companion c = Config.I.companion;
		String name = c.username == null ? "" : c.username.trim();
		boolean want = w != null && p != null && c.enabled && validName(name);

		if (ent != null && (!want || entWorld != w || ent.isRemoved() || !name.equals(entName))) {
			despawn();
		}
		if (!want) return;

		boolean fresh = false;
		if (ent == null) {
			ent = new CompanionEntity(w, name);
			ent.setId(FAKE_ID);
			entWorld = w;
			entName = name;
			fresh = true;
			ent.refreshPositionAndAngles(p.getX(), p.getY(), p.getZ(), p.bodyYaw, 0f);
			w.addEntity(ent);
		}
		ticks++;
		update(p, c, fresh);
	}

	private static void update(ClientPlayerEntity p, Companion c, boolean fresh) {
		double t = ticks;
		double rad = Math.toRadians(p.bodyYaw);
		double fx = -Math.sin(rad), fz = Math.cos(rad);
		double rx = -Math.cos(rad), rz = -Math.sin(rad);

		double tx, ty, tz;
		switch (c.mode) {
			case ORBIT -> {
				double a = t * c.orbitSpeed * 0.05;
				tx = p.getX() + Math.cos(a) * c.orbitDistance;
				tz = p.getZ() + Math.sin(a) * c.orbitDistance;
				ty = p.getY() + c.heightOffset;
			}
			case ABOVE -> {
				tx = p.getX() + fx * c.forwardOffset;
				tz = p.getZ() + fz * c.forwardOffset;
				ty = p.getY() + p.getHeight() + 0.3 + c.heightOffset;
			}
			default -> {
				tx = p.getX() + rx * c.sideOffset + fx * c.forwardOffset;
				tz = p.getZ() + rz * c.sideOffset + fz * c.forwardOffset;
				ty = p.getY() + c.heightOffset;
			}
		}
		ty += Math.sin(t * 0.1) * c.bob;

		double ox = ent.getX(), oy = ent.getY(), oz = ent.getZ();
		double k = MathHelper.clamp(c.smoothing, 0.02f, 1f);
		double nx = ox + (tx - ox) * k, ny = oy + (ty - oy) * k, nz = oz + (tz - oz) * k;
		if (fresh || Math.abs(tx - ox) > 24 || Math.abs(tz - oz) > 24 || Math.abs(ty - oy) > 24) {
			nx = tx; ny = ty; nz = tz; ox = nx; oy = ny; oz = nz;
		}

		// remember previous values so the renderer can interpolate between ticks
		ent.lastX = ox; ent.lastY = oy; ent.lastZ = oz;
		ent.lastRenderX = ox; ent.lastRenderY = oy; ent.lastRenderZ = oz;
		ent.setPosition(nx, ny, nz);

		float cur = ent.getYaw();
		float target = switch (c.facing) {
			case TOWARD_ME -> (float) (Math.toDegrees(Math.atan2(p.getZ() - nz, p.getX() - nx)) - 90.0);
			case SPIN -> cur + c.spinSpeed;
			default -> p.bodyYaw;
		};
		float yaw = c.facing == Config.Facing.SPIN ? target : cur + MathHelper.wrapDegrees(target - cur) * 0.4f;
		float pitch = c.facing == Config.Facing.WITH_ME ? p.getPitch() : 0f;

		ent.lastYaw = ent.getYaw();
		ent.lastPitch = ent.getPitch();
		ent.lastBodyYaw = ent.bodyYaw;
		ent.lastHeadYaw = ent.headYaw;
		ent.setYaw(yaw);
		ent.setPitch(pitch);
		ent.setBodyYaw(yaw);
		ent.setHeadYaw(yaw);

		// walking animation follows how far it actually moved
		double dx = nx - ox, dz = nz - oz;
		float speed = Math.min(1f, (float) Math.sqrt(dx * dx + dz * dz) * 4f);
		ent.limbAnimator.updateLimbs(speed, 0.4f, 1f);

		ent.applyScale(MathHelper.clamp(c.scale, 0.1f, 8f));
		ent.forcedPose = switch (c.pose) {
			case CROUCHING -> EntityPose.CROUCHING;
			case SWIMMING -> EntityPose.SWIMMING;
			default -> EntityPose.STANDING;
		};
	}
}
