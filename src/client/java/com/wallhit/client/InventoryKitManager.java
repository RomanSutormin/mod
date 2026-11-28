package com.wallhit.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InventoryKitManager {
	private static final Map<String, Item> ITEM_CACHE = new HashMap<>();

	public static Item findItemById(String id) {
		if (id == null) {
			return Items.AIR;
		}
		Item cached = ITEM_CACHE.get(id);
		if (cached != null) {
			return cached;
		}
		for (Item item : BuiltInRegistries.ITEM) {
			String key = BuiltInRegistries.ITEM.getKey(item).toString();
			ITEM_CACHE.put(key, item);
			if (key.equals(id)) {
				return item;
			}
		}
		return Items.AIR;
	}

	public static List<ItemStack> getPreviewStacks(WallHitConfig.SavedInventory inv, int maxCount) {
		List<ItemStack> result = new ArrayList<>();
		if (inv == null || inv.slots == null) {
			return result;
		}
		for (WallHitConfig.SavedSlot s : inv.slots) {
			Item item = findItemById(s.itemId);
			if (item != Items.AIR) {
				result.add(new ItemStack(item, Math.max(1, s.count)));
				if (result.size() >= maxCount) {
					break;
				}
			}
		}
		return result;
	}

	private static List<WallHitConfig.SavedSlot> captureCurrentSlots(LocalPlayer player) {
		Inventory inv = player.getInventory();
		List<WallHitConfig.SavedSlot> list = new ArrayList<>();
		for (int slot = 0; slot < 36; slot++) {
			ItemStack stack = inv.getItem(slot);
			if (!stack.isEmpty()) {
				String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
				list.add(new WallHitConfig.SavedSlot(slot, id, stack.getCount()));
			}
		}
		return list;
	}

	public static void addSortInventory() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null) {
			return;
		}
		List<WallHitConfig.SavedSlot> slots = captureCurrentSlots(player);
		WallHitConfig cfg = WallHitConfig.get();
		String name = "Инвентарь #" + (cfg.sortInventories.size() + 1);
		cfg.sortInventories.add(new WallHitConfig.SavedInventory(name, slots));
		cfg.selectedSortIndex = cfg.sortInventories.size() - 1;
		cfg.save();
		mc.gui.setOverlayMessage(Component.literal("Сохранён " + name + " (" + slots.size() + " предм.)"), false);
	}

	public static void assembleSelectedInventory() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		MultiPlayerGameMode gameMode = mc.gameMode;
		if (player == null || gameMode == null) {
			return;
		}

		WallHitConfig cfg = WallHitConfig.get();
		if (cfg.sortInventories.isEmpty()) {
			mc.gui.setOverlayMessage(Component.literal("Нет сохранённых инвентарей (ПКМ → +)"), false);
			return;
		}
		int idx = Math.max(0, Math.min(cfg.selectedSortIndex, cfg.sortInventories.size() - 1));
		WallHitConfig.SavedInventory preset = cfg.sortInventories.get(idx);

		Map<Integer, String> savedMap = new HashMap<>();
		for (WallHitConfig.SavedSlot s : preset.slots) {
			savedMap.put(s.slot, s.itemId);
		}

		Inventory inv = player.getInventory();
		int containerId = player.inventoryMenu.containerId;
		int moved = 0;

		for (Map.Entry<Integer, String> entry : savedMap.entrySet()) {
			int targetSlot = entry.getKey();
			String wantedId = entry.getValue();
			if (targetSlot < 0 || targetSlot >= 36 || wantedId == null) {
				continue;
			}

			ItemStack current = inv.getItem(targetSlot);
			if (!current.isEmpty() && getItemId(current).equals(wantedId)) {
				continue;
			}

			int sourceSlot = findSourceSlot(inv, savedMap, wantedId, targetSlot);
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
			mc.gui.setOverlayMessage(Component.literal("Инвентарь собран (" + preset.name + ")"), false);
		} else {
			mc.gui.setOverlayMessage(Component.literal("Инвентарь уже собран"), false);
		}
	}

	private static int findSourceSlot(Inventory inv, Map<Integer, String> saved, String wantedId, int targetSlot) {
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
