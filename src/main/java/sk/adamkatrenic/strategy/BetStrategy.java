package sk.adamkatrenic.strategy;

import sk.adamkatrenic.model.RouletteNumber;

public interface BetStrategy {

    double calculatePayout(RouletteNumber result, double bet);

    String getName();

    String getPayoutRatio();
}
