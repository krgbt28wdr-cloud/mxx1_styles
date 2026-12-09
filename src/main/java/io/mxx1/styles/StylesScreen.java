package io.mxx1.styles;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class StylesScreen extends Screen {
    private final Screen parent;

    public StylesScreen(Screen parent) {
        super(Text.translatable("screen.mxx1_styles.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int y = 40;
        String lastCategory = null;
        for (Style style : StyleRegistry.STYLES) {
            if (!style.category().equals(lastCategory)) {
                lastCategory = style.category();
                y += 12; // Platz fuer Kategorie-Titel (wird in render() gezeichnet)
            }
            boolean on = StyleManager.isEnabled(style);
            Text label = Text.literal((on ? "\u2714 " : "   ") + style.name());
            addDrawableChild(ButtonWidget.builder(label, button -> {
                StyleManager.apply(style, !StyleManager.isEnabled(style));
                clearAndInit(); // Buttons neu zeichnen
            }).dimensions(width / 2 - 100, y, 200, 20).build());
            y += 24;
        }
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), b -> close())
            .dimensions(width / 2 - 100, height - 30, 200, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 15, 0xFFFFFF);

        int y = 40;
        String lastCategory = null;
        for (Style style : StyleRegistry.STYLES) {
            if (!style.category().equals(lastCategory)) {
                lastCategory = style.category();
                context.drawTextWithShadow(textRenderer, Text.literal(lastCategory), width / 2 - 100, y + 2, 0xAAAAAA);
                y += 12;
            }
            y += 24;
        }
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
