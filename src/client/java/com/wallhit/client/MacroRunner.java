package com.wallhit.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;

public class MacroRunner {
	public static final String TYPE_ATTACK = "ATTACK";
	public static final String TYPE_DISTANCE = "DISTANCE";
	public static final String TYPE_USE = "USE";
	public static final String TYPE_SELECT_ITEM = "SELECT_ITEM";
	public static final String TYPE_DELAY = "DELAY";

	private static int stepIndex = 0;
	private static long waitUntilMs = 0L;

	public static void reset() {
		stepIndex = 0;
		waitUntilMs = 0L;
	}

	public static void tick(Minecraft client) {
		WallHitConfig cfg = WallHitConfig.get();
		if ((!cfg.macroEnabled && !cfg.autoComboEnabled) || cfg.macroSteps == null || cfg.macroSteps.isEmpty()) {
			reset();
			return;
		}
		LocalPlayer player = client.player;
		if (player == null || client.level == null || client.gameMode == null || client.screen != null) {
			return;
		}
		if (cfg.autoComboEnabled && AutoCombatRunner.getCurrentTarget(client, player) == null) {
			reset();
			return;
		}

		long now = System.currentTimeMillis();
		if (now < waitUntilMs) {
			return;
		}

		List<WallHitConfig.MacroStep> steps = cfg.macroSteps;
		if (stepIndex >= steps.size()) {
			stepIndex = 0;
		}

		WallHitConfig.MacroStep step = steps.get(stepIndex);
		if (step == null || step.type == null) {
			stepIndex = (stepIndex + 1) % steps.size();
			return;
		}

		switch (step.type) {
			case TYPE_ATTACK -> {
				Entity target = AutoCombatRunner.getCurrentTarget(client, player);
				if (target != null && player.getAttackStrengthScale(0.0F) >= 1.0F) {
					if (WallHitConfig.get().silentAimEnabled && target instanceof LivingEntity livingTarget) {
						SilentAimRunner.aimAt(client, livingTarget);
					}
					client.gameMode.attack(player, target);
					player.swing(InteractionHand.MAIN_HAND);
					player.resetAttackStrengthTicker();
					stepIndex = (stepIndex + 1) % steps.size();
				}
			}
			case TYPE_USE -> {
				client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
				player.swing(InteractionHand.MAIN_HAND);
				stepIndex = (stepIndex + 1) % steps.size();
			}
			case TYPE_SELECT_ITEM -> {
				selectHotbarItem(player, step.value);
				stepIndex = (stepIndex + 1) % steps.size();
			}
			case TYPE_DELAY -> {
				double seconds = parseDouble(step.value, 0.5);
				waitUntilMs = now + Math.max(0L, Math.round(seconds * 1000.0));
				stepIndex = (stepIndex + 1) % steps.size();
			}
			case TYPE_DISTANCE -> {
				double maxDist = parseDouble(step.value, 3.0);
				if (isPlayerWithinDistance(client, player, maxDist)) {
					stepIndex = (stepIndex + 1) % steps.size();
				}
			}
			default -> stepIndex = (stepIndex + 1) % steps.size();
		}
	}

	private static boolean isPlayerWithinDistance(Minecraft client, LocalPlayer self, double maxDist) {
		double maxDistSqr = maxDist * maxDist;
		for (Player other : client.level.players()) {
			if (other != self && other.isAlive() && !other.isSpectator()) {
				if (self.distanceToSqr(other) <= maxDistSqr) {
					return true;
				}
			}
		}
		return false;
	}

	private static void selectHotbarItem(LocalPlayer player, String query) {
		if (query == null || query.isBlank()) {
			return;
		}
		String q = query.trim().toLowerCase(Locale.ROOT);
		Inventory inv = player.getInventory();
		for (int slot = 0; slot < 9; slot++) {
			ItemStack stack = inv.getItem(slot);
			if (stack.isEmpty()) {
				continue;
			}
			String displayName = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
			String idPath = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
			if (displayName.contains(q) || idPath.contains(q)) {
				inv.setSelectedSlot(slot);
				return;
			}
		}
	}

	public static double parseDouble(String text, double fallback) {
		if (text == null || text.isBlank()) {
			return fallback;
		}
		try {
			return Double.parseDouble(text.trim().replace(',', '.'));
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	public static String formatStepLabel(WallHitConfig.MacroStep step) {
		if (step == null || step.type == null) {
			return "Неизвестный ход";
		}
		return switch (step.type) {
			case TYPE_ATTACK -> "Ударить";
			case TYPE_USE -> "Использовать";
			case TYPE_DISTANCE -> "На расстоянии от игрока: " + (step.value == null || step.value.isBlank() ? "3.0" : step.value) + " бл.";
			case TYPE_SELECT_ITEM -> "Взять в руку: " + (step.value == null || step.value.isBlank() ? "sword" : step.value);
			case TYPE_DELAY -> "Задержка: " + (step.value == null || step.value.isBlank() ? "0.5" : step.value) + " сек.";
			default -> step.type;
		};
	}
}
