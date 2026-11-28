package com.wallhit.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.wallhit.WallHitMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import org.lwjgl.glfw.GLFW;

public class WallHitClientMod implements ClientModInitializer {
	private static KeyMapping openMenuKey;
	private static KeyMapping zoomKey;

	public static boolean isZooming() {
		return zoomKey != null && zoomKey.isDown();
	}

	@Override
	public void onInitializeClient() {
		WallHitConfig.get();

		openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.wallhit.menu",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_RIGHT_SHIFT,
				KeyMapping.Category.MISC
		));

		zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.wallhit.zoom",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_C,
				KeyMapping.Category.MISC
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openMenuKey.consumeClick()) {
				if (client.screen instanceof WallHitScreen) {
					client.setScreen(null);
				} else if (client.screen == null) {
					client.setScreen(new WallHitScreen());
				}
			}

			WallHitConfig cfg = WallHitConfig.get();
			LocalPlayer player = client.player;
			if (cfg.autoSprintEnabled
					&& player != null
					&& client.screen == null
					&& client.options.keyUp.isDown()
					&& !player.isShiftKeyDown()
					&& !player.horizontalCollision) {
				player.setSprinting(true);
			}
		});

		WallHitMod.LOGGER.info("Wall Hit client initialized: press Right Shift to open the menu.");
	}
}
