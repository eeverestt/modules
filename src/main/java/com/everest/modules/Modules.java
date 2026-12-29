package com.everest.modules;

import com.everest.modules.builtins.ModuleSlots;
import com.everest.modules.core.register.ModuleManager;
import com.everest.modules.networking.ModulePayloads;
import net.fabricmc.api.ModInitializer;

import net.minecraft.util.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Modules implements ModInitializer {
	public static final String MOD_ID = "modules";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModulePayloads.register();
		ModuleSlots.init();
		ModuleManager.init();

		LOGGER.info("Maniachal Multiple Modded Modules Mayhem Moaded");
	}

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}
}
