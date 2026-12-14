package com.auramod;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.SkinTextures;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * A fake player that only exists in your own client world. It looks up the skin of any
 * Minecraft username, never ticks on its own (CompanionManager moves it) and can't be hit.
 */
public class CompanionEntity extends OtherClientPlayerEntity {
	private final ProfileComponent profile;
	public EntityPose forcedPose = EntityPose.STANDING;

	public CompanionEntity(ClientWorld world, String name) {
		super(world, new GameProfile(
			UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8)), name));
		this.profile = ProfileComponent.ofDynamic(name);
		this.noClip = true;
		this.setNoGravity(true);
		this.setInvulnerable(true);
	}

	public void applyScale(double scale) {
		EntityAttributeInstance inst = this.getAttributeInstance(EntityAttributes.SCALE);
		if (inst != null && inst.getBaseValue() != scale) inst.setBaseValue(scale);
	}

	/** Resolved (and downloaded) by the game's skin cache; shows a default skin until it arrives. */
	@Override
	public SkinTextures getSkin() {
		return MinecraftClient.getInstance().getPlayerSkinCache().get(profile).getTextures();
	}

	@Override public void tick() { /* moved by CompanionManager */ }
	@Override public EntityPose getPose() { return forcedPose; }
	@Override public boolean isPushable() { return false; }
	@Override public boolean canHit() { return false; }
	@Override public boolean isAttackable() { return false; }
	@Override public boolean isCollidable(Entity other) { return false; }
    @Override public boolean shouldRenderName() { return com.auramod.Config.I.companion.showName; }
    @Override public boolean isCustomNameVisible() { return com.auramod.Config.I.companion.showName; }
}
