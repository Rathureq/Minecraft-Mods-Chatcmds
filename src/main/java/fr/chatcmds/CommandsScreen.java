package fr.chatcmds;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** List of all the commands with an on/off button each, plus the master and per-chat switches. Open it with /cmd gui. */
final class CommandsScreen extends Screen {
    /** keys = command names to toggle together, or null for a title / information line. */
    private record Line(List<String> keys, String text, int color) {}

    private static final int OWNER = 0xFFFFAA00;
    private static final int CUSTOM = 0xFF55FF55;
    private static final int ROW = 16;
    private static final int LIST_TOP = 56;

    private final int requestedPage;
    private int page;
    private int pages;
    private int perPage;
    private List<Line> lines = List.of();

    CommandsScreen(int page) {
        super(Component.literal("Chat Commands"));
        this.requestedPage = page;
    }

    private void reopen() {
        this.minecraft.gui.setScreen(new CommandsScreen(page));
    }

    private static boolean isOn(List<String> keys) {
        for (String k : keys) if (!Config.commandOn(k)) return false;
        return true;
    }

    private static String state(boolean on) {
        return on ? "ON" : "OFF";
    }

    @Override
    protected void init() {
        lines = buildLines();
        perPage = Math.max(1, (this.height - LIST_TOP - 62) / ROW);
        pages = Math.max(1, (lines.size() + perPage - 1) / perPage);
        page = Math.min(Math.max(requestedPage, 0), pages - 1);

        // master switch + one switch per chat
        this.addRenderableWidget(Button.builder(Component.literal("Mod : " + state(Config.enabled)),
                        b -> {
                            Config.setEnabled(!Config.enabled);
                            reopen();
                        })
                .pos(10, 28).size(80, 20).build());
        int x = 96;
        int w = Math.max(48, Math.min(72, (this.width - x - 10) / Config.CHANNELS.size() - 4));
        for (String ch : Config.CHANNELS) {
            String label = Character.toUpperCase(ch.charAt(0)) + ch.substring(1) + " " + state(Config.channelOn(ch));
            this.addRenderableWidget(Button.builder(Component.literal(label),
                            b -> {
                                Config.setChannel(ch, !Config.channelOn(ch));
                                reopen();
                            })
                    .pos(x, 28).size(w, 20).build());
            x += w + 4;
        }

        // one on/off button per command of this page
        int y = LIST_TOP;
        for (int i = page * perPage; i < Math.min(lines.size(), (page + 1) * perPage); i++) {
            Line l = lines.get(i);
            if (l.keys() != null) {
                List<String> ks = l.keys();
                boolean on = isOn(ks);
                this.addRenderableWidget(Button.builder(Component.literal(state(on)),
                                b -> {
                                    for (String k : ks) Config.setCommand(k, !on);
                                    reopen();
                                })
                        .pos(this.width - 46, y - 2).size(36, 14).build());
            }
            y += ROW;
        }

        Button prev = this.addRenderableWidget(Button.builder(Component.literal("< Prev"),
                        b -> this.minecraft.gui.setScreen(new CommandsScreen(page - 1)))
                .pos(this.width / 2 - 130, this.height - 28).size(80, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> this.onClose())
                .pos(this.width / 2 - 40, this.height - 28).size(80, 20).build());
        Button next = this.addRenderableWidget(Button.builder(Component.literal("Next >"),
                        b -> this.minecraft.gui.setScreen(new CommandsScreen(page + 1)))
                .pos(this.width / 2 + 50, this.height - 28).size(80, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Edit custom commands"),
                        b -> this.minecraft.gui.setScreen(new CustomScreen(this, 0)))
                .pos(this.width / 2 - 80, this.height - 52).size(160, 20).build());
        prev.active = page > 0;
        next.active = page < pages - 1;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // super draws the background (blurred once) and the buttons: do not draw the background twice.
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        Ui.header(graphics, this.width);

        graphics.text(this.font, "Chat Commands  (page " + (page + 1) + "/" + pages + ")", 10, 8, Ui.TITLE);
        Ui.panel(graphics, 6, LIST_TOP - 6, this.width - 6, this.height - 58);

        int maxWidth = this.width - 70;
        int y = LIST_TOP;
        int from = page * perPage;
        int to = Math.min(lines.size(), from + perPage);
        for (int i = from; i < to; i++) {
            Line l = lines.get(i);
            boolean off = l.keys() != null && !isOn(l.keys());
            graphics.text(this.font, fit(l.text(), maxWidth), 12, y, off ? 0xFF777777 : l.color());
            y += ROW;
        }
        graphics.text(this.font, "Orange = only you. Green = custom. Grey = disabled. Chat buttons : where commands are answered.",
                10, this.height - 76 < LIST_TOP ? this.height - 76 : this.height - 74, Ui.MUTED);
    }

    /** Cuts a line that is wider than the screen. */
    private String fit(String s, int maxWidth) {
        if (this.font.width(s) <= maxWidth) return s;
        String t = s;
        while (t.length() > 1 && this.font.width(t + "...") > maxWidth) t = t.substring(0, t.length() - 1);
        return t + "...";
    }

    private static List<Line> buildLines() {
        List<Line> out = new ArrayList<>();
        out.add(new Line(null, "-- Chat commands (type them in the chat) --", Ui.ACCENT));
        for (BuiltIns.Cmd c : BuiltIns.ALL) {
            // comp1-7 and pb1-7 are switched together
            out.add(new Line(c.names(), "!" + c.label() + "  -  " + c.description(), c.ownerOnly() ? OWNER : Ui.TEXT));
        }
        out.add(new Line(null, "-- Your custom commands --", Ui.ACCENT));
        var custom = CustomCommands.all();
        if (custom.isEmpty()) {
            out.add(new Line(null, "none yet : use \"Edit custom commands\" below", Ui.TEXT));
        } else {
            custom.forEach((n, r) -> out.add(new Line(List.of(n), "!" + n + "  -  " + r, CUSTOM)));
        }
        out.add(new Line(null, "-- Slash commands (only on your computer) --", Ui.ACCENT));
        out.add(new Line(null, "/dh  -  /warp dh", Ui.TEXT));
        out.add(new Line(null, "/cmd help  -  keys, accounts, switches, mute, custom commands, export", Ui.TEXT));
        return out;
    }
}
