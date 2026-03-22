package sk.adamkatrenic.model;

public class RouletteNumber {
    private final int value;
    private final Color color;

    public RouletteNumber(int value, Color color) {
        this.value = value;
        this.color = color;
    }

    public int getValue() { return value; }
    public Color getColor() { return color; }
}