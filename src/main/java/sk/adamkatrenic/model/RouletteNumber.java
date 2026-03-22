package sk.adamkatrenic.model;

public record RouletteNumber(int value, Color color) {

    public RouletteNumber {
        if (value < 0 || value > 36)
            throw new IllegalArgumentException("Hodnota musí byť 0–36, dostalo: " + value);
        if (color == null)
            throw new IllegalArgumentException("Farba nesmie byť null.");
    }
}