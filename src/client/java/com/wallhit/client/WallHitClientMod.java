package com.wallhit.client;

import com.wallhit.WallHitMod;
import net.fabricmc.api.ClientModInitializer;

public class WallHitClientMod implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		WallHitMod.LOGGER.info("Wall Hit client initialized: you can now hit entities through walls.");
	}
}
