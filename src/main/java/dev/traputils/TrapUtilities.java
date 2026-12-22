package dev.traputils;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class TrapUtilities implements ClientModInitializer {
	public static KeyMapping menuKey;
	private static KeyMapping toggleKey;

	@Override
	public void onInitializeClient() {
		Config.load();

		KeyMapping.Category category = KeyMapping.Category.register(
				Identifier.fromNamespaceAndPath("traputilities", "main"));
		menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.traputilities.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
		toggleKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.traputilities.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category));

		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		WorldRenderEvents.BEFORE_DEBUG_RENDER.register(context -> Highlighter.render());
	}

	private void tick(Minecraft client) {
		while (menuKey.consumeClick()) {
			if (client.screen == null) {
				client.setScreen(new MenuScreen());
			}
		}
		while (toggleKey.consumeClick()) {
			Config.get().enabled = !Config.get().enabled;
			Config.save();
			if (client.player != null) {
				client.player.displayClientMessage(Component.literal(
						"Подсветка: " + (Config.get().enabled ? "вкл" : "выкл")), true);
			}
		}
		Highlighter.tick(client);
	}
}
