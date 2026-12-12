package com.example.profitpop;

import net.minecraft.util.Formatting;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ProfitTracker {

    private static final String PRICE = "[^\\d\\s]{0,2}\\s?([\\d.,]+\\s?[kKmMbB]?)";
    private static final String QTY = "(?:\\d+x?\\s+)?";

    private static final Pattern[] BUY = {
            Pattern.compile("(?i)you (?:bought|purchased) " + QTY + "(.+?)(?: from \\S+)? for " + PRICE),
    };

    private static final Pattern LISTED = Pattern.compile(
            "(?i)you listed " + QTY + "(.+?) for " + PRICE + "\\s*\\(\\+\\s?[^\\d\\s]{0,2}\\s?([\\d.,]+\\s?[kKmMbB]?)\\s*tax\\)");

    private static final Pattern[] SELL = {
            Pattern.compile("(?i)bought your " + QTY + "(.+?) for " + PRICE),
            Pattern.compile("(?i)you sold " + QTY + "(.+?) for " + PRICE),
    };

    public static boolean debug = false;

    private static final Map<String, Deque<Double>> costs = new HashMap<>();
    private static final Map<String, Deque<Double>> listingTax = new HashMap<>();

    private ProfitTracker() {}

    public static void reset() {
        costs.clear();
        listingTax.clear();
    }

    public static void onMessage(String raw) {
        String msg = Formatting.strip(raw);
        if (msg == null || msg.isBlank()) return;
        if (debug) System.out.println("[ProfitPop] chat: " + msg);

        Matcher l = LISTED.matcher(msg);
        if (l.find()) {
            double tax = parsePrice(l.group(3));
            if (tax >= 0) listingTax.computeIfAbsent(key(l.group(1)), k -> new ArrayDeque<>()).addLast(tax);
            return;
        }

        for (Pattern p : BUY) {
            Matcher m = p.matcher(msg);
            if (m.find()) {
                double price = parsePrice(m.group(2));
                if (price >= 0) costs.computeIfAbsent(key(m.group(1)), k -> new ArrayDeque<>()).addLast(price);
                return;
            }
        }

        for (Pattern p : SELL) {
            Matcher m = p.matcher(msg);
            if (m.find()) {
                String item = m.group(1).trim();
                String k = key(item);
                double revenue = parsePrice(m.group(2));

                double tax = 0;
                Deque<Double> t = listingTax.get(k);
                if (t != null && !t.isEmpty()) tax = t.pollFirst();

                Deque<Double> q = costs.get(k);
                if (q == null || q.isEmpty() || revenue < 0) return;
                double profit = revenue - q.pollFirst() - tax;
                if (profit > 0) ProfitAnimation.trigger(profit, item);
                return;
            }
        }
    }

    private static String key(String item) {
        return item.trim().toLowerCase();
    }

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
