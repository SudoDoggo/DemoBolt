package com.example.courseprifs.utils;

import com.example.courseprifs.model.Cuisine;
import com.example.courseprifs.model.Restaurant;

import java.util.List;
import java.util.Objects;

/**
 * Užsakymo kainos skaičiavimas: pasirinktų patiekalų kainų suma + restorano pristatymo mokestis.
 * Grynoji funkcija be JavaFX ir DB priklausomybių, todėl ją lengva testuoti (anksčiau ši logika
 * buvo kartojama trijuose MainForm metoduose).
 */
public final class OrderPriceCalculator {

    private OrderPriceCalculator() {
    }

    public static double calculate(List<Cuisine> cuisines, Restaurant restaurant) {
        double itemsTotal = cuisines.stream()
                .filter(Objects::nonNull)
                .map(Cuisine::getPrice)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .sum();
        return restaurant == null ? itemsTotal : itemsTotal + restaurant.getDeliveryFee();
    }
}
