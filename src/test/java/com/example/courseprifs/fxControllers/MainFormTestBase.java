package com.example.courseprifs.fxControllers;

import com.example.courseprifs.hibernateControl.CustomHibernate;
import com.example.courseprifs.model.*;
import com.example.courseprifs.utils.FxUtils;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;

/**
 * Bendra MainForm testų aplinka.
 * <ul>
 *     <li>JavaFX valdikliai sukuriami tiesiogiai (be FXML ir be lango), kaip juos įrašytų FXMLLoader;</li>
 *     <li>duomenų bazės sluoksnis (CustomHibernate) pakeičiamas Mockito netikru objektu;</li>
 *     <li>FxUtils dialogai pakeičiami statiniu netikru objektu, kad testai neatidarytų Alert langų.</li>
 * </ul>
 */
abstract class MainFormTestBase {

    protected MainForm form;
    protected CustomHibernate db;
    protected MockedStatic<FxUtils> fxUtils;

    @BeforeAll
    static void startJavaFx() throws InterruptedException {
        CountDownLatch started = new CountDownLatch(1);
        try {
            Platform.startup(started::countDown);
        } catch (IllegalStateException alreadyRunning) {
            started.countDown();
        }
        started.await(5, TimeUnit.SECONDS);
    }

    @BeforeEach
    void createForm() throws Exception {
        fxUtils = mockStatic(FxUtils.class);
        db = mock(CustomHibernate.class);
        form = new MainForm();
        createFxmlControls(form);
        form.initialize(null, null);
        setPrivate("customHibernate", db);
    }

    @AfterEach
    void closeStaticMock() {
        fxUtils.close();
    }

    /** Sukuria visus public JavaFX laukus, kuriuos realiai įrašytų FXMLLoader. */
    private static void createFxmlControls(MainForm form) throws Exception {
        for (Field field : MainForm.class.getFields()) {
            if (Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            if (field.getType().getPackageName().startsWith("javafx.scene.control")) {
                field.set(form, field.getType().getDeclaredConstructor().newInstance());
            }
        }
    }

    protected void setPrivate(String fieldName, Object value) throws Exception {
        Field field = MainForm.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(form, value);
    }

    protected void loginAs(User user) throws Exception {
        setPrivate("currentUser", user);
    }

    // ---------- Testinių duomenų kūrimas ----------

    protected static User admin() {
        User admin = new User("admin", "hash", "Admin", "Admin", "+370");
        admin.setId(1);
        admin.setAdmin(true);
        return admin;
    }

    protected static Restaurant restaurant(int id, double deliveryFee) {
        Restaurant restaurant = new Restaurant();
        restaurant.setId(id);
        restaurant.setRestaurantName("R" + id);
        restaurant.setDeliveryFee(deliveryFee);
        return restaurant;
    }

    protected static BasicUser client(int id) {
        BasicUser client = new BasicUser();
        client.setId(id);
        client.setName("Client" + id);
        return client;
    }

    protected static Driver driver(int id) {
        Driver driver = new Driver();
        driver.setId(id);
        return driver;
    }

    protected static Cuisine cuisine(int id, Double price) {
        Cuisine cuisine = new Cuisine();
        cuisine.setId(id);
        cuisine.setName("Dish" + id);
        cuisine.setPrice(price);
        return cuisine;
    }

    // ---------- Dialogų patikrinimai ----------

    protected void verifyAlert(Alert.AlertType type, String title, String header) {
        fxUtils.verify(() -> FxUtils.generateAlert(eq(type), eq(title), eq(header), any()));
    }

    protected void verifyNoAlert() {
        fxUtils.verify(() -> FxUtils.generateAlert(any(), any(), any(), any()), never());
    }
}
