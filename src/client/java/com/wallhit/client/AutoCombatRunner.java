package com.wallhit.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

/** Client-side helpers for attacks initiated by the user's enabled combat options. */
public final class AutoCombatRunner {
	private AutoCombatRunner() {
	}

	public static void tick(Minecraft client) {
		WallHitConfig cfg = WallHitConfig.get();
		if (!cfg.autoAttackEnabled || cfg.autoComboEnabled) {
			return;
		}
		LocalPlayer player = client.player;
		if (player == null || client.level == null || client.gameMode == null || client.screen != null) {
			return;
		}

		Entity target = getCurrentTarget(client, player);
		if (target == null || player.getAttackStrengthScale(0.0F) < 1.0F) {
			return;
		}

		if (cfg.silentAimEnabled && target instanceof LivingEntity livingTarget) {
			SilentAimRunner.aimAt(client, livingTarget);
		}
		client.gameMode.attack(player, target);
		player.swing(InteractionHand.MAIN_HAND);
		player.resetAttackStrengthTicker();
	}

	public static Entity getCurrentTarget(Minecraft client, LocalPlayer player) {
		WallHitConfig cfg = WallHitConfig.get();
		if (cfg.silentAimEnabled && !(cfg.sneakToMine && player.isShiftKeyDown())) {
			Entity silentTarget = AutoAimRunner.findTarget(client, player, cfg, 30.0F);
			if (silentTarget != null) {
				return silentTarget;
			}
		}
		if (!(client.hitResult instanceof EntityHitResult hit)) {
			return null;
		}
		Entity target = hit.getEntity();
		if (target == null || target == player || !target.isAlive() || !target.isAttackable()) {
			return null;
		}
		if (target instanceof Player other && other.isSpectator()) {
			return null;
		}
		return target;
	}
}
