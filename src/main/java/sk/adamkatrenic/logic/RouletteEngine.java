package sk.adamkatrenic.logic;

import sk.adamkatrenic.model.Color;
import sk.adamkatrenic.model.RouletteNumber;
import sk.adamkatrenic.strategy.BetStrategy;

import java.security.SecureRandom;
import java.util.Random;

/**
 * Jadro európskej rulety.
 *
 * <p>Predvolene používa {@link SecureRandom} – kryptograficky silný
 * generátor vyžadovaný v kasínovom prostredí (RNG audit, certifikácia).
 *
 * <p>Pre testovanie a reprodukovateľné simulácie je možné predať
 * deterministický {@link Random} so seedom cez konštruktor:
 * <pre>
 *     RouletteEngine engine = new RouletteEngine(new Random(42L));
 * </pre>
 */
public class RouletteEngine {

    private static final int[] RED_NUMBERS = {
        1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36
    };

    private final Random rng;

    /** Produkčný konštruktor – používa SecureRandom. */
    public RouletteEngine() {
        this.rng = new SecureRandom();
    }

    /**
     * Testovací / simulačný konštruktor.
     *
     * @param rng  ľubovoľná implementácia Random (napr. {@code new Random(seed)})
     */
    public RouletteEngine(Random rng) {
        if (rng == null) throw new IllegalArgumentException("RNG nesmie byť null.");
        this.rng = rng;
    }

    // ── Spin ──────────────────────────────────────────────────────────────

    /** Otočí kolesom a vráti výsledok. */
    public RouletteNumber spin() {
        int value = rng.nextInt(37);
        Color color = (value == 0) ? Color.GREEN
                    : isRed(value) ? Color.RED
                    : Color.BLACK;
        return new RouletteNumber(value, color);
    }

    // ── Stratégia ─────────────────────────────────────────────────────────

    /**
     * Vyhodnotí stávku pomocou ľubovoľnej {@link BetStrategy}.
     *
     * @param strategy  typ stávky
     * @param bet       výška stávky (musí byť > 0)
     * @return          výplata vrátane istiny, alebo 0 pri prehre
     */
    public double evaluate(BetStrategy strategy, double bet) {
        if (bet <= 0) throw new IllegalArgumentException("Stávka musí byť kladná.");
        RouletteNumber result = spin();
        return strategy.calculatePayout(result, bet);
    }

    /**
     * Vyhodnotí stávku na konkrétny spin (bez interného spinu) –
     * užitočné pri testovaní.
     */
    public double evaluate(BetStrategy strategy, RouletteNumber result, double bet) {
        if (bet <= 0) throw new IllegalArgumentException("Stávka musí byť kladná.");
        return strategy.calculatePayout(result, bet);
    }

    // ── Pomocné metódy (zachované pre spätnú kompatibilitu s Main.java) ───

    public boolean isValidNumber(int n)  { return n >= 0 && n <= 36; }

    public double straightUp(RouletteNumber r, int picked, double bet) {
        return r.getValue() == picked ? bet * 36 : 0;
    }

    public double color(RouletteNumber r, Color picked, double bet) {
        return r.getColor() == picked ? bet * 2 : 0;
    }

    public double evenOdd(RouletteNumber r, boolean even, double bet) {
        int v = r.getValue();
        if (v == 0) return 0;
        return (v % 2 == 0) == even ? bet * 2 : 0;
    }

    public double half(RouletteNumber r, boolean low, double bet) {
        int v = r.getValue();
        if (v == 0) return 0;
        return (low ? v <= 18 : v >= 19) ? bet * 2 : 0;
    }

    public double column(RouletteNumber r, int col, double bet) {
        int v = r.getValue();
        if (v == 0) return 0;
        int c = (v % 3 == 0) ? 3 : v % 3;
        return c == col ? bet * 3 : 0;
    }

    public double dozen(RouletteNumber r, int dozen, double bet) {
        int v = r.getValue();
        if (v == 0) return 0;
        return ((v - 1) / 12 + 1) == dozen ? bet * 3 : 0;
    }

    // ── Interné ───────────────────────────────────────────────────────────

    private boolean isRed(int n) {
        for (int r : RED_NUMBERS) if (r == n) return true;
        return false;
    }
}
