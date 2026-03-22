# 🎡 Roulette Simulator
![Build](https://img.shields.io/badge/build-passing-brightgreen)
![Tests](https://img.shields.io/badge/tests-46%20passed-brightgreen)
![Java](https://img.shields.io/badge/Java-17-orange)

Európska ruleta implementovaná v Jave so simulačným enginom, Monte Carlo RTP analýzou a plným testovým krytím.

---

## Štruktúra projektu

```
src/
├── main/java/sk/adamkatrenic/
│   ├── Main.java                        # Interaktívna CLI hra
│   ├── logic/
│   │   ├── RouletteEngine.java          # Herný engine (spin, evaluate)
│   │   └── SaveManager.java            # Ukladanie/načítanie zostatku
│   ├── model/
│   │   ├── Color.java                  # RED | BLACK | GREEN
│   │   ├── RouletteNumber.java         # Výsledok spinu (hodnota + farba)
│   │   ├── GameStats.java              # Štatistiky a história kôl
│   │   └── Ansi.java                   # ANSI farebné kódy pre terminál
│   ├── strategy/
│   │   ├── BetStrategy.java            # Interface pre typy stávok
│   │   └── Strategies.java             # StraightUp, Color, EvenOdd, Half, Column, Dozen
│   └── simulation/
│       └── RouletteSimulation.java     # Monte Carlo RTP simulácia
└── test/java/sk/adamkatrenic/logic/
    └── RouletteEngineTest.java         # JUnit 5 unit testy
```

---

## Typy stávok

| Stávka            | Odds | RTP (teória) |
|-------------------|------|--------------|
| Priame číslo      | 35:1 | 97.2973 %    |
| Farba             | 1:1  | 97.2973 %    |
| Párne / Nepárne   | 1:1  | 97.2973 %    |
| Nízke / Vysoké    | 1:1  | 97.2973 %    |
| Stĺpec            | 2:1  | 97.2973 %    |
| Desiatka          | 2:1  | 97.2973 %    |

> Európska ruleta má jedno nulové políčko, čo dáva house edge **2.7027 %**.

---

## Spustenie

### Požiadavky
- Java 17+
- Maven 3.8+

### CLI hra
```bash
mvn package -q
java -jar target/roulette-simulator.jar
```

### Testy
```bash
mvn test
```

### Monte Carlo simulácia
```bash
mvn compile -q
mvn exec:java -Dexec.mainClass="sk.adamkatrenic.simulation.RouletteSimulation"
```

---

## Dizajnové rozhodnutia

### SecureRandom v produkcii
`RouletteEngine` používa `java.security.SecureRandom` ako predvolený RNG. Kasínové enginy podliehajú RNG auditom (napr. eCOGRA, BMM), kde je kryptograficky silný generátor požiadavkou. Pre testovanie a reprodukovateľné simulácie je možné predať deterministický `Random` so seedom:

```java
RouletteEngine engine = new RouletteEngine(new Random(42L));
```

### BetStrategy interface
Každý typ stávky je samostatná trieda implementujúca `BetStrategy`. Pridanie novej stávky (napr. Split, Street, Corner) nevyžaduje zmenu v `RouletteEngine` – stačí implementovať rozhranie.

```java
public interface BetStrategy {
    double calculatePayout(RouletteNumber result, double bet);
    String getName();
    String getPayoutRatio();
}
```

### Testovacia stratégia
- **Unit testy** – každá stratégia má testy pre výhru, prehru, hraničné hodnoty a neplatné vstupy
- **Parametrizované testy** – `@ParameterizedTest` pre overenie všetkých stĺpcov a desiatiek
- **Štatistické testy** – Chi-square test rovnomernosti RNG a RTP test s toleranciou ±0.5 %
- **Seed-ovateľný RNG** – všetky testy sú reprodukovateľné

---

## Monte Carlo výstupy (10M spinov)

```
  Priame číslo (18)    RTP:  97.2931%   House Edge: 2.7069%
  Farba – Červená      RTP:  97.3015%   House Edge: 2.6985%
  Párne                RTP:  97.2887%   House Edge: 2.7113%
  ...
  Chi² štatistika : 34.21   ✅ PASS (kritická hodnota: 50.998)
  Najdlhšia séria strát: 23x
```

---

## Autor

Adam Katrenic – [github.com/adamkatrenic](https://github.com/adamkatrenic)
