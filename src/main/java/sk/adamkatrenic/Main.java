package sk.adamkatrenic;

import sk.adamkatrenic.logic.RouletteEngine;
import sk.adamkatrenic.logic.SaveManager;
import sk.adamkatrenic.model.*;

import java.util.Scanner;

public class Main {

    static final String RESET  = Ansi.RESET;
    static final String YELLOW = Ansi.YELLOW;
    static final String CYAN   = Ansi.CYAN;
    static final String GREEN  = Ansi.GREEN;
    static final String RED    = Ansi.RED;
    static final String BOLD   = Ansi.BOLD;

    public static void main(String[] args) {
        RouletteEngine engine = new RouletteEngine();
        GameStats stats = new GameStats();
        Scanner scanner = new Scanner(System.in);

        printBanner();

        double balance = 1000.0;
        double saved = SaveManager.load();
        if (saved > 0) {
            System.out.print("Chceš pokračovať s uloženým zostatkom? (a/n): ");
            String ans = scanner.next();
            if (ans.equalsIgnoreCase("a")) balance = saved;
        }

        while (balance > 0) {
            System.out.printf("%n" + BOLD + CYAN + "═══════════════════════════════%n" + RESET);
            System.out.printf(BOLD + "  💰 Zostatok: " + YELLOW + "%.2f€%n" + RESET, balance);
            System.out.printf(CYAN + "═══════════════════════════════%n" + RESET);

            printMenu();
            System.out.print("Tvoja voľba: ");
            int choice = readInt(scanner);

            switch (choice) {
                case 0 -> {
                    SaveManager.save(balance);
                    System.out.println(GREEN + "\nĎakujeme za hru! Odnášaš si: "
                            + YELLOW + String.format("%.2f€", balance) + RESET);
                    stats.printStats();
                    scanner.close();
                    return;
                }
                case 7 -> { stats.printHistory(); continue; }
                case 8 -> { stats.printStats(); continue; }
                case 9 -> { SaveManager.save(balance); continue; }
            }

            System.out.printf("Koľko chceš staviť? (zostatok: %.2f€): ", balance);
            double bet = readDouble(scanner);
            if (bet <= 0 || bet > balance) {
                System.out.println(RED + "❌ Neplatná suma!" + RESET);
                continue;
            }

            double payout = 0;
            boolean validBet = true;

            switch (choice) {
                case 1 -> {
                    System.out.print("Zadaj číslo (0-36): ");
                    int num = readInt(scanner);
                    if (!engine.isValidNumber(num)) {
                        System.out.println(RED + "⚠️ Neplatné číslo!" + RESET);
                        validBet = false;
                    } else {
                        RouletteNumber r = spinAndShow(engine);
                        payout = engine.straightUp(r, num, bet);
                        recordAndShow(stats, r, payout, bet);
                    }
                }
                case 2 -> {
                    System.out.print("Farba (1=🔴 ČERVENÁ, 2=⚫ ČIERNA): ");
                    int c = readInt(scanner);
                    Color picked = (c == 1) ? Color.RED : Color.BLACK;
                    RouletteNumber r = spinAndShow(engine);
                    payout = engine.color(r, picked, bet);
                    recordAndShow(stats, r, payout, bet);
                }
                case 3 -> {
                    System.out.print("(1=PÁRNE, 2=NEPÁRNE): ");
                    int e = readInt(scanner);
                    RouletteNumber r = spinAndShow(engine);
                    payout = engine.evenOdd(r, e == 1, bet);
                    recordAndShow(stats, r, payout, bet);
                }
                case 4 -> {
                    System.out.print("(1=NÍZKE 1-18, 2=VYSOKÉ 19-36): ");
                    int h = readInt(scanner);
                    RouletteNumber r = spinAndShow(engine);
                    payout = engine.half(r, h == 1, bet);
                    recordAndShow(stats, r, payout, bet);
                }
                case 5 -> {
                    System.out.print("Stĺpec (1/2/3): ");
                    int col = readInt(scanner);
                    if (col < 1 || col > 3) { System.out.println(RED + "⚠️ Neplatný stĺpec!" + RESET); validBet = false; break; }
                    RouletteNumber r = spinAndShow(engine);
                    payout = engine.column(r, col, bet);
                    recordAndShow(stats, r, payout, bet);
                }
                case 6 -> {
                    System.out.print("Desiatka (1=1-12, 2=13-24, 3=25-36): ");
                    int doz = readInt(scanner);
                    if (doz < 1 || doz > 3) { System.out.println(RED + "⚠️ Neplatná desiatka!" + RESET); validBet = false; break; }
                    RouletteNumber r = spinAndShow(engine);
                    payout = engine.dozen(r, doz, bet);
                    recordAndShow(stats, r, payout, bet);
                }
                default -> { System.out.println(RED + "⚠️ Neplatná voľba!" + RESET); validBet = false; }
            }

            if (validBet) {
                balance = balance - bet + payout;
                System.out.printf("💰 Nový zostatok: " + YELLOW + "%.2f€%n" + RESET, balance);
            }
        }

        System.out.println(RED + "\n💸 Prišiel si o všetky peniaze. Hra končí." + RESET);
        stats.printStats();
        scanner.close();
    }

    private static RouletteNumber spinAndShow(RouletteEngine engine) {
        System.out.println(CYAN + "\n🎡 Točíme..." + RESET);
        RouletteNumber r = engine.spin();
        String colorStr = switch (r.getColor()) {
            case RED   -> RED   + "🔴 ČERVENÁ";
            case BLACK -> "⚫ ČIERNA";
            case GREEN -> GREEN + "🟢 ZELENÁ";
        };
        System.out.printf("  Výsledok: " + BOLD + "%s %s%2d%s%n" + RESET,
                colorStr, YELLOW, r.getValue(), RESET);
        return r;
    }

    private static void recordAndShow(GameStats stats, RouletteNumber r,
                                      double payout, double bet) {
        boolean won = payout > 0;
        double delta = won ? payout - bet : bet;
        if (won) System.out.println(GREEN + "🎉 VÝHRA! +" + String.format("%.2f", payout - bet) + "€" + RESET);
        else     System.out.println(RED   + "😞 Prehra. -" + String.format("%.2f", bet) + "€" + RESET);
        stats.recordResult(r.getValue(), r.getColor(), won, delta);
    }

    private static void printMenu() {
        System.out.println(CYAN + "\n  TYPY STÁVOK:" + RESET);
        System.out.println("  1. Priame číslo     (výhra 35:1)");
        System.out.println("  2. Farba            (výhra 1:1)");
        System.out.println("  3. Párne / Nepárne  (výhra 1:1)");
        System.out.println("  4. Nízke / Vysoké   (výhra 1:1)");
        System.out.println("  5. Stĺpec           (výhra 2:1)");
        System.out.println("  6. Desiatka         (výhra 2:1)");
        System.out.println(CYAN + "\n  OSTATNÉ:" + RESET);
        System.out.println("  7. História kôl");
        System.out.println("  8. Štatistiky");
        System.out.println("  9. Uložiť hru");
        System.out.println("  0. Ukončiť hru");
    }

    private static void printBanner() {
        System.out.println(YELLOW + BOLD);
        System.out.println("  ╔══════════════════════════════════╗");
        System.out.println("  ║   🎡  ROULETTE  SIMULATOR  🎡    ║");
        System.out.println("  ║          európska verzia         ║");
        System.out.println("  ╚══════════════════════════════════╝");
        System.out.println(RESET);
    }

    private static int readInt(Scanner s) {
        try { return Integer.parseInt(s.next().trim()); }
        catch (NumberFormatException e) { return -1; }
    }

    private static double readDouble(Scanner s) {
        try { return Double.parseDouble(s.next().trim()); }
        catch (NumberFormatException e) { return -1; }
    }
}