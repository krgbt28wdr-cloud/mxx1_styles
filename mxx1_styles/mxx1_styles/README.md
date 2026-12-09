# Mxx1_ Styles (Fabric, Minecraft 1.21.11, clientseitig)

Taste **M** oeffnet das Styles-Menue. Ein Klick aktiviert einen Style (ein eingebautes
Resource Pack) und laedt die Ressourcen neu. Pro Kategorie ist nur ein Style aktiv.

## Jar bauen ohne eigene Entwicklungsumgebung
1. Auf github.com ein neues Repository anlegen und den Inhalt dieses Ordners hochladen
   (inkl. des versteckten Ordners .github).
2. Tab "Actions" -> "Build Mod" -> der Build startet automatisch.
3. Nach ein paar Minuten im Lauf unter "Artifacts" `mxx1_styles-jar` herunterladen,
   entpacken, die .jar in den mods-Ordner legen.

## Lokal bauen
JDK 21 + Gradle 9.2.1: `gradle build` -> Jar in build/libs/ (nicht die -sources.jar).

## Neuen Style hinzufuegen
1. Eintrag in `StyleRegistry.java`
2. Ordner `src/main/resources/resourcepacks/<id>/` mit `pack.mcmeta` und `assets/...`
