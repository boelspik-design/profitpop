package com.example.profitpop;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Profit popup. The bigger the profit, the bigger and flashier the animation:
 *  tier 0: under 10K      tier 3: 1M - 10M
 *  tier 1: 10K - 100K     tier 4: 10M - 100M
 *  tier 2: 100K - 1M      tier 5: 100M+
 */
public final class ProfitAnimation {

    private record Snd(long at, SoundEvent sound, float volume, float pitch) {}

    private static final class Popup {
        final long start;
        final double profit;
        final String item;
        final int tier;
        final long duration;
        final List<Snd> sounds;
        int nextSound = 0;

        Popup(long start, double profit, String item) {
            this.start = start;
            this.profit = profit;
            this.item = item;
            this.tier = tierOf(profit);
            this.duration = DURATION[tier];
            this.sounds = soundsFor(tier);
        }
    }

    // ---- per-tier settings (index = tier 0..5) ----
    private static final float[] SCALE    = {1.6f, 2.0f, 2.6f, 3.2f, 4.0f, 5.0f};
    private static final int[]   SPARKS   = {10, 20, 32, 48, 70, 100};
    private static final int[]   RINGS    = {0, 0, 1, 2, 3, 4};
    private static final int[]   CONFETTI = {0, 0, 0, 40, 80, 140};
    private static final int[]   FLASH    = {0, 0, 0, 70, 110, 150};
    private static final long[]  DURATION = {2200, 2500, 2800, 3300, 3800, 4500};
    private static final String[] LABELS  = {"", "NICE FLIP", "GREAT FLIP!", "HUGE FLIP!!", "INSANE FLIP!!!", "LEGENDARY FLIP!!!!"};

    private static final List<Popup> active = new ArrayList<>();

    private ProfitAnimation() {}

    static int tierOf(double p) {
        if (p >= 100_000_000) return 5;
        if (p >= 10_000_000) return 4;
        if (p >= 1_000_000) return 3;
        if (p >= 100_000) return 2;
        if (p >= 10_000) return 1;
        return 0;
    }

    private static List<Snd> soundsFor(int tier) {
        return switch (tier) {
            case 0 -> List.of(
                    new Snd(0, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.2f));
            case 1 -> List.of(
                    new Snd(0, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f),
                    new Snd(120, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.5f));
            case 2 -> List.of(
                    new Snd(0, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f),
                    new Snd(150, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.3f));
            case 3 -> List.of(
                    new Snd(0, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f),
                    new Snd(100, SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1.0f, 1.0f),
                    new Snd(350, SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 1.0f, 1.0f));
            case 4 -> List.of(
                    new Snd(0, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.0f, 1.2f),
                    new Snd(0, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.1f),
                    new Snd(150, SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1.0f, 0.9f),
                    new Snd(300, SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1.0f, 1.1f),
                    new Snd(500, SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 1.0f, 1.0f));
            default -> List.of(
                    new Snd(0, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 0.7f, 1.2f),
                    new Snd(0, SoundEvents.ENTITY_WITHER_SPAWN, 0.35f, 1.6f),
                    new Snd(200, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.2f),
                    new Snd(300, SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1.0f, 0.9f),
                    new Snd(450, SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1.0f, 1.1f),
                    new Snd(600, SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1.0f, 1.3f),
                    new Snd(700, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.0f, 1.4f));
        };
    }

    public static void trigger(double profit, String item) {
        active.add(new Popup(Util.getMeasuringTimeMs(), profit, item));
    }

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        if (active.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null) return;
        TextRenderer font = mc.textRenderer;
        long now = Util.getMeasuringTimeMs();

        // play any sounds that are due
        for (Popup p : active) {
            while (p.nextSound < p.sounds.size() && now - p.start >= p.sounds.get(p.nextSound).at()) {
                Snd s = p.sounds.get(p.nextSound++);
                if (mc.player != null) mc.player.playSound(s.sound(), s.volume(), s.pitch());
            }
        }
        active.removeIf(p -> now - p.start > p.duration);

        int W = ctx.getScaledWindowWidth();
        int H = ctx.getScaledWindowHeight();

        int slot = 0;
        for (Popup p : active) {
            int tier = p.tier;
            float t = (now - p.start) / (float) p.duration;
            float fade = t > 0.75f ? 1f - (t - 0.75f) / 0.25f : 1f;
            int alpha = Math.max(5, (int) (255 * fade));

            int cx = W / 2;
            int cy = H / 3 + slot * (70 + tier * 15);

            // screen shake for the big ones
            if (tier >= 4 && t < 0.25f) {
                Random sr = new Random(now / 35);
                float amp = (1f - t / 0.25f) * (tier - 2) * 2f;
                cx += (int) ((sr.nextFloat() - 0.5f) * 2 * amp);
                cy += (int) ((sr.nextFloat() - 0.5f) * 2 * amp);
            }

            // white flash across the screen
            if (FLASH[tier] > 0 && t < 0.15f) {
                int fa = (int) ((1f - t / 0.15f) * FLASH[tier]);
                if (fa >= 5) ctx.fill(0, 0, W, H, (fa << 24) | 0xFFFFFF);
            }

            float rise = t * 20f;
            int y = (int) (cy - rise);

            // shockwave rings
            for (int r = 0; r < RINGS[tier]; r++) {
                float rt = (t - r * 0.08f) / 0.5f;
                if (rt <= 0f || rt >= 1f) continue;
                float radius = easeOut(rt) * (60 + tier * 35);
                int ra = Math.max(5, (int) (alpha * (1f - rt)));
                int rgb = tier >= 3 ? hsv(rt + r * 0.2f) : 0xFFD700;
                int color = (ra << 24) | rgb;
                int thick = tier >= 4 ? 3 : 2;
                for (int i = 0; i < 72; i++) {
                    double a = Math.PI * 2 * i / 72;
                    int px = (int) (cx + Math.cos(a) * radius * 1.7);
                    int py = (int) (y + 4 + Math.sin(a) * radius * 0.7);
                    ctx.fill(px, py, px + thick, py + thick, color);
                }
            }

            // sparks bursting outward
            Random rnd = new Random(p.start);
            float burst = easeOut(Math.min(1f, t / 0.6f));
            int n = SPARKS[tier];
            for (int i = 0; i < n; i++) {
                double angle = (Math.PI * 2 * i / n) + rnd.nextDouble() * 0.4;
                double dist = burst * (35 + rnd.nextDouble() * (55 + tier * 25));
                int sx = (int) (cx + Math.cos(angle) * dist * 1.6);
                int sy = (int) (y + 4 + Math.sin(angle) * dist * 0.8);
                int size = 1 + rnd.nextInt(2) + tier / 2;
                int sparkAlpha = Math.max(5, (int) (alpha * (1f - burst * 0.5f)));
                int rgb = tier >= 3 ? hsv(rnd.nextFloat()) : (rnd.nextBoolean() ? 0xFFD700 : 0xFFF2A0);
                ctx.fill(sx, sy, sx + size, sy + size, (sparkAlpha << 24) | rgb);
            }

            // falling confetti
            if (CONFETTI[tier] > 0) {
                Random cr = new Random(p.start ^ 0x9E3779B9L);
                for (int i = 0; i < CONFETTI[tier]; i++) {
                    float fx = (cr.nextFloat() - 0.5f) * W * 0.7f;
                    float delay = cr.nextFloat() * 0.3f;
                    float speed = 0.6f + cr.nextFloat() * 0.8f;
                    float sway = cr.nextFloat() * 6.28f;
                    float hue = cr.nextFloat();
                    float ct = t - delay;
                    if (ct <= 0f) continue;
                    int px = (int) (cx + fx + Math.sin(ct * 8 + sway) * 10);
                    int py = (int) (cy - 40 + ct * speed * H * 0.9f);
                    if (py > H) continue;
                    ctx.fill(px, py, px + 3, py + 2, (alpha << 24) | hsv(hue));
                }
            }

            // main text: pops in, then pulses on the big tiers
            String main = "+$" + formatMoney(p.profit);
            int tw = Math.max(1, font.getWidth(main));
            float pop = t < 0.12f ? easeOutBack(t / 0.12f) : 1f;
            float base = Math.min(SCALE[tier], W * 0.85f / tw);
            float scale = base * pop * (tier >= 3 ? 1f + 0.04f * (float) Math.sin(now / 90.0) : 1f);

            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate((float) cx, (float) y);
            ctx.getMatrices().scale(scale, scale);
            if (tier >= 3) {
                // rainbow, one letter at a time
                float x = -tw / 2f;
                for (int i = 0; i < main.length(); i++) {
                    String ch = String.valueOf(main.charAt(i));
                    int cw = font.getWidth(ch);
                    int color = (alpha << 24) | hsv(now / 700f + i * 0.08f);
                    ctx.drawCenteredTextWithShadow(font, ch, (int) (x + cw / 2f), -4, color);
                    x += cw;
                }
            } else {
                int rgb = tier == 2 ? 0xFFD700 : 0x55FF55;
                ctx.drawCenteredTextWithShadow(font, main, 0, -4, (alpha << 24) | rgb);
            }
            ctx.getMatrices().popMatrix();

            // label ("HUGE FLIP!!") and caption
            int nextY = y + (int) (8 * scale) + 6;
            if (tier >= 1) {
                float ls = 1f + tier * 0.15f;
                int rgb = tier >= 3 ? hsv(now / 500f) : (tier == 2 ? 0xFFD700 : 0xFFFFFF);
                ctx.getMatrices().pushMatrix();
                ctx.getMatrices().translate((float) cx, (float) nextY);
                ctx.getMatrices().scale(ls, ls);
                ctx.drawCenteredTextWithShadow(font, "\u00A7l" + LABELS[tier], 0, 0, (alpha << 24) | rgb);
                ctx.getMatrices().popMatrix();
                nextY += (int) (10 * ls) + 4;
            }
            ctx.drawCenteredTextWithShadow(font, "PROFIT on " + p.item, cx, nextY, (alpha << 24) | 0xFFFFFF);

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

    /** Hue 0..1 (wraps around) to 0xRRGGBB. */
    private static int hsv(float h) {
        h = h - (float) Math.floor(h);
        float s = h * 6f;
        int i = (int) s;
        float f = s - i, q = 1f - f;
        float r, g, b;
        switch (i % 6) {
            case 0 -> { r = 1; g = f; b = 0; }
            case 1 -> { r = q; g = 1; b = 0; }
            case 2 -> { r = 0; g = 1; b = f; }
            case 3 -> { r = 0; g = q; b = 1; }
            case 4 -> { r = f; g = 0; b = 1; }
            default -> { r = 1; g = 0; b = q; }
        }
        return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    static String formatMoney(double v) {
        if (v >= 1_000_000_000) return String.format("%.2fB", v / 1_000_000_000);
        if (v >= 1_000_000) return String.format("%.2fM", v / 1_000_000);
        if (v >= 1_000) return String.format("%.1fK", v / 1_000);
        return String.format("%.0f", v);
    }
}
