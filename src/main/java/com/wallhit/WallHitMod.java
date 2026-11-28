package com.wallhit;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WallHitMod implements ModInitializer {
	public static final String MOD_ID = "wallhit";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Wall Hit mod initialized.");
	}
}
