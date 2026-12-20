package net.customhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Armor/item HUD (bottom-right, numbers white when undamaged, colored when damaged) + vanilla-style effect tiles with a timer (top-right).
 */
public final class HudRenderer {
    public static final int ROW = 18, ICON = 16, TILE = 24, STEP = 25, ROW_STEP = 26;
    private static final int WHITE = 0xFFFFFFFF;

    private static final Identifier BG = Identifier.ofVanilla("hud/effect_background");
    private static final Identifier BG_AMBIENT = Identifier.ofVanilla("hud/effect_background_ambient");

    public record Box(int x, int y, int w, int h) {
        public boolean contains(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private HudRenderer() {}

    // ---------------- ARMOR / ITEMS ----------------
    private record Entry(ItemStack stack, String left, String count, int color) {}

    /** True when the item is damageable and has this much durability left or less (default 250). */
    private static boolean isLow(ItemStack s) {
        return s.isDamageable() && (s.getMaxDamage() - s.getDamage()) <= HudConfig.INSTANCE.lowDurability;
    }

    private static Entry entryFor(MinecraftClient mc, ItemStack s, boolean demo) {
        if (s.isEmpty()) return null;
        if (s.isDamageable()) {
            // white normally; once durability left is at/below the threshold the number is colored (green -> yellow -> red)
            int color = isLow(s) ? (0xFF000000 | s.getItemBarColor()) : WHITE;
            return new Entry(s, String.valueOf(s.getMaxDamage() - s.getDamage()), "", color);
        }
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

    /** Durability bar: dark background + colored fill (green when full, shrinking and turning yellow/red as it wears). */
    private static void drawBar(DrawContext ctx, ItemStack s, int x, int y) {
        int step = s.getItemBarStep();                 // 0..13 pixels
        int col = 0xFF000000 | s.getItemBarColor();
        ctx.fill(x + 2, y + 13, x + 15, y + 15, 0xFF000000);
        ctx.fill(x + 2, y + 13, x + 2 + step, y + 14, col);
    }

    public static void drawArmor(DrawContext ctx, MinecraftClient mc, boolean demo) {
        Box b = armorBox(ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), mc, demo);
        TextRenderer tr = mc.textRenderer;
        int i = 0;
        for (Entry e : entries(mc, demo)) {
            int y = b.y + i * ROW;
            int ix = b.x + b.w - ICON;
            ctx.drawItem(e.stack, ix, y);
            if (e.stack.isDamageable()) {
                if (e.stack.isDamaged()) drawBar(ctx, e.stack, ix, y);   // no bar at full durability
            }
            else if (!e.count.isEmpty())
                ctx.drawStackOverlay(tr, e.stack, ix, y, e.count);  // stack count for normal items
            if (!e.left.isEmpty())
                ctx.drawText(tr, e.left, ix - 3 - tr.getWidth(e.left), y + 4, e.color, true);
            i++;
        }
    }

    // ---------------- EFFECT TILES (vanilla look + timer) ----------------
    private record Eff(Identifier sprite, String time, String level, boolean harmful, boolean ambient,
                       int duration, boolean infinite) {}

    private static String roman(int n) {
        String[] r = {"", "", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 2 && n <= 10 ? r[n] : (n > 10 ? String.valueOf(n) : "");
    }

    private static List<Eff> effects(MinecraftClient mc, boolean demo) {
        List<Eff> l = new ArrayList<>();
        if (demo) {
            l.add(new Eff(Identifier.ofVanilla("mob_effect/regeneration"), "3", "II", false, false, 2000, false));
            l.add(new Eff(Identifier.ofVanilla("mob_effect/absorption"), "2m", "", false, false, 2000, false));
            l.add(new Eff(Identifier.ofVanilla("mob_effect/speed"), "5m", "", false, true, 2000, false));
            l.add(new Eff(Identifier.ofVanilla("mob_effect/poison"), "40", "", true, false, 2000, false));
            return l;
        }
        for (StatusEffectInstance e : mc.player.getStatusEffects()) {
            Identifier id = e.getEffectType().getKey()
                    .map(k -> k.getValue().withPrefixedPath("mob_effect/")).orElse(null);
            if (id == null) continue;
            int secs = e.getDuration() / 20;
            String t = e.isInfinite() ? "\u221E" : (secs >= 60 ? (secs / 60) + "m" : String.valueOf(secs));
            boolean harmful = !e.getEffectType().value().isBeneficial();
            l.add(new Eff(id, t, roman(e.getAmplifier() + 1), harmful, e.isAmbient(), e.getDuration(), e.isInfinite()));
        }
        return l;
    }

    /** Same flashing formula as vanilla's status effect overlay. */
    private static float alpha(Eff e) {
        if (e.infinite || e.duration > 200) return 1.0F;
        int n = 10 - e.duration / 20;
        float a = MathHelper.clamp(e.duration / 10.0F / 5.0F * 0.5F, 0.0F, 0.5F)
                + MathHelper.cos(e.duration * (float) Math.PI / 5.0F) * MathHelper.clamp(n / 10.0F * 0.25F, 0.0F, 0.25F);
        return MathHelper.clamp(a, 0.0F, 1.0F);
    }

    public static Box effectsBox(int sw, int sh, MinecraftClient mc, boolean demo) {
        HudConfig c = HudConfig.INSTANCE;
        int good = 0, bad = 0;
        for (Eff e : effects(mc, demo)) { if (e.harmful) bad++; else good++; }
        int cols = Math.max(1, Math.max(good, bad));
        int w = cols * STEP - 1;
        int h = bad > 0 ? ROW_STEP + TILE : TILE;
        return new Box(sw - c.effectsX - w, c.effectsY, w, h);
    }

    public static void drawEffects(DrawContext ctx, MinecraftClient mc, boolean demo) {
        Box b = effectsBox(ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), mc, demo);
        TextRenderer tr = mc.textRenderer;
        int good = 0, bad = 0;
        for (Eff e : effects(mc, demo)) {
            int col = e.harmful ? bad++ : good++;
            int x = b.x + b.w - TILE - col * STEP;
            int y = b.y + (e.harmful ? ROW_STEP : 0);
            int color = ColorHelper.getWhite(alpha(e));
            ctx.drawGuiTexture(RenderPipelines.GUI_TEXTURED, e.ambient ? BG_AMBIENT : BG, x, y, TILE, TILE);
            ctx.drawGuiTexture(RenderPipelines.GUI_TEXTURED, e.sprite, x + 3, y + 3, 18, 18, color);
            if (!e.level.isEmpty())
                ctx.drawText(tr, e.level, x + TILE - 2 - tr.getWidth(e.level), y + 2, WHITE, true);
            ctx.drawText(tr, e.time, x + TILE - 2 - tr.getWidth(e.time), y + TILE - 10, WHITE, true);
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
