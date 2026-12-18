package net.customhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.Click;
import net.minecraft.text.Text;

/** Open with /hudedit. Drag the boxes; changes save when you close the screen. */
public class HudEditScreen extends Screen {
    private int dragging = 0; // 0 none, 1 armor, 2 effects

    public HudEditScreen() { super(Text.literal("HUD Editor")); }

    @Override
    protected void init() {
        HudConfig c = HudConfig.INSTANCE;
        int cx = width / 2;
        addDrawableChild(ButtonWidget.builder(Text.literal("Armor: " + (c.armorEnabled ? "ON" : "OFF")), b -> {
            c.armorEnabled = !c.armorEnabled;
            b.setMessage(Text.literal("Armor: " + (c.armorEnabled ? "ON" : "OFF")));
        }).dimensions(cx - 102, 20, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Effects: " + (c.effectsEnabled ? "ON" : "OFF")), b -> {
            c.effectsEnabled = !c.effectsEnabled;
            b.setMessage(Text.literal("Effects: " + (c.effectsEnabled ? "ON" : "OFF")));
        }).dimensions(cx + 2, 20, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Reset positions"), b -> {
            HudConfig d = new HudConfig();
            c.armorX = d.armorX; c.armorY = d.armorY; c.effectsX = d.effectsX; c.effectsY = d.effectsY;
        }).dimensions(cx - 50, 44, 100, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        MinecraftClient mc = MinecraftClient.getInstance();
        ctx.drawCenteredTextWithShadow(textRenderer, "Drag the boxes. Esc to save & close.", width / 2, 8, 0xFFFFFFFF);
        HudConfig c = HudConfig.INSTANCE;
        if (c.armorEnabled) {
            HudRenderer.drawArmor(ctx, mc, true);
            outline(ctx, HudRenderer.armorBox(width, height, mc, true), dragging == 1);
        }
        if (c.effectsEnabled) {
            HudRenderer.drawEffects(ctx, mc, true);
            outline(ctx, HudRenderer.effectsBox(width, height, mc, true), dragging == 2);
        }
    }

    private void outline(DrawContext ctx, HudRenderer.Box b, boolean active) {
        int col = active ? 0xFF55FF55 : 0xFFAAAAAA;
        ctx.fill(b.x() - 2, b.y() - 2, b.x() + b.w() + 2, b.y() - 1, col);
        ctx.fill(b.x() - 2, b.y() + b.h() + 1, b.x() + b.w() + 2, b.y() + b.h() + 2, col);
        ctx.fill(b.x() - 2, b.y() - 2, b.x() - 1, b.y() + b.h() + 2, col);
        ctx.fill(b.x() + b.w() + 1, b.y() - 2, b.x() + b.w() + 2, b.y() + b.h() + 2, col);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;
        MinecraftClient mc = MinecraftClient.getInstance();
        HudConfig c = HudConfig.INSTANCE;
        var armor = HudRenderer.armorBox(width, height, mc, true);
        var eff = HudRenderer.effectsBox(width, height, mc, true);
        double mx = click.x(), my = click.y();
        dragging = 0;
        if (c.armorEnabled && armor.contains(mx, my)) dragging = 1;
        else if (c.effectsEnabled && eff.contains(mx, my)) dragging = 2;
        return dragging != 0;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        HudConfig c = HudConfig.INSTANCE;
        if (dragging == 1) { c.armorX -= (int) Math.round(dx); c.armorY -= (int) Math.round(dy); return true; }
        if (dragging == 2) { c.effectsX -= (int) Math.round(dx); c.effectsY += (int) Math.round(dy); return true; }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) { dragging = 0; return super.mouseReleased(click); }

    @Override
    public void removed() { HudConfig.INSTANCE.save(); }
}
