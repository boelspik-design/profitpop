package com.example.profitpop;

import net.minecraft.util.Formatting;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Watches chat for "bought" / "sold" messages and compares what you paid with what you earned.
 *
 * IMPORTANT: the patterns below are GUESSES at DonutSMP's message wording. Turn on
 * "/profit debug", buy and sell something, look at the real messages in your game log
 * (logs/latest.log), and edit these patterns to match. Each pattern needs two groups:
 * group 1 = item name, group 2 = price.
 */
public final class ProfitTracker {

    private static final String PRICE = "\\$?\\s?([\\d.,]+\\s?[kKmMbB]?)";

    // Messages meaning YOU bought something.
    private static final Pattern[] BUY = {
            Pattern.compile("(?i)you (?:bought|purchased) (?:\\d+x?\\s+)?(.+?) for " + PRICE),
    };

    // Messages meaning YOU sold something (or someone bought your listing).
    private static final Pattern[] SELL = {
            Pattern.compile("(?i)you sold (?:\\d+x?\\s+)?(.+?) for " + PRICE),
            Pattern.compile("(?i)bought your (?:\\d+x?\\s+)?(.+?) for " + PRICE),
    };

    /** Fraction taken off sale proceeds (0.02 = 2%). Leave at 0 if the price in the message is already after tax. */
    private static final double SALE_TAX = 0.0;

    public static boolean debug = false;

    // item name -> queue of what you paid (oldest first, so sales are matched first-in-first-out)
    private static final Map<String, Deque<Double>> costs = new HashMap<>();

    private ProfitTracker() {}

    public static void reset() {
        costs.clear();
    }

    public static void onMessage(String raw) {
        String msg = Formatting.strip(raw);
        if (msg == null || msg.isBlank()) return;
        if (debug) System.out.println("[ProfitPop] chat: " + msg);

        for (Pattern p : BUY) {
            Matcher m = p.matcher(msg);
            if (m.find()) {
                double price = parsePrice(m.group(2));
                if (price >= 0) {
                    costs.computeIfAbsent(key(m.group(1)), k -> new ArrayDeque<>()).addLast(price);
                }
                return;
            }
        }

        for (Pattern p : SELL) {
            Matcher m = p.matcher(msg);
            if (m.find()) {
                String item = m.group(1).trim();
                double revenue = parsePrice(m.group(2)) * (1.0 - SALE_TAX);
                Deque<Double> q = costs.get(key(item));
                if (q == null || q.isEmpty() || revenue < 0) return; // never saw you buy it
                double profit = revenue - q.pollFirst();
                if (profit > 0) ProfitAnimation.trigger(profit, item);
                return;
            }
        }
    }

    private static String key(String item) {
        return item.trim().toLowerCase();
    }

    /** Parses "1,250", "$3.5k", "1.2M", "2B" into a number. Returns -1 if it can't be read. */
    static double parsePrice(String s) {
        try {
            s = s.replace(",", "").replace("$", "").replace(" ", "").toLowerCase();
            double mult = 1;
            char last = s.charAt(s.length() - 1);
            if (last == 'k') mult = 1_000;
            else if (last == 'm') mult = 1_000_000;
            else if (last == 'b') mult = 1_000_000_000;
            if (mult != 1) s = s.substring(0, s.length() - 1);
            return Double.parseDouble(s) * mult;
        } catch (Exception e) {
            return -1;
        }
    }
}
