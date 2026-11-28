package fr.chatcmds;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Small drawing helpers shared by the screens (colors are ARGB). */
final class Ui {
    private Ui() {}

    static final int ACCENT = 0xFF55FFFF;
    static final int TITLE = 0xFFFFFF55;
    static final int TEXT = 0xFFFFFFFF;
    static final int MUTED = 0xFFAAAAAA;
    static final int GOOD = 0xFF55FF55;
    static final int BAD = 0xFFFF5555;

    /** Dark band at the top of the screen with an accent line (text is drawn over it afterwards). */
    static void header(GuiGraphicsExtractor g, int width) {
        g.fill(0, 0, width, 22, 0xC0101018);
        g.fill(0, 22, width, 23, ACCENT);
    }

    /** Translucent panel behind a block of content. */
    static void panel(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2) {
        g.fill(x1, y1, x2, y2, 0x90000000);
        g.fill(x1, y1, x2, y1 + 1, 0x40FFFFFF);
    }
}
