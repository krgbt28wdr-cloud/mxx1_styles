# Mxx1_ Styles (Fabric, Minecraft 1.21.11, clientseitig)

Taste **M** oeffnet das Menue (dunkles Design, Farben aenderbar).

## Tabs
(Neu: abgerundetes, groesseres Menue; Beispiel-Symbole; Test der Effekte an dir selbst)
- **Texturen**: Pro Bereich (Schwerter, Mace, Feuer, Himmel, ...) ein anderes Pack waehlen.
  Auf *Anwenden* klicken -> Mod baut daraus ein gemischtes Pack und laedt neu.
  Animierte Texturen (.mcmeta) werden mitgenommen.
- **Eigene**: Beliebigen Item-/Blocknamen eintippen (z. B. bedrock) und ein Pack dafuer waehlen.
- **Effekte**: Kill-Animation und Mace-Animation waehlen, Test-Buttons.
- **Farben**: Menue-Farbe und Effekt-Farbe (RGB-Regler).

## Eigene Packs
Ordner `.minecraft/mxx1_styles/packs/` : Resource Packs als Ordner oder ZIP hineinlegen
(oder im Menue auf "Ordner oeffnen"). Beim ersten Start werden zwei Beispiel-Packs angelegt.

## Jar bauen
Ueber GitHub Actions (siehe .github/workflows/build.yml) oder lokal mit Gradle 9.2.1: `gradle build`.

## Detailansicht
Bei jedem Bereich auf "Ansehen" klicken: Du siehst jedes Item (z. B. alle Schwerter) in grossen Pixeln,
nur wenn mindestens ein Pack in mxx1_styles/packs es aendert - plus die Basic-Textur von Minecraft.
Ein Klick waehlt die Variante fuer genau dieses Item.
