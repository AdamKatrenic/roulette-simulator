package sk.adamkatrenic.simulation;

import sk.adamkatrenic.logic.RouletteEngine;
import sk.adamkatrenic.model.Color;
import sk.adamkatrenic.model.RouletteNumber;

import java.util.*;

/**
 * Monte Carlo simulácia európskej rulety.
 *
 * Teoretické RTP európskej rulety = 36/37 ≈ 97.2973%
 * (house edge = 1/37 ≈ 2.7027%)
 *
 * Spusti: javac + java sk.adamkatrenic.simulation.RouletteSimulation
 */
public class RouletteSimulation {

    static final int ROUNDS      = 10_000_000;  // počet kôl simulácie
    static final double BET      = 1.0;          // jednotková stávka
    static final String RESET    = "\u001B[0m";
    static final String GREEN    = "\u001B[32m";
    static final String RED      = "\u001B[31m";
    static final String YELLOW   = "\u001B[33m";
    static final String CYAN     = "\u001B[36m";
    static final String BOLD     = "\u001B[1m";

    public static void main(String[] args) {
        RouletteEngine engine = new RouletteEngine();

        printHeader();

        // ── 1. RTP pre každý typ stávky ──────────────────────────────────
        System.out.println(BOLD + CYAN + "\n[ 1 ] RTP analýza podľa typu stávky (" + format(ROUNDS) + " kôl)" + RESET);
        System.out.println(CYAN + "─".repeat(62) + RESET);

        runBetType("Priame číslo (18)",   engine, ROUNDS, BET, "straight");
        runBetType("Farba – Červená",     engine, ROUNDS, BET, "color");
        runBetType("Párne",               engine, ROUNDS, BET, "even");
        runBetType("Nepárne",             engine, ROUNDS, BET, "odd");
        runBetType("Nízke  (1-18)",       engine, ROUNDS, BET, "low");
        runBetType("Vysoké (19-36)",      engine, ROUNDS, BET, "high");
        runBetType("Stĺpec 1",           engine, ROUNDS, BET, "col1");
        runBetType("Desiatka 1",          engine, ROUNDS, BET, "doz1");

        // ── 2. Simulácia bankrolu (stratégie) ────────────────────────────
        System.out.println(BOLD + CYAN + "\n[ 2 ] Bankroll simulácia – 1000 hráčov, 500 kôl" + RESET);
        System.out.println(CYAN + "─".repeat(62) + RESET);
        simulatePlayers(engine, 1000, 500, 100.0, "color");

        // ── 3. Martingale stratégia ───────────────────────────────────────
        System.out.println(BOLD + CYAN + "\n[ 3 ] Martingale stratégia – simulácia (1000 hráčov, 200 kôl)" + RESET);
        System.out.println(CYAN + "─".repeat(62) + RESET);
        simulateMartingale(engine, 1000, 200, 100.0, 1.0, 8);

        // ── 4. Rozdelenie čísel (rovnomernosť RNG) ───────────────────────
        System.out.println(BOLD + CYAN + "\n[ 4 ] Chi-square test rovnomernosti RNG (" + format(ROUNDS) + " spinov)" + RESET);
        System.out.println(CYAN + "─".repeat(62) + RESET);
        chiSquareTest(engine, ROUNDS);

        // ── 5. Séria strát (max losing streak) ───────────────────────────
        System.out.println(BOLD + CYAN + "\n[ 5 ] Analýza sérií strát – stávka na farbu" + RESET);
        System.out.println(CYAN + "─".repeat(62) + RESET);
        losingStreakAnalysis(engine, ROUNDS);
    }


    // 1. RTP per bet type

    static void runBetType(String label, RouletteEngine engine, int rounds,
                           double bet, String type) {
        double totalIn  = 0;
        double totalOut = 0;

        for (int i = 0; i < rounds; i++) {
            RouletteNumber r = engine.spin();
            totalIn += bet;
            totalOut += payout(engine, r, type, bet);
        }

        double rtp       = totalOut / totalIn * 100.0;
        double houseEdge = 100.0 - rtp;
        double theoretical = 97.2973;

        String rtpColor = Math.abs(rtp - theoretical) < 0.1 ? GREEN : YELLOW;
        System.out.printf("  %-22s  RTP: %s%6.4f%%%s  House Edge: %5.4f%%%n",
                label, rtpColor, rtp, RESET, houseEdge);
    }

    static double payout(RouletteEngine engine, RouletteNumber r,
                         String type, double bet) {
        return switch (type) {
            case "straight" -> engine.straightUp(r, 18, bet);
            case "color"    -> engine.color(r, Color.RED, bet);
            case "even"     -> engine.evenOdd(r, true,  bet);
            case "odd"      -> engine.evenOdd(r, false, bet);
            case "low"      -> engine.half(r, true,  bet);
            case "high"     -> engine.half(r, false, bet);
            case "col1"     -> engine.column(r, 1, bet);
            case "doz1"     -> engine.dozen(r, 1, bet);
            default         -> 0;
        };
    }


    // 2. Bankroll simulácia

    static void simulatePlayers(RouletteEngine engine, int players, int rounds,
                                double startBalance, String betType) {
        int broke       = 0;
        int profitable  = 0;
        double totalEnd = 0;
        double maxWin   = Double.MIN_VALUE;
        double maxLoss  = Double.MAX_VALUE;

        for (int p = 0; p < players; p++) {
            double balance = startBalance;
            for (int r = 0; r < rounds && balance > 0; r++) {
                RouletteNumber result = engine.spin();
                double out = payout(engine, result, betType, 1.0);
                balance = balance - 1.0 + out;
            }
            if (balance <= 0) broke++;
            if (balance > startBalance) profitable++;
            totalEnd += balance;
            maxWin  = Math.max(maxWin,  balance);
            maxLoss = Math.min(maxLoss, balance);
        }

        double avgEnd = totalEnd / players;
        System.out.printf("  Počiatočný zostatok : %.2f€%n", startBalance);
        System.out.printf("  Stávka za kolo      : 1.00€ na farbu%n");
        System.out.printf("  Hráčov v simulácii  : %d%n", players);
        System.out.printf("  Kôl na hráča        : %d%n", rounds);
        System.out.printf("  Skrachovaných       : %s%d (%.1f%%)%s%n",
                RED, broke, broke * 100.0 / players, RESET);
        System.out.printf("  V zisku             : %s%d (%.1f%%)%s%n",
                GREEN, profitable, profitable * 100.0 / players, RESET);
        System.out.printf("  Priemerný zostatok  : %s%.2f€%s%n",
                avgEnd >= startBalance ? GREEN : RED, avgEnd, RESET);
        System.out.printf("  Max zostatok        : " + GREEN + "%.2f€" + RESET + "%n", maxWin);
        System.out.printf("  Min zostatok        : " + RED   + "%.2f€" + RESET + "%n", maxLoss);
    }


    // 3. Martingale

    static void simulateMartingale(RouletteEngine engine, int players, int rounds,
                                   double startBalance, double baseBet, int maxDoubles) {
        int broke      = 0;
        int profitable = 0;
        double totalEnd = 0;
        int totalBust  = 0;

        for (int p = 0; p < players; p++) {
            double balance = startBalance;
            double bet     = baseBet;
            int busts      = 0;

            for (int r = 0; r < rounds && balance > 0; r++) {
                if (bet > balance) { bet = balance; }

                RouletteNumber result = engine.spin();
                double out = engine.color(result, Color.RED, bet);

                if (out > 0) {
                    balance = balance - bet + out;
                    bet = baseBet;
                } else {
                    balance -= bet;
                    if (bet * 2 <= balance && busts < maxDoubles) {
                        bet *= 2;
                    } else {
                        bet = baseBet;
                        busts++;
                    }
                }
            }

            if (balance <= 0) broke++;
            if (balance > startBalance) profitable++;
            totalEnd += balance;
            totalBust += busts;
        }

        double avgEnd = totalEnd / players;
        System.out.printf("  Základná stávka     : %.2f€%n", baseBet);
        System.out.printf("  Max zdvojenia       : %d (limit stávky: %.2f€)%n",
                maxDoubles, baseBet * Math.pow(2, maxDoubles));
        System.out.printf("  Skrachovaných       : %s%d (%.1f%%)%s%n",
                RED, broke, broke * 100.0 / players, RESET);
        System.out.printf("  V zisku             : %s%d (%.1f%%)%s%n",
                GREEN, profitable, profitable * 100.0 / players, RESET);
        System.out.printf("  Priemerný zostatok  : %s%.2f€%s%n",
                avgEnd >= startBalance ? GREEN : RED, avgEnd, RESET);
        System.out.printf("  Priemerný počet resetov (limit): %.1f%n",
                (double) totalBust / players);
    }


    // 4. Chi-square test

    static void chiSquareTest(RouletteEngine engine, int rounds) {
        int[] counts = new int[37];
        for (int i = 0; i < rounds; i++) {
            counts[engine.spin().getValue()]++;
        }

        double expected = (double) rounds / 37.0;
        double chi2 = 0;
        for (int c : counts) {
            double diff = c - expected;
            chi2 += diff * diff / expected;
        }

        // Kritická hodnota pre df=36, α=0.05 je 50.998
        double critical = 50.998;
        boolean pass = chi2 < critical;

        System.out.printf("  Chi² štatistika : %.4f%n", chi2);
        System.out.printf("  Kritická hodnota: %.3f  (df=36, α=0.05)%n", critical);
        System.out.printf("  Výsledok        : %s%s%s%n",
                pass ? GREEN : RED,
                pass ? "✅ PASS – RNG je rovnomerný" : "❌ FAIL – RNG nie je rovnomerný",
                RESET);

        // Top 5 najčastejších a najmenej častých čísel
        Integer[] nums = new Integer[37];
        for (int i = 0; i < 37; i++) nums[i] = i;
        Arrays.sort(nums, (a, b) -> counts[b] - counts[a]);

        System.out.print("  Najčastejšie    : ");
        for (int i = 0; i < 5; i++)
            System.out.printf("%2d(%d) ", nums[i], counts[nums[i]]);
        System.out.println();

        System.out.print("  Najmenej časté  : ");
        for (int i = 36; i > 31; i--)
            System.out.printf("%2d(%d) ", nums[i], counts[nums[i]]);
        System.out.println();
    }


    // 5. Losing streak analýza

    static void losingStreakAnalysis(RouletteEngine engine, int rounds) {
        int maxStreak     = 0;
        int currentStreak = 0;
        Map<Integer, Integer> streakDist = new TreeMap<>();
        int streakCount = 0;

        for (int i = 0; i < rounds; i++) {
            RouletteNumber r = engine.spin();
            double out = engine.color(r, Color.RED, 1.0);
            if (out == 0) {
                currentStreak++;
                maxStreak = Math.max(maxStreak, currentStreak);
            } else {
                if (currentStreak > 0) {
                    streakDist.merge(currentStreak, 1, Integer::sum);
                    streakCount++;
                }
                currentStreak = 0;
            }
        }

        System.out.printf("  Celkový počet spinov : %s%n", format(rounds));
        System.out.printf("  Najdlhšia séria strát: %s%d%s po sebe%n", RED, maxStreak, RESET);
        System.out.printf("  Teoretická pravdep.  :%n");

        double pLoss = 19.0 / 37.0;
        System.out.println("  ┌─────────┬──────────────┬────────────────┐");
        System.out.println("  │  Séria  │  Teória (%)  │  Simulácia (%) │");
        System.out.println("  ├─────────┼──────────────┼────────────────┤");
        for (int s = 1; s <= Math.min(maxStreak, 12); s++) {
            double theory = Math.pow(pLoss, s) * Math.pow(1 - pLoss, 1) * 100.0;
            int simCount  = streakDist.getOrDefault(s, 0);
            double simPct = streakCount > 0 ? simCount * 100.0 / streakCount : 0;
            System.out.printf("  │   %3dx   │   %8.4f%%  │     %8.4f%%  │%n",
                    s, theory, simPct);
        }
        System.out.println("  └─────────┴──────────────┴────────────────┘");
    }


    // Helpers

    static void printHeader() {
        System.out.println(YELLOW + BOLD);
        System.out.println("  ╔══════════════════════════════════════════════════════════╗");
        System.out.println("  ║        🎡  ROULETTE MONTE CARLO SIMULÁCIA  🎡            ║");
        System.out.println("  ║            Európska ruleta  |  Java edition             ║");
        System.out.println("  ╚══════════════════════════════════════════════════════════╝");
        System.out.println(RESET);
        System.out.println("  Teoretické RTP    : " + GREEN + "97.2973%" + RESET);
        System.out.println("  House edge        : " + RED   + " 2.7027%" + RESET);
        System.out.println("  Počet políčok     : 37  (0–36)");
    }

    static String format(int n) {
        return String.format("%,d", n).replace(',', ' ');
    }
}