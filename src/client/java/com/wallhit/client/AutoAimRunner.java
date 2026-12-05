package com.wallhit.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shared target selection and smooth camera movement for aim assistance. */
public final class AutoAimRunner {
	private static final float MAX_AIM_ANGLE = 65.0F;
	private static final float TURN_SMOOTHING = 0.35F;

	private AutoAimRunner() {
	}

	public static void tick(Minecraft client) {
		WallHitConfig cfg = WallHitConfig.get();
		LocalPlayer player = client.player;
		if (!cfg.autoAimEnabled || SilentAimRunner.isActive() || player == null || client.level == null || client.screen != null || !player.isAlive()) {
			return;
		}

		LivingEntity target = findTarget(client, player, cfg, MAX_AIM_ANGLE);
		if (target == null) {
			return;
		}

		AimAngles angles = getAimAngles(player, target);
		float yawDelta = Mth.wrapDegrees(angles.yaw - player.getYRot());
		float pitchDelta = angles.pitch - player.getXRot();
		float newYaw = player.getYRot() + yawDelta * TURN_SMOOTHING;
		float newPitch = Mth.clamp(player.getXRot() + pitchDelta * TURN_SMOOTHING, -90.0F, 90.0F);
		player.setYRot(newYaw);
		player.setXRot(newPitch);
		player.setYHeadRot(newYaw);
	}

	public static LivingEntity findTarget(Minecraft client, LocalPlayer player, WallHitConfig cfg, float maxAngle) {
		if (client.level == null || !player.isAlive() || maxAngle <= 0.0F) {
			return null;
		}

		double range = Math.max(0.0, player.entityInteractionRange());
		if (range <= 0.0) {
			return null;
		}

		AABB searchBox = player.getBoundingBox().inflate(range);
		LivingEntity bestTarget = null;
		float bestAngle = maxAngle;
		double bestDistanceSqr = Double.MAX_VALUE;

		for (LivingEntity target : client.level.getEntitiesOfClass(LivingEntity.class, searchBox, candidate ->
				isValidTarget(candidate, player, cfg))) {
			if (!cfg.wallHitEnabled && !player.hasLineOfSight(target)) {
				continue;
			}

			Vec3 targetPoint = getTargetPoint(target);
			Vec3 offset = targetPoint.subtract(player.getEyePosition());
			double distanceSqr = offset.lengthSqr();
			if (distanceSqr > range * range || distanceSqr < 1.0E-6) {
				continue;
			}

			AimAngles angles = getAimAngles(player, target);
			float yawDelta = Mth.wrapDegrees(angles.yaw - player.getYRot());
			float pitchDelta = angles.pitch - player.getXRot();
			float angle = Mth.sqrt(yawDelta * yawDelta + pitchDelta * pitchDelta);
			if (angle <= bestAngle || (Math.abs(angle - bestAngle) < 0.001F && distanceSqr < bestDistanceSqr)) {
				bestTarget = target;
				bestAngle = angle;
				bestDistanceSqr = distanceSqr;
			}
		}
		return bestTarget;
	}

	public static Vec3 getTargetPoint(LivingEntity target) {
		return target.position().add(0.0, target.getBbHeight() * 0.85, 0.0);
	}

	private static AimAngles getAimAngles(LocalPlayer player, LivingEntity target) {
		Vec3 offset = getTargetPoint(target).subtract(player.getEyePosition());
		double horizontalDistance = Math.sqrt(offset.x * offset.x + offset.z * offset.z);
		float yaw = (float) (Math.toDegrees(Math.atan2(offset.z, offset.x)) - 90.0);
		float pitch = (float) -Math.toDegrees(Math.atan2(offset.y, horizontalDistance));
		return new AimAngles(yaw, pitch);
	}

	private static boolean isValidTarget(Entity candidate, LocalPlayer player, WallHitConfig cfg) {
		if (candidate == player || !candidate.isAlive() || !candidate.isAttackable()) {
			return false;
		}
		if (candidate instanceof Player other && other.isSpectator()) {
			return false;
		}
		return !cfg.hitOnlySelected || cfg.matchesEntityFilter(candidate);
	}

	private record AimAngles(float yaw, float pitch) {
	}
}
