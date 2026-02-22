package com.autotrash.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class AutoTrashClient implements ClientModInitializer {
    private static final KeyBinding.Category AUTO_TRASH_CATEGORY =
            KeyBinding.Category.create(Identifier.of("autotrash", "main"));

    private KeyBinding openFilterMenuKey;
    private KeyBinding quickDumpKey;
    private AutoTrashConfig config;
    private TrashDumpController dumpController;

    @Override
    public void onInitializeClient() {
        config = AutoTrashConfig.load();
        dumpController = new TrashDumpController(config);

        openFilterMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.autotrash.open_filter",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                AUTO_TRASH_CATEGORY
        ));

        quickDumpKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.autotrash.run_dump",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_V,
                AUTO_TRASH_CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(this::onEndClientTick);
    }

    private void onEndClientTick(MinecraftClient client) {
        while (openFilterMenuKey.wasPressed()) {
            if (client.currentScreen == null) {
                client.setScreen(new TrashFilterScreen(config));
            }
        }

        while (quickDumpKey.wasPressed()) {
            dumpController.start(client);
        }

        dumpController.tick(client);
    }
}
