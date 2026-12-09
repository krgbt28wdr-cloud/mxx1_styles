package io.mxx1.styles;

import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.resource.ResourcePackProfile;

import java.util.ArrayList;
import java.util.List;

public final class StyleManager {
    private StyleManager() {}

    private static ResourcePackProfile find(ResourcePackManager manager, Style style) {
        for (ResourcePackProfile profile : manager.getProfiles()) {
            if (profile.getId().contains(style.id())) {
                return profile;
            }
        }
        return null;
    }

    public static boolean isEnabled(Style style) {
        ResourcePackManager manager = MinecraftClient.getInstance().getResourcePackManager();
        ResourcePackProfile profile = find(manager, style);
        return profile != null && manager.getEnabledIds().contains(profile.getId());
    }

    /** Schaltet einen Style an/aus. Andere Styles derselben Kategorie werden abgeschaltet. */
    public static void apply(Style style, boolean enable) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ResourcePackManager manager = mc.getResourcePackManager();
        ResourcePackProfile profile = find(manager, style);
        if (profile == null) {
            Mxx1StylesClient.LOGGER.warn("Pack fuer Style '{}' nicht gefunden", style.id());
            return;
        }

        List<String> ids = new ArrayList<>(manager.getEnabledIds());
        ids.remove(profile.getId());

        if (enable) {
            for (Style other : StyleRegistry.STYLES) {
                if (other != style && other.category().equals(style.category())) {
                    ResourcePackProfile otherProfile = find(manager, other);
                    if (otherProfile != null) ids.remove(otherProfile.getId());
                }
            }
            ids.add(profile.getId()); // am Ende = hoechste Prioritaet
        }

        manager.setEnabledProfiles(ids);
        // speichert die Auswahl und laedt Ressourcen neu, falls sich etwas geaendert hat
        mc.options.refreshResourcePacks(manager);
    }
}
