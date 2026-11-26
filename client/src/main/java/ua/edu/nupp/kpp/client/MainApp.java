
package ua.edu.nupp.kpp.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import ua.edu.nupp.kpp.client.http.ApiClient;
import ua.edu.nupp.kpp.client.model.Client;
import ua.edu.nupp.kpp.client.model.Courier;
import ua.edu.nupp.kpp.client.model.Shipment;
import ua.edu.nupp.kpp.client.model.DeliveryOrder;

import java.io.File;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Function;

public class MainApp extends Application {

    private static final String API_URL =
            "http://localhost:8080/courier-delivery/api";

    private final ApiClient api = new ApiClient();

    private final HttpClient httpClient =
            HttpClient.newHttpClient();

    private final ObjectMapper mapper =
            new ObjectMapper();

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor(r -> {
                Thread thread = new Thread(r, "courier-http");
                thread.setDaemon(true);
                return thread;
            });

    private Label status;

    @Override
    public void start(Stage stage) {

        status = new Label("Готово. Сервер: localhost:8080");
        status.setPadding(new Insets(10));

        TabPane tabs = new TabPane();

        tabs.getTabs().addAll(
                clientsTab(),
                couriersTab(),
                shipmentsTab(),
                ordersTab()
        );

        tabs.setTabClosingPolicy(
                TabPane.TabClosingPolicy.UNAVAILABLE
        );

        BorderPane root = new BorderPane();
        root.setCenter(tabs);
        root.setBottom(status);

        Scene scene = new Scene(root, 1200, 780);

        var css = getClass().getResource("/style.css");

        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }

        stage.setTitle(
                "Керування кур'єрськими доставками — варіант 21"
        );

        stage.setScene(scene);
        stage.setMinWidth(950);
        stage.setMinHeight(600);
        stage.show();

        tabs.getTabs().forEach(tab -> {
            if (tab.getUserData() instanceof Runnable refresh) {
                refresh.run();
            }
        });
    }

    @FunctionalInterface
    private interface CheckedSupplier<T> {
        T get() throws Exception;
    }

    private <T> void async(
            CheckedSupplier<T> work,
            Consumer<T> success) {

        status.setText("Виконується HTTP-запит...");

        executor.submit(() -> {
            try {
                T result = work.get();

                Platform.runLater(() -> {
                    status.setText("Операцію виконано");
                    success.accept(result);
                });

            } catch (Exception ex) {

                Platform.runLater(() -> {
                    status.setText("Помилка: " + ex.getMessage());

                    Alert alert = new Alert(
                            Alert.AlertType.ERROR,
                            ex.getMessage(),
                            ButtonType.OK
                    );

                    alert.setHeaderText(
                            "Помилка запиту до сервера"
                    );

                    alert.showAndWait();
                });
            }
        });
    }

    private <T> TableColumn<T, String> column(
            String title,
            Function<T, ?> getter) {

        TableColumn<T, String> column =
                new TableColumn<>(title);

        column.setCellValueFactory(value ->
                new ReadOnlyStringWrapper(
                        string(getter.apply(value.getValue()))
                )
        );

        column.setPrefWidth(160);
        return column;
    }

    private static String string(Object value) {
        return value == null ? "" : value.toString();
    }

    private static TextField field(String placeholder) {

        TextField field = new TextField();
        field.setPromptText(placeholder);
        field.setPrefWidth(280);

        return field;
    }

    private static long positive(String text, String label) {

        try {
            long value = Long.parseLong(text.trim());

            if (value > 0) {
                return value;
            }

        } catch (Exception ignored) {
        }

        throw new IllegalArgumentException(
                label + ": введіть додатне ціле число"
        );
    }

    private static double number(String text, String label) {

        try {
            return Double.parseDouble(
                    text.trim().replace(',', '.')
            );

        } catch (Exception ex) {
            throw new IllegalArgumentException(
                    label + ": некоректне число"
            );
        }
    }

    private static Double optionalNumber(
            String text,
            String label) {

        return text == null || text.isBlank()
                ? null
                : number(text, label);
    }

    private static Long optionalId(String text) {

        return text == null || text.isBlank()
                ? null
                : positive(text, "ID кур'єра");
    }

    private static String required(
            String text,
            String label) {

        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(
                    "Заповніть поле: " + label
            );
        }

        return text.trim();
    }

    private static boolean confirm(String message) {

        Alert alert = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Видалити " + message + "?",
                ButtonType.YES,
                ButtonType.NO
        );

        return alert.showAndWait()
                .filter(button -> button == ButtonType.YES)
                .isPresent();
    }

    private static <T> T selected(TableView<T> table) {

        T value =
                table.getSelectionModel().getSelectedItem();

        if (value == null) {
            throw new IllegalArgumentException(
                    "Спочатку виберіть рядок таблиці"
            );
        }

        return value;
    }

    private static void runUi(Runnable action) {

        try {
            action.run();

        } catch (Exception ex) {

            Alert alert = new Alert(
                    Alert.AlertType.WARNING,
                    ex.getMessage(),
                    ButtonType.OK
            );

            alert.showAndWait();
        }
    }

    private static GridPane form(Object... fields) {

        GridPane grid = new GridPane();

        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(15));

        for (int i = 0; i < fields.length; i += 2) {

            grid.add(
                    new Label((String) fields[i]),
                    0,
                    i / 2
            );

            grid.add(
                    (javafx.scene.Node) fields[i + 1],
                    1,
                    i / 2
            );
        }

        return grid;
    }

    private static VBox layout(
            TableView<?> table,
            GridPane form,
            HBox actions) {

        table.setPrefHeight(320);
        table.setMinHeight(180);
        table.setMaxHeight(420);

        VBox content =
                new VBox(12, table, form, actions);

        content.setPadding(new Insets(15));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);

        scroll.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.AS_NEEDED
        );

        scroll.setVbarPolicy(
                ScrollPane.ScrollBarPolicy.AS_NEEDED
        );

        VBox container = new VBox(scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        return container;
    }

    private static HBox buttons(Button... buttons) {

        HBox box = new HBox(10, buttons);
        box.setPadding(new Insets(5));

        return box;
    }

    private static Button button(
            String title,
            Runnable action) {

        Button button = new Button(title);

        button.setOnAction(event -> runUi(action));

        return button;
    }

    // ================= ФОНОВИЙ CSV-ІМПОРТ =================

    private VBox createImportPanel(
            String title,
            String endpoint,
            TableView<?> table,
            Runnable refresh) {

        Button importButton = new Button("Імпорт CSV");

        ProgressBar progressBar = new ProgressBar(0);
        progressBar.setPrefWidth(250);

        Label progressLabel =
                new Label("Імпорт ще не запускався");

        progressLabel.setWrapText(true);

        HBox progressRow = new HBox(
                12,
                progressBar,
                progressLabel
        );

        progressRow.setPadding(new Insets(5, 0, 0, 0));

        VBox panel = new VBox(
                8,
                importButton,
                progressRow
        );

        panel.setPadding(new Insets(5, 0, 5, 0));

        importButton.setOnAction(event -> runUi(() -> {

            FileChooser chooser = new FileChooser();

            chooser.setTitle(
                    "Виберіть CSV-файл: " + title
            );

            chooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter(
                            "CSV-файли (*.csv)",
                            "*.csv"
                    )
            );

            File file = chooser.showOpenDialog(
                    table.getScene().getWindow()
            );

            if (file == null) {
                return;
            }

            Task<Integer> task = new Task<>() {

                @Override
                protected Integer call() throws Exception {

                    updateProgress(0, 1);
                    updateMessage("Читання CSV-файлу...");

                    if (!file.isFile()) {
                        throw new IllegalArgumentException(
                                "CSV-файл не знайдено: "
                                        + file.getAbsolutePath()
                        );
                    }

                    byte[] csv =
                            Files.readAllBytes(file.toPath());

                    if (csv.length == 0) {
                        throw new IllegalArgumentException(
                                "CSV-файл порожній"
                        );
                    }

                    updateProgress(0.2, 1);
                    updateMessage(
                            "Передавання CSV на сервер..."
                    );

                    HttpRequest request =
                            HttpRequest.newBuilder()
                                    .uri(URI.create(
                                            API_URL + endpoint
                                    ))
                                    .header(
                                            "Content-Type",
                                            "text/csv; charset=UTF-8"
                                    )
                                    .POST(
                                            HttpRequest.BodyPublishers
                                                    .ofByteArray(csv)
                                    )
                                    .build();

                    updateProgress(-1, 1);
                    updateMessage(
                            "Сервер обробляє записи CSV..."
                    );

                    HttpResponse<String> response =
                            httpClient.send(
                                    request,
                                    HttpResponse.BodyHandlers
                                            .ofString(
                                                    StandardCharsets.UTF_8
                                            )
                            );

                    if (response.statusCode() != 200) {
                        throw new IllegalStateException(
                                "HTTP "
                                        + response.statusCode()
                                        + ": "
                                        + response.body()
                        );
                    }

                    JsonNode json =
                            mapper.readTree(response.body());

                    if (!"OK".equals(
                            json.path("status").asText()
                    )) {
                        throw new IllegalStateException(
                                json.path("message").asText(
                                        "Помилка імпорту"
                                )
                        );
                    }

                    int imported =
                            json.path("imported").asInt();

                    updateProgress(1, 1);

                    updateMessage(
                            "Імпорт завершено. Записів: "
                                    + imported
                    );

                    return imported;
                }
            };

            importButton.disableProperty().bind(
                    task.runningProperty()
            );

            progressBar.progressProperty().bind(
                    task.progressProperty()
            );

            progressLabel.textProperty().bind(
                    task.messageProperty()
            );

            task.setOnSucceeded(e -> {

                importButton.disableProperty().unbind();
                importButton.setDisable(false);

                status.setText(
                        "Імпорт " + title
                                + " завершено: "
                                + task.getValue()
                                + " записів"
                );

                refresh.run();

                Alert alert = new Alert(
                        Alert.AlertType.INFORMATION
                );

                alert.setTitle("Імпорт CSV");

                alert.setHeaderText(
                        "Імпорт успішно завершено"
                );

                alert.setContentText(
                        "Розділ: " + title
                                + "\nУспішно імпортовано записів: "
                                + task.getValue()
                );

                alert.showAndWait();
            });

            task.setOnFailed(e -> {

                importButton.disableProperty().unbind();
                importButton.setDisable(false);

                Throwable error = task.getException();

                String message =
                        error == null
                                ? "Невідома помилка"
                                : error.getMessage();

                status.setText(
                        "Помилка імпорту: " + message
                );

                progressLabel.textProperty().unbind();
                progressLabel.setText(
                        "Помилка: " + message
                );

                Alert alert = new Alert(
                        Alert.AlertType.ERROR
                );

                alert.setTitle("Помилка CSV");
                alert.setHeaderText(
                        "Імпорт не виконано"
                );

                alert.setContentText(message);
                alert.setResizable(true);
                alert.getDialogPane().setMinWidth(450);

                alert.showAndWait();
            });

            Thread thread = new Thread(
                    task,
                    "csv-import-" + endpoint.replace("/", "-")
            );

            thread.setDaemon(true);
            thread.start();
        }));

        return panel;
    }

    // ================= КЛІЄНТИ =================

    private Tab clientsTab() {

        TableView<Client> table = new TableView<>();

        table.getColumns().addAll(
                column("ID", Client::getId),
                column("ПІБ", Client::getFullName),
                column("Телефон", Client::getPhone),
                column("Email", Client::getEmail),
                column("Адреса", Client::getAddress),
                column(
                        "Реєстрація",
                        Client::getRegistrationDate
                )
        );

        TextField name = field("ПІБ");
        TextField phone = field("Телефон");
        TextField email = field("Email");
        TextField address = field("Адреса");

        DatePicker date =
                new DatePicker(LocalDate.now());

        Runnable refresh = () -> async(
                () -> api.get(
                        "/clients",
                        Client[].class
                ),
                result -> table.setItems(
                        FXCollections.observableArrayList(
                                Arrays.asList(result)
                        )
                )
        );

        table.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, old, client) -> {

                    if (client != null) {
                        name.setText(client.getFullName());
                        phone.setText(client.getPhone());
                        email.setText(client.getEmail());
                        address.setText(client.getAddress());
                        date.setValue(
                                client.getRegistrationDate()
                        );
                    }
                });

        Function<Long, Client> make = id -> new Client(
                id,
                required(name.getText(), "ПІБ"),
                required(phone.getText(), "Телефон"),
                email.getText(),
                address.getText(),
                date.getValue()
        );

        Button add = button("Додати", () -> {

            Client client = make.apply(null);

            async(
                    () -> api.post(
                            "/clients?action=add",
                            client,
                            Object.class
                    ),
                    result -> refresh.run()
            );
        });

        Button edit = button("Редагувати", () -> {

            Client client = make.apply(
                    selected(table).getId()
            );

            async(
                    () -> api.post(
                            "/clients?action=update",
                            client,
                            Object.class
                    ),
                    result -> refresh.run()
            );
        });

        Button delete = button("Видалити", () -> {

            Client client = selected(table);

            if (confirm(
                    "клієнта " + client.getId()
            )) {

                async(
                        () -> api.post(
                                "/clients?action=delete&id="
                                        + client.getId(),
                                null,
                                Object.class
                        ),
                        result -> refresh.run()
                );
            }
        });

        VBox content = layout(
                table,
                form(
                        "ПІБ", name,
                        "Телефон", phone,
                        "Email", email,
                        "Адреса", address,
                        "Дата реєстрації", date
                ),
                buttons(
                        add,
                        edit,
                        delete,
                        button("Оновити", refresh)
                )
        );

        addImportPanel(
                content,
                createImportPanel(
                        "Клієнти",
                        "/import/clients",
                        table,
                        refresh
                )
        );

        Tab tab = new Tab("Клієнти", content);
        tab.setUserData(refresh);

        return tab;
    }

    // ================= КУР'ЄРИ =================

    private Tab couriersTab() {

        TableView<Courier> table = new TableView<>();

        table.getColumns().addAll(
                column("ID", Courier::getId),
                column("ПІБ", Courier::getFullName),
                column("Телефон", Courier::getPhone),
                column(
                        "Транспорт",
                        Courier::getTransportType
                ),
                column(
                        "Доступний",
                        Courier::isAvailable
                ),
                column(
                        "Рейтинг",
                        Courier::getRating
                )
        );

        TextField name = field("ПІБ");
        TextField phone = field("Телефон");
        TextField transport =
                field("Тип транспорту");

        TextField rating =
                field("Рейтинг від 0 до 5");

        CheckBox available = new CheckBox(
                "Кур'єр доступний"
        );

        available.setSelected(true);

        Runnable refresh = () -> async(
                () -> api.get(
                        "/couriers",
                        Courier[].class
                ),
                result -> table.setItems(
                        FXCollections.observableArrayList(
                                Arrays.asList(result)
                        )
                )
        );

        table.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, old, courier) -> {

                    if (courier != null) {
                        name.setText(courier.getFullName());
                        phone.setText(courier.getPhone());

                        transport.setText(
                                courier.getTransportType()
                        );

                        rating.setText(
                                string(courier.getRating())
                        );

                        available.setSelected(
                                courier.isAvailable()
                        );
                    }
                });

        Function<Long, Courier> make =
                id -> new Courier(
                        id,
                        required(
                                name.getText(),
                                "ПІБ"
                        ),
                        required(
                                phone.getText(),
                                "Телефон"
                        ),
                        transport.getText(),
                        available.isSelected(),
                        optionalNumber(
                                rating.getText(),
                                "Рейтинг"
                        )
                );

        Button add = button("Додати", () -> {

            Courier courier = make.apply(null);

            async(
                    () -> api.post(
                            "/couriers?action=add",
                            courier,
                            Object.class
                    ),
                    result -> refresh.run()
            );
        });

        Button edit = button("Редагувати", () -> {

            Courier courier = make.apply(
                    selected(table).getId()
            );

            async(
                    () -> api.post(
                            "/couriers?action=update",
                            courier,
                            Object.class
                    ),
                    result -> refresh.run()
            );
        });

        Button delete = button("Видалити", () -> {

            Courier courier = selected(table);

            if (confirm(
                    "кур'єра " + courier.getId()
            )) {

                async(
                        () -> api.post(
                                "/couriers?action=delete&id="
                                        + courier.getId(),
                                null,
                                Object.class
                        ),
                        result -> refresh.run()
                );
            }
        });

        VBox content = layout(
                table,
                form(
                        "ПІБ", name,
                        "Телефон", phone,
                        "Транспорт", transport,
                        "Рейтинг", rating,
                        "Доступність", available
                ),
                buttons(
                        add,
                        edit,
                        delete,
                        button("Оновити", refresh)
                )
        );

        addImportPanel(
                content,
                createImportPanel(
                        "Кур'єри",
                        "/import/couriers",
                        table,
                        refresh
                )
        );

        Tab tab = new Tab("Кур'єри", content);
        tab.setUserData(refresh);

        return tab;
    }

    // ================= ВІДПРАВЛЕННЯ =================

    private Tab shipmentsTab() {

        TableView<Shipment> table =
                new TableView<>();

        table.getColumns().addAll(
                column("ID", Shipment::getId),
                column(
                        "ID клієнта",
                        Shipment::getClientId
                ),
                column(
                        "Опис",
                        Shipment::getDescription
                ),
                column(
                        "Вага, кг",
                        Shipment::getWeight
                ),
                column(
                        "Вартість",
                        Shipment::getDeclaredValue
                ),
                column(
                        "Крихке",
                        Shipment::isFragile
                )
        );

        TextField clientId =
                field("ID клієнта");

        TextField description =
                field("Опис вантажу");

        TextField weight =
                field("Вага, кг");

        TextField value =
                field("Оголошена вартість");

        CheckBox fragile = new CheckBox(
                "Крихкий вантаж"
        );

        Runnable refresh = () -> async(
                () -> api.get(
                        "/shipments",
                        Shipment[].class
                ),
                result -> table.setItems(
                        FXCollections.observableArrayList(
                                Arrays.asList(result)
                        )
                )
        );

        table.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, old, shipment) -> {

                    if (shipment != null) {

                        clientId.setText(
                                string(shipment.getClientId())
                        );

                        description.setText(
                                shipment.getDescription()
                        );

                        weight.setText(
                                string(shipment.getWeight())
                        );

                        value.setText(
                                string(shipment.getDeclaredValue())
                        );

                        fragile.setSelected(
                                shipment.isFragile()
                        );
                    }
                });

        Function<Long, Shipment> make =
                id -> new Shipment(
                        id,
                        positive(
                                clientId.getText(),
                                "ID клієнта"
                        ),
                        required(
                                description.getText(),
                                "Опис вантажу"
                        ),
                        number(
                                weight.getText(),
                                "Вага"
                        ),
                        optionalNumber(
                                value.getText(),
                                "Вартість"
                        ),
                        fragile.isSelected()
                );

        Button add = button("Додати", () -> {

            Shipment shipment = make.apply(null);

            async(
                    () -> api.post(
                            "/shipments?action=add",
                            shipment,
                            Object.class
                    ),
                    result -> refresh.run()
            );
        });

        Button edit = button("Редагувати", () -> {

            Shipment shipment = make.apply(
                    selected(table).getId()
            );

            async(
                    () -> api.post(
                            "/shipments?action=update",
                            shipment,
                            Object.class
                    ),
                    result -> refresh.run()
            );
        });

        Button delete = button("Видалити", () -> {

            Shipment shipment = selected(table);

            if (confirm(
                    "відправлення "
                            + shipment.getId()
            )) {

                async(
                        () -> api.post(
                                "/shipments?action=delete&id="
                                        + shipment.getId(),
                                null,
                                Object.class
                        ),
                        result -> refresh.run()
                );
            }
        });

        VBox content = layout(
                table,
                form(
                        "ID клієнта", clientId,
                        "Опис", description,
                        "Вага, кг", weight,
                        "Вартість", value,
                        "Крихкість", fragile
                ),
                buttons(
                        add,
                        edit,
                        delete,
                        button("Оновити", refresh)
                )
        );

        addImportPanel(
                content,
                createImportPanel(
                        "Відправлення",
                        "/import/shipments",
                        table,
                        refresh
                )
        );

        Tab tab = new Tab("Відправлення", content);
        tab.setUserData(refresh);

        return tab;
    }

    // ================= ДОДАВАННЯ ПАНЕЛІ =================

    private void addImportPanel(
            VBox content,
            VBox importPanel) {

        ScrollPane scroll =
                (ScrollPane) content.getChildren().get(0);

        VBox inner =
                (VBox) scroll.getContent();

        inner.getChildren().add(importPanel);
    }

    // ================= ЗАМОВЛЕННЯ =================

    private Tab ordersTab() {

        TableView<DeliveryOrder> table =
                new TableView<>();

        table.getColumns().addAll(
                column(
                        "ID",
                        DeliveryOrder::getId
                ),
                column(
                        "Відправлення",
                        DeliveryOrder::getShipmentId
                ),
                column(
                        "Кур'єр",
                        DeliveryOrder::getCourierId
                ),
                column(
                        "Звідки",
                        DeliveryOrder::getOriginAddress
                ),
                column(
                        "Куди",
                        DeliveryOrder::getDestinationAddress
                ),
                column(
                        "Створено",
                        DeliveryOrder::getCreatedAt
                ),
                column(
                        "Призначено",
                        DeliveryOrder::getAssignedAt
                ),
                column(
                        "Доставлено",
                        DeliveryOrder::getDeliveredAt
                ),
                column(
                        "Стан",
                        DeliveryOrder::getStatus
                )
        );

        TextField shipmentId =
                field("ID відправлення");

        TextField courierId =
                field("ID кур'єра");

        TextField origin =
                field("Адреса відправлення");

        TextField destination =
                field("Адреса доставки");

        Label risk = new Label(
                "Інтегральний показник: —"
        );

        risk.setWrapText(true);

        risk.setStyle(
                "-fx-font-size: 15px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 10px;"
        );

        Runnable refresh = () -> async(
                () -> api.get(
                        "/orders",
                        DeliveryOrder[].class
                ),
                result -> table.setItems(
                        FXCollections.observableArrayList(
                                Arrays.asList(result)
                        )
                )
        );

        table.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, old, order) -> {

                    if (order != null) {

                        shipmentId.setText(
                                string(order.getShipmentId())
                        );

                        courierId.setText(
                                string(order.getCourierId())
                        );

                        origin.setText(
                                order.getOriginAddress()
                        );

                        destination.setText(
                                order.getDestinationAddress()
                        );

                        risk.setText(
                                "Інтегральний показник: —"
                        );
                    }
                });

        Function<Long, DeliveryOrder> make =
                id -> new DeliveryOrder(
                        id,
                        positive(
                                shipmentId.getText(),
                                "ID відправлення"
                        ),
                        optionalId(
                                courierId.getText()
                        ),
                        required(
                                origin.getText(),
                                "Адреса відправлення"
                        ),
                        required(
                                destination.getText(),
                                "Адреса доставки"
                        ),
                        null,
                        null,
                        null,
                        null
                );

        Button add = button("Створити", () -> {

            DeliveryOrder order =
                    make.apply(null);

            async(
                    () -> api.post(
                            "/orders?action=add",
                            order,
                            Object.class
                    ),
                    result -> refresh.run()
            );
        });

        Button edit = button("Редагувати", () -> {

            DeliveryOrder order = make.apply(
                    selected(table).getId()
            );

            async(
                    () -> api.post(
                            "/orders?action=update",
                            order,
                            Object.class
                    ),
                    result -> refresh.run()
            );
        });

        Button delete = button("Видалити", () -> {

            DeliveryOrder order = selected(table);

            if (confirm(
                    "замовлення " + order.getId()
            )) {

                async(
                        () -> api.post(
                                "/orders?action=delete&id="
                                        + order.getId(),
                                null,
                                Object.class
                        ),
                        result -> refresh.run()
                );
            }
        });

        Button assign = button(
                "Призначити кур'єра",
                () -> {

                    long id =
                            selected(table).getId();

                    long courier = positive(
                            courierId.getText(),
                            "ID кур'єра"
                    );

                    async(
                            () -> api.post(
                                    "/orders?action=assign&id="
                                            + id
                                            + "&courierId="
                                            + courier,
                                    null,
                                    Object.class
                            ),
                            result -> refresh.run()
                    );
                }
        );

        Button transit = button(
                "У дорозі",
                () -> changeStatus(
                        table,
                        "IN_TRANSIT",
                        refresh
                )
        );

        Button delivered = button(
                "Доставлено",
                () -> changeStatus(
                        table,
                        "DELIVERED",
                        refresh
                )
        );

        Button assess = button(
                "Оцінити ризик",
                () -> {

                    long id =
                            selected(table).getId();

                    async(
                            () -> api.get(
                                    "/orders?action=assess&id="
                                            + id,
                                    JsonNode.class
                            ),
                            result -> {

                                String index =
                                        result.path("index")
                                                .asText("");

                                if (index.isEmpty()) {
                                    index = result
                                            .path("integralIndex")
                                            .asText("");
                                }

                                String displayedValue =
                                        index.isEmpty()
                                                ? result.toPrettyString()
                                                : index;

                                risk.setText(
                                        "Інтегральний показник: "
                                                + displayedValue
                                );

                                Alert alert = new Alert(
                                        Alert.AlertType.INFORMATION
                                );

                                alert.setTitle(
                                        "Оцінювання ризику доставки"
                                );

                                alert.setHeaderText(
                                        "Результат для замовлення №"
                                                + id
                                );

                                alert.setContentText(
                                        "Інтегральний показник:\n\n"
                                                + displayedValue
                                );

                                alert.getDialogPane()
                                        .setMinWidth(450);

                                alert.setResizable(true);
                                alert.showAndWait();
                            }
                    );
                }
        );

        VBox content = layout(
                table,
                form(
                        "ID відправлення", shipmentId,
                        "ID кур'єра", courierId,
                        "Звідки", origin,
                        "Куди", destination
                ),
                buttons(
                        add,
                        edit,
                        delete,
                        button("Оновити", refresh)
                )
        );

        ScrollPane scroll =
                (ScrollPane) content.getChildren().get(0);

        VBox inner =
                (VBox) scroll.getContent();

        inner.getChildren().addAll(
                buttons(
                        assign,
                        transit,
                        delivered,
                        assess
                ),
                risk
        );

        Tab tab =
                new Tab("Замовлення", content);

        tab.setUserData(refresh);

        return tab;
    }

    // ================= ЗМІНА СТАТУСУ =================

    private void changeStatus(
            TableView<DeliveryOrder> table,
            String state,
            Runnable refresh) {

        long id = selected(table).getId();

        async(
                () -> api.post(
                        "/orders?action=changeState&id="
                                + id
                                + "&status="
                                + state,
                        null,
                        Object.class
                ),
                result -> refresh.run()
        );
    }

    @Override
    public void stop() {
        executor.shutdownNow();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
