package com.example.courseprifs.utils;

import com.example.courseprifs.model.Cuisine;
import com.example.courseprifs.model.Restaurant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Grynosios kainos skaičiavimo funkcijos testai – be JavaFX ir be DB. */
@DisplayName("OrderPriceCalculator")
class OrderPriceCalculatorTest {

    private static Cuisine cuisine(Double price) {
        Cuisine cuisine = new Cuisine();
        cuisine.setPrice(price);
        return cuisine;
    }

    private static Restaurant restaurant(double fee) {
        Restaurant restaurant = new Restaurant();
        restaurant.setDeliveryFee(fee);
        return restaurant;
    }

    @Test
    @DisplayName("patiekalų suma + pristatymo mokestis")
    void sumsPricesAndDeliveryFee() {
        assertEquals(18.0, OrderPriceCalculator.calculate(List.of(cuisine(10.0), cuisine(5.5)), restaurant(2.5)), 1e-9);
    }

    @Test
    @DisplayName("null kainos ir null patiekalai praleidžiami")
    void skipsNullPricesAndItems() {
        assertEquals(4.0, OrderPriceCalculator.calculate(Arrays.asList(cuisine(null), null, cuisine(4.0)), null), 1e-9);
    }

    @Test
    @DisplayName("be restorano – tik patiekalų suma")
    void withoutRestaurant() {
        assertEquals(15.5, OrderPriceCalculator.calculate(List.of(cuisine(10.0), cuisine(5.5)), null), 1e-9);
    }

    @Test
    @DisplayName("tuščias sąrašas – tik pristatymo mokestis")
    void emptyList_onlyFee() {
        assertEquals(2.0, OrderPriceCalculator.calculate(List.of(), restaurant(2.0)), 1e-9);
    }
}
