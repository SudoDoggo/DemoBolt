package com.example.courseprifs.fxControllers;

import com.example.courseprifs.model.*;
import javafx.scene.control.Alert;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 2 vieta: užsakymo kainos skaičiavimas, kartojamas 3 kartus –
 * createOrder(), updateOrder() ir calculateTotalPrice() (1 darbe CC 11 / kognityvinis 12, DRY pažeidimas).
 * Kaina = pasirinktų patiekalų kainų suma (null kainos praleidžiamos) + restorano pristatymo mokestis.
 */
@DisplayName("Užsakymo kainos skaičiavimas")
class OrderPriceTest extends MainFormTestBase {

    private final Cuisine pizza = cuisine(100, 10.0);
    private final Cuisine noPrice = cuisine(101, null);
    private final Cuisine soup = cuisine(102, 5.5);

    private void selectFood(Cuisine... items) {
        form.foodList.getItems().setAll(pizza, noPrice, soup);
        for (Cuisine item : items) {
            form.foodList.getSelectionModel().select(item);
        }
    }

    private FoodOrder createdOrder() {
        ArgumentCaptor<FoodOrder> captor = ArgumentCaptor.forClass(FoodOrder.class);
        verify(db).create(captor.capture());
        return captor.getValue();
    }

    private FoodOrder updatedOrder() {
        ArgumentCaptor<FoodOrder> captor = ArgumentCaptor.forClass(FoodOrder.class);
        verify(db).update(captor.capture());
        return captor.getValue();
    }

    @Nested
    @DisplayName("createOrder()")
    class CreateOrder {

        @Test
        @DisplayName("admin: kaina = patiekalai (null praleidžiama) + pasirinkto restorano pristatymas")
        void admin_sumsSelectedItemsAndDeliveryFee() throws Exception {
            loginAs(admin());
            Restaurant r = restaurant(5, 2.5);
            BasicUser buyer = client(20);
            form.restaurantCombBox.setValue(r);
            form.clientList.setValue(buyer);
            form.titleField.setText("Pietūs");
            selectFood(pizza, noPrice, soup);

            form.createOrder();

            FoodOrder order = createdOrder();
            assertEquals(18.0, order.getPrice(), 1e-9);
            assertEquals("Pietūs", order.getName());
            assertSame(buyer, order.getBuyer());
            assertSame(r, order.getRestaurant());
            assertEquals(List.of(pizza, noPrice, soup), order.getCuisineList());
            assertEquals(OrderStatus.PENDING, order.getOrderStatus());
            assertEquals(LocalDate.now(), order.getDateCreated());
            assertEquals(LocalDate.now(), order.getDateUpdated());
            verifyAlert(Alert.AlertType.INFORMATION, "Success", "Order Created Successfully");
        }

        @Test
        @DisplayName("restoranas: naudojamas prisijungusio restorano mokestis, ComboBox ignoruojamas")
        void restaurantUser_usesOwnDeliveryFee() throws Exception {
            Restaurant me = restaurant(5, 1.0);
            loginAs(me);
            form.restaurantCombBox.setValue(restaurant(6, 99.0));
            form.clientList.setValue(client(20));
            form.titleField.setText("Vakarienė");
            selectFood(pizza);

            form.createOrder();

            FoodOrder order = createdOrder();
            assertEquals(11.0, order.getPrice(), 1e-9);
            assertSame(me, order.getRestaurant());
        }

        @Test
        @DisplayName("po sukūrimo laukai išvalomi ir užsakymų sąrašas perkraunamas")
        void afterCreate_clearsFieldsAndReloadsOrders() throws Exception {
            loginAs(admin());
            FoodOrder existing = new FoodOrder("Senas", 1.0, client(1), restaurant(5, 0));
            when(db.getAllFoodOrdersWithItems()).thenReturn(List.of(existing));
            form.restaurantCombBox.setValue(restaurant(5, 0));
            form.clientList.setValue(client(20));
            form.titleField.setText("Pietūs");
            selectFood(pizza);

            form.createOrder();

            assertEquals("", form.titleField.getText());
            assertEquals("", form.priceField.getText());
            assertTrue(form.foodList.getSelectionModel().getSelectedItems().isEmpty());
            assertEquals(List.of(existing), form.ordersList.getItems());
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("be pavadinimo: įspėjimas, užsakymas nekuriamas")
        void missingTitle_warns(String title) throws Exception {
            loginAs(admin());
            form.titleField.setText(title);

            form.createOrder();

            verifyAlert(Alert.AlertType.WARNING, "Missing Information", "Order title is required");
            verify(db, never()).create(any());
        }

        @Test
        @DisplayName("be kliento: įspėjimas")
        void missingClient_warns() throws Exception {
            loginAs(admin());
            form.titleField.setText("Pietūs");

            form.createOrder();

            verifyAlert(Alert.AlertType.WARNING, "Missing Information", "Client is required");
            verify(db, never()).create(any());
        }

        @Test
        @DisplayName("be patiekalų: įspėjimas")
        void noItems_warns() throws Exception {
            loginAs(admin());
            form.titleField.setText("Pietūs");
            form.clientList.setValue(client(20));

            form.createOrder();

            verifyAlert(Alert.AlertType.WARNING, "Missing Information", "No items selected");
            verify(db, never()).create(any());
        }

        @Test
        @DisplayName("admin be restorano: įspėjimas")
        void admin_noRestaurant_warns() throws Exception {
            loginAs(admin());
            form.titleField.setText("Pietūs");
            form.clientList.setValue(client(20));
            selectFood(pizza);

            form.createOrder();

            verifyAlert(Alert.AlertType.WARNING, "Missing Information", "Restaurant is required");
            verify(db, never()).create(any());
        }
    }

    @Nested
    @DisplayName("updateOrder()")
    class UpdateOrder {

        private FoodOrder existing;
        private final BasicUser buyer = client(20);
        private final Driver driver = driver(30);

        private void selectExistingOrder() {
            existing = new FoodOrder("Senas", 3.0, client(1), restaurant(9, 0));
            existing.setId(7);
            form.ordersList.getItems().add(existing);
            form.ordersList.getSelectionModel().select(existing);
            form.clientList.getItems().add(buyer);
            form.clientList.getSelectionModel().select(buyer);
            form.driverList.setValue(driver);
            form.orderStatusComboBox.setValue(OrderStatus.DELIVERED);
            form.titleField.setText("Naujas");
        }

        @Test
        @DisplayName("nepasirinktas užsakymas: įspėjimas")
        void noSelection_warns() throws Exception {
            loginAs(admin());

            form.updateOrder();

            verifyAlert(Alert.AlertType.WARNING, "Selection Required", "No order selected");
            verify(db, never()).update(any());
        }

        @Test
        @DisplayName("admin be restorano: įspėjimas")
        void admin_noRestaurant_warns() throws Exception {
            loginAs(admin());
            selectExistingOrder();

            form.updateOrder();

            verifyAlert(Alert.AlertType.WARNING, "Missing Information", "Restaurant is required");
            verify(db, never()).update(any());
        }

        @Test
        @DisplayName("su patiekalais: kaina perskaičiuojama ir atnaujinamas patiekalų sąrašas")
        void withItems_recalculatesPrice() throws Exception {
            loginAs(admin());
            Restaurant r = restaurant(5, 2.5);
            form.restaurantCombBox.getItems().add(r);
            form.restaurantCombBox.getSelectionModel().select(r);
            selectExistingOrder();
            selectFood(pizza, soup);

            form.updateOrder();

            FoodOrder order = updatedOrder();
            assertSame(existing, order);
            assertEquals(18.0, order.getPrice(), 1e-9);
            assertEquals(List.of(pizza, soup), order.getCuisineList());
            assertSame(r, order.getRestaurant());
            assertEquals("Naujas", order.getName());
            assertSame(buyer, order.getBuyer());
            assertSame(driver, order.getDriver());
            assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
            assertEquals(LocalDate.now(), order.getDateUpdated());
            verifyAlert(Alert.AlertType.INFORMATION, "Success", "Order Updated Successfully");
        }

        @Test
        @DisplayName("restoranas: naudojamas jo paties pristatymo mokestis")
        void restaurantUser_usesOwnFee() throws Exception {
            Restaurant me = restaurant(5, 1.0);
            loginAs(me);
            selectExistingOrder();
            selectFood(soup);

            form.updateOrder();

            assertEquals(6.5, updatedOrder().getPrice(), 1e-9);
        }

        @Test
        @DisplayName("be patiekalų, kainos laukas skaičius: kaina paimama iš lauko")
        void noItems_numericPriceField_usesField() throws Exception {
            loginAs(admin());
            form.restaurantCombBox.getItems().add(restaurant(5, 2.5));
            form.restaurantCombBox.getSelectionModel().select(0);
            selectExistingOrder();
            form.priceField.setText("7.5");

            form.updateOrder();

            assertEquals(7.5, updatedOrder().getPrice(), 1e-9);
        }

        @Test
        @DisplayName("be patiekalų, kainos laukas ne skaičius: kaina nekeičiama")
        void noItems_invalidPriceField_keepsPrice() throws Exception {
            loginAs(admin());
            form.restaurantCombBox.getItems().add(restaurant(5, 2.5));
            form.restaurantCombBox.getSelectionModel().select(0);
            selectExistingOrder();
            form.priceField.setText("abc");

            form.updateOrder();

            FoodOrder order = updatedOrder();
            assertEquals(3.0, order.getPrice(), 1e-9);
            assertNull(order.getCuisineList());
        }
    }

    @Nested
    @DisplayName("calculateTotalPrice() (kviečiamas foodList pasirinkimo klausytojo)")
    class CalculateTotalPrice {

        @Test
        @DisplayName("admin su restoranu: suma + pristatymas, formatas %.2f")
        void admin_withRestaurant() throws Exception {
            loginAs(admin());
            form.restaurantCombBox.setValue(restaurant(5, 2.5));

            selectFood(pizza, noPrice, soup);

            assertEquals(String.format("%.2f", 18.0), form.priceField.getText());
        }

        @Test
        @DisplayName("admin be restorano: tik patiekalų suma")
        void admin_withoutRestaurant() throws Exception {
            loginAs(admin());

            selectFood(pizza, soup);

            assertEquals(String.format("%.2f", 15.5), form.priceField.getText());
        }

        @Test
        @DisplayName("restoranas: pridedamas jo paties pristatymas")
        void restaurantUser() throws Exception {
            loginAs(restaurant(5, 1.0));

            selectFood(soup);

            assertEquals(String.format("%.2f", 6.5), form.priceField.getText());
        }

        @Test
        @DisplayName("suma 0: kainos laukas išvalomas")
        void zeroTotal_clearsField() throws Exception {
            loginAs(admin());
            form.priceField.setText("123");

            selectFood(noPrice);

            assertEquals("", form.priceField.getText());
        }
    }
}
