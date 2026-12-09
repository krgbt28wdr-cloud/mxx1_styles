package io.mxx1.styles;

import java.util.List;

public final class StyleRegistry {
    private StyleRegistry() {}

    /**
     * Neuen Style hinzufuegen:
     * 1) Eintrag hier ergaenzen
     * 2) Ordner src/main/resources/resourcepacks/<id>/ mit pack.mcmeta + assets/ anlegen
     */
    public static final List<Style> STYLES = List.of(
        new Style("pink_sword", "Pink Diamond Sword", "Swords"),
        new Style("gold_sword", "Golden Diamond Sword", "Swords")
    );
}
