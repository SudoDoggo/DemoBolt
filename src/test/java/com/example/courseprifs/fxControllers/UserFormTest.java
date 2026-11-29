package com.example.courseprifs.fxControllers;

import com.example.courseprifs.hibernateControl.GenericHibernate;
import com.example.courseprifs.model.*;
import com.example.courseprifs.utils.FxUtils;
import com.example.courseprifs.utils.PasswordUtils;
import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.scene.layout.Pane;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.io.IOException;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.concurrent.CountDownLatch;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Užfiksuoja UserForm.createNewUser() ir disableFields() elgseną prieš refaktoringą.
 * JavaFX valdikliai tikri, DB (GenericHibernate) ir langai (FxUtils) pakeisti mock'ais.
 */
class UserFormTest {

    private static final String STRONG_PASSWORD = "Abcdef1!";

    private UserForm form;
    private GenericHibernate genericHibernate;
    private MockedStatic<FxUtils> fxUtils;

    @BeforeAll
    static void startJavaFx() throws InterruptedException {
        CountDownLatch started = new CountDownLatch(1);
        try {
            Platform.startup(started::countDown);
        } catch (IllegalStateException alreadyStarted) {
            started.countDown();
        }
        started.await();
    }

    @BeforeEach
    void setUp() throws Exception {
        form = spy(new UserForm());
        createControls(form);
        genericHibernate = mock(GenericHibernate.class);
        setPrivateField(form, "genericHibernate", genericHibernate);
        setPrivateField(form, "isForUpdate", true);
        fxUtils = mockStatic(FxUtils.class);
    }

    @AfterEach
    void tearDown() {
        fxUtils.close();
    }

    // ---------- createNewUser(): bendra validacija ----------

    @Test
    void emptyLoginShowsWarningAndCreatesNothing() {
        fillCommonFields("", STRONG_PASSWORD);
        form.userRadio.setSelected(true);

        form.createNewUser();

        verifyAlert(Alert.AlertType.WARNING, "Missing Data", "Login or Password Missing");
        verifyNoInteractions(genericHibernate);
    }

    @Test
    void emptyPasswordShowsWarningAndCreatesNothing() {
        fillCommonFields("jonas", "");
        form.userRadio.setSelected(true);

        form.createNewUser();

        verifyAlert(Alert.AlertType.WARNING, "Missing Data", "Login or Password Missing");
        verifyNoInteractions(genericHibernate);
    }

    @Test
    void weakPasswordShowsErrorAndCreatesNothing() {
        fillCommonFields("jonas", "weak");
        form.userRadio.setSelected(true);

        form.createNewUser();

        verifyAlert(Alert.AlertType.ERROR, "Weak password", "Password does not meet requirements");
        verifyNoInteractions(genericHibernate);
    }

    @Test
    void emptyNameShowsWarningAndCreatesNothing() {
        fillCommonFields("jonas", STRONG_PASSWORD);
        form.nameField.setText("");
        form.userRadio.setSelected(true);

        form.createNewUser();

        verifyAlert(Alert.AlertType.WARNING, "Missing Data", "Name or Surname Missing");
        verifyNoInteractions(genericHibernate);
    }

    @Test
    void emptySurnameShowsWarningAndCreatesNothing() {
        fillCommonFields("jonas", STRONG_PASSWORD);
        form.surnameField.setText("");
        form.userRadio.setSelected(true);

        form.createNewUser();

        verifyAlert(Alert.AlertType.WARNING, "Missing Data", "Name or Surname Missing");
        verifyNoInteractions(genericHibernate);
    }

    // ---------- createNewUser(): kiekvienas naudotojo tipas ----------

    @Test
    void createsPlainUser() {
        fillCommonFields("jonas", STRONG_PASSWORD);
        form.userRadio.setSelected(true);

        form.createNewUser();

        User user = captureCreated();
        assertEquals(User.class, user.getClass());
        assertCommonFields(user, "+37060000000");
        assertNotNull(user.getDateCreated());
        verifySuccessAlert();
    }

    @Test
    void createsRestaurant() {
        fillCommonFields("resto", STRONG_PASSWORD);
        fillRestaurantFields();
        form.restaurantRadio.setSelected(true);

        form.createNewUser();

        Restaurant restaurant = (Restaurant) captureCreated();
        assertEquals(Restaurant.class, restaurant.getClass());
        assertCommonFields(restaurant, "+37061111111");
        assertNotNull(restaurant.getDateCreated());
        assertEquals("Gedimino pr. 1", restaurant.getAddress());
        assertEquals("Pica", restaurant.getRestaurantName());
        assertEquals("Skani pica", restaurant.getDescription());
        assertEquals("pica@test.lt", restaurant.getEmail());
        assertEquals(CuisineType.FASTFOOD, restaurant.getCuisineType());
        assertEquals(LocalTime.of(9, 0), restaurant.getOpeningHour());
        assertEquals(LocalTime.of(21, 30), restaurant.getClosingHour());
        assertEquals(2.5, restaurant.getDeliveryFee());
        verifySuccessAlert();
    }

    @Test
    void createsClient() {
        fillCommonFields("klientas", STRONG_PASSWORD);
        form.clientAddress.setText("Vilniaus g. 5");
        form.clientRadio.setSelected(true);

        form.createNewUser();

        BasicUser client = (BasicUser) captureCreated();
        assertEquals(BasicUser.class, client.getClass());
        assertCommonFields(client, "+37060000000");
        assertEquals("Vilniaus g. 5", client.getAddress());
        assertNull(client.getDateCreated());
        verifySuccessAlert();
    }

    @Test
    void createsDriver() {
        fillCommonFields("kurjeris", STRONG_PASSWORD);
        form.driverAddress.setText("Kauno g. 3");
        form.driverLicense.setText("LT-123");
        form.driverBirthDate.setValue(LocalDate.of(2000, 1, 15));
        form.driverVehicleType.setValue(VehicleType.SCOOTER);
        form.driverVehicleInfo.setText("Xiaomi");
        form.driverRadio.setSelected(true);

        form.createNewUser();

        Driver driver = (Driver) captureCreated();
        assertEquals(Driver.class, driver.getClass());
        assertCommonFields(driver, "+37060000000");
        assertNotNull(driver.getDateCreated());
        assertEquals("Kauno g. 3", driver.getAddress());
        assertEquals("LT-123", driver.getLicence());
        assertEquals(LocalDate.of(2000, 1, 15), driver.getBDate());
        assertEquals(VehicleType.SCOOTER, driver.getVehicleType());
        assertEquals("Xiaomi", driver.getVehicleInfo());
        verifySuccessAlert();
    }

    @Test
    void storesHashedPasswordNotPlainText() {
        fillCommonFields("jonas", STRONG_PASSWORD);
        form.userRadio.setSelected(true);

        form.createNewUser();

        String stored = captureCreated().getPassword();
        assertNotEquals(STRONG_PASSWORD, stored);
        assertTrue(PasswordUtils.verifyPassword(STRONG_PASSWORD, stored));
    }

    static Stream<Arguments> restaurantFieldClearers() {
        return Stream.of(
                Arguments.of("resName", (Consumer<UserForm>) f -> f.resName.clear()),
                Arguments.of("resDesc", (Consumer<UserForm>) f -> f.resDesc.clear()),
                Arguments.of("resAddress", (Consumer<UserForm>) f -> f.resAddress.clear()),
                Arguments.of("resPhone", (Consumer<UserForm>) f -> f.resPhone.clear()),
                Arguments.of("resEmail", (Consumer<UserForm>) f -> f.resEmail.clear()),
                Arguments.of("resCuisineType", (Consumer<UserForm>) f -> f.resCuisineType.setValue(null)),
                Arguments.of("resDeliFee", (Consumer<UserForm>) f -> f.resDeliFee.clear()),
                Arguments.of("resOpeningTime", (Consumer<UserForm>) f -> f.resOpeningTime.clear()),
                Arguments.of("resClosingTime", (Consumer<UserForm>) f -> f.resClosingTime.clear()));
    }

    @ParameterizedTest(name = "tuščias {0}")
    @MethodSource("restaurantFieldClearers")
    void restaurantWithMissingFieldShowsWarning(String field, Consumer<UserForm> clearField) {
        fillCommonFields("resto", STRONG_PASSWORD);
        fillRestaurantFields();
        clearField.accept(form);
        form.restaurantRadio.setSelected(true);

        form.createNewUser();

        verifyAlert(Alert.AlertType.WARNING, "Missing Data", "Incomplete Restaurant Info");
        verifyNoInteractions(genericHibernate);
    }

    @Test
    void noTypeSelectedCreatesNothingButStillShowsSuccess() {
        fillCommonFields("jonas", STRONG_PASSWORD);

        form.createNewUser();

        verifyNoInteractions(genericHibernate);
        verifySuccessAlert();
    }

    // ---------- createNewUser(): grįžimas į prisijungimo langą ----------

    @Test
    void registrationSwitchesBackToLogin() throws Exception {
        setPrivateField(form, "isForUpdate", false);
        doNothing().when(form).switchBackToLogin();
        fillCommonFields("jonas", STRONG_PASSWORD);
        form.userRadio.setSelected(true);

        form.createNewUser();

        verify(form).switchBackToLogin();
    }

    @Test
    void updateModeDoesNotSwitchBackToLogin() throws Exception {
        fillCommonFields("jonas", STRONG_PASSWORD);
        form.userRadio.setSelected(true);

        form.createNewUser();

        verify(form, never()).switchBackToLogin();
    }

    @Test
    void failedSwitchBackToLoginIsSwallowed() throws Exception {
        setPrivateField(form, "isForUpdate", false);
        doThrow(new IOException("fxml")).when(form).switchBackToLogin();
        fillCommonFields("jonas", STRONG_PASSWORD);
        form.userRadio.setSelected(true);

        assertDoesNotThrow(form::createNewUser);
        verify(genericHibernate).create(any(User.class));
    }

    // ---------- disableFields() ----------

    @Test
    void userTypeHidesAllPanes() {
        form.userRadio.setSelected(true);

        form.disableFields();

        assertHidden(form.resPane);
        assertHidden(form.driverPane);
        assertHidden(form.clientPane);
        assertShown(form.phoneNumberField);
    }

    @Test
    void restaurantTypeShowsOnlyRestaurantPaneAndHidesPhone() {
        form.restaurantRadio.setSelected(true);

        form.disableFields();

        assertShown(form.resPane);
        assertHidden(form.driverPane);
        assertHidden(form.clientPane);
        assertHidden(form.phoneNumberField);
    }

    @Test
    void clientTypeShowsOnlyClientPane() {
        form.clientRadio.setSelected(true);

        form.disableFields();

        assertHidden(form.resPane);
        assertHidden(form.driverPane);
        assertShown(form.clientPane);
        assertShown(form.phoneNumberField);
    }

    @Test
    void driverTypeShowsOnlyDriverPane() {
        form.driverRadio.setSelected(true);

        form.disableFields();

        assertHidden(form.resPane);
        assertShown(form.driverPane);
        assertHidden(form.clientPane);
        assertShown(form.phoneNumberField);
    }

    @Test
    void noTypeSelectedLeavesPanesUnchanged() {
        form.disableFields();

        assertShown(form.resPane);
        assertShown(form.driverPane);
        assertShown(form.clientPane);
    }

    /** Esama elgsena (klaida): po „Restaurant" pasirinkus kitą tipą telefono laukas lieka paslėptas. */
    @Test
    void phoneFieldStaysHiddenAfterSwitchingAwayFromRestaurant() {
        form.restaurantRadio.setSelected(true);
        form.disableFields();

        form.clientRadio.setSelected(true);
        form.disableFields();

        assertShown(form.clientPane);
        assertHidden(form.resPane);
        assertHidden(form.phoneNumberField);
    }

    // ---------- pagalbiniai metodai ----------

    private static void createControls(UserForm f) {
        ToggleGroup group = new ToggleGroup();
        f.userType = group;
        f.userRadio = radio(group);
        f.restaurantRadio = radio(group);
        f.clientRadio = radio(group);
        f.driverRadio = radio(group);
        f.loginField = new TextField();
        f.passwordField = new PasswordField();
        f.nameField = new TextField();
        f.surnameField = new TextField();
        f.phoneNumberField = new TextField();
        f.clientPane = new Pane();
        f.resPane = new Pane();
        f.driverPane = new Pane();
        f.resName = new TextField();
        f.resDesc = new TextField();
        f.resAddress = new TextField();
        f.resPhone = new TextField();
        f.resEmail = new TextField();
        f.resCuisineType = new ComboBox<>();
        f.resDeliFee = new TextField();
        f.resEstDeliTime = new TextField();
        f.resOpeningTime = new TextField();
        f.resClosingTime = new TextField();
        f.clientAddress = new TextField();
        f.driverAddress = new TextField();
        f.driverLicense = new TextField();
        f.driverBirthDate = new DatePicker();
        f.driverVehicleType = new ComboBox<>();
        f.driverVehicleInfo = new TextField();
    }

    private static RadioButton radio(ToggleGroup group) {
        RadioButton radio = new RadioButton();
        radio.setToggleGroup(group);
        return radio;
    }

    private void fillCommonFields(String login, String password) {
        form.loginField.setText(login);
        form.passwordField.setText(password);
        form.nameField.setText("Jonas");
        form.surnameField.setText("Jonaitis");
        form.phoneNumberField.setText("+37060000000");
    }

    private void fillRestaurantFields() {
        form.resName.setText("Pica");
        form.resDesc.setText("Skani pica");
        form.resAddress.setText("Gedimino pr. 1");
        form.resPhone.setText("+37061111111");
        form.resEmail.setText("pica@test.lt");
        form.resCuisineType.setValue(CuisineType.FASTFOOD);
        form.resDeliFee.setText("2.5");
        form.resOpeningTime.setText("09:00");
        form.resClosingTime.setText("21:30");
    }

    private User captureCreated() {
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(genericHibernate).create(captor.capture());
        return captor.getValue();
    }

    private void assertCommonFields(User user, String expectedPhone) {
        assertEquals(form.loginField.getText(), user.getLogin());
        assertEquals("Jonas", user.getName());
        assertEquals("Jonaitis", user.getSurname());
        assertEquals(expectedPhone, user.getPhoneNumber());
        assertTrue(user.getDateCreated() == null || !user.getDateCreated().isAfter(LocalDateTime.now()));
    }

    private void verifyAlert(Alert.AlertType type, String title, String header) {
        fxUtils.verify(() -> FxUtils.generateAlert(eq(type), eq(title), eq(header), anyString()));
        fxUtils.verifyNoMoreInteractions();
    }

    private void verifySuccessAlert() {
        verifyAlert(Alert.AlertType.INFORMATION, "Success", "Registration Successful");
    }

    private static void assertShown(javafx.scene.Node node) {
        assertTrue(node.isVisible(), "turi būti matomas");
        assertFalse(node.isDisable(), "turi būti aktyvus");
    }

    private static void assertHidden(javafx.scene.Node node) {
        assertFalse(node.isVisible(), "turi būti paslėptas");
        assertTrue(node.isDisable(), "turi būti neaktyvus");
    }

    private static void setPrivateField(Object target, String name, Object value) throws Exception {
        Field field = UserForm.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
