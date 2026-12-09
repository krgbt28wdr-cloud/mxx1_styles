package io.mxx1.styles;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Laedt Texturen direkt aus einem Pack (Ordner/ZIP) und macht daraus ein 16x16-Vorschaubild
 * (ARGB-Pixel), das im Menue gezeichnet wird. Animierte Texturen: erstes Bild.
 */
public final class Previews {
    private Previews() {}

    private static final int[] NONE = new int[0];
    private static final Map<String, int[]> CACHE = new HashMap<>();

    /** Liefert 256 ARGB-Pixel oder null, wenn das Pack diese Textur nicht enthaelt. */
    public static int[] get(String pack, String... paths) {
        if (pack == null || pack.isEmpty() || paths == null) return null;
        for (String path : paths) {
            if (path == null) continue;
            int[] px = load(pack, path);
            if (px != NONE) return px;
        }
        return null;
    }

    private static int[] load(String pack, String path) {
        String key = pack + "|" + path;
        int[] cached = CACHE.get(key);
        if (cached != null) return cached;
        int[] result = NONE;
        try {
            byte[] data = PackMixer.read(pack, "assets/minecraft/" + path);
            if (data != null) {
                BufferedImage img = ImageIO.read(new ByteArrayInputStream(data));
                if (img != null) {
                    int w = img.getWidth();
                    int h = Math.min(img.getHeight(), w); // Streifen: nur erstes Bild
                    int[] out = new int[256];
                    for (int y = 0; y < 16; y++) {
                        for (int x = 0; x < 16; x++) {
                            out[y * 16 + x] = img.getRGB(x * w / 16, y * h / 16);
                        }
                    }
                    result = out;
                }
            }
        } catch (Exception ignored) {
            // kaputte Datei -> keine Vorschau
        }
        CACHE.put(key, result);
        return result;
    }

    /** Muss aufgerufen werden, wenn sich Dateien in den Packs aendern koennten (Menue wird geoeffnet). */
    public static void clear() {
        CACHE.clear();
    }
}
