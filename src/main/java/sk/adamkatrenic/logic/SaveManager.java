package sk.adamkatrenic.logic;

import java.io.*;
import java.nio.file.*;

public class SaveManager {
    private static final String FILE = "roulette_save.txt";

    public static void save(double balance) {
        try {
            Files.writeString(Path.of(FILE), String.valueOf(balance));
            System.out.println("💾 Zostatok uložený.");
        } catch (IOException e) {
            System.out.println("⚠️ Nepodarilo sa uložiť: " + e.getMessage());
        }
    }

    public static double load() {
        try {
            String content = Files.readString(Path.of(FILE));
            double val = Double.parseDouble(content.trim());
            System.out.printf("📂 Načítaný zostatok: %.2f€%n", val);
            return val;
        } catch (IOException | NumberFormatException e) {
            return -1;
        }
    }
}