package com.org.service.discount;

/** Static factory: the one place that maps a discount type to its strategy. */
public class DiscountStrategyFactory {

    public enum Type { PERCENTAGE, FLAT, NONE }

    public static DiscountStrategy create(Type type, double value) {
        return switch (type) {
            case PERCENTAGE -> new PercentageDiscount(value);
            case FLAT       -> new FlatDiscount(value);
            case NONE       -> new NoDiscount();
        };
    }
}
