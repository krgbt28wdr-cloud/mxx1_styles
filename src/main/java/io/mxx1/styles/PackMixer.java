package io.mxx1.styles;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.resource.ResourcePackProfile;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Liest Resource Packs (Ordner oder ZIP) aus  .minecraft/mxx1_styles/packs/
 * und baut daraus ein gemischtes Pack  .minecraft/resourcepacks/Mxx1_Mix/ ,
 * in dem du pro Bereich (Schwerter, Feuer, Himmel, ...) ein anderes Pack wählen kannst.
 * Animierte Texturen (.mcmeta) werden mitkopiert.
 */
public final class PackMixer {
    private PackMixer() {}

    public record Part(String id, String label, Pattern pattern) {}

    private static final String E = "assets/minecraft/";
    private static final String ITEM = "(textures/item|models/item|items)/";
    private static final String EXT = "\\.(png|png\\.mcmeta|json)";

    private static Part part(String id, String label, String regex) {
        return new Part(id, label, Pattern.compile(regex));
    }

    /** Reihenfolge zählt: die erste passende Regel gewinnt, "other" fängt den Rest. */
    public static final List<Part> PARTS = List.of(
        part("swords", "Schwerter", E + ITEM + "[a-z]+_sword" + EXT),
        part("tools", "Werkzeuge", E + ITEM + "[a-z]+_(pickaxe|axe|shovel|hoe)" + EXT),
        part("mace", "Mace", E + ITEM + "mace[a-z_0-9]*" + EXT),
        part("bows", "Bogen und Armbrust", E + ITEM + "(bow|crossbow)[a-z_0-9]*" + EXT),
        part("armor", "Rüstung", E + "(" + ITEM + "[a-z]+_(helmet|chestplate|leggings|boots)" + EXT
            + "|textures/entity/equipment/.*|textures/models/armor/.*|equipment/.*)"),
        part("fire", "Feuer", E + "textures/block/(soul_)?fire_[01]\\.(png|png\\.mcmeta)"),
        part("crystal", "Kristalle", E + "textures/entity/end_crystal/.*"),
        part("sky", "Himmel", E + "textures/environment/.*"),
        part("gui", "Inventar und Menüs", E + "textures/gui/.*"),
        part("particles", "Partikel", E + "textures/particle/.*"),
        part("sounds", "Sounds", E + "(sounds/.*|sounds\\.json)"),
        part("other", "Sonstiges", ".*")
    );

    private static final String MIX_NAME = "Mxx1_Mix";

    public static Path rootDir() {
        return FabricLoader.getInstance().getGameDir().resolve("mxx1_styles");
    }

    public static Path packsDir() {
        return rootDir().resolve("packs");
    }

    private static Path outDir() {
        return FabricLoader.getInstance().getGameDir().resolve("resourcepacks").resolve(MIX_NAME);
    }

    /** Legt Ordner an und kopiert beim ersten Start die Beispiel-Packs aus der Mod. */
    public static void init() {
        try {
            Files.createDirectories(packsDir());
            if (!sources().isEmpty()) return;
            FabricLoader.getInstance().getModContainer(Mxx1StylesClient.MOD_ID)
                .flatMap(c -> c.findPath("resourcepacks"))
                .ifPresent(root -> {
                    try (Stream<Path> walk = Files.walk(root)) {
                        for (Path p : (Iterable<Path>) walk::iterator) {
                            String rel = root.relativize(p).toString();
                            if (rel.isEmpty()) continue;
                            Path target = packsDir().resolve(rel);
                            if (Files.isDirectory(p)) Files.createDirectories(target);
                            else Files.copy(p, target, StandardCopyOption.REPLACE_EXISTING);
                        }
                    } catch (IOException e) {
                        Mxx1StylesClient.LOGGER.warn("Beispiel-Packs konnten nicht kopiert werden", e);
                    }
                });
        } catch (IOException e) {
            Mxx1StylesClient.LOGGER.warn("Ordner konnten nicht angelegt werden", e);
        }
    }

    /** Namen aller Packs im packs-Ordner (Ordner oder .zip, ohne Endung). */
    public static List<String> sources() {
        List<String> list = new ArrayList<>();
        try (Stream<Path> s = Files.list(packsDir())) {
            s.forEach(p -> {
                String n = p.getFileName().toString();
                if (Files.isDirectory(p)) list.add(n);
                else if (n.toLowerCase(Locale.ROOT).endsWith(".zip")) list.add(n.substring(0, n.length() - 4));
            });
        } catch (IOException ignored) {}
        list.sort(String.CASE_INSENSITIVE_ORDER);
        return list;
    }

    private record Src(Path root, FileSystem fs) implements AutoCloseable {
        @Override
        public void close() throws IOException {
            if (fs != null) fs.close();
        }
    }

    private static Src open(String name) throws IOException {
        Path dir = packsDir().resolve(name);
        Path root;
        FileSystem fs = null;
        if (Files.isDirectory(dir)) {
            root = dir;
        } else {
            Path zip = packsDir().resolve(name + ".zip");
            fs = FileSystems.newFileSystem(zip, (ClassLoader) null);
            root = fs.getPath("/");
        }
        if (!Files.isDirectory(root.resolve("assets"))) {
            // ZIP enthält evtl. einen zusätzlichen Ordner
            try (Stream<Path> s = Files.list(root)) {
                Optional<Path> sub = s.filter(p -> Files.isDirectory(p.resolve("assets"))).findFirst();
                if (sub.isPresent()) root = sub.get();
            }
        }
        return new Src(root, fs);
    }

    private static Part classify(String rel) {
        for (Part p : PARTS) {
            if (p.pattern().matcher(rel).matches()) return p;
        }
        return PARTS.get(PARTS.size() - 1);
    }

    private static void deleteRecursive(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (Stream<Path> w = Files.walk(dir)) {
            List<Path> all = w.sorted(Comparator.reverseOrder()).toList();
            for (Path p : all) Files.deleteIfExists(p);
        }
    }

    private static void copyPart(Part part, String name, Path out) throws IOException {
        try (Src src = open(name)) {
            Path assets = src.root().resolve("assets");
            if (!Files.isDirectory(assets)) return;
            List<Path> files;
            try (Stream<Path> w = Files.walk(assets)) {
                files = w.filter(Files::isRegularFile).toList();
            }
            for (Path f : files) {
                String rel = src.root().relativize(f).toString().replace('\\', '/');
                if (classify(rel) != part) continue;
                Path target = out.resolve(rel);
                Files.createDirectories(target.getParent());
                Files.copy(f, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    /** Baut das gemischte Pack aus der Auswahl (Bereich -> Pack-Name). */
    public static void build(Map<String, String> selection) throws IOException {
        Path out = outDir();
        deleteRecursive(out);
        Files.createDirectories(out);
        Files.writeString(out.resolve("pack.mcmeta"),
            "{\"pack\":{\"pack_format\":75,\"description\":\"Mxx1_ Styles Mix\"}}");
        for (Part part : PARTS) {
            String src = selection.get(part.id());
            if (src == null || src.isEmpty()) continue;
            copyPart(part, src, out);
        }
    }

    /** Schaltet das gemischte Pack ein/aus und lädt die Ressourcen neu. */
    public static void enable(boolean on) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ResourcePackManager manager = mc.getResourcePackManager();
        manager.scanPacks();
        String id = null;
        for (ResourcePackProfile p : manager.getProfiles()) {
            if (p.getId().equals("file/" + MIX_NAME)) id = p.getId();
        }
        if (id == null) {
            Mxx1StylesClient.LOGGER.warn("Mix-Pack nicht gefunden");
            return;
        }
        boolean wasOn = manager.getEnabledIds().contains(id);
        List<String> ids = new ArrayList<>(manager.getEnabledIds());
        ids.remove(id);
        if (on) ids.add(id); // am Ende = höchste Priorität
        manager.setEnabledProfiles(ids);
        mc.options.refreshResourcePacks(manager);
        if (wasOn && on) mc.reloadResources(); // gleiche Liste, aber neuer Inhalt
    }
}
