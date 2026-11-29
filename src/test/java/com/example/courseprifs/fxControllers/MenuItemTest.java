package com.example.courseprifs.fxControllers;

import com.example.courseprifs.model.Cuisine;
import com.example.courseprifs.model.Restaurant;
import com.example.courseprifs.utils.FxUtils;
import javafx.scene.control.Alert;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 3 vieta: createNewMenuItem() ir updateMenuItem() – dubliuota validacija
 * (1 darbe CPD 19 eil. dublikatas, S1192 „Missing Information“ ×11).
 */
@DisplayName("Meniu patiekalo kūrimas ir redagavimas")
class MenuItemTest extends MainFormTestBase {

    private final Restaurant restaurant = restaurant(5, 2.0);

    private void fillValidForm() {
        form.restaurantList.getItems().setAll(restaurant);
        form.restaurantList.getSelectionModel().select(restaurant);
        form.titleCuisineField.setText("Cepelinai");
        form.ingredientsField.setText("bulvės, mėsa");
        form.cuisinePriceField.setText("7.5");
        form.isDeadly.setSelected(true);
        form.isVegan.setSelected(false);
    }

    @Nested
    @DisplayName("createNewMenuItem()")
    class Create {

        @Test
        @DisplayName("teisingi duomenys: sukuriamas patiekalas, perkraunamas meniu, laukai išvalomi")
        void validForm_createsCuisine() throws Exception {
            loginAs(admin());
            Cuisine existing = cuisine(1, 3.0);
            when(db.getRestaurantCuisine(restaurant)).thenReturn(List.of(existing));
            fillValidForm();

            form.createNewMenuItem();

            ArgumentCaptor<Cuisine> captor = ArgumentCaptor.forClass(Cuisine.class);
            verify(db).create(captor.capture());
            Cuisine created = captor.getValue();
            assertEquals("Cepelinai", created.getName());
            assertEquals("bulvės, mėsa", created.getIngredients());
            assertEquals(7.5, created.getPrice(), 1e-9);
            assertTrue(created.isSpicy(), "isDeadly žymimasis langelis = spicy");
            assertFalse(created.isVegan());
            assertSame(restaurant, created.getRestaurant());

            assertEquals(List.of(existing), form.cuisineList.getItems());
            assertEquals("", form.titleCuisineField.getText());
            assertEquals("", form.ingredientsField.getText());
            assertEquals("", form.cuisinePriceField.getText());
            assertFalse(form.isDeadly.isSelected());
            assertNull(form.restaurantList.getSelectionModel().getSelectedItem());
            fxUtils.verify(() -> FxUtils.generateAlert(Alert.AlertType.INFORMATION, "Success",
                    "Menu Item Created Successfully", "Menu item \"Cepelinai\" has been created successfully."));
        }

        @Test
        @DisplayName("kaina su tarpais (\" 5.5 \") priimama")
        void priceWithSpaces_isAccepted() throws Exception {
            loginAs(admin());
            fillValidForm();
            form.cuisinePriceField.setText(" 5.5 ");

            form.createNewMenuItem();

            ArgumentCaptor<Cuisine> captor = ArgumentCaptor.forClass(Cuisine.class);
            verify(db).create(captor.capture());
            assertEquals(5.5, captor.getValue().getPrice(), 1e-9);
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"  "})
        @DisplayName("be pavadinimo: įspėjimas")
        void missingName(String name) throws Exception {
            loginAs(admin());
            fillValidForm();
            form.titleCuisineField.setText(name);

            form.createNewMenuItem();

            verifyAlert(Alert.AlertType.WARNING, "Missing Information", "Cuisine name is required");
            verify(db, never()).create(any());
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"  "})
        @DisplayName("be kainos: įspėjimas")
        void missingPrice(String price) throws Exception {
            loginAs(admin());
            fillValidForm();
            form.cuisinePriceField.setText(price);

            form.createNewMenuItem();

            verifyAlert(Alert.AlertType.WARNING, "Missing Information", "Price is required");
            verify(db, never()).create(any());
        }

        @Test
        @DisplayName("kaina ne skaičius: įspėjimas")
        void nonNumericPrice() throws Exception {
            loginAs(admin());
            fillValidForm();
            form.cuisinePriceField.setText("abc");

            form.createNewMenuItem();

            verifyAlert(Alert.AlertType.WARNING, "Invalid Price", "Price must be a number");
            verify(db, never()).create(any());
        }

        @Test
        @DisplayName("nepasirinktas restoranas: įspėjimas")
        void missingRestaurant() throws Exception {
            loginAs(admin());
            fillValidForm();
            form.restaurantList.getSelectionModel().clearSelection();

            form.createNewMenuItem();

            verifyAlert(Alert.AlertType.WARNING, "Missing Information", "Restaurant is required");
            verify(db, never()).create(any());
        }
    }

    @Nested
    @DisplayName("updateMenuItem()")
    class Update {

        private Cuisine selected;

        /** Pasirinkus patiekalą cuisineList klausytojas užpildo formą (loadCuisineInfo). */
        private void selectCuisine() {
            selected = cuisine(1, 3.0);
            selected.setName("Senas");
            selected.setRestaurant(restaurant);
            form.restaurantList.getItems().setAll(restaurant);
            form.cuisineList.getItems().setAll(selected);
            form.cuisineList.getSelectionModel().select(selected);
        }

        @Test
        @DisplayName("pasirinkus patiekalą forma užpildoma jo duomenimis")
        void selectingCuisine_fillsForm() throws Exception {
            loginAs(admin());

            selectCuisine();

            assertEquals("Senas", form.titleCuisineField.getText());
            assertEquals(String.format("%.2f", 3.0), form.cuisinePriceField.getText());
            assertSame(restaurant, form.restaurantList.getSelectionModel().getSelectedItem());
        }

        @Test
        @DisplayName("nepasirinktas patiekalas: įspėjimas")
        void noSelection_warns() throws Exception {
            loginAs(admin());

            form.updateMenuItem(null);

            verifyAlert(Alert.AlertType.WARNING, "Selection Required", "No menu item selected");
            verify(db, never()).update(any());
        }

        @Test
        @DisplayName("teisingi duomenys: patiekalas atnaujinamas, pranešime – senas pavadinimas")
        void validForm_updatesCuisine() throws Exception {
            loginAs(admin());
            selectCuisine();
            fillValidForm();

            form.updateMenuItem(null);

            verify(db).update(selected);
            assertEquals("Cepelinai", selected.getName());
            assertEquals("bulvės, mėsa", selected.getIngredients());
            assertEquals(7.5, selected.getPrice(), 1e-9);
            assertTrue(selected.isSpicy());
            assertFalse(selected.isVegan());
            assertSame(restaurant, selected.getRestaurant());
            // Pastebėta: loadRestaurantMenu() išvalo cuisineList -> klausytojas iškviečia clearCuisineFields()
            // ir atžymi restoraną, todėl meniu perkraunamas su null restoranu. Testas fiksuoja esamą elgseną.
            verify(db).getRestaurantCuisine(null);
            assertNull(form.restaurantList.getSelectionModel().getSelectedItem());
            fxUtils.verify(() -> FxUtils.generateAlert(Alert.AlertType.INFORMATION, "Success",
                    "Menu Item Updated Successfully", "Menu item \"Senas\" has been updated successfully."));
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"  "})
        @DisplayName("be pavadinimo: įspėjimas")
        void missingName(String name) throws Exception {
            loginAs(admin());
            selectCuisine();
            form.titleCuisineField.setText(name);

            form.updateMenuItem(null);

            verifyAlert(Alert.AlertType.WARNING, "Missing Information", "Cuisine name is required");
            verify(db, never()).update(any());
        }

        @Test
        @DisplayName("be kainos: įspėjimas")
        void missingPrice() throws Exception {
            loginAs(admin());
            selectCuisine();
            form.cuisinePriceField.setText("");

            form.updateMenuItem(null);

            verifyAlert(Alert.AlertType.WARNING, "Missing Information", "Price is required");
            verify(db, never()).update(any());
        }

        @Test
        @DisplayName("kaina ne skaičius: įspėjimas")
        void nonNumericPrice() throws Exception {
            loginAs(admin());
            selectCuisine();
            form.cuisinePriceField.setText("abc");

            form.updateMenuItem(null);

            verifyAlert(Alert.AlertType.WARNING, "Invalid Price", "Price must be a number");
            verify(db, never()).update(any());
        }

        @Test
        @DisplayName("nepasirinktas restoranas: įspėjimas")
        void missingRestaurant() throws Exception {
            loginAs(admin());
            selectCuisine();
            form.cuisinePriceField.setText("3");
            form.restaurantList.getSelectionModel().clearSelection();

            form.updateMenuItem(null);

            verifyAlert(Alert.AlertType.WARNING, "Missing Information", "Restaurant is required");
            verify(db, never()).update(any());
        }

        @Test
        @DisplayName("Pastebėta: lietuviškoje lokalėje nekeista kaina „3,00“ atmetama kaip ne skaičius")
        void lithuanianLocale_unchangedPriceIsRejected() throws Exception {
            Locale original = Locale.getDefault();
            Locale.setDefault(Locale.forLanguageTag("lt-LT"));
            try {
                loginAs(admin());
                selectCuisine();   // loadCuisineInfo įrašo String.format("%.2f") -> "3,00"

                form.updateMenuItem(null);

                assertEquals("3,00", form.cuisinePriceField.getText());
                verifyAlert(Alert.AlertType.WARNING, "Invalid Price", "Price must be a number");
                verify(db, never()).update(any());
            } finally {
                Locale.setDefault(original);
            }
        }
    }
}
