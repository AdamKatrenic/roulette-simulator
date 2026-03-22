# 🎡 Roulette Simulator

![Build](https://img.shields.io/badge/build-passing-brightgreen)
![Tests](https://img.shields.io/badge/tests-46%20passed-brightgreen)
![Java](https://img.shields.io/badge/Java-17-orange)
![License](https://img.shields.io/badge/license-MIT-blue)

Európska ruleta implementovaná v Jave so simulačným enginom, Monte Carlo RTP analýzou a plným testovým krytím.

---

## Štruktúra projektu

```
src/
├── main/java/sk/adamkatrenic/
│   ├── Main.java                        # Interaktívna CLI hra
│   ├── logic/
│   │   ├── RouletteEngine.java          # Herný engine (spin, evaluate, audit log)
│   │   └── SaveManager.java            # Ukladanie/načítanie zostatku
│   ├── model/
│   │   ├── Color.java                  # RED | BLACK | GREEN
│   │   ├── RouletteNumber.java         # Immutable record – výsledok spinu
│   │   ├── GameStats.java              # Štatistiky a história kôl
│   │   └── Ansi.java                   # ANSI farebné kódy pre terminál
│   ├── strategy/
│   │   ├── BetStrategy.java            # Interface pre typy stávok
│   │   └── Strategies.java             # StraightUp, Color, EvenOdd, Half, Column, Dozen
│   └── simulation/
│       └── RouletteSimulation.java     # Monte Carlo RTP simulácia
├── main/resources/
│   └── logback.xml                     # Logback konfigurácia (konzola + audit súbor)
└── test/
    ├── java/sk/adamkatrenic/logic/
    │   └── RouletteEngineTest.java     # 46 JUnit 5 unit testov
    └── resources/
        └── logback-test.xml           # Audit log vypnutý počas testov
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

### RouletteNumber ako record
`RouletteNumber` je immutable value object – prirodzený kandidát pre Java `record`. Kompilátor automaticky generuje konštruktor, `equals()`, `hashCode()` a `toString()`.

```java
public record RouletteNumber(int value, Color color) {}
```

### Audit logovanie
Každý spin a stávka sú zalogované cez SLF4J do dedikovaného audit logu (`logs/audit.log`) s dennou rotáciou. Audit log je oddelený od aplikačného logu – štandard v regulovanom kasínovom prostredí.

```
2026-03-22 21:34:01.123 [AUDIT] SPIN result=17 color=BLACK
2026-03-22 21:34:01.124 [AUDIT] BET strategy=Color (RED) bet=10.0 result=17/BLACK payout=0.0 outcome=LOSS
```

Počas testovania je audit log vypnutý cez `logback-test.xml` – testy bežia bez I/O overhead.

### Testovacia stratégia
- **Unit testy** – každá stratégia má testy pre výhru, prehru, hraničné hodnoty a neplatné vstupy
- **Parametrizované testy** – `@ParameterizedTest` pre overenie všetkých stĺpcov a desiatiek
- **Štatistické testy** – Chi-square test rovnomernosti RNG a RTP test s toleranciou ±1 %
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
