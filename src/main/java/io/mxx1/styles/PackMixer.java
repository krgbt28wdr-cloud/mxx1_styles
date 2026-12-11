package io.mxx1.styles;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.resource.ResourcePackProfile;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Liest Resource Packs (Ordner oder ZIP) aus  .minecraft/mxx1_styles/packs/
 * und baut daraus ein gemischtes Pack  .minecraft/resourcepacks/Mxx1_Mix/ ,
 * in dem du pro Bereich (Schwerter, Gapple, Obsidian, Dirt, ...) ein anderes Pack waehlen kannst.
 * Dazu kommen eigene Einzel-Eintraege (beliebiger Item-/Block-Name).
 * Animierte Texturen (.mcmeta) werden mitkopiert.
 */
public final class PackMixer {
    private PackMixer() {}

    /**
     * icon = Item-ID als Ersatz-Symbol, preview = Eintrag fuer das Vorschaubild,
     * items = alle Eintraege, die in der Detailansicht gezeigt werden
     * (Name wie "diamond_sword" oder "path:textures/...png").
     */
    public record Part(String id, String label, String icon, String preview, List<String> items, Pattern pattern) {}

    private static final String E = "assets/minecraft/";
    private static final String ITEM = "(textures/item|models/item|items)/";
    private static final String EXT = "\\.(png|png\\.mcmeta|json)";
    private static final String BOTH = "(textures/(item|block)|models/(item|block)|items|blockstates)/";
    private static final String SUFFIX =
        "(_(top|side|bottom|front|front_on|snow|overlay|side_overlay|on|off|0|1|2|3|pulling_[012]))?";

    private static final List<String> MATS = List.of("wooden", "stone", "iron", "golden", "diamond", "netherite");
    private static final List<String> ARMOR_MATS = List.of("leather", "chainmail", "iron", "golden", "diamond", "netherite");

    private static List<String> combine(List<String> a, List<String> b) {
        List<String> out = new ArrayList<>();
        for (String x : a) for (String y : b) out.add(x + "_" + y);
        return out;
    }

    private static List<String> armorItems() {
        List<String> l = combine(ARMOR_MATS, List.of("helmet", "chestplate", "leggings", "boots"));
        l.add("turtle_helmet");
        return l;
    }

    private static Part raw(String id, String label, String icon, String preview, List<String> items, String regex) {
        return new Part(id, label, icon, preview, items, Pattern.compile(regex));
    }

    /** Teil aus Item-/Block-Namen (genau, mit erlaubten Endungen wie _top, _side ...). */
    private static Part names(String id, String label, String icon, String names) {
        List<String> items = List.of(names.split("\\|"));
        return new Part(id, label, icon, items.get(0), items,
            Pattern.compile(E + BOTH + "(" + names + ")" + SUFFIX + EXT));
    }

    /** Reihenfolge zaehlt: die erste passende Regel gewinnt, "other" faengt den Rest. */
    public static final List<Part> PARTS = List.of(
        // --- Waffen und Ausruestung ---
        raw("swords", "Schwerter", "diamond_sword", "diamond_sword", combine(MATS, List.of("sword")),
            E + ITEM + "[a-z]+_sword" + EXT),
        raw("tools", "Werkzeuge", "diamond_pickaxe", "diamond_pickaxe",
            combine(MATS, List.of("pickaxe", "axe", "shovel", "hoe")),
            E + ITEM + "[a-z]+_(pickaxe|axe|shovel|hoe)" + EXT),
        raw("mace", "Mace", "mace", "mace", List.of("mace"), E + ITEM + "mace[a-z_0-9]*" + EXT),
        raw("bows", "Bogen und Armbrust", "bow", "bow",
            List.of("bow", "bow_pulling_0", "bow_pulling_1", "bow_pulling_2", "crossbow_standby",
                "crossbow_pulling_0", "crossbow_pulling_1", "crossbow_pulling_2", "crossbow_arrow", "crossbow_firework"),
            E + ITEM + "(bow|crossbow)[a-z_0-9]*" + EXT),
        raw("armor", "Rüstung", "diamond_chestplate", "diamond_chestplate", armorItems(),
            E + "(" + ITEM + "[a-z]+_(helmet|chestplate|leggings|boots)" + EXT
            + "|textures/entity/equipment/.*|textures/models/armor/.*|equipment/.*)"),
        names("shield", "Schild", "shield", "shield"),
        names("totem", "Totem", "totem_of_undying", "totem_of_undying"),
        // --- PvP-Items ---
        names("gapple", "Gapple", "golden_apple", "golden_apple|enchanted_golden_apple"),
        names("pearl", "Enderperle", "ender_pearl", "ender_pearl|ender_eye"),
        raw("crystal", "Kristalle", "end_crystal", "end_crystal", List.of("end_crystal"),
            E + "(textures/entity/end_crystal/.*|" + ITEM + "end_crystal" + EXT + ")"),
        names("potions", "Tränke", "potion", "potion|splash_potion|lingering_potion|glass_bottle|experience_bottle"),
        names("food", "Essen", "cooked_beef", "cooked_beef|apple|bread|cooked_porkchop|cooked_chicken|carrot|golden_carrot|baked_potato"),
        names("gems", "Erze und Barren", "diamond", "diamond|emerald|netherite_ingot|netherite_scrap|iron_ingot|gold_ingot|copper_ingot|coal|redstone|lapis_lazuli|amethyst_shard|quartz"),
        // --- Bloecke ---
        names("obsidian", "Obsidian", "obsidian", "obsidian|crying_obsidian"),
        names("dirt", "Dirt", "dirt", "dirt|coarse_dirt|rooted_dirt"),
        names("grass", "Gras", "grass_block", "grass_block|short_grass|tall_grass_top|tall_grass_bottom|fern|podzol|mycelium"),
        names("stone", "Stein", "stone", "stone|cobblestone|mossy_cobblestone|stone_bricks|smooth_stone|deepslate|cobbled_deepslate"),
        names("sand", "Sand und Kies", "sand", "sand|red_sand|sandstone|red_sandstone|gravel"),
        names("wood", "Holz", "oak_log", "oak_log|oak_planks|spruce_log|spruce_planks|birch_log|birch_planks|dark_oak_log|dark_oak_planks|jungle_log|jungle_planks|acacia_log|acacia_planks"),
        names("leaves", "Laub", "oak_leaves", "oak_leaves|spruce_leaves|birch_leaves|jungle_leaves|acacia_leaves|dark_oak_leaves"),
        names("glass", "Glas", "glass", "glass|glass_pane_top|white_stained_glass|tinted_glass"),
        names("ores", "Erze", "diamond_ore", "diamond_ore|deepslate_diamond_ore|iron_ore|deepslate_iron_ore|gold_ore|deepslate_gold_ore|coal_ore|deepslate_coal_ore|emerald_ore|deepslate_emerald_ore|redstone_ore|deepslate_redstone_ore|lapis_ore|deepslate_lapis_ore|copper_ore|deepslate_copper_ore|nether_gold_ore|nether_quartz_ore|ancient_debris"),
        names("valueblocks", "Wertblöcke", "diamond_block", "diamond_block|netherite_block|iron_block|gold_block|emerald_block|lapis_block|redstone_block|coal_block|copper_block|amethyst_block"),
        names("nether", "Nether", "netherrack", "netherrack|nether_bricks|soul_sand|soul_soil|blackstone|glowstone|magma|nether_wart_block|crimson_nylium|warped_nylium"),
        names("end", "End", "end_stone", "end_stone|end_stone_bricks|purpur_block|end_portal_frame"),
        names("tnt", "TNT", "tnt", "tnt"),
        names("bedrock", "Bedrock", "bedrock", "bedrock"),
        names("workstations", "Werkbank und Öfen", "crafting_table", "crafting_table|furnace|blast_furnace|smoker|anvil"),
        names("liquids", "Wasser und Lava", "water_bucket", "lava_still|lava_flow|water_still|water_flow|water_overlay"),
        names("ice", "Eis und Schnee", "ice", "ice|packed_ice|blue_ice|snow|powder_snow"),
        // --- Umgebung und Oberflaeche ---
        raw("fire", "Feuer", "flint_and_steel", "path:textures/block/fire_0.png",
            List.of("path:textures/block/fire_0.png", "path:textures/block/fire_1.png",
                "path:textures/block/soul_fire_0.png", "path:textures/block/soul_fire_1.png"),
            E + "textures/block/(soul_)?fire_[01]\\.(png|png\\.mcmeta)"),
        raw("sky", "Himmel", "clock", "path:textures/environment/sun.png",
            List.of("path:textures/environment/sun.png", "path:textures/environment/moon_phases.png"),
            E + "textures/environment/.*"),
        raw("gui", "Inventar und Menüs", "chest", null, List.of(), E + "textures/gui/.*"),
        raw("particles", "Partikel", "blaze_powder", "path:textures/particle/flame.png",
            List.of("path:textures/particle/flame.png", "path:textures/particle/heart.png",
                "path:textures/particle/soul.png", "path:textures/particle/glint.png"),
            E + "textures/particle/.*"),
        raw("sounds", "Sounds", "note_block", null, List.of(), E + "(sounds/.*|sounds\\.json)"),
        raw("other", "Sonstiges", "grass_block", null, List.of(), ".*")
    );

    /** Moegliche Texturpfade fuer einen Eintrag (Item oder Block oder direkter Pfad). */
    public static String[] previewPaths(String entry) {
        if (entry == null) return null;
        if (entry.startsWith("path:")) return new String[] { entry.substring(5) };
        return new String[] {
            "textures/item/" + entry + ".png",
            "textures/block/" + entry + ".png",
            "textures/block/" + entry + "_top.png",
            "textures/block/" + entry + "_front.png",
            "textures/block/" + entry + "_side.png"
        };
    }

    /** Liest eine Datei (relativ zum Pack-Root, mit /) aus einem Pack; null wenn nicht vorhanden. */
    public static byte[] read(String pack, String rel) {
        try (Src src = open(pack)) {
            Path f = src.root().resolve(rel);
            if (Files.isRegularFile(f)) return Files.readAllBytes(f);
        } catch (Exception ignored) {}
        return null;
    }

    /** Marker: "Basic" = Standard-Textur von Minecraft (kein Pack). */
    public static final String BASIC = "@basic";

    private static final Map<String, Set<String>> INDEX = new HashMap<>();

    public static void clearCache() {
        INDEX.clear();
    }

    /** Alle Dateipfade unter assets/ eines Packs (einmal gelesen, dann gemerkt). */
    private static Set<String> index(String pack) {
        Set<String> set = INDEX.get(pack);
        if (set != null) return set;
        set = new HashSet<>();
        try (Src src = open(pack)) {
            Path assets = src.root().resolve("assets");
            if (Files.isDirectory(assets)) {
                try (Stream<Path> w = Files.walk(assets)) {
                    for (Path f : (Iterable<Path>) w.filter(Files::isRegularFile)::iterator) {
                        set.add(src.root().relativize(f).toString().replace('\\', '/'));
                    }
                }
            }
        } catch (Exception ignored) {}
        INDEX.put(pack, set);
        return set;
    }

    /** Hat das Pack diese Datei? (rel z. B. "assets/minecraft/textures/item/diamond_sword.png") */
    public static boolean has(String pack, String rel) {
        return index(pack).contains(rel);
    }

    /** Liest die echte Minecraft-Standarddatei (aus dem Spiel selbst); null wenn nicht gefunden. */
    public static byte[] readVanilla(String rel) {
        try (java.io.InputStream in = MinecraftClient.class.getResourceAsStream("/" + rel)) {
            return in == null ? null : in.readAllBytes();
        } catch (Exception e) {
            return null;
        }
    }

    private static void deleteMatching(Path out, Pattern p) throws IOException {
        List<Path> files;
        try (Stream<Path> w = Files.walk(out)) {
            files = w.filter(Files::isRegularFile).toList();
        }
        for (Path f : files) {
            String rel = out.relativize(f).toString().replace('\\', '/');
            if (p.matcher(rel).matches()) Files.deleteIfExists(f);
        }
    }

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
            // ZIP enthaelt evtl. einen zusaetzlichen Ordner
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

    /** Kopiert alle Dateien eines Packs, deren Pfad (relativ, mit /) den Filter erfuellt. */
    private static void copyFiles(String name, Path out, Predicate<String> filter) throws IOException {
        try (Src src = open(name)) {
            Path assets = src.root().resolve("assets");
            if (!Files.isDirectory(assets)) return;
            List<Path> files;
            try (Stream<Path> w = Files.walk(assets)) {
                files = w.filter(Files::isRegularFile).toList();
            }
            for (Path f : files) {
                String rel = src.root().relativize(f).toString().replace('\\', '/');
                if (!filter.test(rel)) continue;
                Path target = out.resolve(rel);
                Files.createDirectories(target.getParent());
                Files.copy(f, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    public static boolean validName(String n) {
        return n != null && n.matches("[a-z0-9_]{1,64}");
    }

    /** Baut das gemischte Pack: erst die Bereiche, danach die eigenen Eintraege (die gewinnen). */
    public static void build(Map<String, String> selection, Map<String, String> custom) throws IOException {
        Path out = outDir();
        deleteRecursive(out);
        Files.createDirectories(out);
        Files.writeString(out.resolve("pack.mcmeta"),
            "{\"pack\":{\"pack_format\":75,\"description\":\"Mxx1_ Styles Mix\"}}");
        for (Part part : PARTS) {
            String src = selection.get(part.id());
            if (src == null || src.isEmpty()) continue;
            copyFiles(src, out, rel -> classify(rel) == part);
        }
        for (Map.Entry<String, String> e : custom.entrySet()) {
            String src = e.getValue();
            if (src == null || src.isEmpty() || !validName(e.getKey())) continue;
            Pattern p = Pattern.compile(E + BOTH + e.getKey() + SUFFIX + EXT);
            if (src.equals(BASIC)) {
                deleteMatching(out, p); // Basic erzwingen: Pack-Dateien fuer dieses Item entfernen
            } else {
                copyFiles(src, out, rel -> p.matcher(rel).matches());
            }
        }
    }

    /** Schaltet das gemischte Pack ein/aus und laedt die Ressourcen neu. */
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
        if (on) ids.add(id); // am Ende = hoechste Prioritaet
        manager.setEnabledProfiles(ids);
        mc.options.refreshResourcePacks(manager);
        if (wasOn && on) mc.reloadResources(); // gleiche Liste, aber neuer Inhalt
    }
}
