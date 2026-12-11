package io.mxx1.styles;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Laedt Texturen aus einem Pack (Ordner/ZIP) oder die echten Minecraft-Standardtexturen
 * (pack = PackMixer.BASIC) und macht daraus ein Pixelbild (bis 32x32, ARGB).
 * Animierte Texturen: erstes Bild.
 */
public final class Previews {
    private Previews() {}

    /** n x n Pixel (Zeile fuer Zeile); hash = Pruefsumme der Originaldatei; path = gefundener Pfad. */
    public record Img(int n, int[] px, int hash, String path) {}

    private static final Img NONE = new Img(0, new int[0], 0, "");
    private static final Map<String, Img> CACHE = new HashMap<>();

    /** Erste vorhandene Textur aus den Pfaden, sonst null. */
    public static Img get(String pack, String... paths) {
        if (pack == null || pack.isEmpty() || paths == null) return null;
        for (String path : paths) {
            if (path == null) continue;
            Img img = load(pack, path);
            if (img != NONE) return img;
        }
        return null;
    }

    private static Img load(String pack, String path) {
        String key = pack + "|" + path;
        Img cached = CACHE.get(key);
        if (cached != null) return cached;
        Img result = NONE;
        try {
            String rel = "assets/minecraft/" + path;
            byte[] data;
            if (PackMixer.BASIC.equals(pack)) data = PackMixer.readVanilla(rel);
            else data = PackMixer.has(pack, rel) ? PackMixer.read(pack, rel) : null;
            if (data != null) {
                BufferedImage img = ImageIO.read(new ByteArrayInputStream(data));
                if (img != null) {
                    int w = img.getWidth();
                    int h = Math.min(img.getHeight(), w); // Streifen: nur erstes Bild
                    int n = Math.max(1, Math.min(w, 32));
                    int[] out = new int[n * n];
                    for (int y = 0; y < n; y++) {
                        for (int x = 0; x < n; x++) {
                            out[y * n + x] = img.getRGB(x * w / n, y * h / n);
                        }
                    }
                    result = new Img(n, out, Arrays.hashCode(data), path);
                }
            }
        } catch (Exception ignored) {
            // kaputte Datei -> keine Vorschau
        }
        CACHE.put(key, result);
        return result;
    }

    public static void clear() {
        CACHE.clear();
        PackMixer.clearCache();
    }
}
