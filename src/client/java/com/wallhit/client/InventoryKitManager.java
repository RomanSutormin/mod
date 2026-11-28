package com.wallhit.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

public class InventoryKitManager {

	public static int saveCurrentInventory() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null) {
			return 0;
		}

		Inventory inv = player.getInventory();
		Map<Integer, String> saved = new HashMap<>();
		for (int slot = 0; slot < 36; slot++) {
			ItemStack stack = inv.getItem(slot);
			if (!stack.isEmpty()) {
				String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
				saved.put(slot, id);
			}
		}

		WallHitConfig cfg = WallHitConfig.get();
		cfg.savedInventory = saved;
		cfg.save();

		mc.gui.setOverlayMessage(Component.literal("Инвентарь сохранён (" + saved.size() + " слотов)"), false);
		return saved.size();
	}

	public static void assembleSavedInventory() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		MultiPlayerGameMode gameMode = mc.gameMode;
		if (player == null || gameMode == null) {
			return;
		}

		Map<Integer, String> saved = WallHitConfig.get().savedInventory;
		if (saved == null || saved.isEmpty()) {
			mc.gui.setOverlayMessage(Component.literal("Сначала нажмите + чтобы сохранить инвентарь"), false);
			return;
		}

		Inventory inv = player.getInventory();
		int containerId = player.inventoryMenu.containerId;
		int moved = 0;

		for (Map.Entry<Integer, String> entry : saved.entrySet()) {
			int targetSlot = entry.getKey();
			String wantedId = entry.getValue();
			if (targetSlot < 0 || targetSlot >= 36 || wantedId == null) {
				continue;
			}

			ItemStack current = inv.getItem(targetSlot);
			if (!current.isEmpty() && getItemId(current).equals(wantedId)) {
				continue;
			}

			int sourceSlot = findSourceSlot(inv, saved, wantedId, targetSlot);
			if (sourceSlot == -1) {
				continue;
			}

			int srcMenuSlot = toMenuSlot(sourceSlot);
			int dstMenuSlot = toMenuSlot(targetSlot);

			gameMode.handleInventoryMouseClick(containerId, srcMenuSlot, 0, ClickType.PICKUP, player);
			gameMode.handleInventoryMouseClick(containerId, dstMenuSlot, 0, ClickType.PICKUP, player);
			if (!player.inventoryMenu.getCarried().isEmpty()) {
				gameMode.handleInventoryMouseClick(containerId, srcMenuSlot, 0, ClickType.PICKUP, player);
			}
			moved++;
		}

		if (moved > 0) {
			mc.gui.setOverlayMessage(Component.literal("Инвентарь собран! Перемещено: " + moved), false);
		} else {
			mc.gui.setOverlayMessage(Component.literal("Инвентарь уже на месте"), false);
		}
	}

	private static int findSourceSlot(Inventory inv, Map<Integer, String> saved, String wantedId, int targetSlot) {
		// First pass: prefer a slot that does NOT already hold its own desired item
		for (int slot = 0; slot < 36; slot++) {
			if (slot == targetSlot) {
				continue;
			}
			ItemStack stack = inv.getItem(slot);
			if (stack.isEmpty() || !getItemId(stack).equals(wantedId)) {
				continue;
			}
			String slotWanted = saved.get(slot);
			if (slotWanted == null || !slotWanted.equals(wantedId)) {
				return slot;
			}
		}
		return -1;
	}

	private static int toMenuSlot(int invSlot) {
		return invSlot < 9 ? invSlot + 36 : invSlot;
	}

	private static String getItemId(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}
}
