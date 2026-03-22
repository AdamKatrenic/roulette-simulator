package sk.adamkatrenic.model;

import java.util.ArrayDeque;
import java.util.Deque;

public class GameStats {
    private int totalRounds = 0;
    private int wins = 0;
    private int losses = 0;
    private double totalWon = 0;
    private double totalLost = 0;
    private final Deque<String> history = new ArrayDeque<>();

    private static final int MAX_HISTORY = 15;

    public void recordResult(int number, Color color, boolean won, double delta) {
        totalRounds++;
        String colorLabel = color == Color.RED ? "🔴" : color == Color.BLACK ? "⚫" : "🟢";
        String resultLabel = won ? "✅ výhra" : "❌ prehra";
        String entry = String.format("%s %2d  %s  %s%.2f€",
                colorLabel, number, resultLabel, won ? "+" : "-", Math.abs(delta));

        if (history.size() >= MAX_HISTORY) history.pollFirst();
        history.addLast(entry);

        if (won) { wins++; totalWon += delta; }
        else { losses++; totalLost += Math.abs(delta); }
    }

    public void printHistory() {
        System.out.println(Ansi.CYAN + "\n📋 História posledných kôl:" + Ansi.RESET);
        if (history.isEmpty()) {
            System.out.println("  (žiadna história)");
        } else {
            history.forEach(e -> System.out.println("  " + e));
        }
    }

    public void printStats() {
        System.out.println(Ansi.CYAN + "\n📊 Štatistiky:" + Ansi.RESET);
        System.out.printf("  Kôl odohraných : %d%n", totalRounds);
        System.out.printf("  Výhry          : %d%n", wins);
        System.out.printf("  Prehry         : %d%n", losses);
        System.out.printf("  Celkový zisk   : %s%.2f€%n",
                totalWon - totalLost >= 0 ? Ansi.GREEN : Ansi.RED,
                totalWon - totalLost);
        System.out.print(Ansi.RESET);
    }
}
