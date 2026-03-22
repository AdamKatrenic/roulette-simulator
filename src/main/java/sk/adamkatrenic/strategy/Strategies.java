package sk.adamkatrenic.strategy;

import sk.adamkatrenic.model.Color;
import sk.adamkatrenic.model.RouletteNumber;

public final class Strategies {

    private Strategies() {}

    // ── Priame číslo (Straight Up) ────────────────────────────────────────

    public static final class StraightUp implements BetStrategy {
        private final int pickedNumber;

        public StraightUp(int pickedNumber) {
            if (pickedNumber < 0 || pickedNumber > 36)
                throw new IllegalArgumentException("Číslo musí byť 0–36, dostalo: " + pickedNumber);
            this.pickedNumber = pickedNumber;
        }

        @Override
        public double calculatePayout(RouletteNumber result, double bet) {
            return result.getValue() == pickedNumber ? bet * 36 : 0;
        }

        @Override public String getName()         { return "Straight Up (" + pickedNumber + ")"; }
        @Override public String getPayoutRatio()  { return "35:1"; }
    }

    // ── Farba (Color) ─────────────────────────────────────────────────────

    public static final class ColorBet implements BetStrategy {
        private final Color pickedColor;

        public ColorBet(Color pickedColor) {
            if (pickedColor == Color.GREEN)
                throw new IllegalArgumentException("Stávka na zelenú nie je povolená.");
            this.pickedColor = pickedColor;
        }

        @Override
        public double calculatePayout(RouletteNumber result, double bet) {
            return result.getColor() == pickedColor ? bet * 2 : 0;
        }

        @Override public String getName()         { return "Color (" + pickedColor + ")"; }
        @Override public String getPayoutRatio()  { return "1:1"; }
    }

    // ── Párne / Nepárne (Even / Odd) ──────────────────────────────────────

    public static final class EvenOdd implements BetStrategy {
        private final boolean even;

        public EvenOdd(boolean even) { this.even = even; }

        @Override
        public double calculatePayout(RouletteNumber result, double bet) {
            int v = result.getValue();
            if (v == 0) return 0;   // 0 je ani párne ani nepárne v ruleta pravidlách
            return (v % 2 == 0) == even ? bet * 2 : 0;
        }

        @Override public String getName()         { return even ? "Even (Párne)" : "Odd (Nepárne)"; }
        @Override public String getPayoutRatio()  { return "1:1"; }
    }

    // ── Polovica (Low / High) ─────────────────────────────────────────────

    public static final class Half implements BetStrategy {
        private final boolean low;

        public Half(boolean low) { this.low = low; }

        @Override
        public double calculatePayout(RouletteNumber result, double bet) {
            int v = result.getValue();
            if (v == 0) return 0;
            return (low ? v <= 18 : v >= 19) ? bet * 2 : 0;
        }

        @Override public String getName()         { return low ? "Low (1-18)" : "High (19-36)"; }
        @Override public String getPayoutRatio()  { return "1:1"; }
    }

    // ── Stĺpec (Column) ───────────────────────────────────────────────────

    public static final class Column implements BetStrategy {
        private final int column; // 1, 2 alebo 3

        public Column(int column) {
            if (column < 1 || column > 3)
                throw new IllegalArgumentException("Stĺpec musí byť 1–3, dostalo: " + column);
            this.column = column;
        }

        @Override
        public double calculatePayout(RouletteNumber result, double bet) {
            int v = result.getValue();
            if (v == 0) return 0;
            // Stĺpec 1: 1,4,7,10... (v%3==1), Stĺpec 2: 2,5,8... (v%3==2), Stĺpec 3: 3,6,9... (v%3==0)
            int col = (v % 3 == 0) ? 3 : v % 3;
            return col == column ? bet * 3 : 0;
        }

        @Override public String getName()         { return "Column (" + column + ")"; }
        @Override public String getPayoutRatio()  { return "2:1"; }
    }

    // ── Desiatka (Dozen) ──────────────────────────────────────────────────

    public static final class Dozen implements BetStrategy {
        private final int dozen; // 1 = 1-12, 2 = 13-24, 3 = 25-36

        public Dozen(int dozen) {
            if (dozen < 1 || dozen > 3)
                throw new IllegalArgumentException("Desiatka musí byť 1–3, dostalo: " + dozen);
            this.dozen = dozen;
        }

        @Override
        public double calculatePayout(RouletteNumber result, double bet) {
            int v = result.getValue();
            if (v == 0) return 0;
            return ((v - 1) / 12 + 1) == dozen ? bet * 3 : 0;
        }

        @Override public String getName()         { return "Dozen (" + dozen + ")"; }
        @Override public String getPayoutRatio()  { return "2:1"; }
    }
}
