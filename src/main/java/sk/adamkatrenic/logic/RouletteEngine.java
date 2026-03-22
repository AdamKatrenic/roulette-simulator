package sk.adamkatrenic.logic;

import sk.adamkatrenic.model.Color;
import sk.adamkatrenic.model.RouletteNumber;
import sk.adamkatrenic.strategy.BetStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.SecureRandom;
import java.util.Random;

public class RouletteEngine {

    private static final Logger log   = LoggerFactory.getLogger(RouletteEngine.class);
    private static final Logger audit = LoggerFactory.getLogger("AUDIT");

    private static final int[] RED_NUMBERS = {
            1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36
    };

    private final Random rng;

    public RouletteEngine() {
        this.rng = new SecureRandom();
        log.info("RouletteEngine inicializovaný s SecureRandom.");
    }

    public RouletteEngine(Random rng) {
        if (rng == null) throw new IllegalArgumentException("RNG nesmie byť null.");
        this.rng = rng;
        log.debug("RouletteEngine inicializovaný s vlastným RNG: {}", rng.getClass().getSimpleName());
    }

    public RouletteNumber spin() {
        int value = rng.nextInt(37);
        Color color = (value == 0) ? Color.GREEN
                : isRed(value) ? Color.RED
                : Color.BLACK;
        RouletteNumber result = new RouletteNumber(value, color);
        audit.info("SPIN result={} color={}", value, color);
        return result;
    }

    public double evaluate(BetStrategy strategy, double bet) {
        validateBet(bet);
        if (strategy == null) throw new IllegalArgumentException("Stratégia nesmie byť null.");
        RouletteNumber result = spin();
        double payout = strategy.calculatePayout(result, bet);
        audit.info("BET strategy={} bet={} result={}/{} payout={} outcome={}",
                strategy.getName(), bet, result.value(), result.color(),
                payout, payout > 0 ? "WIN" : "LOSS");
        return payout;
    }

    public double evaluate(BetStrategy strategy, RouletteNumber result, double bet) {
        validateBet(bet);
        if (strategy == null) throw new IllegalArgumentException("Stratégia nesmie byť null.");
        if (result == null)   throw new IllegalArgumentException("Výsledok nesmie byť null.");
        double payout = strategy.calculatePayout(result, bet);
        audit.info("BET strategy={} bet={} result={}/{} payout={} outcome={}",
                strategy.getName(), bet, result.value(), result.color(),
                payout, payout > 0 ? "WIN" : "LOSS");
        return payout;
    }

    // ── Pomocné metódy ────────────────────────────────────────────────────

    public boolean isValidNumber(int n) { return n >= 0 && n <= 36; }

    public double straightUp(RouletteNumber r, int picked, double bet) {
        validateBet(bet); validateResult(r);
        return r.value() == picked ? bet * 36 : 0;
    }

    public double color(RouletteNumber r, Color picked, double bet) {
        validateBet(bet); validateResult(r);
        if (picked == null) throw new IllegalArgumentException("Farba nesmie byť null.");
        return r.color() == picked ? bet * 2 : 0;
    }

    public double evenOdd(RouletteNumber r, boolean even, double bet) {
        validateBet(bet); validateResult(r);
        int v = r.value();
        if (v == 0) return 0;
        return (v % 2 == 0) == even ? bet * 2 : 0;
    }

    public double half(RouletteNumber r, boolean low, double bet) {
        validateBet(bet); validateResult(r);
        int v = r.value();
        if (v == 0) return 0;
        return (low ? v <= 18 : v >= 19) ? bet * 2 : 0;
    }

    public double column(RouletteNumber r, int col, double bet) {
        validateBet(bet); validateResult(r);
        if (col < 1 || col > 3) throw new IllegalArgumentException("Stĺpec musí byť 1–3, dostalo: " + col);
        int v = r.value();
        if (v == 0) return 0;
        int c = (v % 3 == 0) ? 3 : v % 3;
        return c == col ? bet * 3 : 0;
    }

    public double dozen(RouletteNumber r, int dozen, double bet) {
        validateBet(bet); validateResult(r);
        if (dozen < 1 || dozen > 3) throw new IllegalArgumentException("Desiatka musí byť 1–3, dostalo: " + dozen);
        int v = r.value();
        if (v == 0) return 0;
        return ((v - 1) / 12 + 1) == dozen ? bet * 3 : 0;
    }

    // ── Validácia ─────────────────────────────────────────────────────────

    private void validateBet(double bet) {
        if (bet <= 0) throw new IllegalArgumentException("Stávka musí byť kladná, dostalo: " + bet);
    }

    private void validateResult(RouletteNumber r) {
        if (r == null) throw new IllegalArgumentException("Výsledok spinu nesmie byť null.");
    }

    private boolean isRed(int n) {
        for (int r : RED_NUMBERS) if (r == n) return true;
        return false;
    }
}