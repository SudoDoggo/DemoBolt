package com.example.courseprifs.fxControllers;

import com.example.courseprifs.HelloApplication;
import com.example.courseprifs.hibernateControl.CustomHibernate;
import com.example.courseprifs.model.*;
import com.example.courseprifs.utils.FxUtils;
import com.example.courseprifs.utils.OrderPriceCalculator;
import com.example.courseprifs.utils.PasswordUtils;
import jakarta.persistence.EntityManagerFactory;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

public class MainForm implements Initializable {
    private static final String MISSING_INFO = "Missing Information";
    private static final String SELECTION_REQUIRED = "Selection Required";

    @FXML
    public Tab userTab;
    @FXML
    public Tab managementTab;
    @FXML
    public Tab foodTab;
    @FXML
    public ListView<User> userListField;
    @FXML
    public TabPane tabsPane;
    //<editor-fold desc="User Tab Elements">
    @FXML
    public TableView<UserTableParameters> userTable;
    @FXML
    public TableColumn<UserTableParameters, Integer> idCol;
    @FXML
    public TableColumn<UserTableParameters, String> userTypeCol;
    @FXML
    public TableColumn<UserTableParameters, String> loginCol;
    @FXML
    public TableColumn<UserTableParameters, String> passCol;
    @FXML
    public TableColumn<UserTableParameters, String> nameCol;
    @FXML
    public TableColumn<UserTableParameters, String> surnameCol;
    @FXML
    public TableColumn<UserTableParameters, String> addrCol;
    @FXML
    public TableColumn<UserTableParameters, String> phoneNrCol;
    @FXML
    public TableColumn<UserTableParameters, String> dateCreatedCol;
    @FXML
    public TableColumn<UserTableParameters, String> dateUpdateCol;
    public TextArea messageText;
    @FXML
    public ComboBox<String> userTypeBox;
    @FXML
    public TextField userLoginField;
    @FXML
    public TextField userNameField;
    @FXML
    public TextField userSurnameField;
    @FXML
    public ComboBox<Driver> driverList;

    private ObservableList<UserTableParameters> data = FXCollections.observableArrayList();

    //</editor-fold>
    //<editor-fold desc="Order Tab Elements">
    public ListView<FoodOrder> ordersList;
    public TextField titleField;
    public ComboBox<BasicUser> clientList;
    public TextField priceField;
    public ComboBox<Restaurant> restaurantCombBox;
    public ComboBox<OrderStatus> orderStatusComboBox;
    public ComboBox<OrderStatus> filterStatus;
    public ComboBox<BasicUser> filterClients;
    public DatePicker filterFrom;
    public DatePicker filterTo;
    public ListView<Cuisine> foodList;
    @FXML
    public ListView<Cuisine> orderItems;
    //</editor-fold>
    //<editor-fold desc="Cuisine Tab Elements">
    public TextField titleCuisineField;
    public TextArea ingredientsField;
    public ListView<Restaurant> restaurantList;
    public TextField cuisinePriceField;
    public CheckBox isDeadly;
    public CheckBox isVegan;
    public ListView<Cuisine> cuisineList;
    //</editor-fold>
    //<editor-fold desc="Admin chat Elements">
    public Tab chatTab;
    public ListView<Chat> allChats;
    public ListView<Review> chatMessages;
    //</editor-fold>

    private EntityManagerFactory entityManagerFactory;
    private CustomHibernate customHibernate;
    private User currentUser;
    /** True while tabs are being removed, so selection changes do not reload data mid-update. */
    private boolean adjustingTabs;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        userTable.setEditable(true);
        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        userTypeCol.setCellValueFactory(new PropertyValueFactory<>("userType"));
        loginCol.setCellValueFactory(new PropertyValueFactory<>("login"));
        passCol.setCellValueFactory(new PropertyValueFactory<>("password"));
        
        // Enable multiple selection for foodList and add listener to calculate price when cuisines are selected
        if (foodList != null) {
            foodList.getSelectionModel().setSelectionMode(javafx.scene.control.SelectionMode.MULTIPLE);
            // Listen to multiple selection changes
            foodList.getSelectionModel().getSelectedItems().addListener((javafx.collections.ListChangeListener<Cuisine>) change -> {
                calculateTotalPrice();
            });
        }
        
        // Add listener to cuisineList to load cuisine info when selected
        if (cuisineList != null) {
            cuisineList.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
                if (newValue != null) {
                    loadCuisineInfo(newValue);
                } else {
                    // Clear fields when selection is cleared
                    clearCuisineFields();
                }
            });
        }

        userTypeBox.getItems().addAll(CustomHibernate.ALL_USERS, "User", "BasicUser", "Restaurant", "Driver");
        passCol.setCellFactory(TextFieldTableCell.forTableColumn());
        passCol.setOnEditCommit(event -> {
            String newPassword = event.getNewValue();
            if (newPassword == null || newPassword.trim().isEmpty()) {
                FxUtils.generateAlert(Alert.AlertType.WARNING, "Invalid Password", "Password cannot be empty", "Please enter a password.");
                reloadTableData();
                return;
            }
            String hashedPassword = PasswordUtils.hashPassword(newPassword);
            event.getTableView().getItems().get(event.getTablePosition().getRow()).setPassword("****");
            int userId = event.getTableView().getItems().get(event.getTablePosition().getRow()).getId();
            User user = customHibernate.getEntityById(User.class, userId);
            
            if (user != null) {
                user.setPassword(hashedPassword);
                customHibernate.update(user);
            } else {
                FxUtils.generateAlert(Alert.AlertType.ERROR, "Error", "User not found", "Could not find the user to update.");
                reloadTableData();
            }
        });
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        nameCol.setCellFactory(TextFieldTableCell.forTableColumn());
        nameCol.setOnEditCommit(event -> {
            event.getTableView().getItems().get(event.getTablePosition().getRow()).setName(event.getNewValue());
            User user = customHibernate.getEntityById(User.class, event.getTableView().getItems().get(event.getTablePosition().getRow()).getId());
            user.setName(event.getNewValue());
            customHibernate.update(user);
        });
        surnameCol.setCellValueFactory(new PropertyValueFactory<>("surname"));
        surnameCol.setCellFactory(TextFieldTableCell.forTableColumn());
        surnameCol.setOnEditCommit(event -> {
            event.getTableView().getItems().get(event.getTablePosition().getRow()).setSurname(event.getNewValue());
            User user = customHibernate.getEntityById(User.class, event.getTableView().getItems().get(event.getTablePosition().getRow()).getId());
            user.setSurname(event.getNewValue());
            customHibernate.update(user);
        });
        addrCol.setCellValueFactory(new PropertyValueFactory<>("address"));
        addrCol.setCellFactory(TextFieldTableCell.forTableColumn());
        addrCol.setOnEditCommit(event -> {
            event.getTableView().getItems().get(event.getTablePosition().getRow()).setAddress(event.getNewValue());
            BasicUser user = customHibernate.getEntityById(BasicUser.class, event.getTableView().getItems().get(event.getTablePosition().getRow()).getId());
            user.setAddress(event.getNewValue());
            customHibernate.update(user);
        });
    }

    public void setData(EntityManagerFactory entityManagerFactory, User user) {
        this.entityManagerFactory = entityManagerFactory;
        this.currentUser = user;
        this.customHibernate = new CustomHibernate(entityManagerFactory);
        setUserFormVisibility();
        reloadTableData();
    }

    private void setUserFormVisibility() {
        if (currentUser == null) {
            return;
        }
        // Removing the selected tab makes TabPane select another tab immediately.
        // That fires onSelectionChanged -> reloadTableData before the other tabs are gone.
        adjustingTabs = true;
        try {
            if (!currentUser.isAdmin()) {
                if (currentUser instanceof Restaurant) {
                    tabsPane.getTabs().remove(userTab);
                    tabsPane.getTabs().remove(chatTab);
                    restaurantCombBox.setVisible(false);
                    priceField.setDisable(true); // Restaurant can see but not edit price
                    driverList.setDisable(true); // Restaurant can see but not change driver
                }
            } else {
                priceField.setDisable(false); // Admin can edit price
            }
        } finally {
            adjustingTabs = false;
        }
    }

    //<editor-fold desc="User Tab functionality">
    private void loadUserTable(List<User> users) {
        data.clear();
        userTable.getItems().clear();
        for (User u : users) {
            UserTableParameters userTableParameters = new UserTableParameters();
            userTableParameters.setId(u.getId());
            userTableParameters.setUserType(u.getClass().getSimpleName());
            userTableParameters.setLogin(u.getLogin());
            // Don't display the hashed password in the table for security
            userTableParameters.setPassword("****");
            userTableParameters.setName(u.getName());
            userTableParameters.setSurname(u.getSurname());
            if (u instanceof BasicUser) {
                userTableParameters.setAddress(((BasicUser) u).getAddress());
            }
            if (u instanceof Restaurant) {
                userTableParameters.setAddress(((Restaurant) u).getAddress());
            }
            if (u instanceof Driver) {
                userTableParameters.setAddress(((Driver) u).getAddress());
            }
            data.add(userTableParameters);
        }
        userTable.getItems().addAll(data);
    }
    
    public void reloadTableData() {
        // Fires while FXML is still loading tabs, before LoginForm calls setData().
        if (adjustingTabs || customHibernate == null || currentUser == null) {
            return;
        }
        if (userTab.isSelected()) {
            List<User> users = customHibernate.getAllRecords(User.class);
            loadUserTable(users);
        } else if (managementTab.isSelected()) {
            reloadManagementTab();
            clearAllOrderFields();
            List<FoodOrder> foodOrders = getFoodOrders();
            if (foodOrders != null) {
                ordersList.getItems().addAll(foodOrders);
            }
            List<BasicUser> allbasicUser = customHibernate.getAllRecords(BasicUser.class).stream()
                    .filter(u -> u.getClass() == BasicUser.class)
                    .toList();
            clientList.getItems().addAll(allbasicUser);
            filterClients.getItems().addAll(allbasicUser);
            
            // Populate driverList with all drivers
            List<Driver> allDrivers = customHibernate.getAllRecords(Driver.class);
            driverList.getItems().clear();
            driverList.getItems().addAll(allDrivers);
            
            orderStatusComboBox.getItems().clear();
            orderStatusComboBox.getItems().addAll(OrderStatus.values());
            filterStatus.getItems().addAll(OrderStatus.values());
            if (currentUser instanceof Restaurant) {
                // Restaurant users don't see restaurantCombBox, but we set it for internal use
                restaurantCombBox.getItems().addAll((Restaurant) currentUser);
                restaurantCombBox.getSelectionModel().select((Restaurant) currentUser);
                // Automatically load the restaurant's menu in foodList
                foodList.getItems().clear();
                foodList.getItems().addAll(customHibernate.getRestaurantCuisine((Restaurant) currentUser));
            } else if (currentUser.isAdmin()) {
                restaurantCombBox.getItems().addAll(customHibernate.getAllRecords(Restaurant.class));
            }
        } else if (foodTab.isSelected()) {
            clearAllCuisineFields();
            if (currentUser instanceof Restaurant) {
                restaurantList.getItems().addAll((Restaurant) currentUser);
            } else if (currentUser.isAdmin()) {
                restaurantList.getItems().addAll(customHibernate.getAllRecords(Restaurant.class));
            }
        } else if (chatTab.isSelected()) {
            allChats.getItems().clear();
            allChats.getItems().addAll(customHibernate.getAllRecords(Chat.class));
        }
    }

    private void reloadManagementTab() {
        clientList.getItems().clear();
        filterClients.getItems().clear();
        filterStatus.getItems().clear();
        restaurantList.getItems().clear();
        restaurantCombBox.getItems().clear();
        orderStatusComboBox.getItems().clear();
        driverList.getItems().clear();
        orderItems.getItems().clear();
        foodList.getSelectionModel().clearSelection();
    }

    private void clearAllOrderFields() {
        ordersList.getItems().clear();
        clientList.getItems().clear();
        restaurantCombBox.getItems().clear();
        titleField.clear();
        priceField.clear();
        orderItems.getItems().clear();
        foodList.getSelectionModel().clearSelection();
    }

    private void clearAllCuisineFields() {
        foodList.getItems().clear();
        clearCuisineFields();
        restaurantList.getItems().clear();
    }
    
    private void clearCuisineFields() {
        cuisinePriceField.clear();
        titleCuisineField.clear();
        ingredientsField.clear();
        isDeadly.setSelected(false);
        isVegan.setSelected(false);
        if (restaurantList != null) {
            restaurantList.getSelectionModel().clearSelection();
        }
    }


    //</editor-fold>

    //<editor-fold desc="Alternative Tab Functions">

    public void addUser(ActionEvent actionEvent) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("user-form.fxml"));
        Parent parent = fxmlLoader.load();

        UserForm userForm = fxmlLoader.getController();
        userForm.setData(entityManagerFactory, null, false, currentUser);

        Stage stage = new Stage();
        Scene scene = new Scene(parent);
        stage.setScene(scene);
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.showAndWait();
    }

    @FXML
    private void onDeleteUser() {
            UserTableParameters selected = userTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                return;
            }
        customHibernate.delete(User.class, selected.getId());
        userTable.getItems().remove(selected);
    }

    //</editor-fold>

    //<editor-fold desc="Order Tab functionality">
    private List<FoodOrder> getFoodOrders() {
        if (currentUser instanceof Restaurant) {
            return customHibernate.getRestaurantOrders((Restaurant) currentUser);
        } else if (currentUser.isAdmin()) {
            return customHibernate.getAllFoodOrdersWithItems();
        }
        return List.of();
    }

    public static boolean isNumeric(String str) {
        try {
            Double.parseDouble(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    private static void warn(String title, String header, String message) {
        FxUtils.generateAlert(Alert.AlertType.WARNING, title, header, message);
    }

    private static void info(String header, String message) {
        FxUtils.generateAlert(Alert.AlertType.INFORMATION, "Success", header, message);
    }

    private static void warnRestaurantRequired() {
        warn(MISSING_INFO, "Restaurant is required", "Please select a restaurant.");
    }

    /** Pažymi pirmą ComboBox elementą, atitinkantį sąlygą; jei tokio nėra – pasirinkimas nekeičiamas. */
    private static <T> void selectFirst(ComboBox<T> box, Predicate<T> condition) {
        box.getItems().stream()
                .filter(condition)
                .findFirst()
                .ifPresent(item -> box.getSelectionModel().select(item));
    }

    /** Pirmo elemento su nurodytu ID indeksas (null elementai praleidžiami) arba -1. */
    private static <T> int indexOfId(List<T> items, ToIntFunction<T> idOf, int id) {
        for (int i = 0; i < items.size(); i++) {
            T item = items.get(i);
            if (item != null && idOf.applyAsInt(item) == id) {
                return i;
            }
        }
        return -1;
    }

    public void createOrder() {
        if (isBlank(titleField.getText())) {
            warn(MISSING_INFO, "Order title is required", "Please enter an order title.");
            return;
        }
        if (clientList.getValue() == null) {
            warn(MISSING_INFO, "Client is required", "Please select a client.");
            return;
        }
        List<Cuisine> selectedCuisines = selectedFood();
        if (selectedCuisines.isEmpty()) {
            warn(MISSING_INFO, "No items selected", "Please select at least one cuisine item.");
            return;
        }
        Restaurant restaurant = orderRestaurant();
        if (restaurant == null) {
            warnRestaurantRequired();
            return;
        }

        double totalPrice = OrderPriceCalculator.calculate(selectedCuisines, restaurant);
        FoodOrder foodOrder = new FoodOrder(titleField.getText(), totalPrice, clientList.getValue(), selectedCuisines, restaurant, LocalDate.now(), LocalDate.now());
        customHibernate.create(foodOrder);
        
        // Clear fields after creating
        titleField.clear();
        priceField.clear();
        foodList.getSelectionModel().clearSelection();
        clientList.getSelectionModel().clearSelection();
        
        fillOrderLists();
        
        info("Order Created Successfully", "Order \"" + foodOrder.getName() + "\" has been created successfully.");
    }

    public void updateOrder() {
        FoodOrder foodOrder = ordersList.getSelectionModel().getSelectedItem();
        if (foodOrder == null) {
            warn(SELECTION_REQUIRED, "No order selected", "Please select an order to update.");
            return;
        }
        Restaurant restaurant = orderRestaurant();
        if (restaurant == null) {
            warnRestaurantRequired();
            return;
        }

        foodOrder.setRestaurant(restaurant);
        foodOrder.setName(titleField.getText());
        List<Cuisine> selectedCuisines = selectedFood();
        if (!selectedCuisines.isEmpty()) {
            foodOrder.setPrice(OrderPriceCalculator.calculate(selectedCuisines, restaurant));
            foodOrder.setCuisineList(selectedCuisines);
        } else if (isNumeric(priceField.getText())) {
            // If no cuisines selected but price field has value, use it
            foodOrder.setPrice(Double.valueOf(priceField.getText()));
        }
        
        foodOrder.setOrderStatus(orderStatusComboBox.getValue());
        foodOrder.setBuyer(clientList.getSelectionModel().getSelectedItem());
        foodOrder.setDriver(driverList.getValue());
        foodOrder.setDateUpdated(LocalDate.now());
        customHibernate.update(foodOrder);
        fillOrderLists();
        
        loadOrderInfo();
        info("Order Updated Successfully", "Order \"" + foodOrder.getName() + "\" has been updated successfully.");
    }

    /** Restoranas, kuriam kuriamas / keičiamas užsakymas: prisijungęs restoranas arba pasirinktas ComboBox. */
    private Restaurant orderRestaurant() {
        if (currentUser instanceof Restaurant restaurant) {
            return restaurant;
        }
        return restaurantCombBox.getValue();
    }

    private List<Cuisine> selectedFood() {
        return new ArrayList<>(foodList.getSelectionModel().getSelectedItems());
    }

    public void deleteOrder() {
        FoodOrder selectedOrder = ordersList.getSelectionModel().getSelectedItem();
        if (selectedOrder == null) {
            FxUtils.generateAlert(Alert.AlertType.WARNING, "Selection Required", "No order selected", 
                    "Please select an order to delete.");
            return;
        }
        
        String orderName = selectedOrder.getName();
        customHibernate.delete(FoodOrder.class, selectedOrder.getId());
        fillOrderLists();
        
        // Clear form fields after deletion
        clearAllOrderFields();
        
        // Show success message
        FxUtils.generateAlert(Alert.AlertType.INFORMATION, "Success", "Order Deleted Successfully", 
                "Order \"" + orderName + "\" has been deleted successfully.");
    }

    private void fillOrderLists() {
        ordersList.getItems().clear();
        List<FoodOrder> orders = getFoodOrders();
        if (orders != null) {
            ordersList.getItems().addAll(orders);
        }
    }

    public void loadOrderInfo() {
        FoodOrder selectedOrder = ordersList.getSelectionModel().getSelectedItem();
        if (selectedOrder == null) {
            clearOrderForm();
        } else {
            fillOrderForm(selectedOrder);
            // Užsakymas perkraunamas su patiekalais (cuisineList yra LAZY)
            showOrderItems(customHibernate.getFoodOrderWithItems(selectedOrder.getId()));
        }
        disableFoodOrderFields();
    }

    private void clearOrderForm() {
        clientList.getSelectionModel().clearSelection();
        driverList.getSelectionModel().clearSelection();
        titleField.clear();
        priceField.clear();
        orderStatusComboBox.getSelectionModel().clearSelection();
        orderItems.getItems().clear();
        if (currentUser.isAdmin()) {
            restaurantCombBox.getSelectionModel().clearSelection();
        }
    }

    private void fillOrderForm(FoodOrder order) {
        selectFirst(clientList, c -> c.getId() == order.getBuyer().getId());
        titleField.setText(order.getName());
        priceField.setText(String.valueOf(order.getPrice()));
        if (currentUser.isAdmin()) {
            selectFirst(restaurantCombBox, r -> r.getId() == order.getRestaurant().getId());
        }
        selectFirst(orderStatusComboBox, s -> s == order.getOrderStatus());
        if (order.getDriver() == null) {
            driverList.getSelectionModel().clearSelection();
        } else {
            selectFirst(driverList, d -> d.getId() == order.getDriver().getId());
        }
    }

    private void showOrderItems(FoodOrder orderWithItems) {
        List<Cuisine> items = orderWithItems == null || orderWithItems.getCuisineList() == null
                ? List.of()
                : orderWithItems.getCuisineList();
        orderItems.getItems().setAll(items);
        if (orderWithItems != null) {
            ensureRestaurantMenuLoaded(orderWithItems.getRestaurant());
        }
        selectInFoodList(items);
    }

    /** Admin atveju pažymi užsakymo restoraną ir įkelia jo meniu, jei pažymėtas kitas restoranas. */
    private void ensureRestaurantMenuLoaded(Restaurant orderRestaurant) {
        if (orderRestaurant == null || !currentUser.isAdmin()) {
            return;
        }
        Restaurant shown = restaurantCombBox.getValue();
        if (shown != null && shown.getId() == orderRestaurant.getId()) {
            return;
        }
        int index = indexOfId(restaurantCombBox.getItems(), Restaurant::getId, orderRestaurant.getId());
        if (index >= 0) {
            restaurantCombBox.getSelectionModel().select(index);
            loadRestaurantInfo();
        }
    }

    /** Pažymi foodList patiekalus pagal ID (užsakymo ir meniu objektai gali būti skirtingi egzemplioriai). */
    private void selectInFoodList(List<Cuisine> cuisines) {
        foodList.getSelectionModel().clearSelection();
        for (Cuisine cuisine : cuisines) {
            int index = indexOfId(foodList.getItems(), Cuisine::getId, cuisine.getId());
            if (index >= 0) {
                foodList.getSelectionModel().select(index);
            }
        }
    }

    private void disableFoodOrderFields() {
        if (!currentUser.isAdmin() && orderStatusComboBox.getSelectionModel().getSelectedItem() == OrderStatus.COMPLETED) {
            clientList.setDisable(true);
            priceField.setDisable(true);
            orderStatusComboBox.setDisable(true);
            titleField.setDisable(true);
            driverList.setDisable(true);
        } else {
            clientList.setDisable(false);
            // Price field: Restaurant users always disabled, Admin can edit
            if (currentUser instanceof Restaurant) {
                priceField.setDisable(true);
            } else {
                priceField.setDisable(false);
            }
            orderStatusComboBox.setDisable(false);
            titleField.setDisable(false);
            // Driver field: Restaurant users can see but not change, Admin can edit
            if (currentUser instanceof Restaurant) {
                driverList.setDisable(true);
            } else {
                driverList.setDisable(false);
            }
        }
    }

    public void filterOrders() {
        clearAllOrderFields();
        ordersList.getItems().clear();
        ordersList.getItems().addAll(customHibernate.getFilteredRestaurantOrders(filterStatus.getValue(),filterClients.getValue(),filterFrom.getValue(),filterTo.getValue(),restaurantCombBox.getValue()));
    }

    public void loadRestaurantInfo() {
        foodList.getItems().clear();
        foodList.getSelectionModel().clearSelection();
        priceField.clear();
        Restaurant restaurant = orderRestaurant();
        if (restaurant != null) {
            foodList.getItems().addAll(customHibernate.getRestaurantCuisine(restaurant));
            // Filter orders list to show only this restaurant's orders
            ordersList.getItems().clear();
            List<FoodOrder> restaurantOrders = customHibernate.getRestaurantOrders(restaurant);
            ordersList.getItems().addAll(restaurantOrders);
            // Recalculate price if there are any selected items (shouldn't happen after clear, but just in case)
            if (!foodList.getSelectionModel().getSelectedItems().isEmpty()) {
                calculateTotalPrice();
            }
        }
    }
    
    private void calculateTotalPrice() {
        double totalPrice = OrderPriceCalculator.calculate(selectedFood(), orderRestaurant());
        if (totalPrice > 0.0) {
            priceField.setText(String.format("%.2f", totalPrice));
        } else {
            priceField.clear();
        }
    }

    public void resetFilter(ActionEvent actionEvent) {
        filterStatus.getSelectionModel().clearSelection();
        filterClients.getSelectionModel().clearSelection();
        filterFrom.setValue(null);
        filterTo.setValue(null);
        if (currentUser.isAdmin()) {
            restaurantCombBox.getSelectionModel().clearSelection();
        }
        orderItems.getItems().clear();
        foodList.getSelectionModel().clearSelection();
        titleField.clear();
        priceField.clear();
        List<FoodOrder> foodOrders = getFoodOrders();
        ordersList.getItems().clear();
        ordersList.getItems().addAll(foodOrders);
    }

    public void deleteOrderItem() {
        FoodOrder selectedOrder = ordersList.getSelectionModel().getSelectedItem();
        Cuisine selectedItem = orderItems.getSelectionModel().getSelectedItem();

        if (selectedOrder == null || selectedItem == null) {
            FxUtils.generateAlert(Alert.AlertType.WARNING, "Selection Required",
                    "No item selected", "Please select an order and an item to delete.");
            return;
        }

        customHibernate.removeCuisineFromOrder(selectedOrder.getId(), selectedItem.getId());
        FoodOrder updatedOrder = customHibernate.getFoodOrderWithItems(selectedOrder.getId());
        orderItems.getItems().clear();
        if (updatedOrder != null && updatedOrder.getCuisineList() != null) {
            orderItems.getItems().addAll(updatedOrder.getCuisineList());
        }
    }
    //</editor-fold>

    //<editor-fold desc="Cuisine Tab Functionality">
    public void createNewMenuItem() {
        if (!isCuisineFormValid()) {
            return;
        }
        Cuisine cuisine = new Cuisine();
        applyCuisineForm(cuisine);
        customHibernate.create(cuisine);
        loadRestaurantMenu();
        clearCuisineFields();
        cuisineList.getSelectionModel().clearSelection();
        info("Menu Item Created Successfully", "Menu item \"" + cuisine.getName() + "\" has been created successfully.");
    }

    public void updateMenuItem(ActionEvent actionEvent) {
        Cuisine cuisine = cuisineList.getSelectionModel().getSelectedItem();
        if (cuisine == null) {
            warn(SELECTION_REQUIRED, "No menu item selected", "Please select a menu item to update.");
            return;
        }
        if (!isCuisineFormValid()) {
            return;
        }
        String oldName = cuisine.getName();
        applyCuisineForm(cuisine);
        customHibernate.update(cuisine);
        loadRestaurantMenu();
        info("Menu Item Updated Successfully", "Menu item \"" + oldName + "\" has been updated successfully.");
    }

    /** Bendra patiekalo formos validacija (anksčiau dubliuota createNewMenuItem ir updateMenuItem). */
    private boolean isCuisineFormValid() {
        if (isBlank(titleCuisineField.getText())) {
            warn(MISSING_INFO, "Cuisine name is required", "Please enter a cuisine name.");
            return false;
        }
        if (isBlank(cuisinePriceField.getText())) {
            warn(MISSING_INFO, "Price is required", "Please enter a price.");
            return false;
        }
        if (!isNumeric(cuisinePriceField.getText())) {
            warn("Invalid Price", "Price must be a number", "Please enter a valid numeric price.");
            return false;
        }
        if (restaurantList.getSelectionModel().getSelectedItem() == null) {
            warnRestaurantRequired();
            return false;
        }
        return true;
    }

    /** Perkelia formos reikšmes į patiekalą. Kviečiama tik po sėkmingos validacijos. */
    private void applyCuisineForm(Cuisine cuisine) {
        cuisine.setName(titleCuisineField.getText());
        cuisine.setIngredients(ingredientsField.getText());
        cuisine.setPrice(Double.valueOf(cuisinePriceField.getText()));
        cuisine.setSpicy(isDeadly.isSelected());
        cuisine.setVegan(isVegan.isSelected());
        cuisine.setRestaurant(restaurantList.getSelectionModel().getSelectedItem());
    }

    public void deleteMenuItem(ActionEvent actionEvent) {
        Cuisine selectedCuisine = cuisineList.getSelectionModel().getSelectedItem();
        if (selectedCuisine == null) {
            warn(SELECTION_REQUIRED, "No menu item selected", "Please select a menu item to delete.");
            return;
        }
        
        String cuisineName = selectedCuisine.getName();
        customHibernate.delete(Cuisine.class, selectedCuisine.getId());
        loadRestaurantMenu();
        
        // Clear fields after deletion
        clearCuisineFields();
        if (cuisineList != null) {
            cuisineList.getSelectionModel().clearSelection();
        }
        
        // Show success message
        FxUtils.generateAlert(Alert.AlertType.INFORMATION, "Success", "Menu Item Deleted Successfully", 
                "Menu item \"" + cuisineName + "\" has been deleted successfully.");
    }
    public void loadRestaurantMenu() {
        cuisineList.getItems().clear();
        cuisineList.getItems().addAll(customHibernate.getRestaurantCuisine(restaurantList.getSelectionModel().getSelectedItem()));
    }
    
    private void loadCuisineInfo(Cuisine cuisine) {
        if (cuisine == null) {
            return;
        }
        
        // Fill in all fields with cuisine information
        titleCuisineField.setText(cuisine.getName() != null ? cuisine.getName() : "");
        ingredientsField.setText(cuisine.getIngredients() != null ? cuisine.getIngredients() : "");
        
        if (cuisine.getPrice() != null) {
            cuisinePriceField.setText(String.format("%.2f", cuisine.getPrice()));
        } else {
            cuisinePriceField.clear();
        }
        
        isDeadly.setSelected(cuisine.isSpicy());
        isVegan.setSelected(cuisine.isVegan());
        
        // Select the restaurant in the restaurantList
        if (cuisine.getRestaurant() != null) {
            int index = indexOfId(restaurantList.getItems(), Restaurant::getId, cuisine.getRestaurant().getId());
            if (index >= 0) {
                restaurantList.getSelectionModel().select(index);
            }
        }
    }
    //</editor-fold>

    //<editor-fold desc="Admin Chat Functionality">
    //<editor-fold desc="ChatControl">
    public void loadChatMessages() {
        chatMessages.getItems().clear();
        Chat chat = selectedChat();
        if (chat != null) {
            chatMessages.getItems().addAll(customHibernate.getReviewsByChatId(chat.getId()));
        }
    }

    public void deleteChat() {
        Chat chat = selectedChat();
        if (chat == null) {
            warnNoChatSelected();
            return;
        }
        FoodOrder foodOrder = customHibernate.getFoodOrderByChatId(chat.getId());
        if (foodOrder != null) {
            foodOrder.setChat(null);
            customHibernate.update(foodOrder);
        }
        customHibernate.delete(Chat.class, chat.getId());
        allChats.getItems().setAll(customHibernate.getAllRecords(Chat.class));
        chatMessages.getItems().clear();
    }

    private Chat selectedChat() {
        return allChats.getSelectionModel().getSelectedItem();
    }

    private static void warnNoChatSelected() {
        warn(SELECTION_REQUIRED, "No chat selected", "Please select a chat first.");
    }
    //</editor-fold>
    //<editor-fold desc="MessageControl">
    public void loadMessageInText() {
        Review message = selectedMessage();
        messageText.setText(message == null ? "" : message.getReviewText());
    }

    public void deleteMessage() {
        Review message = selectedMessage();
        if (message == null) {
            warnNoMessageSelected();
            return;
        }
        customHibernate.delete(Review.class, message.getId());
        loadChatMessages();
    }

    public void updateMessage() {
        Review message = selectedMessage();
        if (message == null) {
            warnNoMessageSelected();
            return;
        }
        message.setReviewText(messageText.getText());
        customHibernate.update(message);
        loadChatMessages();
    }

    public void createMessage(ActionEvent actionEvent) {
        Chat chat = selectedChat();
        if (chat == null) {
            warnNoChatSelected();
            return;
        }
        FoodOrder order = customHibernate.getFoodOrderByChatId(chat.getId());
        BasicUser buyer = order == null ? null : order.getBuyer();
        customHibernate.create(new Review(messageText.getText(), LocalDate.now(), currentUser, buyer, chat));
        loadChatMessages();
    }

    private Review selectedMessage() {
        return chatMessages.getSelectionModel().getSelectedItem();
    }

    private static void warnNoMessageSelected() {
        warn(SELECTION_REQUIRED, "No message selected", "Please select a message first.");
    }
    //</editor-fold>
    //</editor-fold>

    public void loadChatForm(ActionEvent actionEvent) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("chat-form.fxml"));
        Parent parent = fxmlLoader.load();

        ChatForm chatForm = fxmlLoader.getController();
        chatForm.setData(entityManagerFactory, currentUser, ordersList.getSelectionModel().getSelectedItem());

        Stage stage = new Stage();
        Scene scene = new Scene(parent);
        stage.setScene(scene);
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.showAndWait();
    }

    public void filterUsers(ActionEvent actionEvent) {
        String userType = userTypeBox.getValue();
        String login = userLoginField.getText();
        String name = userNameField.getText();
        String surname = userSurnameField.getText();

        List<User> filteredUsers = customHibernate.getFilteredUsers(userType, login, name, surname);
        loadUserTable(filteredUsers);
    }


}
