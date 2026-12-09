package io.mxx1.styles;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Mxx1StylesClient implements ClientModInitializer {
    public static final String MOD_ID = "mxx1_styles";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static KeyBinding openKey;

    @Override
    public void onInitializeClient() {
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.mxx1_styles.open",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_M,
            KeyBinding.Category.create(Identifier.of(MOD_ID, "main"))
        ));

        FabricLoader.getInstance().getModContainer(MOD_ID).ifPresent(container -> {
            for (Style style : StyleRegistry.STYLES) {
                boolean ok = ResourceManagerHelper.registerBuiltinResourcePack(
                    Identifier.of(MOD_ID, style.id()),
                    container,
                    Text.literal("Mxx1: " + style.name()),
                    ResourcePackActivationType.NORMAL
                );
                if (!ok) LOGGER.warn("Konnte Pack '{}' nicht registrieren", style.id());
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new StylesScreen(null));
                }
            }
        });
    }
}
