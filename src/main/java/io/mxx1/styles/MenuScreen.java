package io.mxx1.styles;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Modernes Menue: Seitenleiste links, Inhalt rechts, scrollbar (Mausrad).
 * Alle Klickflaechen sind normale Buttons; ihr Aussehen wird danach darueber gezeichnet.
 */
public class MenuScreen extends Screen {
    private static final int BG = 0xFF16121F;
    private static final int SIDE = 0xFF0F0C16;
    private static final int CARD = 0xFF1E1829;
    private static final int CARD_HOVER = 0xFF2A2338;
    private static final int DARK = 0xFF120F19;
    private static final int GRAY = 0xFF9A93A8;

    private static int tab = 0;
    private static int scroll = 0;
    private static String customInput = "";
    private static PackMixer.Part browsePart = null;

    private interface Painter {
        void paint(DrawContext ctx, int x, int y, int w, int h, boolean hover);
    }

    private static final class Card {
        final ClickableWidget w;
        final Painter painter;
        final boolean scrolls;
        final int baseY;

        Card(ClickableWidget w, Painter painter, boolean scrolls, int baseY) {
            this.w = w;
            this.painter = painter;
            this.scrolls = scrolls;
            this.baseY = baseY;
        }
    }

    private record Variant(String pack, Previews.Img img) {}
    private record Block(String entry, List<Variant> variants, int baseY) {}

    private final List<Card> cards = new ArrayList<>();
    private final List<Block> blocks = new ArrayList<>();
    private final long openTime = System.currentTimeMillis();
    private boolean initialized = false;
    private String status = "";

    private int px, py, pw, ph, cx, cw, top, bottom, viewTop, maxScroll;
    private final int sideW = 108;

    public MenuScreen(Screen parent) {
        super(Text.literal("Mxx1_ Styles"));
        this.parent = parent;
    }

    private final Screen parent;

    private static int accent() {
        return Config.get().accent & 0xFFFFFF;
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * t + ((b >> 16) & 255) * (1 - t));
        int g = (int) (((a >> 8) & 255) * t + ((b >> 8) & 255) * (1 - t));
        int bl = (int) ((a & 255) * t + (b & 255) * (1 - t));
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    // ----------------------------------------------------------------- Aufbau

    private ButtonWidget add(int x, int y, int w, int h, Runnable r) {
        ButtonWidget b = ButtonWidget.builder(Text.empty(), bb -> r.run()).dimensions(x, y, w, h).build();
        addDrawableChild(b);
        return b;
    }

    private void card(ClickableWidget w, Painter p) {
        cards.add(new Card(w, p, false, 0));
    }

    private void scrollCard(ClickableWidget w, int baseY, Painter p) {
        cards.add(new Card(w, p, true, baseY));
    }

    @Override
    protected void init() {
        if (!initialized) {
            Previews.clear();
            initialized = true;
        }
        cards.clear();
        blocks.clear();
        pw = Math.min(width - 12, 500);
        ph = Math.min(height - 8, 300);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        cx = px + sideW + 12;
        cw = pw - sideW - 24;
        top = py + 40;
        bottom = py + ph - 12;
        viewTop = top;
        maxScroll = 0;

        initSidebar();
        switch (tab) {
            case 0 -> {
                if (browsePart != null) initBrowse();
                else initMix();
            }
            case 1 -> initCustom();
            case 2 -> initEffects();
            default -> initColors();
        }
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        applyScroll();
    }

    private void applyScroll() {
        for (Card c : cards) {
            if (!c.scrolls) continue;
            int y = viewTop + c.baseY - scroll;
            c.w.setY(y);
            c.w.visible = y >= viewTop && y + c.w.getHeight() <= bottom;
            c.w.active = c.w.visible;
        }
    }

    private void initSidebar() {
        String[] names = {"Texturen", "Eigene", "Effekte", "Farben"};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            ButtonWidget b = add(px + 8, py + 46 + i * 28, sideW - 16, 24, () -> {
                tab = idx;
                scroll = 0;
                browsePart = null;
                clearAndInit();
            });
            card(b, (ctx, x, y, w, h, hover) -> {
                boolean sel = idx == tab;
                int bg = sel ? mix(accent(), SIDE, 0.28f) : hover ? 0xFF1B1626 : SIDE;
                roundedFill(ctx, x, y, x + w, y + h, 6, bg);
                if (sel) ctx.fill(x, y + 5, x + 3, y + h - 5, 0xFF000000 | accent());
                txt(ctx, names[idx], x + 12, y + 8, sel ? 0xFFFFFFFF : GRAY);
            });
        }

        Config cfg = Config.get();
        ButtonWidget apply = add(px + 8, py + ph - 62, sideW - 16, 24, () -> {
            try {
                Config.save();
                PackMixer.build(cfg.selection, cfg.custom);
                boolean any = cfg.selection.values().stream().anyMatch(v -> !v.isEmpty())
                    || cfg.custom.values().stream().anyMatch(v -> !v.isEmpty());
                PackMixer.enable(any);
                status = "Angewendet!";
            } catch (Exception e) {
                status = "Fehler: " + e.getMessage();
                Mxx1StylesClient.LOGGER.warn("Anwenden fehlgeschlagen", e);
            }
        });
        card(apply, (ctx, x, y, w, h, hover) -> {
            roundedFill(ctx, x, y, x + w, y + h, 6, hover ? mix(accent(), 0xFFFFFF, 0.85f) : 0xFF000000 | accent());
            ctr(ctx, "Anwenden", x + w / 2, y + 8, 0xFF0B0812);
        });

        ButtonWidget folder = add(px + 8, py + ph - 34, sideW - 16, 22,
            () -> Util.getOperatingSystem().open(PackMixer.packsDir().toUri()));
        card(folder, (ctx, x, y, w, h, hover) -> {
            roundedFill(ctx, x, y, x + w, y + h, 6, hover ? CARD_HOVER : CARD);
            ctr(ctx, "Ordner öffnen", x + w / 2, y + 7, 0xFFFFFFFF);
        });
    }

    // ----------------------------------------------------------- Texturen-Liste

    private void initMix() {
        Config cfg = Config.get();
        List<String> sources = PackMixer.sources();
        List<PackMixer.Part> parts = PackMixer.PARTS;
        int rowH = 34;
        int rowW = cw - 10;

        for (int i = 0; i < parts.size(); i++) {
            PackMixer.Part part = parts.get(i);
            String cur = cfg.selection.getOrDefault(part.id(), "");
            int mixed = 0;
            for (String it : part.items()) {
                String v = cfg.custom.get(it);
                if (!it.startsWith("path:") && v != null && !v.isEmpty()) mixed++;
            }
            boolean sel = !cur.isEmpty() || mixed > 0;
            String sub = !cur.isEmpty() ? cur : mixed > 0 ? "Einzeln gewählt (" + mixed + ")" : "Basic";
            String[] paths = PackMixer.previewPaths(part.preview());
            Previews.Img img = !cur.isEmpty() ? Previews.get(cur, paths) : null;
            if (img == null) img = Previews.get(PackMixer.BASIC, paths);
            final Previews.Img fimg = img;

            boolean hasItems = !part.items().isEmpty();
            int cycW = hasItems ? rowW - 78 : rowW;
            ButtonWidget b = add(cx, top, cycW, 30, () -> {
                cycleMap(cfg.selection, part.id(), cur, sources, false);
                clearAndInit();
            });
            scrollCard(b, i * rowH, (ctx, x, y, w, h, hover) -> {
                roundedFill(ctx, x, y, x + w, y + h, 6, hover ? CARD_HOVER : CARD);
                if (sel) ctx.fill(x, y + 6, x + 3, y + h - 6, 0xFF000000 | accent());
                drawIcon(ctx, x + 10, y + 7, fimg, part.icon());
                txt(ctx, part.label(), x + 34, y + 6, 0xFFFFFFFF);
                txt(ctx, textRenderer.trimToWidth(sub, w - 44), x + 34, y + 17, sel ? 0xFF000000 | accent() : GRAY);
            });

            if (hasItems) {
                ButtonWidget v = add(cx + rowW - 72, top, 72, 30, () -> {
                    browsePart = part;
                    scroll = 0;
                    clearAndInit();
                });
                scrollCard(v, i * rowH, (ctx, x, y, w, h, hover) -> {
                    roundedFill(ctx, x, y, x + w, y + h, 6, hover ? mix(accent(), CARD, 0.4f) : CARD);
                    ctr(ctx, "Ansehen >", x + w / 2, y + 11, 0xFF000000 | accent());
                });
            }
        }
        maxScroll = Math.max(0, parts.size() * rowH - (bottom - viewTop));
    }

    // --------------------------------------------------------- Detailansicht

    private String effective(PackMixer.Part part, String entry) {
        Config c = Config.get();
        if (!entry.startsWith("path:")) {
            String v = c.custom.get(entry);
            if (v != null && !v.isEmpty()) return v.equals(PackMixer.BASIC) ? "" : v;
        }
        return c.selection.getOrDefault(part.id(), "");
    }

    private void pickVariant(PackMixer.Part part, String entry, String pack) {
        Config c = Config.get();
        String partSel = c.selection.getOrDefault(part.id(), "");
        if (entry.startsWith("path:")) {
            if (pack.isEmpty()) c.selection.remove(part.id());
            else c.selection.put(part.id(), pack);
            return;
        }
        if (pack.equals(partSel)) {
            c.custom.remove(entry);                 // gleich wie der ganze Bereich -> erben
        } else if (pack.isEmpty()) {
            c.custom.put(entry, PackMixer.BASIC);   // Basic gegen Bereichs-Pack erzwingen
        } else {
            c.custom.put(entry, pack);
        }
    }

    private void initBrowse() {
        PackMixer.Part part = browsePart;
        List<String> sources = PackMixer.sources();

        ButtonWidget back = add(cx, py + 10, 74, 22, () -> {
            browsePart = null;
            scroll = 0;
            clearAndInit();
        });
        card(back, (ctx, x, y, w, h, hover) -> {
            roundedFill(ctx, x, y, x + w, y + h, 6, hover ? CARD_HOVER : CARD);
            ctr(ctx, "< Zurück", x + w / 2, y + 7, 0xFFFFFFFF);
        });

        int tileW = 56, tileH = 62, gap = 6;
        int cols = Math.max(1, (cw - 10 + gap) / (tileW + gap));
        int y = 0;
        for (String entry : part.items()) {
            String[] paths = PackMixer.previewPaths(entry);
            Previews.Img basic = Previews.get(PackMixer.BASIC, paths);
            List<Variant> vars = new ArrayList<>();
            vars.add(new Variant("", basic));
            for (String pack : sources) {
                Previews.Img img = basic != null ? Previews.get(pack, basic.path()) : Previews.get(pack, paths);
                if (img == null) continue;
                if (basic != null && img.hash() == basic.hash()) continue; // unveraendert
                vars.add(new Variant(pack, img));
            }
            if (vars.size() < 2) continue; // kein Pack aendert dieses Item

            blocks.add(new Block(entry, vars, y));
            y += 14;
            String eff = effective(part, entry);
            for (int i = 0; i < vars.size(); i++) {
                Variant v = vars.get(i);
                int tx = cx + (i % cols) * (tileW + gap);
                int ty = y + (i / cols) * (tileH + gap);
                boolean sel = v.pack().equals(eff);
                ButtonWidget b = add(tx, top, tileW, tileH, () -> {
                    pickVariant(part, entry, v.pack());
                    clearAndInit();
                });
                scrollCard(b, ty, (ctx, px0, py0, w, h, hover) -> {
                    roundedFill(ctx, px0, py0, px0 + w, py0 + h, 6, sel ? mix(accent(), CARD, 0.45f) : hover ? CARD_HOVER : CARD);
                    if (sel) {
                        roundedFill(ctx, px0, py0, px0 + w, py0 + 2, 1, 0xFF000000 | accent());
                    }
                    int ix = px0 + (w - 48) / 2;
                    ctx.fill(ix - 1, py0 + 3, ix + 49, py0 + 52, DARK);
                    if (v.img() != null) drawImg(ctx, v.img(), ix, py0 + 3, 48);
                    else drawItemCentered(ctx, entry, ix + 16, py0 + 19);
                    String label = v.pack().isEmpty() ? "Basic" : v.pack();
                    ctr(ctx, textRenderer.trimToWidth(label, w - 4), px0 + w / 2, py0 + 53,
                        sel ? 0xFF000000 | accent() : 0xFFFFFFFF);
                });
            }
            y += ((vars.size() + cols - 1) / cols) * (tileH + gap) + 8;
        }
        maxScroll = Math.max(0, y - (bottom - viewTop));
    }

    // ----------------------------------------------------------------- Eigene

    private void initCustom() {
        Config cfg = Config.get();
        List<String> sources = PackMixer.sources();
        int rowW = cw - 10;
        viewTop = top + 28;

        TextFieldWidget field = new TextFieldWidget(textRenderer, cx, top, rowW - 90, 20, Text.literal("Name"));
        field.setPlaceholder(Text.literal("z. B. diamond_block, bedrock, tnt ..."));
        field.setMaxLength(64);
        field.setText(customInput);
        field.setChangedListener(s -> customInput = s);
        addDrawableChild(field);

        ButtonWidget addBtn = add(cx + rowW - 84, top, 84, 20, () -> {
            String n = customInput.trim().toLowerCase(Locale.ROOT).replace("minecraft:", "").replace(' ', '_');
            if (PackMixer.validName(n)) {
                cfg.custom.putIfAbsent(n, "");
                customInput = "";
                status = "";
            } else {
                status = "Ungültiger Name";
            }
            clearAndInit();
        });
        card(addBtn, (ctx, x, y, w, h, hover) -> {
            roundedFill(ctx, x, y, x + w, y + h, 6, hover ? mix(accent(), 0xFFFFFF, 0.85f) : 0xFF000000 | accent());
            ctr(ctx, "Hinzufügen", x + w / 2, y + 6, 0xFF0B0812);
        });

        List<String> keys = new ArrayList<>(cfg.custom.keySet());
        int rowH = 34;
        for (int i = 0; i < keys.size(); i++) {
            String key = keys.get(i);
            String cur = cfg.custom.getOrDefault(key, "");
            String shown = cur.isEmpty() ? "—" : cur.equals(PackMixer.BASIC) ? "Basic" : cur;
            String[] paths = PackMixer.previewPaths(key);
            Previews.Img img = (cur.isEmpty() || cur.equals(PackMixer.BASIC)) ? null : Previews.get(cur, paths);
            if (img == null) img = Previews.get(PackMixer.BASIC, paths);
            final Previews.Img fimg = img;
            boolean sel = !cur.isEmpty();

            ButtonWidget b = add(cx, top, rowW - 28, 30, () -> {
                cycleMap(cfg.custom, key, cur, sources, true);
                clearAndInit();
            });
            scrollCard(b, i * rowH, (ctx, x, y, w, h, hover) -> {
                roundedFill(ctx, x, y, x + w, y + h, 6, hover ? CARD_HOVER : CARD);
                if (sel) ctx.fill(x, y + 6, x + 3, y + h - 6, 0xFF000000 | accent());
                drawIcon(ctx, x + 10, y + 7, fimg, key);
                txt(ctx, textRenderer.trimToWidth(key, w - 44), x + 34, y + 6, 0xFFFFFFFF);
                txt(ctx, textRenderer.trimToWidth(shown, w - 44), x + 34, y + 17, sel ? 0xFF000000 | accent() : GRAY);
            });
            ButtonWidget x = add(cx + rowW - 24, top, 24, 30, () -> {
                cfg.custom.remove(key);
                clearAndInit();
            });
            scrollCard(x, i * rowH, (ctx, px0, py0, w, h, hover) -> {
                roundedFill(ctx, px0, py0, px0 + w, py0 + h, 6, hover ? 0xFF5A2A35 : CARD);
                ctr(ctx, "X", px0 + w / 2, py0 + 11, 0xFFFF8A8A);
            });
        }
        maxScroll = Math.max(0, keys.size() * rowH - (bottom - viewTop));
    }

    // ---------------------------------------------------------------- Effekte

    private void initEffects() {
        Config cfg = Config.get();
        int rowW = cw - 10;

        ButtonWidget kill = add(cx, top, rowW, 34, () -> {
            cfg.killEffect = (cfg.killEffect + 1) % Effects.KILL.length;
            Config.save();
            clearAndInit();
        });
        card(kill, (ctx, x, y, w, h, hover) -> effectCard(ctx, x, y, w, h, hover,
            "Kill-Animation", "Beim Töten eines Mobs oder Spielers", Effects.KILL[cfg.killEffect]));

        ButtonWidget mace = add(cx, top + 40, rowW, 34, () -> {
            cfg.maceEffect = (cfg.maceEffect + 1) % Effects.MACE.length;
            Config.save();
            clearAndInit();
        });
        card(mace, (ctx, x, y, w, h, hover) -> effectCard(ctx, x, y, w, h, hover,
            "Mace-Animation", "Beim Mace-Treffer im Fall", Effects.MACE[cfg.maceEffect]));

        int half = (rowW - 8) / 2;
        ButtonWidget t1 = add(cx, top + 86, half, 28, () -> Effects.testOnPlayer(false));
        card(t1, (ctx, x, y, w, h, hover) -> {
            roundedFill(ctx, x, y, x + w, y + h, 6, hover ? mix(accent(), CARD, 0.4f) : CARD);
            ctr(ctx, "Kill an mir testen", x + w / 2, y + 10, 0xFF000000 | accent());
        });
        ButtonWidget t2 = add(cx + half + 8, top + 86, half, 28, () -> Effects.testOnPlayer(true));
        card(t2, (ctx, x, y, w, h, hover) -> {
            roundedFill(ctx, x, y, x + w, y + h, 6, hover ? mix(accent(), CARD, 0.4f) : CARD);
            ctr(ctx, "Mace an mir testen", x + w / 2, y + 10, 0xFF000000 | accent());
        });
    }

    private void effectCard(DrawContext ctx, int x, int y, int w, int h, boolean hover,
                            String title, String sub, String value) {
        roundedFill(ctx, x, y, x + w, y + h, 6, hover ? CARD_HOVER : CARD);
        txt(ctx, title, x + 10, y + 6, 0xFFFFFFFF);
        txt(ctx, sub, x + 10, y + 19, GRAY);
        int vw = textRenderer.getWidth(value) + 16;
        roundedFill(ctx, x + w - vw - 8, y + 8, x + w - 8, y + h - 8, 5, mix(accent(), CARD, 0.35f));
        txt(ctx, value, x + w - vw, y + 13, 0xFFFFFFFF);
    }

    // ----------------------------------------------------------------- Farben

    private void initColors() {
        int sw = cw - 10 - 40;
        String[] ch = {"Rot", "Grün", "Blau"};
        int[] shift = {16, 8, 0};
        int[] col = {0xFFEF5350, 0xFF66BB6A, 0xFF42A5F5};
        for (int g = 0; g < 2; g++) {
            boolean eff = g == 1;
            int y0 = top + 14 + g * 92;
            for (int i = 0; i < 3; i++) {
                ColorSlider s = new ColorSlider(cx, y0 + i * 22, sw, ch[i], shift[i], eff);
                addDrawableChild(s);
                final int c = col[i];
                card(s, (ctx, x, y, w, h, hover) -> {
                    roundedFill(ctx, x, y, x + w, y + h, 6, CARD);
                    int fw = (int) (w * s.ratio());
                    if (fw > 0) roundedFill(ctx, x, y, x + Math.max(fw, 8), y + h, 6, c);
                    ctr(ctx, s.getMessage().getString(), x + w / 2, y + 5, 0xFFFFFFFF);
                });
            }
        }
    }

    // --------------------------------------------------------------- Zeichnen

    private void txt(DrawContext ctx, String s, int x, int y, int color) {
        ctx.drawTextWithShadow(textRenderer, Text.literal(s), x, y, color);
    }

    private void ctr(DrawContext ctx, String s, int cxm, int y, int color) {
        ctx.drawTextWithShadow(textRenderer, Text.literal(s), cxm - textRenderer.getWidth(s) / 2, y, color);
    }

    /** Gefuelltes Rechteck mit abgerundeten Ecken (Radius r). */
    private static void roundedFill(DrawContext ctx, int x1, int y1, int x2, int y2, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2)));
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            ctx.fill(x1 + inset, y1 + i, x2 - inset, y1 + i + 1, color);
            ctx.fill(x1 + inset, y2 - i - 1, x2 - inset, y2 - i, color);
        }
        ctx.fill(x1, y1 + r, x2, y2 - r, color);
    }

    /** Zeichnet ein Pixelbild auf size x size Pixel (jedes Texturpixel = ein Block). */
    private static void drawImg(DrawContext ctx, Previews.Img img, int x, int y, int size) {
        int n = img.n();
        int[] px = img.px();
        for (int row = 0; row < n; row++) {
            int y1 = y + row * size / n;
            int y2 = y + (row + 1) * size / n;
            if (y2 <= y1) continue;
            int col = 0;
            while (col < n) {
                int c = px[row * n + col];
                int end = col + 1;
                while (end < n && px[row * n + end] == c) end++;
                if ((c >>> 24) != 0) ctx.fill(x + col * size / n, y1, x + end * size / n, y2, c);
                col = end;
            }
        }
    }

    private void drawItemCentered(DrawContext ctx, String id, int x, int y) {
        Identifier ident = Identifier.tryParse("minecraft:" + id);
        if (ident == null) return;
        Item item = Registries.ITEM.get(ident);
        if (item != Items.AIR) ctx.drawItem(new ItemStack(item), x, y);
    }

    private void drawIcon(DrawContext ctx, int x, int y, Previews.Img img, String itemId) {
        if (img != null) drawImg(ctx, img, x, y, 16);
        else drawItemCentered(ctx, itemId, x, y);
    }

    private static void cycleMap(Map<String, String> map, String key, String cur, List<String> sources, boolean custom) {
        List<String> opts = new ArrayList<>();
        opts.add("");
        if (custom) opts.add(PackMixer.BASIC);
        opts.addAll(sources);
        int idx = opts.indexOf(cur);
        String next = opts.get((idx + 1) % opts.size());
        if (custom) map.put(key, next);
        else if (next.isEmpty()) map.remove(key);
        else map.put(key, next);
    }

    private void scrollbar(DrawContext ctx) {
        if (maxScroll <= 0) return;
        int vh = bottom - viewTop;
        int x = cx + cw - 4;
        ctx.fill(x, viewTop, x + 3, bottom, 0xFF1E1829);
        int th = Math.max(18, vh * vh / (vh + maxScroll));
        int ty = viewTop + (vh - th) * scroll / maxScroll;
        ctx.fill(x, ty, x + 3, ty + th, 0xFF000000 | accent());
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // bewusst leer: Hintergrund und Panel zeichnet render()
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        float a = Math.min(1f, (System.currentTimeMillis() - openTime) / 250f);
        ctx.fill(0, 0, width, height, ((int) (a * 130)) << 24);

        // Panel: Rahmen, Inhalt, Seitenleiste mit abgerundeten linken Ecken
        roundedFill(ctx, px, py, px + pw, py + ph, 12, 0xFF000000 | accent());
        roundedFill(ctx, px + 1, py + 1, px + pw - 1, py + ph - 1, 11, BG);
        roundedFill(ctx, px + 1, py + 1, px + sideW + 12, py + ph - 1, 11, SIDE);
        ctx.fill(px + sideW, py + 1, px + sideW + 12, py + ph - 1, BG);

        // Titel
        ctx.drawTextWithShadow(textRenderer, Text.literal("Mxx1_").styled(s -> s.withBold(true).withColor(accent())),
            px + 14, py + 12, 0xFFFFFFFF);
        txt(ctx, "Styles", px + 14, py + 24, GRAY);
        if (!status.isEmpty()) {
            txt(ctx, textRenderer.trimToWidth(status, sideW - 14), px + 10, py + ph - 76, GRAY);
        }

        // Kopfzeile des Inhalts
        switch (tab) {
            case 0 -> {
                if (browsePart == null) {
                    ctx.drawTextWithShadow(textRenderer,
                        Text.literal("Texturen").styled(s -> s.withBold(true)), cx, py + 10, 0xFFFFFFFF);
                    txt(ctx, textRenderer.trimToWidth("Klick = Pack wechseln · Ansehen = alle Texturen · Mausrad = scrollen", cw),
                        cx, py + 24, GRAY);
                } else {
                    ctx.drawTextWithShadow(textRenderer,
                        Text.literal(browsePart.label()).styled(s -> s.withBold(true).withColor(accent())),
                        cx + 84, py + 12, 0xFFFFFFFF);
                    txt(ctx, "Nur Texturen, die ein Pack ändert · Klick = auswählen", cx + 84, py + 24, GRAY);
                }
            }
            case 1 -> {
                ctx.drawTextWithShadow(textRenderer, Text.literal("Eigene Einträge").styled(s -> s.withBold(true)),
                    cx, py + 10, 0xFFFFFFFF);
                txt(ctx, "Beliebiges Item oder Block eintippen", cx, py + 24, GRAY);
            }
            case 2 -> {
                ctx.drawTextWithShadow(textRenderer, Text.literal("Effekte").styled(s -> s.withBold(true)),
                    cx, py + 10, 0xFFFFFFFF);
                txt(ctx, "Klick = nächste Animation", cx, py + 24, GRAY);
            }
            default -> {
                ctx.drawTextWithShadow(textRenderer, Text.literal("Farben").styled(s -> s.withBold(true)),
                    cx, py + 10, 0xFFFFFFFF);
                txt(ctx, "Menü-Farbe", cx, top, GRAY);
                txt(ctx, "Effekt-Farbe", cx, top + 92, GRAY);
                roundedFill(ctx, cx + cw - 10 - 32, top + 14, cx + cw - 10, top + 76, 6, 0xFF000000 | Config.get().accent);
                roundedFill(ctx, cx + cw - 10 - 32, top + 106, cx + cw - 10, top + 168, 6, 0xFF000000 | Config.get().effectColor);
            }
        }

        // Widgets (Buttons usw.), danach das moderne Aussehen daruebergelegt
        super.render(ctx, mouseX, mouseY, delta);
        for (Card c : cards) {
            if (!c.w.visible) continue;
            c.painter.paint(ctx, c.w.getX(), c.w.getY(), c.w.getWidth(), c.w.getHeight(), c.w.isMouseOver(mouseX, mouseY));
        }

        // Block-Ueberschriften der Detailansicht
        if (tab == 0 && browsePart != null) {
            ctx.enableScissor(cx, viewTop, cx + cw, bottom);
            for (Block b : blocks) {
                int y = viewTop + b.baseY() - scroll;
                if (y + 12 < viewTop || y > bottom) continue;
                txt(ctx, b.entry().startsWith("path:")
                        ? b.entry().substring(b.entry().lastIndexOf('/') + 1).replace(".png", "")
                        : b.entry().replace('_', ' '),
                    cx + 2, y + 2, 0xFFFFFFFF);
            }
            ctx.disableScissor();
            if (blocks.isEmpty()) {
                ctr(ctx, "Kein Pack in 'mxx1_styles/packs' ändert diese Texturen.", cx + cw / 2, viewTop + 20, GRAY);
            }
        }
        if (tab == 0 && browsePart == null && PackMixer.sources().isEmpty()) {
            ctr(ctx, "Lege Packs (Ordner/ZIP) in 'mxx1_styles/packs'.", cx + cw / 2, py + ph - 24, GRAY);
        }
        scrollbar(ctx);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (maxScroll > 0) {
            scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (verticalAmount * 24)));
            applyScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
