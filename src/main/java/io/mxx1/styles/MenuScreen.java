package io.mxx1.styles;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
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

public class MenuScreen extends Screen {
    private static int tab = 0;
    private static int page = 0;
    private static String customInput = "";

    private record Icon(String id, int x, int y, int[] pixels) {}

    private final Screen parent;
    private final long openTime = System.currentTimeMillis();
    private final List<Icon> icons = new ArrayList<>();
    private boolean initialized = false;
    private String status = "";
    private int px, py, ph;
    private final int pw = 440;

    public MenuScreen(Screen parent) {
        super(Text.literal("Mxx1_ Styles"));
        this.parent = parent;
    }

    private static int accent() {
        return Config.get().accent & 0xFFFFFF;
    }

    @Override
    protected void init() {
        if (!initialized) {
            Previews.clear();
            initialized = true;
        }
        icons.clear();
        ph = Math.min(280, height - 10);
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        String[] names = {"Mix", "Eigene", "Effekte", "Farben"};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            Text label = Text.literal(names[i]).styled(s -> idx == tab ? s.withColor(accent()).withBold(true) : s);
            addDrawableChild(ButtonWidget.builder(label, b -> {
                tab = idx;
                page = 0;
                clearAndInit();
            }).dimensions(px + 10 + i * 106, py + 26, 100, 20).build());
        }

        switch (tab) {
            case 0 -> initMix();
            case 1 -> initCustom();
            case 2 -> initEffects();
            default -> initColors();
        }
    }

    // ---------------------------------------------------------------- Mix

    private int mixRows() {
        return Math.max(3, (ph - 54 - 62) / 22);
    }

    private int mixPerPage() {
        return mixRows() * 2;
    }

    private int mixPages() {
        return (PackMixer.PARTS.size() + mixPerPage() - 1) / mixPerPage();
    }

    private void initMix() {
        Config cfg = Config.get();
        List<String> sources = PackMixer.sources();
        int rows = mixRows();
        int pages = mixPages();
        page = Math.min(page, pages - 1);
        int colW = (pw - 30) / 2;

        for (int c = 0; c < 2; c++) {
            for (int r = 0; r < rows; r++) {
                int i = page * mixPerPage() + c * rows + r;
                if (i >= PackMixer.PARTS.size()) break;
                PackMixer.Part part = PackMixer.PARTS.get(i);
                String cur = cfg.selection.getOrDefault(part.id(), "");
                String shown = cur.isEmpty() ? "—" : cur;
                int x = px + 10 + c * (colW + 10);
                int y = py + 54 + r * 22;
                String pv = PackMixer.PREVIEW.get(part.id());
                int[] pixels = (pv == null) ? null : Previews.get(cur, pv);
                icons.add(new Icon(part.icon(), x, y + 2, pixels));
                String text = textRenderer.trimToWidth(part.label() + ": " + shown, colW - 28);
                addDrawableChild(ButtonWidget.builder(Text.literal(text), b -> {
                    cycle(cfg.selection, part.id(), cur, sources);
                    clearAndInit();
                }).dimensions(x + 20, y, colW - 20, 20).build());
            }
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> {
            page = Math.max(0, page - 1);
            clearAndInit();
        }).dimensions(px + 10, py + ph - 54, 30, 18).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> {
            page = Math.min(pages - 1, page + 1);
            clearAndInit();
        }).dimensions(px + pw - 40, py + ph - 54, 30, 18).build());

        addApplyButtons(px + 10, colW);
    }

    private void addApplyButtons(int x, int colW) {
        Config cfg = Config.get();
        addDrawableChild(ButtonWidget.builder(Text.literal("Anwenden"), b -> {
            try {
                Config.save();
                PackMixer.build(cfg.selection, cfg.custom);
                boolean any = cfg.selection.values().stream().anyMatch(s -> !s.isEmpty())
                    || cfg.custom.values().stream().anyMatch(s -> !s.isEmpty());
                PackMixer.enable(any);
                status = "Angewendet!";
            } catch (Exception e) {
                status = "Fehler: " + e.getMessage();
                Mxx1StylesClient.LOGGER.warn("Anwenden fehlgeschlagen", e);
            }
        }).dimensions(x, py + ph - 30, colW, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Ordner öffnen"), b ->
            Util.getOperatingSystem().open(PackMixer.packsDir().toUri())
        ).dimensions(x + colW + 10, py + ph - 30, colW, 20).build());
    }

    private static void cycle(java.util.Map<String, String> map, String key, String cur, List<String> sources) {
        List<String> opts = new ArrayList<>();
        opts.add("");
        opts.addAll(sources);
        int idx = opts.indexOf(cur);
        String next = opts.get((idx + 1) % opts.size());
        if (next.isEmpty()) {
            if (map == Config.get().custom) map.put(key, "");
            else map.remove(key);
        } else {
            map.put(key, next);
        }
    }

    // ------------------------------------------------------------- Eigene

    private int customRows() {
        return Math.max(2, (ph - 84 - 62) / 22);
    }

    private void initCustom() {
        Config cfg = Config.get();
        List<String> sources = PackMixer.sources();
        int colW = (pw - 30) / 2;

        TextFieldWidget field = new TextFieldWidget(textRenderer, px + 10, py + 54, pw - 130, 20, Text.literal("Name"));
        field.setPlaceholder(Text.literal("z. B. diamond_block, bedrock, tnt ..."));
        field.setMaxLength(64);
        field.setText(customInput);
        field.setChangedListener(s -> customInput = s);
        addDrawableChild(field);

        addDrawableChild(ButtonWidget.builder(Text.literal("Hinzufügen"), b -> {
            String n = customInput.trim().toLowerCase(Locale.ROOT).replace("minecraft:", "").replace(' ', '_');
            if (PackMixer.validName(n)) {
                cfg.custom.putIfAbsent(n, "");
                customInput = "";
                status = "";
            } else {
                status = "Ungültiger Name";
            }
            clearAndInit();
        }).dimensions(px + pw - 110, py + 54, 100, 20).build());

        List<String> keys = new ArrayList<>(cfg.custom.keySet());
        int rows = customRows();
        int pages = Math.max(1, (keys.size() + rows - 1) / rows);
        page = Math.min(page, pages - 1);

        for (int r = 0; r < rows; r++) {
            int i = page * rows + r;
            if (i >= keys.size()) break;
            String key = keys.get(i);
            String cur = cfg.custom.getOrDefault(key, "");
            int y = py + 84 + r * 22;
            icons.add(new Icon(key, px + 10, y + 2, Previews.get(cur, PackMixer.customPreviewPaths(key))));
            String shown = cur.isEmpty() ? "—" : cur;
            String text = textRenderer.trimToWidth(key + ": " + shown, pw - 80);
            addDrawableChild(ButtonWidget.builder(Text.literal(text), b -> {
                cycle(cfg.custom, key, cur, sources);
                clearAndInit();
            }).dimensions(px + 30, y, pw - 70, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("X"), b -> {
                cfg.custom.remove(key);
                clearAndInit();
            }).dimensions(px + pw - 30, y, 20, 20).build());
        }

        final int fpages = pages;
        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> {
            page = Math.max(0, page - 1);
            clearAndInit();
        }).dimensions(px + 10, py + ph - 54, 30, 18).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> {
            page = Math.min(fpages - 1, page + 1);
            clearAndInit();
        }).dimensions(px + pw - 40, py + ph - 54, 30, 18).build());

        addApplyButtons(px + 10, colW);
    }

    // ------------------------------------------------------------ Effekte

    private void initEffects() {
        Config cfg = Config.get();
        addDrawableChild(ButtonWidget.builder(Text.literal("Kill-Effekt: " + Effects.KILL[cfg.killEffect]), b -> {
            cfg.killEffect = (cfg.killEffect + 1) % Effects.KILL.length;
            Config.save();
            clearAndInit();
        }).dimensions(px + 10, py + 58, pw - 20, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Mace-Effekt: " + Effects.MACE[cfg.maceEffect]), b -> {
            cfg.maceEffect = (cfg.maceEffect + 1) % Effects.MACE.length;
            Config.save();
            clearAndInit();
        }).dimensions(px + 10, py + 84, pw - 20, 20).build());

        int half = (pw - 30) / 2;
        addDrawableChild(ButtonWidget.builder(Text.literal("Kill an mir testen"), b -> Effects.testOnPlayer(false))
            .dimensions(px + 10, py + 116, half, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Mace an mir testen"), b -> Effects.testOnPlayer(true))
            .dimensions(px + 20 + half, py + 116, half, 20).build());
    }

    // -------------------------------------------------------------- Farben

    private void initColors() {
        addDrawableChild(new ColorSlider(px + 10, py + 62, pw - 52, "Rot", 16, false));
        addDrawableChild(new ColorSlider(px + 10, py + 82, pw - 52, "Grün", 8, false));
        addDrawableChild(new ColorSlider(px + 10, py + 102, pw - 52, "Blau", 0, false));

        addDrawableChild(new ColorSlider(px + 10, py + 142, pw - 52, "Rot", 16, true));
        addDrawableChild(new ColorSlider(px + 10, py + 162, pw - 52, "Grün", 8, true));
        addDrawableChild(new ColorSlider(px + 10, py + 182, pw - 52, "Blau", 0, true));
    }

    // ------------------------------------------------------------ Zeichnen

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

    /** Zeichnet ein 16x16-Vorschaubild (Zeile fuer Zeile, gleiche Farben zusammengefasst). */
    private static void drawPixels(DrawContext ctx, int x, int y, int[] px) {
        for (int row = 0; row < 16; row++) {
            int col = 0;
            while (col < 16) {
                int c = px[row * 16 + col];
                int end = col + 1;
                while (end < 16 && px[row * 16 + end] == c) end++;
                if ((c >>> 24) != 0) ctx.fill(x + col, y + row, x + end, y + row + 1, c);
                col = end;
            }
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        float a = Math.min(1f, (System.currentTimeMillis() - openTime) / 250f);
        ctx.fill(0, 0, width, height, ((int) (a * 120)) << 24);
        int border = (((int) (a * 255)) << 24) | accent();
        int bg = (((int) (a * 240)) << 24) | 0x14101C;
        roundedFill(ctx, px, py, px + pw, py + ph, 10, border);
        roundedFill(ctx, px + 1, py + 1, px + pw - 1, py + ph - 1, 9, bg);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        // Beispiel-Symbole (zeigen die Textur, die gerade im Spiel geladen ist)
        for (Icon icon : icons) {
            if (icon.pixels() != null) {
                drawPixels(ctx, icon.x(), icon.y() - 2, icon.pixels());
                continue;
            }
            Identifier id = Identifier.tryParse("minecraft:" + icon.id());
            if (id == null) continue;
            Item item = Registries.ITEM.get(id);
            if (item != Items.AIR) ctx.drawItem(new ItemStack(item), icon.x(), icon.y() - 2);
        }

        ctx.drawTextWithShadow(textRenderer,
            Text.literal("Mxx1_ Styles").styled(s -> s.withBold(true).withColor(accent())),
            px + 12, py + 10, 0xFFFFFFFF);
        if (!status.isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, Text.literal(status),
                px + pw - 12 - textRenderer.getWidth(status), py + 10, 0xFFAAAAAA);
        }

        int hint = 0xFF9A93A8;
        switch (tab) {
            case 0 -> {
                ctx.drawCenteredTextWithShadow(textRenderer,
                    Text.literal("Seite " + (page + 1) + "/" + mixPages()), width / 2, py + ph - 49, hint);
                ctx.drawTextWithShadow(textRenderer, Text.literal("Symbol = Pack-Textur"),
                    px + 46, py + ph - 49, hint);
                if (PackMixer.sources().isEmpty()) {
                    ctx.drawCenteredTextWithShadow(textRenderer,
                        Text.literal("Lege Packs (Ordner/ZIP) in 'mxx1_styles/packs'."), width / 2, py + 52, hint);
                }
            }
            case 1 -> {
                if (Config.get().custom.isEmpty()) {
                    ctx.drawCenteredTextWithShadow(textRenderer,
                        Text.literal("Tippe einen Item- oder Block-Namen ein (z. B. bedrock)."), width / 2, py + 100, hint);
                }
                int rows = customRows();
                int pages = Math.max(1, (Config.get().custom.size() + rows - 1) / rows);
                ctx.drawCenteredTextWithShadow(textRenderer,
                    Text.literal("Seite " + (page + 1) + "/" + pages), width / 2, py + ph - 49, hint);
            }
            case 2 -> {
                ctx.drawTextWithShadow(textRenderer, Text.literal("Kill: beim Töten eines Mobs/Spielers."),
                    px + 12, py + 148, hint);
                ctx.drawTextWithShadow(textRenderer, Text.literal("Mace: beim Treffer mit der Mace im Fall."),
                    px + 12, py + 162, hint);
                ctx.drawTextWithShadow(textRenderer,
                    Text.literal("Test: Menü schließt kurz, du siehst dich von vorn und den Effekt an dir."),
                    px + 12, py + 176, hint);
                ctx.drawTextWithShadow(textRenderer, Text.literal("Die Effekt-Farbe stellst du im Tab Farben ein."),
                    px + 12, py + 190, hint);
            }
            default -> {
                ctx.drawTextWithShadow(textRenderer, Text.literal("Menü-Farbe"), px + 12, py + 50, 0xFFFFFFFF);
                ctx.drawTextWithShadow(textRenderer, Text.literal("Effekt-Farbe"), px + 12, py + 130, 0xFFFFFFFF);
                ctx.fill(px + pw - 34, py + 62, px + pw - 10, py + 120, 0xFF000000 | Config.get().accent);
                ctx.fill(px + pw - 34, py + 142, px + pw - 10, py + 200, 0xFF000000 | Config.get().effectColor);
            }
        }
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
