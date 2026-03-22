package sk.adamkatrenic.logic;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import sk.adamkatrenic.model.Color;
import sk.adamkatrenic.model.RouletteNumber;
import sk.adamkatrenic.strategy.*;
import sk.adamkatrenic.strategy.Strategies.*;

import java.util.Random;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit testy pre RouletteEngine a BetStrategy implementácie.
 *
 * Princípy:
 *  - deterministický seed pre reprodukovateľnosť
 *  - každý test testuje jednu vec (Single Responsibility)
 *  - hraničné hodnoty (0, 36, neplatné vstupy)
 *  - štatistické testy pre RTP
 */
@DisplayName("Roulette Engine – Unit testy")
class RouletteEngineTest {

    // Seed pre reprodukovateľné testy
    private static final long SEED = 12345L;

    private RouletteEngine engine;

    @BeforeEach
    void setUp() {
        engine = new RouletteEngine(new Random(SEED));
    }

    // ═══════════════════════════════════════════════════════════════════
    // Spin – základné vlastnosti
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("spin()")
    class SpinTests {

        @Test
        @DisplayName("Vráti číslo v rozsahu 0–36")
        void spinReturnsNumberInRange() {
            for (int i = 0; i < 10_000; i++) {
                RouletteNumber r = engine.spin();
                assertThat(r.getValue()).isBetween(0, 36);
            }
        }

        @Test
        @DisplayName("Nula má zelenú farbu")
        void zeroIsGreen() {
            // Prechádzame spiny kým nenájdeme 0
            RouletteNumber zero = spinUntil(engine, 0);
            assertThat(zero.getColor()).isEqualTo(Color.GREEN);
        }

        @Test
        @DisplayName("Červené čísla majú správnu farbu")
        void redNumbersAreRed() {
            int[] redNumbers = {1,3,5,7,9,12,14,16,18,19,21,23,25,27,30,32,34,36};
            for (int n : redNumbers) {
                RouletteNumber r = spinUntil(engine, n);
                assertThat(r.getColor())
                    .as("Číslo %d by malo byť červené", n)
                    .isEqualTo(Color.RED);
            }
        }

        @Test
        @DisplayName("Čierne čísla majú správnu farbu")
        void blackNumbersAreBlack() {
            int[] blackNumbers = {2,4,6,8,10,11,13,15,17,20,22,24,26,28,29,31,33,35};
            for (int n : blackNumbers) {
                RouletteNumber r = spinUntil(engine, n);
                assertThat(r.getColor())
                    .as("Číslo %d by malo byť čierne", n)
                    .isEqualTo(Color.BLACK);
            }
        }

        @Test
        @DisplayName("Distribúcia čísel je rovnomerná (chi-square)")
        void distributionIsUniform() {
            int[] counts = new int[37];
            int rounds = 370_000;
            RouletteEngine e = new RouletteEngine(new Random(99L));
            for (int i = 0; i < rounds; i++) counts[e.spin().getValue()]++;

            double expected = rounds / 37.0;
            double chi2 = 0;
            for (int c : counts) chi2 += Math.pow(c - expected, 2) / expected;

            // Kritická hodnota pre df=36, α=0.01 je 58.619
            assertThat(chi2)
                .as("Chi² = %.2f, RNG nie je rovnomerný", chi2)
                .isLessThan(58.619);
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // StraightUp stratégia
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("StraightUp strategy")
    class StraightUpTests {

        @Test
        @DisplayName("Výhra vráti 36× stávku")
        void winReturns36xBet() {
            BetStrategy s = new StraightUp(7);
            RouletteNumber hit = new RouletteNumber(7, Color.RED);
            assertThat(s.calculatePayout(hit, 10.0)).isEqualTo(360.0);
        }

        @Test
        @DisplayName("Prehra vráti 0")
        void lossReturnsZero() {
            BetStrategy s = new StraightUp(7);
            RouletteNumber miss = new RouletteNumber(8, Color.BLACK);
            assertThat(s.calculatePayout(miss, 10.0)).isEqualTo(0.0);
        }

        @ParameterizedTest(name = "Neplatné číslo: {0}")
        @ValueSource(ints = {-1, 37, 100})
        @DisplayName("Vyhodí výnimku pre čísla mimo rozsahu")
        void throwsForInvalidNumber(int n) {
            assertThatThrownBy(() -> new StraightUp(n))
                .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Nula (0) je platná stávka")
        void zeroIsValidStraightUp() {
            BetStrategy s = new StraightUp(0);
            RouletteNumber zero = new RouletteNumber(0, Color.GREEN);
            assertThat(s.calculatePayout(zero, 5.0)).isEqualTo(180.0);
        }

        @Test
        @DisplayName("RTP sa blíži k 97.2973% (±0.5%)")
        void rtpIsCorrect() {
            assertRtp(new StraightUp(18), 97.2973, 1.0, 5_000_000);
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // ColorBet stratégia
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("ColorBet strategy")
    class ColorBetTests {

        @Test
        @DisplayName("Správna farba vráti 2× stávku")
        void correctColorReturns2x() {
            BetStrategy s = new ColorBet(Color.RED);
            assertThat(s.calculatePayout(new RouletteNumber(1, Color.RED), 50.0))
                .isEqualTo(100.0);
        }

        @Test
        @DisplayName("Nesprávna farba vráti 0")
        void wrongColorReturnsZero() {
            BetStrategy s = new ColorBet(Color.RED);
            assertThat(s.calculatePayout(new RouletteNumber(2, Color.BLACK), 50.0))
                .isEqualTo(0.0);
        }

        @Test
        @DisplayName("Zelená (0) je prehra pre farebné stávky")
        void greenIsLoss() {
            BetStrategy red = new ColorBet(Color.RED);
            BetStrategy black = new ColorBet(Color.BLACK);
            RouletteNumber zero = new RouletteNumber(0, Color.GREEN);
            assertThat(red.calculatePayout(zero, 10.0)).isEqualTo(0.0);
            assertThat(black.calculatePayout(zero, 10.0)).isEqualTo(0.0);
        }

        @Test
        @DisplayName("Stávka na zelenú vyhodí výnimku")
        void greenBetThrows() {
            assertThatThrownBy(() -> new ColorBet(Color.GREEN))
                .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("RTP sa blíži k 97.2973% (±0.5%)")
        void rtpIsCorrect() {
            assertRtp(new ColorBet(Color.RED), 97.2973, 0.5, 1_000_000);
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // EvenOdd stratégia
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("EvenOdd strategy")
    class EvenOddTests {

        @Test
        @DisplayName("Párne číslo – stávka Párne vyhráva")
        void evenWinsOnEven() {
            BetStrategy s = new EvenOdd(true);
            assertThat(s.calculatePayout(new RouletteNumber(4, Color.BLACK), 10.0))
                .isEqualTo(20.0);
        }

        @Test
        @DisplayName("Nepárne číslo – stávka Párne prehráva")
        void evenLosesOnOdd() {
            BetStrategy s = new EvenOdd(true);
            assertThat(s.calculatePayout(new RouletteNumber(3, Color.RED), 10.0))
                .isEqualTo(0.0);
        }

        @Test
        @DisplayName("Nula (0) je prehra pre obe stávky")
        void zeroLosesForBoth() {
            RouletteNumber zero = new RouletteNumber(0, Color.GREEN);
            assertThat(new EvenOdd(true).calculatePayout(zero, 10.0)).isEqualTo(0.0);
            assertThat(new EvenOdd(false).calculatePayout(zero, 10.0)).isEqualTo(0.0);
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // Column stratégia
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Column strategy")
    class ColumnTests {

        @ParameterizedTest(name = "Číslo {0} patrí do stĺpca {1}")
        @CsvSource({
            "1, 1",  "4, 1",  "7, 1",  "34, 1",
            "2, 2",  "5, 2",  "8, 2",  "35, 2",
            "3, 3",  "6, 3",  "9, 3",  "36, 3"
        })
        @DisplayName("Čísla sú správne priradené do stĺpcov")
        void numberBelongsToCorrectColumn(int number, int expectedColumn) {
            BetStrategy s = new Column(expectedColumn);
            // Farba nie je relevantná pre Column
            Color c = number % 2 == 0 ? Color.BLACK : Color.RED;
            assertThat(s.calculatePayout(new RouletteNumber(number, c), 10.0))
                .as("Číslo %d by malo patriť do stĺpca %d", number, expectedColumn)
                .isEqualTo(30.0);
        }

        @Test
        @DisplayName("Nula prehráva")
        void zeroLoses() {
            assertThat(new Column(1).calculatePayout(new RouletteNumber(0, Color.GREEN), 10.0))
                .isEqualTo(0.0);
        }

        @ParameterizedTest(name = "Neplatný stĺpec: {0}")
        @ValueSource(ints = {0, 4, -1})
        @DisplayName("Vyhodí výnimku pre neplatný stĺpec")
        void throwsForInvalidColumn(int col) {
            assertThatThrownBy(() -> new Column(col))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // Dozen stratégia
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Dozen strategy")
    class DozenTests {

        @ParameterizedTest(name = "Číslo {0} patrí do desiatky {1}")
        @CsvSource({
            "1, 1", "12, 1",
            "13, 2", "24, 2",
            "25, 3", "36, 3"
        })
        void numberBelongsToCorrectDozen(int number, int dozen) {
            BetStrategy s = new Dozen(dozen);
            Color c = number % 2 == 0 ? Color.BLACK : Color.RED;
            assertThat(s.calculatePayout(new RouletteNumber(number, c), 10.0))
                .isEqualTo(30.0);
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // RouletteEngine.evaluate() – integračné testy
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("evaluate() – integračné testy")
    class EvaluateTests {

        @Test
        @DisplayName("Záporná stávka vyhodí výnimku")
        void negativeBetThrows() {
            assertThatThrownBy(() -> engine.evaluate(new ColorBet(Color.RED), -5.0))
                .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Nulová stávka vyhodí výnimku")
        void zeroBetThrows() {
            assertThatThrownBy(() -> engine.evaluate(new ColorBet(Color.RED), 0.0))
                .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Výplata je vždy >= 0")
        void payoutIsNonNegative() {
            BetStrategy s = new ColorBet(Color.RED);
            for (int i = 0; i < 1000; i++) {
                assertThat(engine.evaluate(s, 10.0)).isGreaterThanOrEqualTo(0.0);
            }
        }

        @Test
        @DisplayName("Null RNG vyhodí výnimku")
        void nullRngThrows() {
            assertThatThrownBy(() -> new RouletteEngine(null))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // Pomocné metódy
    // ═══════════════════════════════════════════════════════════════════

    /**
     * Točí kolesom kým nevypadne požadované číslo.
     * Používa separátny engine aby nenarušil stav hlavného.
     */
    private RouletteNumber spinUntil(RouletteEngine e, int target) {
        RouletteEngine fresh = new RouletteEngine(new Random());
        for (int i = 0; i < 100_000; i++) {
            RouletteNumber r = fresh.spin();
            if (r.getValue() == target) return r;
        }
        throw new AssertionError("Číslo " + target + " sa neobjavilo po 100 000 spinoch.");
    }

    /**
     * Generický RTP test pre ľubovoľnú stratégiu.
     *
     * @param strategy   testovaná stratégia
     * @param expected   teoretické RTP v %
     * @param tolerance  povolená odchýlka v %
     * @param rounds     počet kôl simulácie
     */
    private void assertRtp(BetStrategy strategy, double expected,
                           double tolerance, int rounds) {
        RouletteEngine e = new RouletteEngine(new Random(SEED));
        double totalIn = 0, totalOut = 0;
        for (int i = 0; i < rounds; i++) {
            totalIn += 1.0;
            totalOut += e.evaluate(strategy, 1.0);
        }
        double rtp = totalOut / totalIn * 100.0;
        assertThat(rtp)
            .as("RTP stratégie '%s': %.4f%% (očakávané %.4f%% ± %.1f%%)",
                strategy.getName(), rtp, expected, tolerance)
            .isCloseTo(expected, withinPercentage(tolerance));
    }
}
