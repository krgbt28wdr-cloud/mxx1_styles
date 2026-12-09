package io.mxx1.styles;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

public class MenuScreen extends Screen {
    private static int tab = 0;
    private static int page = 0;
    private static final int PER_PAGE = 5;

    private final Screen parent;
    private final long openTime = System.currentTimeMillis();
    private String status = "";
    private int px, py, ph;
    private final int pw = 320;

    public MenuScreen(Screen parent) {
        super(Text.literal("Mxx1_ Styles"));
        this.parent = parent;
    }

    private static int accent() {
        return Config.get().accent & 0xFFFFFF;
    }

    @Override
    protected void init() {
        ph = Math.min(250, height - 20);
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        String[] names = {"Mix", "Effekte", "Farben"};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            Text label = Text.literal(names[i]).styled(s -> idx == tab ? s.withColor(accent()).withBold(true) : s);
            addDrawableChild(ButtonWidget.builder(label, b -> {
                tab = idx;
                page = 0;
                clearAndInit();
            }).dimensions(px + 10 + i * 100, py + 26, 96, 20).build());
        }

        switch (tab) {
            case 0 -> initMix();
            case 1 -> initEffects();
            default -> initColors();
        }
    }

    private void initMix() {
        Config cfg = Config.get();
        List<String> sources = PackMixer.sources();
        int pages = pageCount();
        page = Math.min(page, pages - 1);

        for (int r = 0; r < PER_PAGE; r++) {
            int i = page * PER_PAGE + r;
            if (i >= PackMixer.PARTS.size()) break;
            PackMixer.Part part = PackMixer.PARTS.get(i);
            String cur = cfg.selection.getOrDefault(part.id(), "");
            String shown = cur.isEmpty() ? "—" : cur;
            addDrawableChild(ButtonWidget.builder(Text.literal(part.label() + ": " + shown), b -> {
                List<String> opts = new ArrayList<>();
                opts.add("");
                opts.addAll(sources);
                int idx = opts.indexOf(cur);
                String next = opts.get((idx + 1) % opts.size());
                if (next.isEmpty()) cfg.selection.remove(part.id());
                else cfg.selection.put(part.id(), next);
                clearAndInit();
            }).dimensions(px + 10, py + 54 + r * 22, pw - 20, 20).build());
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> {
            page = Math.max(0, page - 1);
            clearAndInit();
        }).dimensions(px + 10, py + ph - 54, 30, 18).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> {
            page = Math.min(pages - 1, page + 1);
            clearAndInit();
        }).dimensions(px + pw - 40, py + ph - 54, 30, 18).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Anwenden"), b -> {
            try {
                Config.save();
                PackMixer.build(cfg.selection);
                PackMixer.enable(!cfg.selection.isEmpty());
                status = "Angewendet!";
            } catch (Exception e) {
                status = "Fehler: " + e.getMessage();
                Mxx1StylesClient.LOGGER.warn("Anwenden fehlgeschlagen", e);
            }
        }).dimensions(px + 10, py + ph - 30, 150, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Ordner öffnen"), b ->
            Util.getOperatingSystem().open(PackMixer.packsDir().toUri())
        ).dimensions(px + 170, py + ph - 30, 140, 20).build());
    }

    private int pageCount() {
        return (PackMixer.PARTS.size() + PER_PAGE - 1) / PER_PAGE;
    }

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

        addDrawableChild(ButtonWidget.builder(Text.literal("Kill testen"), b -> {
            Vec3d p = testPos();
            if (p != null) Effects.killAt(p.x, p.y, p.z);
        }).dimensions(px + 10, py + 116, 145, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Mace testen"), b -> {
            Vec3d p = testPos();
            if (p != null) Effects.maceAt(p.x, p.y - 1, p.z);
        }).dimensions(px + 165, py + 116, 145, 20).build());
    }

    private Vec3d testPos() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return null;
        Vec3d look = mc.player.getRotationVec(1.0f);
        return new Vec3d(mc.player.getX() + look.x * 3, mc.player.getY() + 1, mc.player.getZ() + look.z * 3);
    }

    private void initColors() {
        addDrawableChild(new ColorSlider(px + 10, py + 62, pw - 52, "Rot", 16, false));
        addDrawableChild(new ColorSlider(px + 10, py + 82, pw - 52, "Grün", 8, false));
        addDrawableChild(new ColorSlider(px + 10, py + 102, pw - 52, "Blau", 0, false));

        addDrawableChild(new ColorSlider(px + 10, py + 142, pw - 52, "Rot", 16, true));
        addDrawableChild(new ColorSlider(px + 10, py + 162, pw - 52, "Grün", 8, true));
        addDrawableChild(new ColorSlider(px + 10, py + 182, pw - 52, "Blau", 0, true));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        float a = Math.min(1f, (System.currentTimeMillis() - openTime) / 250f);
        ctx.fill(0, 0, width, height, ((int) (a * 120)) << 24);
        ctx.fill(px, py, px + pw, py + ph, (((int) (a * 235)) << 24) | 0x14101C);
        int border = (((int) (a * 255)) << 24) | accent();
        ctx.fill(px, py, px + pw, py + 2, border);
        ctx.fill(px, py + ph - 1, px + pw, py + ph, border);
        ctx.fill(px, py, px + 1, py + ph, border);
        ctx.fill(px + pw - 1, py, px + pw, py + ph, border);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        ctx.drawTextWithShadow(textRenderer,
            Text.literal("Mxx1_ Styles").styled(s -> s.withBold(true).withColor(accent())),
            px + 10, py + 9, 0xFFFFFFFF);
        if (!status.isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, Text.literal(status),
                px + pw - 10 - textRenderer.getWidth(status), py + 9, 0xFFAAAAAA);
        }

        int hint = 0xFF9A93A8;
        switch (tab) {
            case 0 -> {
                ctx.drawCenteredTextWithShadow(textRenderer,
                    Text.literal("Seite " + (page + 1) + "/" + pageCount()), width / 2, py + ph - 49, hint);
                if (PackMixer.sources().isEmpty()) {
                    ctx.drawCenteredTextWithShadow(textRenderer,
                        Text.literal("Lege Packs (Ordner/ZIP) in 'mxx1_styles/packs'."), width / 2, py + 56, hint);
                }
            }
            case 1 -> {
                ctx.drawTextWithShadow(textRenderer, Text.literal("Kill: wird beim Töten eines Mobs/Spielers gezeigt."),
                    px + 10, py + 148, hint);
                ctx.drawTextWithShadow(textRenderer, Text.literal("Mace: beim Treffer mit der Mace im Fall."),
                    px + 10, py + 162, hint);
                ctx.drawTextWithShadow(textRenderer, Text.literal("Farbe der Effekte stellst du im Tab Farben ein."),
                    px + 10, py + 176, hint);
            }
            default -> {
                ctx.drawTextWithShadow(textRenderer, Text.literal("Menü-Farbe"), px + 10, py + 50, 0xFFFFFFFF);
                ctx.drawTextWithShadow(textRenderer, Text.literal("Effekt-Farbe"), px + 10, py + 130, 0xFFFFFFFF);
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
