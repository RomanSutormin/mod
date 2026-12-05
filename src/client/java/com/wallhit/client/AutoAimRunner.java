package com.wallhit.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Smoothly turns the local player's view toward a nearby, visible-to-the-assist target. */
public final class AutoAimRunner {
	private static final float MAX_AIM_ANGLE = 65.0F;
	private static final float TURN_SMOOTHING = 0.35F;

	private AutoAimRunner() {
	}

	public static void tick(Minecraft client) {
		WallHitConfig cfg = WallHitConfig.get();
		LocalPlayer player = client.player;
		if (!cfg.autoAimEnabled || player == null || client.level == null || client.screen != null || !player.isAlive()) {
			return;
		}

		double range = Math.max(0.0, player.entityInteractionRange());
		if (range <= 0.0) {
			return;
		}

		AABB searchBox = player.getBoundingBox().inflate(range);
		LivingEntity bestTarget = null;
		float bestAngle = MAX_AIM_ANGLE;
		double bestDistanceSqr = Double.MAX_VALUE;

		for (LivingEntity target : client.level.getEntitiesOfClass(LivingEntity.class, searchBox, candidate ->
				isValidTarget(candidate, player, cfg))) {
			Vec3 targetPoint = target.position().add(0.0, target.getBbHeight() * 0.85, 0.0);
			Vec3 offset = targetPoint.subtract(player.getEyePosition());
			double distanceSqr = offset.lengthSqr();
			if (distanceSqr > range * range || distanceSqr < 1.0E-6) {
				continue;
			}

			float targetYaw = (float) (Math.toDegrees(Math.atan2(offset.z, offset.x)) - 90.0);
			float targetPitch = (float) -Math.toDegrees(Math.atan2(offset.y, Math.sqrt(offset.x * offset.x + offset.z * offset.z)));
			float yawDelta = Mth.wrapDegrees(targetYaw - player.getYRot());
			float pitchDelta = targetPitch - player.getXRot();
			float angle = Mth.sqrt(yawDelta * yawDelta + pitchDelta * pitchDelta);
			if (angle <= bestAngle || (Math.abs(angle - bestAngle) < 0.001F && distanceSqr < bestDistanceSqr)) {
				bestTarget = target;
				bestAngle = angle;
				bestDistanceSqr = distanceSqr;
			}
		}

		if (bestTarget == null) {
			return;
		}

		Vec3 targetPoint = bestTarget.position().add(0.0, bestTarget.getBbHeight() * 0.85, 0.0);
		Vec3 offset = targetPoint.subtract(player.getEyePosition());
		float targetYaw = (float) (Math.toDegrees(Math.atan2(offset.z, offset.x)) - 90.0);
		float targetPitch = (float) -Math.toDegrees(Math.atan2(offset.y, Math.sqrt(offset.x * offset.x + offset.z * offset.z)));
		float yawDelta = Mth.wrapDegrees(targetYaw - player.getYRot());
		float pitchDelta = targetPitch - player.getXRot();

		float newYaw = player.getYRot() + yawDelta * TURN_SMOOTHING;
		float newPitch = Mth.clamp(player.getXRot() + pitchDelta * TURN_SMOOTHING, -90.0F, 90.0F);
		player.setYRot(newYaw);
		player.setXRot(newPitch);
		player.setYHeadRot(newYaw);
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
}
