package com.example.courseprifs.fxControllers;

import com.example.courseprifs.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 1 vieta: MainForm.loadOrderInfo() (1 darbe CC 19, kognityvinis 29, MI 31,2).
 * Scenarijai atitinka 1 darbo 3.5 skyriaus minimalių testų sąrašą.
 * Testai fiksuoja DABARTINĘ elgseną prieš pertvarkymą.
 */
@DisplayName("MainForm.loadOrderInfo()")
class LoadOrderInfoTest extends MainFormTestBase {

    private FoodOrder order(int id, BasicUser buyer, Restaurant restaurant, Driver driver,
                            OrderStatus status, List<Cuisine> items) {
        FoodOrder order = new FoodOrder("Order" + id, 12.5, buyer, items, restaurant);
        order.setId(id);
        order.setDriver(driver);
        order.setOrderStatus(status);
        return order;
    }

    private void showInOrdersList(FoodOrder order) {
        form.ordersList.getItems().add(order);
        form.ordersList.getSelectionModel().select(order);
    }

    @Test
    @DisplayName("(1) nepasirinktas užsakymas, admin: forma išvaloma ir restoranas atžymimas")
    void noSelection_admin_clearsFormAndRestaurant() throws Exception {
        loginAs(admin());
        Restaurant r = restaurant(5, 2.0);
        form.restaurantCombBox.getItems().add(r);
        form.restaurantCombBox.getSelectionModel().select(r);
        form.titleField.setText("old");
        form.priceField.setText("9");
        form.orderItems.getItems().add(cuisine(1, 1.0));

        form.loadOrderInfo();

        assertEquals("", form.titleField.getText());
        assertEquals("", form.priceField.getText());
        assertTrue(form.orderItems.getItems().isEmpty());
        assertNull(form.restaurantCombBox.getSelectionModel().getSelectedItem());
        assertNull(form.clientList.getSelectionModel().getSelectedItem());
        assertNull(form.driverList.getSelectionModel().getSelectedItem());
        assertFalse(form.priceField.isDisabled(), "admin gali redaguoti kainą");
        verifyNoInteractions(db);
    }

    @Test
    @DisplayName("(2) nepasirinktas užsakymas, restoranas: restorano pasirinkimas paliekamas")
    void noSelection_restaurantUser_keepsRestaurantSelection() throws Exception {
        Restaurant me = restaurant(5, 2.0);
        loginAs(me);
        form.restaurantCombBox.getItems().add(me);
        form.restaurantCombBox.getSelectionModel().select(me);

        form.loadOrderInfo();

        assertSame(me, form.restaurantCombBox.getSelectionModel().getSelectedItem());
        assertTrue(form.priceField.isDisabled(), "restoranas negali keisti kainos");
        assertTrue(form.driverList.isDisabled(), "restoranas negali keisti kurjerio");
        verifyNoInteractions(db);
    }

    @Test
    @DisplayName("(3) admin, su kurjeriu, kitas restoranas: užpildomi laukai, restoranas perjungiamas, pažymimi patiekalai")
    void admin_orderWithDriver_otherRestaurant_fillsEverything() throws Exception {
        loginAs(admin());
        BasicUser buyer = client(20);
        Driver driver = driver(30);
        Restaurant current = restaurant(4, 1.0);
        Restaurant orderRestaurant = restaurant(5, 2.0);
        Cuisine soup = cuisine(100, 4.0);
        Cuisine pizza = cuisine(101, 8.0);
        Cuisine cake = cuisine(102, 3.0);

        form.clientList.getItems().addAll(client(19), buyer);
        form.driverList.getItems().addAll(driver(29), driver);
        form.orderStatusComboBox.getItems().addAll(OrderStatus.values());
        form.restaurantCombBox.getItems().addAll(current, orderRestaurant);
        form.restaurantCombBox.getSelectionModel().select(current);

        FoodOrder selected = order(7, buyer, orderRestaurant, driver, OrderStatus.IN_DELIVERY, null);
        // DB grąžina kitą to paties užsakymo egzempliorių su patiekalais (kiti objektai, tie patys ID)
        FoodOrder fromDb = order(7, buyer, orderRestaurant, driver, OrderStatus.IN_DELIVERY,
                new ArrayList<>(List.of(cuisine(100, 4.0), cuisine(102, 3.0))));
        when(db.getFoodOrderWithItems(7)).thenReturn(fromDb);
        form.foodList.getItems().addAll(soup, pizza, cake);
        showInOrdersList(selected);

        form.loadOrderInfo();

        assertSame(buyer, form.clientList.getSelectionModel().getSelectedItem());
        assertEquals("Order7", form.titleField.getText());
        assertSame(OrderStatus.IN_DELIVERY, form.orderStatusComboBox.getSelectionModel().getSelectedItem());
        assertSame(driver, form.driverList.getSelectionModel().getSelectedItem());
        assertSame(orderRestaurant, form.restaurantCombBox.getSelectionModel().getSelectedItem());
        assertEquals(List.of(100, 102), form.orderItems.getItems().stream().map(Cuisine::getId).toList());
        // Pastebėta: restoranas pažymimas jau 559–563 eil., todėl 594 eil. sąlyga netenkinama
        // ir loadRestaurantInfo() (meniu perkrovimas) šiame kelyje niekada neiškviečiamas.
        verify(db, never()).getRestaurantCuisine(any());
        assertEquals(List.of(soup, cake), form.foodList.getSelectionModel().getSelectedItems());
        // foodList pasirinkimo klausytojas perskaičiuoja kainą: 4 + 3 + pristatymas 2
        assertEquals(String.format("%.2f", 9.0), form.priceField.getText());
    }

    @Test
    @DisplayName("(4) restoranas, be kurjerio, tuščias patiekalų sąrašas")
    void restaurantUser_noDriver_emptyItems() throws Exception {
        Restaurant me = restaurant(5, 2.0);
        loginAs(me);
        BasicUser buyer = client(20);
        Driver previous = driver(30);
        form.clientList.getItems().add(buyer);
        form.driverList.getItems().add(previous);
        form.driverList.getSelectionModel().select(previous);
        Cuisine soup = cuisine(100, 4.0);
        form.foodList.getItems().add(soup);
        form.foodList.getSelectionModel().select(soup);

        FoodOrder selected = order(7, buyer, me, null, OrderStatus.PENDING, null);
        when(db.getFoodOrderWithItems(7)).thenReturn(order(7, buyer, me, null, OrderStatus.PENDING, new ArrayList<>()));
        showInOrdersList(selected);

        form.loadOrderInfo();

        assertNull(form.driverList.getSelectionModel().getSelectedItem(), "kurjerio pasirinkimas išvalomas");
        assertTrue(form.orderItems.getItems().isEmpty());
        assertTrue(form.foodList.getSelectionModel().getSelectedItems().isEmpty());
        verify(db, never()).getRestaurantCuisine(any());
        assertTrue(form.priceField.isDisabled());
        assertTrue(form.driverList.isDisabled());
        assertFalse(form.titleField.isDisabled());
    }

    @Test
    @DisplayName("(5) admin, tas pats restoranas jau pasirinktas: meniu iš naujo nekraunamas, pažymimas ne pirmas elementas")
    void admin_sameRestaurantAlreadySelected_doesNotReloadMenu() throws Exception {
        loginAs(admin());
        BasicUser buyer = client(20);
        Restaurant r = restaurant(5, 2.0);
        form.clientList.getItems().add(buyer);
        form.restaurantCombBox.getItems().add(r);
        form.restaurantCombBox.getSelectionModel().select(r);
        Cuisine soup = cuisine(100, 4.0);
        Cuisine pizza = cuisine(101, 8.0);
        form.foodList.getItems().addAll(soup, pizza);

        FoodOrder selected = order(7, buyer, r, null, OrderStatus.PENDING, null);
        when(db.getFoodOrderWithItems(7)).thenReturn(order(7, buyer, r, null, OrderStatus.PENDING,
                new ArrayList<>(List.of(cuisine(101, 8.0)))));
        showInOrdersList(selected);

        form.loadOrderInfo();

        verify(db, never()).getRestaurantCuisine(any());
        assertEquals(List.of(pizza), form.foodList.getSelectionModel().getSelectedItems());
    }

    @Test
    @DisplayName("(6) DB grąžina null: patiekalų sąrašas tuščias, pasirinkimai išvalomi")
    void dbReturnsNull_clearsItems() throws Exception {
        loginAs(admin());
        BasicUser buyer = client(20);
        Restaurant r = restaurant(5, 2.0);
        form.clientList.getItems().add(buyer);
        form.restaurantCombBox.getItems().add(r);
        Cuisine soup = cuisine(100, 4.0);
        form.foodList.getItems().add(soup);
        form.foodList.getSelectionModel().select(soup);
        form.orderItems.getItems().add(soup);
        when(db.getFoodOrderWithItems(7)).thenReturn(null);
        showInOrdersList(order(7, buyer, r, null, OrderStatus.PENDING, null));

        form.loadOrderInfo();

        assertTrue(form.orderItems.getItems().isEmpty());
        assertTrue(form.foodList.getSelectionModel().getSelectedItems().isEmpty());
        assertSame(r, form.restaurantCombBox.getSelectionModel().getSelectedItem(),
                "admin atveju restoranas pažymimas pagal pasirinktą užsakymą");
        // Pastebėta: išvalius foodList pasirinkimą klausytojas perrašo užsakymo kainą (12.5)
        // vien pristatymo mokesčiu (2.00). Testas fiksuoja esamą elgseną.
        assertEquals(String.format("%.2f", 2.0), form.priceField.getText());
    }

    @Test
    @DisplayName("Restoranas, užbaigtas užsakymas: redaguoti laukai užrakinami")
    void restaurantUser_completedOrder_locksFields() throws Exception {
        Restaurant me = restaurant(5, 2.0);
        loginAs(me);
        BasicUser buyer = client(20);
        form.clientList.getItems().add(buyer);
        form.orderStatusComboBox.getItems().addAll(OrderStatus.values());
        when(db.getFoodOrderWithItems(7)).thenReturn(null);
        showInOrdersList(order(7, buyer, me, null, OrderStatus.COMPLETED, null));

        form.loadOrderInfo();

        assertTrue(form.clientList.isDisabled());
        assertTrue(form.priceField.isDisabled());
        assertTrue(form.orderStatusComboBox.isDisabled());
        assertTrue(form.titleField.isDisabled());
        assertTrue(form.driverList.isDisabled());
    }

    @Test
    @DisplayName("Admin, užbaigtas užsakymas: laukai lieka redaguojami")
    void admin_completedOrder_fieldsStayEditable() throws Exception {
        loginAs(admin());
        BasicUser buyer = client(20);
        Restaurant r = restaurant(5, 2.0);
        form.clientList.getItems().add(buyer);
        form.restaurantCombBox.getItems().add(r);
        form.orderStatusComboBox.getItems().addAll(OrderStatus.values());
        when(db.getFoodOrderWithItems(7)).thenReturn(null);
        showInOrdersList(order(7, buyer, r, null, OrderStatus.COMPLETED, null));

        form.loadOrderInfo();

        assertFalse(form.clientList.isDisabled());
        assertFalse(form.priceField.isDisabled());
        assertFalse(form.orderStatusComboBox.isDisabled());
        assertFalse(form.titleField.isDisabled());
        assertFalse(form.driverList.isDisabled());
    }
}
