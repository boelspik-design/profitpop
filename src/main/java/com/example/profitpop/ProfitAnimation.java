package com.example.profitpop;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Draws the "+$profit" popup with a burst of gold sparks on the HUD. */
public final class ProfitAnimation {

    private static final long DURATION_MS = 2800;
    private static final int SPARKS = 28;

    private record Popup(long start, double profit, String item) {}

    private static final List<Popup> active = new ArrayList<>();

    private ProfitAnimation() {}

    public static void trigger(double profit, String item) {
        active.add(new Popup(Util.getMeasuringTimeMs(), profit, item));
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null) {
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.2f, 0.7f));
        }
    }

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        if (active.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer font = mc.textRenderer;
        long now = Util.getMeasuringTimeMs();
        active.removeIf(p -> now - p.start() > DURATION_MS);

        int cx = ctx.getScaledWindowWidth() / 2;
        int cy = ctx.getScaledWindowHeight() / 3;

        int slot = 0;
        for (Popup p : active) {
            float t = (now - p.start()) / (float) DURATION_MS; // 0..1
            float fade = t > 0.7f ? 1f - (t - 0.7f) / 0.3f : 1f;
            int alpha = Math.max(5, (int) (255 * fade)); // alpha under 4 would render fully opaque
            float rise = t * 24f;
            int y = (int) (cy - rise + slot * 30);

            // Sparks bursting outward
            Random rnd = new Random(p.start());
            float burst = easeOut(Math.min(1f, t / 0.6f));
            for (int i = 0; i < SPARKS; i++) {
                double angle = (Math.PI * 2 * i / SPARKS) + rnd.nextDouble() * 0.4;
                double dist = burst * (35 + rnd.nextDouble() * 55);
                int sx = (int) (cx + Math.cos(angle) * dist * 1.6);
                int sy = (int) (y + 4 + Math.sin(angle) * dist * 0.8);
                int size = 1 + rnd.nextInt(2);
                int sparkAlpha = Math.max(5, (int) (alpha * (1f - burst * 0.5f)));
                int color = (sparkAlpha << 24) | (rnd.nextBoolean() ? 0xFFD700 : 0xFFF2A0);
                ctx.fill(sx, sy, sx + size, sy + size, color);
            }

            // Main text: pops in with a little overshoot, then settles
            float pop = t < 0.15f ? easeOutBack(t / 0.15f) : 1f;
            float scale = 2.2f * pop;
            String main = "+$" + formatMoney(p.profit());
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate((float) cx, (float) y);
            ctx.getMatrices().scale(scale, scale);
            ctx.drawCenteredTextWithShadow(font, main, 0, -4, (alpha << 24) | 0x55FF55);
            ctx.getMatrices().popMatrix();

            // Small caption underneath
            String sub = "PROFIT on " + p.item();
            ctx.drawCenteredTextWithShadow(font, sub, cx, y + 14, (alpha << 24) | 0xFFFFFF);

            slot++;
        }
    }

    private static float easeOut(float x) {
        return 1f - (1f - x) * (1f - x);
    }

    private static float easeOutBack(float x) {
        float c1 = 1.70158f, c3 = c1 + 1f;
        float a = x - 1f;
        return 1f + c3 * a * a * a + c1 * a * a;
    }

    static String formatMoney(double v) {
        if (v >= 1_000_000_000) return String.format("%.2fB", v / 1_000_000_000);
        if (v >= 1_000_000) return String.format("%.2fM", v / 1_000_000);
        if (v >= 1_000) return String.format("%.1fK", v / 1_000);
        return String.format("%.0f", v);
    }
}
