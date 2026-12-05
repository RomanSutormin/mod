package com.wallhit.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Performs a short snap toward the attack target, then restores the original view. */
public final class SilentAimRunner {
	private static final float MAX_TARGET_ANGLE = 30.0F;
	private static final long SNAP_DURATION_NANOS = 75_000_000L;

	private static LocalPlayer aimedPlayer;
	private static float originalYaw;
	private static float originalPitch;
	private static float originalHeadYaw;
	private static long restoreAtNanos;

	private SilentAimRunner() {
	}

	public static void beforeAttack(Minecraft client) {
		WallHitConfig cfg = WallHitConfig.get();
		LocalPlayer player = client.player;
		if (!cfg.silentAimEnabled || player == null || client.level == null || client.screen != null
				|| (cfg.sneakToMine && player.isShiftKeyDown())) {
			return;
		}

		LivingEntity target = AutoAimRunner.findTarget(client, player, cfg, MAX_TARGET_ANGLE);
		if (target != null) {
			aimAt(client, target);
		}
	}

	public static void aimAt(Minecraft client, LivingEntity target) {
		LocalPlayer player = client.player;
		if (player == null || client.level == null || target == null || !target.isAlive()) {
			return;
		}

		if (aimedPlayer != player) {
			aimedPlayer = player;
			originalYaw = player.getYRot();
			originalPitch = player.getXRot();
			originalHeadYaw = player.getYHeadRot();
		}

		Vec3 offset = AutoAimRunner.getTargetPoint(target).subtract(player.getEyePosition());
		float targetYaw = Mth.wrapDegrees((float) (Math.toDegrees(Math.atan2(offset.z, offset.x)) - 90.0));
		float targetPitch = Mth.clamp((float) -Math.toDegrees(Math.atan2(offset.y,
				Math.sqrt(offset.x * offset.x + offset.z * offset.z))), -90.0F, 90.0F);
		player.setYRot(targetYaw);
		player.setXRot(targetPitch);
		player.setYHeadRot(targetYaw);
		client.hitResult = new EntityHitResult(target, AutoAimRunner.getTargetPoint(target));
		restoreAtNanos = System.nanoTime() + SNAP_DURATION_NANOS;
	}

	public static boolean isActive() {
		return aimedPlayer != null;
	}

	public static void tick(Minecraft client) {
		if (aimedPlayer == null) {
			return;
		}
		if (client.player != aimedPlayer || client.level == null) {
			clear();
			return;
		}
		if (System.nanoTime() >= restoreAtNanos) {
			aimedPlayer.setYRot(originalYaw);
			aimedPlayer.setXRot(originalPitch);
			aimedPlayer.setYHeadRot(originalHeadYaw);
			clear();
		}
	}

	private static void clear() {
		aimedPlayer = null;
		restoreAtNanos = 0L;
	}
}
