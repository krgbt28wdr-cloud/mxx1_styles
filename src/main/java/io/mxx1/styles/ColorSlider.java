package io.mxx1.styles;

import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

/** Regler für einen Farbkanal (R, G oder B) der Menü- oder Effektfarbe. */
public class ColorSlider extends SliderWidget {
    private final String label;
    private final int shift;
    private final boolean effect;

    public ColorSlider(int x, int y, int w, String label, int shift, boolean effect) {
        super(x, y, w, 18, Text.empty(),
            (((effect ? Config.get().effectColor : Config.get().accent) >> shift) & 255) / 255.0);
        this.label = label;
        this.shift = shift;
        this.effect = effect;
        updateMessage();
    }

    public double ratio() {
        return value;
    }

    @Override
    protected void updateMessage() {
        setMessage(Text.literal(label + ": " + (int) Math.round(value * 255)));
    }

    @Override
    protected void applyValue() {
        Config c = Config.get();
        int cur = effect ? c.effectColor : c.accent;
        int v = (int) Math.round(value * 255);
        cur = (cur & ~(255 << shift)) | (v << shift);
        if (effect) c.effectColor = cur & 0xFFFFFF;
        else c.accent = cur & 0xFFFFFF;
    }
}
