package com.wallhit.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.wallhit.WallHitMod;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class WallHitConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("wallhit.json");

	private static WallHitConfig instance;

	public boolean wallHitEnabled = true;
	public boolean sneakToMine = false;
	public boolean hitOnlySelected = false;

	public boolean wallSeeEnabled = false;
	public boolean seePlayers = true;
	public boolean seeHostile = true;
	public boolean seePassive = false;
	public boolean seeVillagers = false;
	public boolean seeItems = false;
	public boolean seeOther = false;

	public boolean fullbrightEnabled = false;
	public boolean autoSprintEnabled = false;
	public boolean noHurtCamEnabled = false;
	public boolean autoAttackEnabled = false;
	public boolean autoComboEnabled = false;
	public boolean autoAimEnabled = false;
	public boolean silentAimEnabled = false;
	public boolean hitboxEnabled = false;
	public float hitboxExpansion = 0.3F;

	public List<SavedInventory> sortInventories = new ArrayList<>();
	public int selectedSortIndex = 0;

	public boolean macroEnabled = false;
	public List<MacroStep> macroSteps = new ArrayList<>();

	public static class SavedSlot {
		public int slot;
		public String itemId;
		public int count;

		public SavedSlot() {
		}

		public SavedSlot(int slot, String itemId, int count) {
			this.slot = slot;
			this.itemId = itemId;
			this.count = count;
		}
	}

	public static class SavedInventory {
		public String name;
		public List<SavedSlot> slots = new ArrayList<>();

		public SavedInventory() {
		}

		public SavedInventory(String name, List<SavedSlot> slots) {
			this.name = name;
			this.slots = slots;
		}
	}

	public static class MacroStep {
		public String type;
		public String value;

		public MacroStep() {
		}

		public MacroStep(String type, String value) {
			this.type = type;
			this.value = value;
		}
	}

	public static WallHitConfig get() {
		if (instance == null) {
			instance = load();
		}
		return instance;
	}

	public static WallHitConfig load() {
		if (Files.exists(CONFIG_PATH)) {
			try {
				String json = Files.readString(CONFIG_PATH);
				WallHitConfig loaded = GSON.fromJson(json, WallHitConfig.class);
				if (loaded != null) {
					if (loaded.sortInventories == null) {
						loaded.sortInventories = new ArrayList<>();
					}
					if (loaded.macroSteps == null) {
						loaded.macroSteps = new ArrayList<>();
					}
					return loaded;
				}
			} catch (Exception e) {
				WallHitMod.LOGGER.warn("Failed to load wallhit config, using defaults.", e);
			}
		}
		WallHitConfig defaults = new WallHitConfig();
		defaults.save();
		return defaults;
	}

	public void save() {
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			Files.writeString(CONFIG_PATH, GSON.toJson(this));
		} catch (IOException e) {
			WallHitMod.LOGGER.warn("Failed to save wallhit config.", e);
		}
	}

	public boolean matchesEntityFilter(Entity entity) {
		if (entity instanceof Player) {
			return seePlayers;
		}
		if (entity instanceof Enemy || entity.getType().getCategory() == MobCategory.MONSTER) {
			return seeHostile;
		}
		if (entity.getType() == EntityType.VILLAGER || entity.getType() == EntityType.WANDERING_TRADER) {
			return seeVillagers;
		}
		MobCategory category = entity.getType().getCategory();
		if (category == MobCategory.CREATURE
				|| category == MobCategory.AMBIENT
				|| category == MobCategory.AXOLOTLS
				|| category == MobCategory.WATER_CREATURE
				|| category == MobCategory.UNDERGROUND_WATER_CREATURE
				|| category == MobCategory.WATER_AMBIENT) {
			return seePassive;
		}
		if (entity instanceof ItemEntity) {
			return seeItems;
		}
		return seeOther;
	}

	public boolean shouldHighlight(Entity entity, LocalPlayer self) {
		if (!wallSeeEnabled || entity == null || entity == self) {
			return false;
		}
		return matchesEntityFilter(entity);
	}
}
