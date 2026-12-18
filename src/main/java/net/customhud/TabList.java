package net.customhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Compact dark tab list with a white outline (same look as the inventory). Hold your normal Tab key. */
public final class TabList {
    private static final int ROW = 10, PAD = 4, MAX_PER_COL = 20, GAP = 10;

    private TabList() {}

    public static void render(DrawContext ctx, MinecraftClient mc) {
        if (mc.player == null || !mc.options.playerListKey.isPressed()) return;
        ClientPlayNetworkHandler net = mc.getNetworkHandler();
        if (net == null) return;

        List<PlayerListEntry> players = new ArrayList<>(net.getListedPlayerListEntries());
        players.sort(Comparator.comparing(e -> e.getProfile().name().toLowerCase()));
        if (players.size() > 80) players = players.subList(0, 80);
        if (players.isEmpty()) return;

        TextRenderer tr = mc.textRenderer;
        int cols = (players.size() + MAX_PER_COL - 1) / MAX_PER_COL;
        int perCol = (players.size() + cols - 1) / cols;

        int[] colW = new int[cols];
        for (int i = 0; i < players.size(); i++) {
            PlayerListEntry e = players.get(i);
            int w = tr.getWidth(mc.inGameHud.getPlayerListHud().getPlayerName(e)) + 6 + tr.getWidth("999ms");
            colW[i / perCol] = Math.max(colW[i / perCol], w);
        }
        int inner = GAP * (cols - 1);
        for (int w : colW) inner += w;

        String header = "Players (" + players.size() + ")";
        int boxW = Math.max(inner, tr.getWidth(header)) + PAD * 2;
        int boxH = ROW + 4 + perCol * ROW + PAD * 2;
        int x0 = (ctx.getScaledWindowWidth() - boxW) / 2;
        int y0 = 14;

        ctx.fill(x0, y0, x0 + boxW, y0 + boxH, 0xE00E0E0E);
        border(ctx, x0, y0, boxW, boxH, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(tr, header, x0 + boxW / 2, y0 + PAD, 0xFFFFFFFF);
        ctx.fill(x0 + PAD, y0 + PAD + ROW + 1, x0 + boxW - PAD, y0 + PAD + ROW + 2, 0x55FFFFFF);

        int cx = x0 + PAD;
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < perCol; r++) {
                int idx = c * perCol + r;
                if (idx >= players.size()) break;
                PlayerListEntry e = players.get(idx);
                int y = y0 + PAD + ROW + 4 + r * ROW;
                Text name = mc.inGameHud.getPlayerListHud().getPlayerName(e);
                ctx.drawText(tr, name, cx, y, 0xFFFFFFFF, true);
                int ping = e.getLatency();
                String ps = ping + "ms";
                int col = ping < 150 ? 0xFF55FF55 : ping < 300 ? 0xFFFFFF55 : 0xFFFF5555;
                ctx.drawText(tr, ps, cx + colW[c] - tr.getWidth(ps), y, col, true);
            }
            cx += colW[c] + GAP;
        }
    }

    private static void border(DrawContext ctx, int x, int y, int w, int h, int col) {
        ctx.fill(x, y, x + w, y + 1, col);
        ctx.fill(x, y + h - 1, x + w, y + h, col);
        ctx.fill(x, y, x + 1, y + h, col);
        ctx.fill(x + w - 1, y, x + w, y + h, col);
    }
}
