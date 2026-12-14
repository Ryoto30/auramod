package com.auramod;

import com.auramod.gui.MenuScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AuraMod implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("auramod");
	public static KeyBinding openMenuKey;

	@Override
	public void onInitializeClient() {
		Config.load();

		// Default: Right Shift. Change it in Options > Controls > Aura Mod.
		openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.auramod.open_menu",
			GLFW.GLFW_KEY_RIGHT_SHIFT,
			KeyBinding.Category.create(Identifier.of("auramod", "main"))
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openMenuKey.wasPressed()) {
				if (client.currentScreen == null && client.player != null) {
					client.setScreen(new MenuScreen());
				}
			}
			AuraManager.tick(client);
			CompanionManager.tick(client);
		});
	}
}
