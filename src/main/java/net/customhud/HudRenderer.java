package net.customhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Armor/item HUD (bottom-right) + effect tiles (top-right), laid out like the Lunar screenshots at GUI scale 3.
 * Rows (top to bottom): main hand, helmet, chestplate, leggings, boots, offhand. Empty slots are skipped.
 *  - damageable item  -> durability number (green->red) left of the icon + durability bar
 *  - anything else    -> TOTAL count of that item in your inventory, drawn on the icon like a stack count
 */
public final class HudRenderer {
    public static final int ROW = 18, ICON = 16, TILE = 24, TILE_GAP = 2;
    private static final int WHITE = 0xFFFFFFFF;

    public record Box(int x, int y, int w, int h) {
        public boolean contains(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private HudRenderer() {}

    // ---------------- ARMOR / ITEMS ----------------
    private record Entry(ItemStack stack, String left, String count, int color) {}

    private static Entry entryFor(MinecraftClient mc, ItemStack s, boolean demo) {
        if (s.isEmpty()) return null;
        if (s.isDamageable())
            return new Entry(s, String.valueOf(s.getMaxDamage() - s.getDamage()), "", 0xFF000000 | s.getItemBarColor());
        int total = demo ? 188 : totalCount(mc, s);
        return new Entry(s, "", total > 1 ? String.valueOf(total) : "", WHITE);
    }

    private static int totalCount(MinecraftClient mc, ItemStack s) {
        int n = 0;
        PlayerInventory inv = mc.player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack o = inv.getStack(i);
            if (ItemStack.areItemsAndComponentsEqual(o, s)) n += o.getCount();
        }
        return n;
    }

    private static Entry demoDmg(Item item, int dmg) {
        ItemStack s = item.getDefaultStack();
        s.setDamage(dmg);
        return entryFor(null, s, true);
    }

    private static List<Entry> entries(MinecraftClient mc, boolean demo) {
        List<Entry> l = new ArrayList<>();
        if (demo) {
            l.add(entryFor(null, Items.OAK_PLANKS.getDefaultStack(), true));
            l.add(demoDmg(Items.DIAMOND_HELMET, 102));
            l.add(demoDmg(Items.DIAMOND_CHESTPLATE, 66));
            l.add(demoDmg(Items.DIAMOND_LEGGINGS, 30));
            l.add(demoDmg(Items.DIAMOND_BOOTS, 80));
            l.add(demoDmg(Items.SHIELD, 70));
            return l;
        }
        ItemStack[] stacks = {
                mc.player.getMainHandStack(),
                mc.player.getEquippedStack(EquipmentSlot.HEAD),
                mc.player.getEquippedStack(EquipmentSlot.CHEST),
                mc.player.getEquippedStack(EquipmentSlot.LEGS),
                mc.player.getEquippedStack(EquipmentSlot.FEET),
                mc.player.getOffHandStack() };
        for (ItemStack s : stacks) {
            Entry e = entryFor(mc, s, false);
            if (e != null) l.add(e);
        }
        return l;
    }

    public static Box armorBox(int sw, int sh, MinecraftClient mc, boolean demo) {
        HudConfig c = HudConfig.INSTANCE;
        TextRenderer tr = mc.textRenderer;
        int maxText = tr.getWidth("000");
        List<Entry> es = entries(mc, demo);
        for (Entry e : es) maxText = Math.max(maxText, tr.getWidth(e.left));
        int w = ICON + 3 + maxText;
        int h = Math.max(1, es.size()) * ROW - 2;
        return new Box(sw - c.armorX - w, sh - c.armorY - h, w, h);
    }

    public static void drawArmor(DrawContext ctx, MinecraftClient mc, boolean demo) {
        Box b = armorBox(ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), mc, demo);
        TextRenderer tr = mc.textRenderer;
        int i = 0;
        for (Entry e : entries(mc, demo)) {
            int y = b.y + i * ROW;
            int ix = b.x + b.w - ICON;
            ctx.drawItem(e.stack, ix, y);
            ctx.drawStackOverlay(tr, e.stack, ix, y, e.count);   // durability bar + (total) count
            if (!e.left.isEmpty())
                ctx.drawText(tr, e.left, ix - 3 - tr.getWidth(e.left), y + 4, e.color, true);
            i++;
        }
    }

    // ---------------- EFFECT TILES ----------------
    private record Eff(Identifier sprite, String time, String level) {}

    private static String roman(int n) {
        String[] r = {"", "", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 2 && n <= 10 ? r[n] : (n > 10 ? String.valueOf(n) : "");
    }

    private static List<Eff> effects(MinecraftClient mc, boolean demo) {
        List<Eff> l = new ArrayList<>();
        if (demo) {
            l.add(new Eff(Identifier.ofVanilla("mob_effect/regeneration"), "3", "II"));
            l.add(new Eff(Identifier.ofVanilla("mob_effect/absorption"), "2m", ""));
            l.add(new Eff(Identifier.ofVanilla("mob_effect/speed"), "5m", ""));
            l.add(new Eff(Identifier.ofVanilla("mob_effect/fire_resistance"), "5m", ""));
            return l;
        }
        for (StatusEffectInstance e : mc.player.getStatusEffects()) {
            Identifier id = e.getEffectType().getKey()
                    .map(k -> k.getValue().withPrefixedPath("mob_effect/")).orElse(null);
            if (id == null) continue;
            int secs = e.getDuration() / 20;
            String t = e.isInfinite() ? "∞" : (secs >= 60 ? (secs / 60) + "m" : String.valueOf(secs));
            l.add(new Eff(id, t, roman(e.getAmplifier() + 1)));
        }
        return l;
    }

    public static Box effectsBox(int sw, int sh, MinecraftClient mc, boolean demo) {
        HudConfig c = HudConfig.INSTANCE;
        int n = Math.max(1, effects(mc, demo).size());
        int w = n * (TILE + TILE_GAP) - TILE_GAP;
        return new Box(sw - c.effectsX - w, c.effectsY, w, TILE);
    }

    public static void drawEffects(DrawContext ctx, MinecraftClient mc, boolean demo) {
        Box b = effectsBox(ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), mc, demo);
        TextRenderer tr = mc.textRenderer;
        int i = 0;
        for (Eff e : effects(mc, demo)) {
            int x = b.x + i * (TILE + TILE_GAP), y = b.y;
            ctx.fill(x, y, x + TILE, y + TILE, 0xFF3C3C3C);                    // border
            ctx.fill(x + 1, y + 1, x + TILE - 1, y + TILE - 1, 0xE0141414);    // body
            ctx.drawGuiTexture(RenderPipelines.GUI_TEXTURED, e.sprite, x + 3, y + 3, 18, 18);
            if (!e.level.isEmpty())
                ctx.drawText(tr, e.level, x + TILE - 2 - tr.getWidth(e.level), y + 2, WHITE, true);
            ctx.drawText(tr, e.time, x + TILE - 2 - tr.getWidth(e.time), y + TILE - 10, WHITE, true);
            i++;
        }
    }

    // ---------------- entry from HUD callback ----------------
    public static void render(DrawContext ctx, MinecraftClient mc) {
        if (mc.player == null || mc.options.hudHidden) return;
        HudConfig c = HudConfig.INSTANCE;
        if (c.armorEnabled) drawArmor(ctx, mc, false);
        if (c.effectsEnabled) drawEffects(ctx, mc, false);
    }
}
