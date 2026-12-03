package com.dbu.maintenance.presentation;

import com.dbu.maintenance.presentation.shared.ApiClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.scene.chart.*;
import javafx.collections.FXCollections;

import java.util.Iterator;

public class AdminDashboardWindow {

    private final Stage stage;
    private final ApiClient api;
    private final String fullName;
    private final Button logoutButton;
    private final Runnable manageTechniciansAction;

    private final ObjectMapper mapper = new ObjectMapper();

    private final BorderPane workspace = new BorderPane();
    private final Label status = new Label("Ready");

    public AdminDashboardWindow(
            Stage stage,
            ApiClient api,
            String fullName,
            Button logoutButton,
            Runnable manageTechniciansAction
    ) {
        this.stage = stage;
        this.api = api;
        this.fullName = fullName;
        this.logoutButton = logoutButton;
        this.manageTechniciansAction = manageTechniciansAction;
    }

    public void show() {
        stage.setTitle("Administrator Dashboard | Campus Maintenance");

        Label heading = new Label("Administrator Dashboard");
        heading.setStyle(
                "-fx-font-size: 27px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #0f172a;"
        );

        Label subtitle = new Label(
                "Campus Maintenance Request and Work Order Management"
        );

        Label welcome = new Label("Welcome, " + fullName);
        welcome.setStyle(
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #334155;"
        );

        HBox welcomeRow = new HBox(15, welcome, logoutButton);
        welcomeRow.setAlignment(Pos.CENTER_LEFT);

        VBox header = new VBox(10, heading, subtitle, welcomeRow);
        header.setPadding(new Insets(20));
        header.setStyle("-fx-background-color: white;");

        Button overview = nav("Dashboard overview");
        Button users = nav("User management");
        Button requests = nav("Maintenance requests");
        Button workOrders = nav("Work order management");
        Button overdueWorkOrders = nav("Overdue work orders");
        Button technicians = nav("Technician management");
        Button buildings = nav("Building management");
        Button categories = nav("Category management");
        Button reports = nav("Reports and analytics");
        Button audit = nav("Audit logs");
        Button settings = nav("System settings");
        Button notifications = nav("Notifications");

        overview.setOnAction(e -> showOverview());
      users.setOnAction(e -> showUserManagement());
       requests.setOnAction(e -> showMaintenanceRequests());
       workOrders.setOnAction(e -> showWorkOrderManagement());
       overdueWorkOrders.setOnAction(e -> showOverdueWorkOrders());
        technicians.setOnAction(e -> manageTechniciansAction.run());
       buildings.setOnAction(e -> showBuildingManagement());
        categories.setOnAction(e -> showCategoryManagement());
       reports.setOnAction(e -> showReportsAndAnalytics());
        audit.setOnAction(e -> loadTable(
                "Audit Logs",
                "/api/admin/audit-logs"
        ));
        settings.setOnAction(e -> loadTable(
                "System Settings",
                "/api/admin/settings"
        ));
        notifications.setOnAction(e -> showNotifications());

        VBox navigation = new VBox(
                10,
                sectionLabel("ADMINISTRATION"),
                overview,
                users,
                requests,
                workOrders,
                overdueWorkOrders,
                technicians,
                buildings,
                categories,
                reports,
                audit,
                settings,
                notifications
        );

        navigation.setPadding(new Insets(18));
        navigation.setPrefWidth(245);
        navigation.setStyle(
                "-fx-background-color: #f1f5f9;" +
                "-fx-background-radius: 10;"
        );

        Label welcomeMessage = new Label(
                "Select an administration section from the left menu."
        );
        welcomeMessage.setStyle(
                "-fx-font-size: 17px;" +
                "-fx-text-fill: #64748b;"
        );

        workspace.setCenter(welcomeMessage);
        workspace.setPadding(new Insets(20));
        workspace.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 10;"
        );

        workspace.setMinWidth(0);
navigation.setMinWidth(245);
navigation.setPrefWidth(245);

HBox content = new HBox(18, navigation, workspace);
content.setMinWidth(0);

HBox.setHgrow(workspace, Priority.ALWAYS);

        VBox footer = new VBox(status);
        footer.setPadding(new Insets(8));

        VBox page = new VBox(15, header, content, footer);
        page.setPadding(new Insets(14));
        VBox.setVgrow(content, Priority.ALWAYS);

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setPannable(true);

        stage.setMinWidth(1000);
        stage.setMinHeight(650);
        stage.setScene(new Scene(scroll, 1250, 820));
        stage.show();

        showOverview();
    }

    private Button nav(String text) {
        Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setStyle(
                "-fx-background-color: white;" +
                "-fx-text-fill: #1e293b;" +
                "-fx-padding: 11 13;" +
                "-fx-background-radius: 7;" +
                "-fx-font-size: 13px;"
        );
        return button;
    }

    private Label sectionLabel(String text) {
        Label label = new Label(text);
        label.setStyle(
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #64748b;" +
                "-fx-padding: 0 0 8 0;"
        );
        return label;
    }


private void showOverview() {
    Label heading = pageTitle("Administration Overview");

    Label subtitle = new Label(
            "Campus maintenance operations at a glance"
    );
    subtitle.setStyle("-fx-text-fill: #64748b;");

    Label totalValue = new Label("...");
    Label pendingValue = new Label("...");
    Label completedValue = new Label("...");
    Label overdueValue = new Label("...");

    HBox metrics = new HBox(
            14,
            metricCard("TOTAL REQUESTS", totalValue, "#2563eb"),
            metricCard("PENDING", pendingValue, "#d97706"),
            metricCard("COMPLETED", completedValue, "#16a34a"),
            metricCard("OVERDUE WORK ORDERS", overdueValue, "#dc2626")
    );

    metrics.setAlignment(Pos.CENTER);
    for (javafx.scene.Node node : metrics.getChildren()) {
        HBox.setHgrow(node, Priority.ALWAYS);
    }

    PieChart statusChart = new PieChart();
    statusChart.setTitle("Requests by Status");
    statusChart.setLegendVisible(true);
    statusChart.setLabelsVisible(true);
    statusChart.setPrefHeight(300);

    CategoryAxis categoryAxis = new CategoryAxis();
    NumberAxis categoryValues = new NumberAxis();

    BarChart<String, Number> categoryChart =
            new BarChart<>(categoryAxis, categoryValues);

    categoryChart.setTitle("Requests by Category");
    categoryChart.setLegendVisible(false);
    categoryChart.setAnimated(false);
    categoryChart.setPrefHeight(300);

    HBox charts = new HBox(14, statusChart, categoryChart);
    HBox.setHgrow(statusChart, Priority.ALWAYS);
    HBox.setHgrow(categoryChart, Priority.ALWAYS);

    Label recentHeading = pageTitle("Recent Maintenance Requests");

    TableView<JsonNode> recentTable = new TableView<>();
    recentTable.setColumnResizePolicy(
            TableView.CONSTRAINED_RESIZE_POLICY
    );
    recentTable.setPrefHeight(270);

    addRecentColumn(recentTable, "Request Number",
            "requestNumber", "id");
    addRecentColumn(recentTable, "Title", "title");
    addRecentColumn(recentTable, "Category", "category");
    addRecentColumn(recentTable, "Requester", "requester");
    addRecentColumn(recentTable, "Status", "status");
    addRecentColumn(recentTable, "Priority", "priority");

    VBox content = new VBox(
            18,
            heading,
            subtitle,
            metrics,
            charts,
            recentHeading,
            recentTable
    );

    content.setPadding(new Insets(5));

    workspace.setTop(null);
    workspace.setCenter(content);

    load("/api/reports/summary", result -> {
        JsonNode total = findField(
                result, "total", "totalRequests", "totalWorkOrders"
        );

        JsonNode statuses = findField(
                result, "byStatus", "statusCounts"
        );

        JsonNode categories = findField(
                result, "byCategory", "categoryCounts"
        );

        totalValue.setText(total == null ? "0" : total.asText());

        long pending = countStatus(statuses, "PENDING");
        long completed = countStatus(statuses, "COMPLETED");

        pendingValue.setText(String.valueOf(pending));
        completedValue.setText(String.valueOf(completed));

        statusChart.getData().clear();

        if (statuses != null && statuses.isObject()) {
            Iterator<String> names = statuses.fieldNames();

            while (names.hasNext()) {
                String name = names.next();
                JsonNode count = statuses.get(name);

                statusChart.getData().add(
                        new PieChart.Data(
                                readable(name) + " (" + count.asText() + ")",
                                count.asDouble()
                        )
                );
            }
        }

        categoryChart.getData().clear();

        if (categories != null && categories.isObject()) {
            XYChart.Series<String, Number> series =
                    new XYChart.Series<>();

            Iterator<String> names = categories.fieldNames();

            while (names.hasNext()) {
                String name = names.next();
                JsonNode count = categories.get(name);

                series.getData().add(
                        new XYChart.Data<>(
                                name,
                                count.asDouble()
                        )
                );
            }

            categoryChart.getData().add(series);
        }
    });

    load("/api/work-orders/overdue", result -> {
        JsonNode rows = extractRows(result);
        overdueValue.setText(String.valueOf(rows.size()));
    });

    load("/api/requests", result -> {
        JsonNode rows = extractRows(result);
        recentTable.getItems().clear();

        int limit = Math.min(rows.size(), 10);

        for (int i = 0; i < limit; i++) {
            recentTable.getItems().add(rows.get(i));
        }
    });

    status.setText("Loading administration overview...");
}

private VBox metricCard(
        String title,
        Label value,
        String accent
) {
    Label name = new Label(title);
    name.setStyle(
            "-fx-font-size: 11px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #64748b;"
    );

    value.setStyle(
            "-fx-font-size: 27px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: " + accent + ";"
    );

    VBox card = new VBox(12, name, value);
    card.setPadding(new Insets(18));
    card.setMinWidth(130);
    card.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: #e2e8f0;" +
            "-fx-border-radius: 10;"
    );

    return card;
}

private JsonNode findField(JsonNode object, String... names) {
    if (object == null || !object.isObject()) {
        return null;
    }

    for (String name : names) {
        Iterator<String> fields = object.fieldNames();

        while (fields.hasNext()) {
            String field = fields.next();

            if (field.equalsIgnoreCase(name)) {
                return object.get(field);
            }
        }
    }

    return null;
}

private long countStatus(JsonNode statuses, String wanted) {
    if (statuses == null || !statuses.isObject()) {
        return 0;
    }

    JsonNode value = findField(statuses, wanted);
    return value == null ? 0 : value.asLong();
}

private JsonNode extractRows(JsonNode result) {
    if (result == null) {
        return mapper.createArrayNode();
    }

    if (result.isArray()) {
        return result;
    }

    if (result.isObject()) {
        JsonNode rows = findField(
                result, "content", "items", "requests",
                "workOrders", "data"
        );

        if (rows != null && rows.isArray()) {
            return rows;
        }
    }

    return mapper.createArrayNode();
}



private void addRecentColumn(
        TableView<JsonNode> table,
        String title,
        String... fieldNames
) {
    TableColumn<JsonNode, String> column =
            new TableColumn<>(title);

    column.setCellValueFactory(data -> {
        JsonNode row = data.getValue();
        JsonNode value = findField(row, fieldNames);

        if (value == null || value.isNull()) {
            return new javafx.beans.property.SimpleStringProperty("");
        }

        if (value.isObject()) {
            JsonNode name = findField(
                    value, "fullName", "name", "username"
            );

            return new javafx.beans.property.SimpleStringProperty(
                    name == null ? value.toString() : name.asText()
            );
        }

        return new javafx.beans.property.SimpleStringProperty(
                value.asText()
        );
    });

    // Preserve readable column widths.
    column.setMinWidth(120);
    column.setPrefWidth(switch (title) {
        case "Description", "Instructions", "Emergency Reason" -> 260;
        case "Request Number", "Technician", "Requester" -> 170;
        case "Building", "Category", "Due Date",
             "Created Date", "Updated Date" -> 160;
        case "Title" -> 220;
        default -> 130;
    });

    // Restore hover tooltips showing the complete cell text.
    column.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);

            if (empty || item == null || item.isBlank()) {
                setText(null);
                setTooltip(null);
            } else {
                setText(item);

                javafx.scene.control.Tooltip tooltip =
                        new javafx.scene.control.Tooltip(item);

                tooltip.setWrapText(true);
                tooltip.setMaxWidth(400);

                setTooltip(tooltip);
            }
        }
    });

    column.setStyle("-fx-alignment: CENTER-LEFT;");
    table.getColumns().add(column);
}


private void showMaintenanceRequests() {

    Label heading = pageTitle("Maintenance Request Management");
    Label subtitle = new Label(
            "Review requests, assign technicians, and verify completed work."
    );

    // Request list
    TableView<JsonNode> table = new TableView<>();
    table.setColumnResizePolicy(
            TableView.CONSTRAINED_RESIZE_POLICY
    );
    table.setPrefHeight(250);
    table.setPlaceholder(
            new Label("No maintenance requests found.")
    );

    addRecentColumn(table, "ID", "id");
    addRecentColumn(table, "Request Number", "requestNumber");
    addRecentColumn(table, "Title", "title");
    addRecentColumn(table, "Category", "category");
    addRecentColumn(table, "Requester", "requester");
    addRecentColumn(table, "Priority", "priority");
    addRecentColumn(table, "Status", "status");

    Button refreshButton = new Button("Refresh Requests");

    // Request details
    Label detailsHeading = pageTitle("Selected Request Details");

    TextField idField = new TextField();
    idField.setEditable(false);

    TextField numberField = new TextField();
    numberField.setEditable(false);

    TextField titleField = new TextField();
    titleField.setEditable(false);

    TextField categoryField = new TextField();
    categoryField.setEditable(false);

    TextField buildingField = new TextField();
    buildingField.setEditable(false);

    TextField roomField = new TextField();
    roomField.setEditable(false);

    TextField requesterField = new TextField();
    requesterField.setEditable(false);

    TextField priorityField = new TextField();
    priorityField.setEditable(false);

    TextField statusField = new TextField();
    statusField.setEditable(false);

    TextArea descriptionArea = new TextArea();
    descriptionArea.setEditable(false);
    descriptionArea.setWrapText(true);
    descriptionArea.setPrefRowCount(3);

    GridPane details = new GridPane();
    details.setHgap(10);
    details.setVgap(9);

    details.add(new Label("Request ID:"), 0, 0);
    details.add(idField, 1, 0);
    details.add(new Label("Request Number:"), 2, 0);
    details.add(numberField, 3, 0);

    details.add(new Label("Title:"), 0, 1);
    details.add(titleField, 1, 1);
    details.add(new Label("Category:"), 2, 1);
    details.add(categoryField, 3, 1);

    details.add(new Label("Building:"), 0, 2);
    details.add(buildingField, 1, 2);
    details.add(new Label("Room:"), 2, 2);
    details.add(roomField, 3, 2);

    details.add(new Label("Requester:"), 0, 3);
    details.add(requesterField, 1, 3);
    details.add(new Label("Priority:"), 2, 3);
    details.add(priorityField, 3, 3);

    details.add(new Label("Status:"), 0, 4);
    details.add(statusField, 1, 4);

    details.add(new Label("Description:"), 0, 5);
    details.add(descriptionArea, 1, 5, 3, 1);

    ColumnConstraints labelColumn = new ColumnConstraints();
    labelColumn.setMinWidth(105);

    ColumnConstraints inputColumn = new ColumnConstraints();
    inputColumn.setHgrow(Priority.ALWAYS);

    details.getColumnConstraints().addAll(
            labelColumn,
            inputColumn,
            labelColumn,
            inputColumn
    );

    // Review and assignment controls
    Label actionsHeading = pageTitle("Request Actions");

    TextArea reasonField = new TextArea();
    reasonField.setPromptText(
            "Enter a reason for rejection or returning completed work."
    );
    reasonField.setWrapText(true);
    reasonField.setPrefRowCount(2);

    ComboBox<JsonNode> technicianChoice = new ComboBox<>();
    technicianChoice.setMaxWidth(Double.MAX_VALUE);

    technicianChoice.setConverter(
            new javafx.util.StringConverter<JsonNode>() {
                @Override
                public String toString(JsonNode technician) {
                    if (technician == null) {
                        return "";
                    }

                    return technician.path("fullName")
                            .asText(
                                    technician.path("username")
                                            .asText("Technician")
                            )
                            + " (ID: "
                            + technician.path("id").asText()
                            + ")";
                }

                @Override
                public JsonNode fromString(String value) {
                    return null;
                }
            }
    );

    TextArea instructionsField = new TextArea();
    instructionsField.setPromptText(
            "Instructions for the assigned technician."
    );
    instructionsField.setWrapText(true);
    instructionsField.setPrefRowCount(2);

    Button approveButton = new Button("Approve Request");
    Button rejectButton = new Button("Reject Request");
    Button assignButton = new Button("Assign Technician");
    Button verifyButton = new Button("Verify Completed Work");
    Button returnButton = new Button("Return for Repair");

    Label actionMessage = new Label(
            "Select a request to view its details and manage it."
    );
    actionMessage.setWrapText(true);

    HBox reviewButtons = new HBox(
            10, approveButton, rejectButton
    );

    HBox assignmentButtons = new HBox(
            10, assignButton
    );

    HBox verificationButtons = new HBox(
            10, verifyButton, returnButton
    );

    VBox actionForm = new VBox(
            9,
            actionsHeading,
            new Label("Review reason"),
            reasonField,
            reviewButtons,
            new Label("Select technician"),
            technicianChoice,
            new Label("Assignment instructions"),
            instructionsField,
            assignmentButtons,
            verificationButtons,
            actionMessage
    );

    actionForm.setPadding(new Insets(14));
    actionForm.setStyle(
            "-fx-background-color: #f8fafc;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #e2e8f0;" +
            "-fx-border-radius: 8;"
    );

    // Request history
    Label historyHeading = pageTitle("Request History");

    TableView<JsonNode> historyTable = new TableView<>();
    historyTable.setColumnResizePolicy(
            TableView.CONSTRAINED_RESIZE_POLICY
    );
    historyTable.setPrefHeight(170);
    historyTable.setPlaceholder(
            new Label("Select a request to view its history.")
    );

    addRecentColumn(historyTable, "Status", "status");
    addRecentColumn(historyTable, "Actor", "actor");
    addRecentColumn(historyTable, "Note", "note");
    addRecentColumn(historyTable, "Date", "createdAt");

    // Selected request ID
    final long[] selectedRequestId = {0};

    // Refresh request list
    Runnable refreshRequests = () -> {
        selectedRequestId[0] = 0;
        table.getItems().clear();
        historyTable.getItems().clear();

        actionMessage.setText("Loading maintenance requests...");
        status.setText("Loading maintenance requests...");

        api.get("/api/requests")
                .thenAccept(body -> {
                    try {
                        JsonNode response = mapper.readTree(body);
                        JsonNode rows = extractRows(response);

                        Platform.runLater(() -> {
                            table.getItems().clear();
                            rows.forEach(table.getItems()::add);

                            status.setText(
                                    rows.size()
                                    + " maintenance request(s) loaded."
                            );

                            actionMessage.setText(
                                    "Select a request to manage it."
                            );
                        });

                    } catch (Exception exception) {
                        Platform.runLater(() ->
                                alert(
                                        "Could not read requests: "
                                                + exception.getMessage()
                                )
                        );
                    }
                })
                .exceptionally(error -> {
                    showError(error);
                    return null;
                });
    };

    refreshButton.setOnAction(event -> refreshRequests.run());

    // Load technician list
    api.get("/api/technicians")
            .thenAccept(body -> {
                try {
                    JsonNode response = mapper.readTree(body);
                    JsonNode rows = extractRows(response);

                    Platform.runLater(() -> {
                        technicianChoice.getItems().clear();
                        rows.forEach(technicianChoice.getItems()::add);
                    });

                } catch (Exception exception) {
                    Platform.runLater(() ->
                            alert(
                                    "Could not read technicians: "
                                            + exception.getMessage()
                            )
                    );
                }
            })
            .exceptionally(error -> {
                showError(error);
                return null;
            });

    // Load selected request details and history
    table.getSelectionModel()
            .selectedItemProperty()
            .addListener((observable, oldRequest, selectedRequest) -> {

                if (selectedRequest == null) {
                    return;
                }

                long requestId = selectedRequest.path("id").asLong();

                if (requestId <= 0) {
                    alert("Invalid request ID.");
                    return;
                }

                selectedRequestId[0] = requestId;

                actionMessage.setText(
                        "Loading request #" + requestId + "..."
                );

                load(
                        "/api/requests/" + requestId,
                        request -> {
                            idField.setText(
                                    request.path("id").asText("")
                            );

                            numberField.setText(
                                    request.path("requestNumber").asText("")
                            );

                            titleField.setText(
                                    request.path("title").asText("")
                            );

                            categoryField.setText(
                                    request.path("category").asText("")
                            );

                            buildingField.setText(
                                    request.path("building").asText("")
                            );

                            roomField.setText(
                                    request.path("room").asText("")
                            );

                            requesterField.setText(
                                    display(request.get("requester"))
                            );

                            priorityField.setText(
                                    request.path("priority").asText("")
                            );

                            statusField.setText(
                                    request.path("status").asText("")
                            );

                            descriptionArea.setText(
                                    request.path("description").asText("")
                            );

                            actionMessage.setText(
                                    "Request details loaded. Current status: "
                                            + request.path("status").asText("")
                            );
                        }
                );

                load(
                        "/api/requests/" + requestId + "/history",
                        history -> {
                            historyTable.getItems().clear();

                            extractRows(history).forEach(
                                    historyTable.getItems()::add
                            );
                        }
                );
            });

    // Helper for review and verification actions
    java.util.function.BiConsumer<Boolean, String> sendDecision =
            (approve, endpoint) -> {

                long requestId = selectedRequestId[0];

                if (requestId <= 0) {
                    alert("Select a maintenance request first.");
                    return;
                }

                String reason = reasonField.getText().trim();

                if (!approve && reason.isBlank()) {
                    alert("Please enter a reason for this action.");
                    return;
                }

                try {
                    com.fasterxml.jackson.databind.node.ObjectNode payload =
                            mapper.createObjectNode();

                    payload.put("approve", approve);
                    payload.put("reason", reason);

                    String json = mapper.writeValueAsString(payload);

                    sendMaintenanceRequestAction(
                            requestId,
                            endpoint,
                            json,
                            refreshRequests
                    );

                } catch (Exception exception) {
                    alert("Could not prepare action: "
                            + exception.getMessage());
                }
            };

    approveButton.setOnAction(event ->
            sendDecision.accept(true, "/review")
    );

    rejectButton.setOnAction(event ->
            sendDecision.accept(false, "/review")
    );

    verifyButton.setOnAction(event ->
            sendDecision.accept(true, "/verify")
    );

    returnButton.setOnAction(event ->
            sendDecision.accept(false, "/verify")
    );

    // Assign selected technician
    assignButton.setOnAction(event -> {

        long requestId = selectedRequestId[0];

        if (requestId <= 0) {
            alert("Select a maintenance request first.");
            return;
        }

        JsonNode technician = technicianChoice.getValue();

        if (technician == null) {
            alert("Please select a technician.");
            return;
        }

        long technicianId = technician.path("id").asLong();

        if (technicianId <= 0) {
            alert("Invalid technician ID.");
            return;
        }

        try {
            com.fasterxml.jackson.databind.node.ObjectNode payload =
                    mapper.createObjectNode();

            payload.put("technicianId", technicianId);
            payload.put(
                    "instructions",
                    instructionsField.getText().trim()
            );

            String json = mapper.writeValueAsString(payload);

            sendMaintenanceRequestAction(
                    requestId,
                    "/assign",
                    json,
                    refreshRequests
            );

        } catch (Exception exception) {
            alert("Could not prepare assignment: "
                    + exception.getMessage());
        }
    });

    VBox content = new VBox(
            14,
            heading,
            subtitle,
            new HBox(10, refreshButton),
            table,
            detailsHeading,
            details,
            actionForm,
            historyHeading,
            historyTable
    );

    content.setPadding(new Insets(5));

    workspace.setTop(null);
    workspace.setCenter(content);

    refreshRequests.run();
}

private void sendMaintenanceRequestAction(
        long requestId,
        String action,
        String json,
        Runnable refreshRequests
) {
    status.setText("Submitting request action...");

    api.post(
            "/api/requests/" + requestId + action,
            json
    ).thenAccept(response -> Platform.runLater(() -> {

        status.setText("Request action completed successfully.");

        alert("The maintenance request was updated successfully.");

        refreshRequests.run();

    })).exceptionally(error -> {
        showError(error);
        return null;
    });
}


private void showUserManagement() {

    Label heading = pageTitle("User Management");
    Label subtitle = new Label(
            "View and manage student and staff accounts"
    );

    // Users table
    TableView<JsonNode> table = new TableView<>();
    table.setColumnResizePolicy(
            TableView.CONSTRAINED_RESIZE_POLICY
    );
    table.setPrefHeight(350);
table.setMinHeight(250);
    table.setPlaceholder(
            new Label("No student or staff accounts found.")
    );

    addRecentColumn(table, "ID", "id");
    addRecentColumn(table, "Username", "username");
    addRecentColumn(table, "Full Name", "fullName");
    addRecentColumn(table, "Email", "email");
    addRecentColumn(table, "Role", "role");
    addRecentColumn(table, "Active", "active");

    // Editing controls
    Label editHeading = pageTitle("Edit Selected User");
    TextField idField = new TextField();
idField.setPromptText("User ID");
idField.setEditable(false);
idField.setFocusTraversable(false);

    TextField fullNameField = new TextField();
    fullNameField.setPromptText("Enter full name");

    TextField emailField = new TextField();
    emailField.setPromptText("Enter email address");

    ComboBox<String> roleField = new ComboBox<>();
    roleField.getItems().addAll("STUDENT", "STAFF");
    roleField.setMaxWidth(Double.MAX_VALUE);

    ComboBox<String> activeField = new ComboBox<>();
activeField.getItems().addAll("Active", "Deactivated");
activeField.setValue("Active");
activeField.setMaxWidth(Double.MAX_VALUE);

    Label selectedUserLabel = new Label(
            "Select a user from the table to edit their details."
    );

   GridPane form = new GridPane();
form.setHgap(12);
form.setVgap(12);

form.add(new Label("User ID:"), 0, 0);
form.add(idField, 1, 0);

form.add(new Label("Full Name:"), 0, 1);
form.add(fullNameField, 1, 1);

form.add(new Label("Email:"), 0, 2);
form.add(emailField, 1, 2);

form.add(new Label("Role:"), 0, 3);
form.add(roleField, 1, 3);

form.add(new Label("Account Status:"), 0, 4);
form.add(activeField, 1, 4);

ColumnConstraints labelColumn = new ColumnConstraints();
labelColumn.setMinWidth(100);

ColumnConstraints inputColumn = new ColumnConstraints();
inputColumn.setHgrow(Priority.ALWAYS);

form.getColumnConstraints().addAll(
        labelColumn,
        inputColumn
);

    // Action buttons
    Button saveButton = new Button("Save Changes");
    Button refreshButton = new Button("Refresh Users");

    saveButton.setStyle(
            "-fx-background-color: #2563eb;" +
            "-fx-text-fill: white;" +
            "-fx-font-weight: bold;" +
            "-fx-padding: 10 18;"
    );

    refreshButton.setStyle(
            "-fx-padding: 10 18;"
    );

    saveButton.setDisable(true);

    HBox actions = new HBox(12, saveButton, refreshButton);
    actions.setAlignment(Pos.CENTER_LEFT);

    // Fill the editing form when a user is selected
    table.getSelectionModel()
            .selectedItemProperty()
            .addListener((observable, oldUser, selectedUser) -> {

                if (selectedUser == null) {
                    saveButton.setDisable(true);
                    return;
                }

                fullNameField.setText(
                        selectedUser.path("fullName").asText("")
                );
                idField.setText(
        selectedUser.path("id").asText("")
);

                emailField.setText(
                        selectedUser.path("email").asText("")
                );

                roleField.setValue(
                        selectedUser.path("role").asText("STUDENT")
                );

                activeField.setValue(
        selectedUser.path("active").asBoolean(true)
                ? "Active"
                : "Deactivated"
);

                selectedUserLabel.setText(
                        "Editing account: "
                                + selectedUser.path("username").asText()
                                + " (ID: "
                                + selectedUser.path("id").asText()
                                + ")"
                );

                saveButton.setDisable(false);
            });

    // Load users from the backend
    Runnable refreshUsers = () -> {
        saveButton.setDisable(true);
        table.getItems().clear();
        selectedUserLabel.setText("Loading user accounts...");

        status.setText("Loading student and staff accounts...");

        api.get("/api/admin/users")
                .thenAccept(body -> {
                    try {
                        JsonNode response = mapper.readTree(body);
                        JsonNode rows = extractRows(response);

                        Platform.runLater(() -> {
                            table.getItems().clear();

                            rows.forEach(table.getItems()::add);

                            table.getSelectionModel().clearSelection();

                            fullNameField.clear();
                            idField.clear();
                            emailField.clear();
                            roleField.setValue(null);
                           activeField.setValue("Active");

                            selectedUserLabel.setText(
                                    rows.size() + " account(s) loaded. "
                                    + "Select an account to edit."
                            );

                            status.setText(
                                    "Loaded " + rows.size()
                                    + " student/staff account(s)."
                            );
                        });

                    } catch (Exception exception) {
                        Platform.runLater(() ->
                                alert(
                                        "Could not read user information: "
                                                + exception.getMessage()
                                )
                        );
                    }
                })
                .exceptionally(error -> {
                    showError(error);
                    return null;
                });
    };

    // Save selected user
    saveButton.setOnAction(event -> {

        JsonNode selectedUser =
                table.getSelectionModel().getSelectedItem();

        if (selectedUser == null) {
            alert("Please select a user first.");
            return;
        }

        String name = fullNameField.getText().trim();
        String email = emailField.getText().trim();
        String role = roleField.getValue();

        if (name.isBlank() || email.isBlank() || role == null) {
            alert("Please complete the full name, email and role.");
            return;
        }

        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            alert("Please enter a valid email address.");
            return;
        }

        long userId = selectedUser.path("id").asLong();

        if (userId <= 0) {
            alert("Invalid user ID.");
            return;
        }

        com.fasterxml.jackson.databind.node.ObjectNode payload =
                mapper.createObjectNode();

        payload.put("fullName", name);
        payload.put("email", email);
        payload.put("role", role);
        payload.put(
        "active",
        "Active".equals(activeField.getValue())
);

        try {
            String json = mapper.writeValueAsString(payload);

            saveButton.setDisable(true);
            refreshButton.setDisable(true);

            status.setText("Saving user changes...");

            api.put("/api/admin/users/" + userId, json)
                    .thenAccept(response -> Platform.runLater(() -> {

                        status.setText(
                                "User account updated successfully."
                        );

                        alert("User account updated successfully.");

                        refreshUsers.run();

                        refreshButton.setDisable(false);
                    }))
                    .exceptionally(error -> {
                        Platform.runLater(() -> {
                            saveButton.setDisable(false);
                            refreshButton.setDisable(false);
                        });

                        showError(error);
                        return null;
                    });

        } catch (Exception exception) {
            saveButton.setDisable(false);
            refreshButton.setDisable(false);
            alert("Could not prepare user information: "
                    + exception.getMessage());
        }
    });

    refreshButton.setOnAction(event -> refreshUsers.run());

    VBox editor = new VBox(
            12,
            editHeading,
            selectedUserLabel,
            form,
            actions
    );

    editor.setPadding(new Insets(16));
    editor.setStyle(
            "-fx-background-color: #f8fafc;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #e2e8f0;" +
            "-fx-border-radius: 8;"
    );


    VBox content = new VBox(
            14,
            heading,
            subtitle,
            table,
            editor
    );

    content.setPadding(new Insets(5));
    VBox.setVgrow(table, Priority.ALWAYS);

    workspace.setTop(null);
    workspace.setCenter(content);

    refreshUsers.run();
}

private void showCategoryManagement() {
    javafx.scene.control.TableView<JsonNode> table =
            new javafx.scene.control.TableView<>();

    table.setColumnResizePolicy(
            javafx.scene.control.TableView.CONSTRAINED_RESIZE_POLICY
    );

    addRecentColumn(table, "ID", "id");
    addRecentColumn(table, "Category Name", "name");
    addRecentColumn(table, "Description", "description");
    addRecentColumn(table, "Default Priority", "defaultPriority");
    addRecentColumn(table, "Active", "active");

    Long[] selectedCategoryId = {null};

    javafx.scene.control.TextField nameField =
            new javafx.scene.control.TextField();
    nameField.setPromptText("Enter category name");

    javafx.scene.control.TextArea descriptionField =
            new javafx.scene.control.TextArea();
    descriptionField.setPromptText("Enter category description");
    descriptionField.setPrefRowCount(3);
    descriptionField.setWrapText(true);

    javafx.scene.control.ComboBox<String> priorityField =
            new javafx.scene.control.ComboBox<>();

    priorityField.getItems().addAll(
            "NORMAL", "HIGH", "URGENT"
    );
    priorityField.setValue("NORMAL");
    priorityField.setMaxWidth(Double.MAX_VALUE);

    javafx.scene.control.CheckBox activeCheck =
            new javafx.scene.control.CheckBox("Active");
    activeCheck.setSelected(true);

    javafx.scene.control.Label formStatus =
            new javafx.scene.control.Label("Add a new category.");

    javafx.scene.control.Button saveButton =
            new javafx.scene.control.Button("Add Category");

    javafx.scene.control.Button clearButton =
            new javafx.scene.control.Button("Clear");

    javafx.scene.control.Button refreshButton =
            new javafx.scene.control.Button("Refresh");

    Runnable clearForm = () -> {
        selectedCategoryId[0] = null;
        nameField.clear();
        descriptionField.clear();
        priorityField.setValue("NORMAL");
        activeCheck.setSelected(true);
        saveButton.setText("Add Category");
        formStatus.setText("Add a new category.");
        table.getSelectionModel().clearSelection();
    };

    Runnable refresh = () -> load(
            "/api/admin/categories",
            result -> {
                table.getItems().clear();

                if (result != null && result.isArray()) {
                    result.forEach(table.getItems()::add);
                }

                status.setText(
                        "Loaded " + table.getItems().size()
                                + " category(ies)."
                );
            }
    );

    table.getSelectionModel().selectedItemProperty().addListener(
            (observable, oldValue, selected) -> {
                if (selected == null) {
                    return;
                }

                selectedCategoryId[0] =
                        selected.path("id").asLong();

                nameField.setText(
                        selected.path("name").asText("")
                );

                descriptionField.setText(
                        selected.path("description").asText("")
                );

                String priority = selected.path(
                        "defaultPriority"
                ).asText("NORMAL");

                priorityField.setValue(priority);
                activeCheck.setSelected(
                        selected.path("active").asBoolean(true)
                );

                saveButton.setText("Save Changes");
                formStatus.setText(
                        "Editing category ID: "
                                + selectedCategoryId[0]
                );
            }
    );

    saveButton.setOnAction(event -> {
        String categoryName = nameField.getText().trim();

        if (categoryName.isEmpty()) {
            alert("Please enter a category name.");
            nameField.requestFocus();
            return;
        }

        try {
            com.fasterxml.jackson.databind.node.ObjectNode payload =
                    mapper.createObjectNode();

            payload.put("name", categoryName);
            payload.put(
                    "description",
                    descriptionField.getText().trim()
            );
            payload.put(
                    "defaultPriority",
                    priorityField.getValue()
            );
            payload.put("active", activeCheck.isSelected());

            String json = mapper.writeValueAsString(payload);

            boolean editing = selectedCategoryId[0] != null;

            String endpoint = editing
                    ? "/api/admin/categories/"
                            + selectedCategoryId[0]
                    : "/api/admin/categories";

            status.setText(
                    editing
                            ? "Updating category..."
                            : "Creating category..."
            );

            java.util.concurrent.CompletableFuture<String> request =
                    editing
                            ? api.put(endpoint, json)
                            : api.post(endpoint, json);

            request.thenAccept(response ->
                    Platform.runLater(() -> {
                        alert(
                                editing
                                        ? "Category updated successfully."
                                        : "Category created successfully."
                        );

                        clearForm.run();
                        refresh.run();
                    })
            ).exceptionally(error -> {
                Platform.runLater(() -> showError(error));
                return null;
            });

        } catch (Exception error) {
            showError(error);
        }
    });

    clearButton.setOnAction(event -> clearForm.run());
    refreshButton.setOnAction(event -> refresh.run());

    javafx.scene.layout.GridPane form =
            new javafx.scene.layout.GridPane();

    form.setHgap(12);
    form.setVgap(10);
    form.setPadding(new javafx.geometry.Insets(15));
    form.setStyle(
            "-fx-background-color: #f8fafc;"
                    + "-fx-background-radius: 8;"
    );

    form.add(new javafx.scene.control.Label("Category Name:"), 0, 0);
    form.add(nameField, 1, 0);

    form.add(new javafx.scene.control.Label("Description:"), 0, 1);
    form.add(descriptionField, 1, 1);

    form.add(new javafx.scene.control.Label("Default Priority:"), 0, 2);
    form.add(priorityField, 1, 2);

    form.add(new javafx.scene.control.Label("Status:"), 0, 3);
    form.add(activeCheck, 1, 3);

    javafx.scene.layout.HBox buttons =
            new javafx.scene.layout.HBox(
                    10, saveButton, clearButton, refreshButton
            );

    javafx.scene.layout.VBox content =
            new javafx.scene.layout.VBox(
                    12,
                    pageTitle("Category Management"),
                    form,
                    buttons,
                    formStatus,
                    table
            );

    content.setPadding(new javafx.geometry.Insets(15));
    javafx.scene.layout.VBox.setVgrow(
            table,
            javafx.scene.layout.Priority.ALWAYS
    );

    workspace.setCenter(content);

    refresh.run();
}



private void showBuildingManagement() {
    Label heading = pageTitle("Building Management");

    Label formHeading = new Label("Add / Edit Building");
    formHeading.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

    TextField buildingNumberField = new TextField();
    buildingNumberField.setPromptText("Building number (e.g. B-01)");

    TextField nameField = new TextField();
    nameField.setPromptText("Building name");

    TextField locationField = new TextField();
    locationField.setPromptText("Building location");

    TextArea descriptionField = new TextArea();
    descriptionField.setPromptText("Building description");
    descriptionField.setPrefRowCount(2);
    descriptionField.setWrapText(true);

    CheckBox activeCheck = new CheckBox("Active");
    activeCheck.setSelected(true);

    Button saveButton = new Button("Add Building");
    Button clearButton = new Button("Clear Form");
    Button refreshButton = new Button("Refresh");

    Label formStatus = new Label(
            "Select a building to edit, or enter details to add one."
    );

    TableView<JsonNode> table = new TableView<>();
    table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
    table.setPlaceholder(new Label("No buildings available."));
    table.setMinWidth(0);

    java.util.function.BiFunction<String, String,
            TableColumn<JsonNode, String>> makeColumn =
            (title, field) -> {
                TableColumn<JsonNode, String> column =
                        new TableColumn<>(title);

                column.setCellValueFactory(data ->
                        new javafx.beans.property.SimpleStringProperty(
                                display(data.getValue().get(field))
                        )
                );

                column.setPrefWidth(
                        field.equals("description") ? 280 : 160
                );

                return column;
            };

    table.getColumns().add(makeColumn.apply("ID", "id"));
    table.getColumns().add(
            makeColumn.apply("Building Number", "buildingNumber")
    );
    table.getColumns().add(makeColumn.apply("Name", "name"));
    table.getColumns().add(makeColumn.apply("Location", "location"));
    table.getColumns().add(makeColumn.apply("Description", "description"));
    table.getColumns().add(makeColumn.apply("Active", "active"));

    Long[] selectedBuildingId = {null};

    Runnable clearForm = () -> {
        selectedBuildingId[0] = null;
        buildingNumberField.clear();
        nameField.clear();
        locationField.clear();
        descriptionField.clear();
        activeCheck.setSelected(true);
        saveButton.setText("Add Building");
        formStatus.setText("Adding a new building.");
        table.getSelectionModel().clearSelection();
    };

    Runnable refresh = () -> load("/api/admin/buildings", result -> {
        table.getItems().clear();

        if (result != null && result.isArray()) {
            result.forEach(table.getItems()::add);
        }

        status.setText(
                "Loaded " + table.getItems().size() + " building(s)."
        );
    });

    table.getSelectionModel().selectedItemProperty().addListener(
            (observable, oldValue, selected) -> {
                if (selected == null) {
                    return;
                }

                selectedBuildingId[0] = selected.path("id").asLong();

                buildingNumberField.setText(
                        selected.path("buildingNumber").asText("")
                );
                nameField.setText(selected.path("name").asText(""));
                locationField.setText(
                        selected.path("location").asText("")
                );
                descriptionField.setText(
                        selected.path("description").asText("")
                );
                activeCheck.setSelected(
                        selected.path("active").asBoolean(true)
                );

                saveButton.setText("Save Changes");
                formStatus.setText(
                        "Editing building ID: " + selectedBuildingId[0]
                );
            }
    );

    saveButton.setOnAction(event -> {
        String buildingNumber = buildingNumberField.getText().trim();
        String buildingName = nameField.getText().trim();

        if (buildingNumber.isEmpty()) {
            alert("Please enter a building number.");
            buildingNumberField.requestFocus();
            return;
        }

        if (buildingName.isEmpty()) {
            alert("Please enter a building name.");
            nameField.requestFocus();
            return;
        }

        try {
            com.fasterxml.jackson.databind.node.ObjectNode payload =
                    mapper.createObjectNode();

            payload.put("buildingNumber", buildingNumber);
            payload.put("name", buildingName);
            payload.put("location", locationField.getText().trim());
            payload.put("description", descriptionField.getText().trim());
            payload.put("active", activeCheck.isSelected());

            String json = mapper.writeValueAsString(payload);

            boolean editing = selectedBuildingId[0] != null;

            String endpoint = editing
                    ? "/api/admin/buildings/" + selectedBuildingId[0]
                    : "/api/admin/buildings";

            status.setText(
                    editing ? "Updating building..." : "Creating building..."
            );

            java.util.concurrent.CompletableFuture<String> request =
                    editing
                            ? api.put(endpoint, json)
                            : api.post(endpoint, json);

            request.thenAccept(response -> Platform.runLater(() -> {
                alert(
                        editing
                                ? "Building updated successfully."
                                : "Building created successfully."
                );

                clearForm.run();
                refresh.run();
            })).exceptionally(error -> {
                Platform.runLater(() -> showError(error));
                return null;
            });

        } catch (Exception error) {
            showError(error);
        }
    });

    clearButton.setOnAction(event -> clearForm.run());
    refreshButton.setOnAction(event -> refresh.run());

    GridPane form = new GridPane();
    form.setHgap(12);
    form.setVgap(10);

    form.add(new Label("Building Number:"), 0, 0);
    form.add(buildingNumberField, 1, 0);

    form.add(new Label("Building Name:"), 0, 1);
    form.add(nameField, 1, 1);

    form.add(new Label("Location:"), 0, 2);
    form.add(locationField, 1, 2);

    form.add(new Label("Description:"), 0, 3);
    form.add(descriptionField, 1, 3);

    form.add(activeCheck, 1, 4);

    ColumnConstraints labelColumn = new ColumnConstraints();
    labelColumn.setMinWidth(120);

    ColumnConstraints inputColumn = new ColumnConstraints();
    inputColumn.setHgrow(Priority.ALWAYS);
    inputColumn.setFillWidth(true);

    form.getColumnConstraints().addAll(labelColumn, inputColumn);
    buildingNumberField.setMaxWidth(Double.MAX_VALUE);
    nameField.setMaxWidth(Double.MAX_VALUE);
    locationField.setMaxWidth(Double.MAX_VALUE);
    descriptionField.setMaxWidth(Double.MAX_VALUE);

    HBox buttons = new HBox(10, saveButton, clearButton, refreshButton);
    buttons.setAlignment(Pos.CENTER_LEFT);

    VBox formPanel = new VBox(
            10,
            formHeading,
            form,
            buttons,
            formStatus
    );
    formPanel.setPadding(new Insets(15));
    formPanel.setStyle(
            "-fx-background-color: white;" +
            "-fx-border-color: #cbd5e1;" +
            "-fx-border-radius: 6;" +
            "-fx-background-radius: 6;"
    );

    Label tableHeading = new Label("Registered Buildings");
    tableHeading.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

    VBox content = new VBox(
            12,
            heading,
            formPanel,
            tableHeading,
            table
    );

    content.setPadding(new Insets(10));
    content.setMinWidth(0);
    VBox.setVgrow(table, Priority.ALWAYS);

    workspace.setTop(null);
    workspace.setCenter(content);

    refresh.run();
}

private void showReportsAndAnalytics() {
    Label heading = pageTitle("Reports and Analytics");

    Label totalValue = new Label("Loading...");
    totalValue.setStyle(
            "-fx-font-size: 26px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #0f172a;"
    );

    VBox totalCard = informationCard("Total Maintenance Requests", "Loading...");
    Label totalCardValue = (Label) totalCard.getChildren().get(1);

    PieChart statusChart = new PieChart();
    statusChart.setTitle("Requests by Status");
    statusChart.setLabelsVisible(true);
    statusChart.setLegendVisible(true);

    BarChart<String, Number> categoryChart =
            new BarChart<>(
                    new CategoryAxis(),
                    new NumberAxis()
            );

    categoryChart.setTitle("Requests by Category");
    categoryChart.setLegendVisible(false);
    categoryChart.setAnimated(false);

    CategoryAxis categoryAxis =
            (CategoryAxis) categoryChart.getXAxis();
    NumberAxis categoryNumberAxis =
            (NumberAxis) categoryChart.getYAxis();

    categoryAxis.setLabel("Maintenance Category");
    categoryNumberAxis.setLabel("Number of Requests");

    Button refreshButton = new Button("Refresh Reports");
    refreshButton.setStyle(
            "-fx-background-color: #2563eb;" +
            "-fx-text-fill: white;" +
            "-fx-font-weight: bold;"
    );

    Label message = new Label("Loading report data...");
    message.setStyle("-fx-text-fill: #475569;");

    HBox topRow = new HBox(15, totalCard, refreshButton);
    topRow.setAlignment(Pos.CENTER_LEFT);

    VBox pageContent = new VBox(
            15,
            heading,
            topRow,
            message,
            statusChart,
            categoryChart
    );

    pageContent.setPadding(new Insets(5));
    pageContent.setFillWidth(true);

    VBox.setVgrow(statusChart, Priority.ALWAYS);
    VBox.setVgrow(categoryChart, Priority.ALWAYS);

    workspace.setTop(null);
    workspace.setCenter(pageContent);

    Runnable loadReports = () -> {
        message.setText("Loading report data...");
        refreshButton.setDisable(true);

        load("/api/reports/summary", result -> {
            try {
                totalCardValue.setText(
                        String.valueOf(result.path("total").asInt(0))
                );

                statusChart.getData().clear();

                JsonNode byStatus = result.path("byStatus");

                if (byStatus.isObject()) {
                    Iterator<String> fields = byStatus.fieldNames();

                    while (fields.hasNext()) {
                        String statusName = fields.next();
                        int count = byStatus.path(statusName).asInt(0);

                        statusChart.getData().add(
                                new PieChart.Data(
                                        readable(statusName),
                                        count
                                )
                        );
                    }
                }

                categoryChart.getData().clear();

                XYChart.Series<String, Number> series =
                        new XYChart.Series<>();

                JsonNode byCategory = result.path("byCategory");

                if (byCategory.isObject()) {
                    Iterator<String> fields = byCategory.fieldNames();

                    while (fields.hasNext()) {
                        String categoryName = fields.next();
                        int count = byCategory.path(categoryName).asInt(0);

                        series.getData().add(
                                new XYChart.Data<>(
                                        categoryName,
                                        count
                                )
                        );
                    }
                }

                if (!series.getData().isEmpty()) {
                    categoryChart.getData().add(series);
                }

                message.setText(
                        "Report data loaded successfully."
                );

            } catch (Exception error) {
                message.setText(
                        "Unable to display report data."
                );

                showError(error);
            } finally {
                refreshButton.setDisable(false);
            }
        });
    };

    refreshButton.setOnAction(e -> loadReports.run());

    loadReports.run();
}

private void loadTable(String title, String endpoint) {
    Label heading = pageTitle(title);

    TableView<JsonNode> table = new TableView<>();
    table.setColumnResizePolicy(
            TableView.UNCONSTRAINED_RESIZE_POLICY
    );
    table.setPlaceholder(new Label("No records available."));
    table.setMinWidth(0);
    table.setMaxWidth(Double.MAX_VALUE);

    // The TableView manages its own horizontal and vertical scrolling.
    VBox pageContent = new VBox(12, heading, table);
    pageContent.setMinWidth(0);
    pageContent.setMaxWidth(Double.MAX_VALUE);
    VBox.setVgrow(table, Priority.ALWAYS);

    workspace.setTop(null);
    workspace.setCenter(pageContent);

    load(endpoint, result -> {
        table.getColumns().clear();
        table.getItems().clear();

        JsonNode rows = result.isArray()
                ? result
                : result.isObject()
                    ? result
                    : mapper.createArrayNode();

        JsonNode first = rows.isArray()
                ? rows.size() > 0 ? rows.get(0) : null
                : rows;

        if (first == null || !first.isObject()) {
            TableColumn<JsonNode, String> resultColumn =
                    new TableColumn<>("Result");

            resultColumn.setCellValueFactory(data ->
                    new javafx.beans.property.SimpleStringProperty(
                            data.getValue().toString()
                    )
            );

            resultColumn.setPrefWidth(400);
            table.getColumns().add(resultColumn);

            if (first != null) {
                table.getItems().add(first);
            }

            status.setText("Loaded " + endpoint);
            return;
        }

        Iterator<String> fields = first.fieldNames();

        while (fields.hasNext()) {
            String field = fields.next();

            TableColumn<JsonNode, String> col =
                    new TableColumn<>(readable(field));

            col.setCellValueFactory(data ->
                    new javafx.beans.property.SimpleStringProperty(
                            display(data.getValue().get(field))
                    )
            );

            String name = field.toLowerCase();
            double width;

            if (name.contains("description")
                    || name.contains("instructions")) {
                width = 300;
            } else if (name.contains("title")) {
                width = 230;
            } else if (name.contains("requestnumber")) {
                width = 165;
            } else if (name.contains("building")) {
                width = 190;
            } else if (name.contains("technician")
                    || name.contains("requester")
                    || name.contains("username")) {
                width = 160;
            } else if (name.contains("createdat")
                    || name.contains("updatedat")
                    || name.contains("dueat")
                    || name.contains("assignedat")) {
                width = 205;
            } else if (name.contains("status")) {
                width = 155;
            } else {
                width = 130;
            }

            col.setMinWidth(100);
            col.setPrefWidth(width);

            col.setCellFactory(tc ->
                    new TableCell<JsonNode, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);

                    if (empty || item == null) {
                        setText(null);
                        setTooltip(null);
                    } else {
                        setText(item);
                        setTooltip(new Tooltip(item));
                    }
                }
            });

            table.getColumns().add(col);
        }

        if (rows.isArray()) {
            rows.forEach(table.getItems()::add);
        } else {
            table.getItems().add(rows);
        }

        status.setText(
                "Loaded " + table.getItems().size() + " record(s)."
        );
    });
}
private void showOverdueWorkOrders() {

    Label heading = pageTitle("Overdue Work Orders");

    Label subtitle = new Label(
            "Monitor unfinished work orders whose due dates have passed."
    );
    subtitle.setStyle("-fx-text-fill: #64748b;");

    Label countLabel = new Label("Loading overdue work orders...");
    countLabel.setStyle(
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #dc2626;"
    );

    TableView<JsonNode> table = new TableView<>();

    table.setColumnResizePolicy(
            TableView.UNCONSTRAINED_RESIZE_POLICY
    );

    table.setPlaceholder(
            new Label("No overdue work orders found.")
    );

    addRecentColumn(table, "Request Number", "requestNumber");
    addRecentColumn(table, "Title", "title");
    addRecentColumn(table, "Building", "building");
    addRecentColumn(table, "Room", "room");
    addRecentColumn(table, "Technician", "technician");
    addRecentColumn(table, "Priority", "priority");
    addRecentColumn(table, "Status", "status");
    addRecentColumn(table, "Due Date", "dueAt");
    addRecentColumn(table, "Emergency", "emergency");

    Button refreshButton = new Button("Refresh");

    Runnable refresh = () -> {

        countLabel.setText("Loading overdue work orders...");
        table.getItems().clear();

        api.get("/api/work-orders/overdue")
                .thenAccept(body -> {

                    try {
                        JsonNode response = mapper.readTree(body);
                        JsonNode rows = extractRows(response);

                        Platform.runLater(() -> {

                            table.getItems().clear();
                            rows.forEach(table.getItems()::add);

                            countLabel.setText(
                                    rows.size()
                                            + " overdue work order(s)"
                            );

                            status.setText(
                                    "Loaded " + rows.size()
                                            + " overdue work order(s)."
                            );
                        });

                    } catch (Exception exception) {

                        Platform.runLater(() ->
                                alert(
                                        "Could not read overdue work orders: "
                                                + exception.getMessage()
                                )
                        );
                    }

                })
                .exceptionally(error -> {
                    showError(error);
                    return null;
                });
    };

    refreshButton.setOnAction(event -> refresh.run());

    VBox content = new VBox(
            12,
            heading,
            subtitle,
            countLabel,
            refreshButton,
            table
    );

    content.setPadding(new Insets(5));
    content.setFillWidth(true);

    VBox.setVgrow(table, Priority.ALWAYS);

    workspace.setTop(null);
    workspace.setCenter(content);

    refresh.run();
}

private void showWorkOrderManagement() {

    Label heading = pageTitle("Work Order Management");
    Label subtitle = new Label(
            "View work orders, reassign technicians, update due dates, "
                    + "and manage emergency priorities."
    );

    // Work order table
    TableView<JsonNode> table = new TableView<>();
    table.setColumnResizePolicy(
        TableView.UNCONSTRAINED_RESIZE_POLICY
);
table.setPrefHeight(320);
table.setMinHeight(280);
    table.setPlaceholder(
            new Label("No work orders found.")
    );

    addRecentColumn(table, "ID", "id");
addRecentColumn(table, "Request Number", "requestNumber");
addRecentColumn(table, "Title", "title");
addRecentColumn(table, "Description", "description");
addRecentColumn(table, "Category", "category");
addRecentColumn(table, "Building", "building");
addRecentColumn(table, "Room", "room");
addRecentColumn(table, "Requester", "requester");
addRecentColumn(table, "Technician", "technician");
addRecentColumn(table, "Instructions", "instructions");
addRecentColumn(table, "Priority", "priority");
addRecentColumn(table, "Status", "status");
addRecentColumn(table, "Due Date", "dueAt");
addRecentColumn(table, "Emergency", "emergency");
addRecentColumn(table, "Emergency Reason", "emergencyReason");
addRecentColumn(table, "Created Date", "createdAt");
addRecentColumn(table, "Updated Date", "updatedAt");

    Button refreshButton = new Button("Refresh Work Orders");

    // Selected work order details
    Label detailsHeading = pageTitle("Selected Work Order Details");

    TextArea detailsArea = new TextArea();
    detailsArea.setEditable(false);
    detailsArea.setWrapText(true);
    detailsArea.setPrefRowCount(7);
    detailsArea.setPromptText(
            "Select a work order from the table to view its details."
    );

    // Technician selection
    ComboBox<JsonNode> technicianChoice = new ComboBox<>();
    technicianChoice.setMaxWidth(Double.MAX_VALUE);
    technicianChoice.setPromptText("Select a technician");

    technicianChoice.setConverter(
            new javafx.util.StringConverter<JsonNode>() {
                @Override
                public String toString(JsonNode technician) {
                    if (technician == null) {
                        return "";
                    }

                    return technician.path("fullName")
                            .asText(
                                    technician.path("username")
                                            .asText("Technician")
                            )
                            + " (ID: "
                            + technician.path("id").asText()
                            + ")";
                }

                @Override
                public JsonNode fromString(String value) {
                    return null;
                }
            }
    );

    TextArea reassignmentReason = new TextArea();
    reassignmentReason.setPromptText(
            "Enter the reason for reassigning this work order."
    );
    reassignmentReason.setWrapText(true);
    reassignmentReason.setPrefRowCount(2);

    TextArea newInstructions = new TextArea();
    newInstructions.setPromptText(
            "New instructions for the selected technician (optional)."
    );
    newInstructions.setWrapText(true);
    newInstructions.setPrefRowCount(2);

    Button reassignButton = new Button("Reassign Technician");

    // Due date controls
    TextField dueDateField = new TextField();
    dueDateField.setPromptText(
            "Example: 2026-12-05T17:00:00Z"
    );

    Label dateHelp = new Label(
            "Use ISO-8601 format, including the time and Z for UTC."
    );
    dateHelp.setWrapText(true);

    Button updateDueDateButton = new Button("Update Due Date");

    // Emergency controls
    javafx.scene.control.CheckBox emergencyCheck =
            new javafx.scene.control.CheckBox(
                    "Mark this work order as an emergency"
            );

    TextArea emergencyReason = new TextArea();
    emergencyReason.setPromptText(
            "Explain why emergency prioritization is required."
    );
    emergencyReason.setWrapText(true);
    emergencyReason.setPrefRowCount(2);

    Button updateEmergencyButton =
            new Button("Update Emergency Status");

    Label actionMessage = new Label(
            "Select a work order before performing an action."
    );
    actionMessage.setWrapText(true);

    final long[] selectedWorkOrderId = {0};

    // Reassignment panel
    VBox reassignmentPanel = new VBox(
            8,
            new Label("Select technician"),
            technicianChoice,
            new Label("Reason for reassignment"),
            reassignmentReason,
            new Label("New instructions"),
            newInstructions,
            reassignButton
    );

    reassignmentPanel.setPadding(new Insets(12));
    reassignmentPanel.setStyle(
            "-fx-background-color: #f8fafc;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #e2e8f0;" +
            "-fx-border-radius: 8;"
    );

    // Due date panel
    VBox dueDatePanel = new VBox(
            8,
            new Label("New due date and time"),
            dueDateField,
            dateHelp,
            updateDueDateButton
    );

    dueDatePanel.setPadding(new Insets(12));
    dueDatePanel.setStyle(
            "-fx-background-color: #f8fafc;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #e2e8f0;" +
            "-fx-border-radius: 8;"
    );

    // Emergency panel
    VBox emergencyPanel = new VBox(
            8,
            emergencyCheck,
            new Label("Emergency reason"),
            emergencyReason,
            updateEmergencyButton
    );

    emergencyPanel.setPadding(new Insets(12));
    emergencyPanel.setStyle(
            "-fx-background-color: #fff7ed;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #fed7aa;" +
            "-fx-border-radius: 8;"
    );

    Label actionsHeading = pageTitle("Work Order Actions");

    VBox content = new VBox(
            12,
            heading,
            subtitle,
            refreshButton,
            table,
            detailsHeading,
            detailsArea,
            actionsHeading,
            reassignmentPanel,
            dueDatePanel,
            emergencyPanel,
            actionMessage
    );

    content.setPadding(new Insets(5));
content.setFillWidth(true);

VBox.setVgrow(table, Priority.ALWAYS);

workspace.setTop(null);
workspace.setCenter(content);

    // Load all work orders.
    Runnable refreshWorkOrders = () -> {
        selectedWorkOrderId[0] = 0;
        table.getItems().clear();
        detailsArea.clear();

        actionMessage.setText("Loading work orders...");
        status.setText("Loading work orders...");

        api.get("/api/work-orders")
                .thenAccept(body -> {
                    try {
                        JsonNode response = mapper.readTree(body);
                        JsonNode rows = extractRows(response);

                        Platform.runLater(() -> {
                            table.getItems().clear();
                            rows.forEach(table.getItems()::add);

                            actionMessage.setText(
                                    "Select a work order to view details."
                            );

                            status.setText(
                                    rows.size() + " work order(s) loaded."
                            );
                        });

                    } catch (Exception exception) {
                        Platform.runLater(() ->
                                alert(
                                        "Could not read work orders: "
                                                + exception.getMessage()
                                )
                        );
                    }
                })
                .exceptionally(error -> {
                    showError(error);
                    return null;
                });
    };

    refreshButton.setOnAction(
            event -> refreshWorkOrders.run()
    );

    // Load active technicians.
    api.get("/api/technicians")
            .thenAccept(body -> {
                try {
                    JsonNode response = mapper.readTree(body);
                    JsonNode rows = extractRows(response);

                    Platform.runLater(() -> {
                        technicianChoice.getItems().clear();
                        rows.forEach(technicianChoice.getItems()::add);
                    });

                } catch (Exception exception) {
                    Platform.runLater(() ->
                            alert(
                                    "Could not read technicians: "
                                            + exception.getMessage()
                            )
                    );
                }
            })
            .exceptionally(error -> {
                showError(error);
                return null;
            });

    // Display selected work order details.
    table.getSelectionModel()
            .selectedItemProperty()
            .addListener((observable, oldOrder, selectedOrder) -> {

                if (selectedOrder == null) {
                    return;
                }

                long id = selectedOrder.path("id").asLong();

                if (id <= 0) {
                    alert("Invalid work order ID.");
                    return;
                }

                selectedWorkOrderId[0] = id;

                StringBuilder details = new StringBuilder();

                details.append("Work Order ID: ")
                        .append(selectedOrder.path("id").asText())
                        .append("\nRequest Number: ")
                        .append(selectedOrder.path("requestNumber").asText())
                        .append("\nTitle: ")
                        .append(selectedOrder.path("title").asText())
                        .append("\nDescription: ")
                        .append(selectedOrder.path("description").asText())
                        .append("\nCategory: ")
                        .append(selectedOrder.path("category").asText())
                        .append("\nBuilding: ")
                        .append(selectedOrder.path("building").asText())
                        .append("\nRoom: ")
                        .append(selectedOrder.path("room").asText())
                        .append("\nPriority: ")
                        .append(selectedOrder.path("priority").asText())
                        .append("\nStatus: ")
                        .append(selectedOrder.path("status").asText())
                        .append("\nRequester: ")
                        .append(selectedOrder.path("requester").asText())
                        .append("\nTechnician: ")
                        .append(selectedOrder.path("technician").asText())
                        .append("\nInstructions: ")
                        .append(selectedOrder.path("instructions").asText())
                        .append("\nDue Date: ")
                        .append(selectedOrder.path("dueAt").asText())
                        .append("\nEmergency: ")
                        .append(selectedOrder.path("emergency").asText())
                        .append("\nEmergency Reason: ")
                        .append(selectedOrder.path("emergencyReason").asText());

                detailsArea.setText(details.toString());

                dueDateField.setText(
                        selectedOrder.path("dueAt").asText("")
                );

                emergencyCheck.setSelected(
                        selectedOrder.path("emergency").asBoolean(false)
                );

                emergencyReason.setText(
                        selectedOrder.path("emergencyReason").asText("")
                );

                actionMessage.setText(
                        "Selected work order #" + id
                );
            });

    // Reassign technician.
    reassignButton.setOnAction(event -> {

        long id = selectedWorkOrderId[0];

        if (id <= 0) {
            alert("Select a work order first.");
            return;
        }

        JsonNode technician = technicianChoice.getValue();

        if (technician == null) {
            alert("Select a technician.");
            return;
        }

        String reason = reassignmentReason.getText().trim();

        if (reason.isBlank()) {
            alert("Enter a reason for reassignment.");
            return;
        }

        long technicianId = technician.path("id").asLong();

        if (technicianId <= 0) {
            alert("Invalid technician ID.");
            return;
        }

        try {
            com.fasterxml.jackson.databind.node.ObjectNode payload =
                    mapper.createObjectNode();

            payload.put("technicianId", technicianId);
            payload.put("reason", reason);
            payload.put("instructions", newInstructions.getText().trim());

            String json = mapper.writeValueAsString(payload);

            sendWorkOrderUpdate(
                    id,
                    "/reassign",
                    json,
                    refreshWorkOrders
            );

        } catch (Exception exception) {
            alert(
                    "Could not prepare reassignment: "
                            + exception.getMessage()
            );
        }
    });

    // Update due date.
    updateDueDateButton.setOnAction(event -> {

        long id = selectedWorkOrderId[0];

        if (id <= 0) {
            alert("Select a work order first.");
            return;
        }

        String dateText = dueDateField.getText().trim();

        if (dateText.isBlank()) {
            alert("Enter a due date.");
            return;
        }

        try {
            java.time.Instant parsedDate =
                    java.time.Instant.parse(dateText);

            com.fasterxml.jackson.databind.node.ObjectNode payload =
                    mapper.createObjectNode();

            payload.put("dueAt", parsedDate.toString());

            sendWorkOrderUpdate(
                    id,
                    "/due-date",
                    mapper.writeValueAsString(payload),
                    refreshWorkOrders
            );

        } catch (java.time.format.DateTimeParseException exception) {
            alert(
                    "Invalid date format. Use this format: "
                            + "2026-12-05T17:00:00Z"
            );
        } catch (Exception exception) {
            alert(
                    "Could not prepare due date: "
                            + exception.getMessage()
            );
        }
    });

    // Update emergency status.
    updateEmergencyButton.setOnAction(event -> {

        long id = selectedWorkOrderId[0];

        if (id <= 0) {
            alert("Select a work order first.");
            return;
        }

        boolean emergency = emergencyCheck.isSelected();
        String reason = emergencyReason.getText().trim();

        if (emergency && reason.isBlank()) {
            alert("Enter a reason for emergency prioritization.");
            return;
        }

        try {
            com.fasterxml.jackson.databind.node.ObjectNode payload =
                    mapper.createObjectNode();

            payload.put("emergency", emergency);
            payload.put("reason", reason);

            sendWorkOrderUpdate(
                    id,
                    "/emergency",
                    mapper.writeValueAsString(payload),
                    refreshWorkOrders
            );

        } catch (Exception exception) {
            alert(
                    "Could not prepare emergency update: "
                            + exception.getMessage()
            );
        }
    });

    refreshWorkOrders.run();
}

private void sendWorkOrderUpdate(
        long workOrderId,
        String endpoint,
        String json,
        Runnable refreshWorkOrders
) {
    status.setText("Updating work order...");

    api.put(
            "/api/work-orders/" + workOrderId + endpoint,
            json
    ).thenAccept(response -> Platform.runLater(() -> {

        status.setText("Work order updated successfully.");

       alert(
        "Work order update response:\n" + response
);
        refreshWorkOrders.run();

    })).exceptionally(error -> {
        showError(error);
        return null;
    });
}




private void showNotifications() {
    Label heading = pageTitle("Notifications");
    TextField recipientUsername = new TextField();
        recipientUsername.setPromptText("Recipient username (optional)");

    TextField recipient = new TextField();
    recipient.setPromptText(
            "Recipient user ID (leave empty to notify everyone)"
    );

    TextField notificationTitle = new TextField();
    notificationTitle.setPromptText("Notification title");

    TextArea message = new TextArea();
    message.setPromptText("Write your notification message...");
    message.setPrefRowCount(4);

    ComboBox<String> type = new ComboBox<>();
    type.getItems().addAll(
            "ANNOUNCEMENT",
            "MAINTENANCE",
            "EMERGENCY",
            "GENERAL"
    );
    type.setValue("ANNOUNCEMENT");

    Button send = new Button("Send notification");

    TableView<JsonNode> table = new TableView<>();
    table.setColumnResizePolicy(
            TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
    );

    TableColumn<JsonNode, String> idCol =
            new TableColumn<>("ID");
    idCol.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                    data.getValue().path("id").asText("")
            )
    );

   TableColumn<JsonNode, String> recipientCol =
        new TableColumn<>("Recipient Username");
    recipientCol.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                    data.getValue().path("recipient").asText("")
            )
    );

    TableColumn<JsonNode, String> titleCol =
            new TableColumn<>("Title");
    titleCol.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                    data.getValue().path("title").asText("")
            )
    );

    TableColumn<JsonNode, String> messageCol =
            new TableColumn<>("Message");
    messageCol.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                    data.getValue().path("message").asText("")
            )
    );

    TableColumn<JsonNode, String> typeCol =
            new TableColumn<>("Type");
    typeCol.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                    data.getValue().path("type").asText("")
            )
    );

    TableColumn<JsonNode, String> dateCol =
            new TableColumn<>("Created At");
    dateCol.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                    data.getValue().path("createdAt").asText("")
            )
    );

    table.getColumns().addAll(
            idCol,
            recipientCol,
            titleCol,
            messageCol,
            typeCol,
            dateCol
    );

    Button refresh = new Button("Refresh");

    Runnable loadNotifications = () ->
            load("/api/notifications/admin/all", result -> {
                table.getItems().clear();

                if (result.isArray()) {
                    result.forEach(table.getItems()::add);
                }
            });

    refresh.setOnAction(event -> loadNotifications.run());

    send.setOnAction(event -> {
        try {
          String idText = recipient.getText().trim();
String usernameText = recipientUsername.getText().trim();

String recipientValue = idText.isEmpty()
        ? "null"
        : mapper.writeValueAsString(Long.parseLong(idText));

if (!idText.isEmpty() && !usernameText.isEmpty()) {
    alert("Enter either Recipient User ID or Recipient Username, not both.");
    return;
}

String title = notificationTitle.getText().trim();
String notificationMessage = message.getText().trim();

if (title.isBlank() || notificationMessage.isBlank()) {
    alert("Enter a notification title and message.");
    return;
}

String json = "{"
        + "\"recipientId\":" + recipientValue + ","
        + "\"recipientUsername\":" + mapper.writeValueAsString(usernameText) + ","
        + "\"title\":" + mapper.writeValueAsString(title) + ","
        + "\"message\":" + mapper.writeValueAsString(notificationMessage) + ","
        + "\"type\":" + mapper.writeValueAsString(type.getValue())
        + "}";

            api.post("/api/notifications/admin/send", json)
                    .thenAccept(response -> Platform.runLater(() -> {
                        alert("Notification sent successfully.\n" + response);
                        status.setText("Notification sent.");
                        notificationTitle.clear();
                        message.clear();
                        loadNotifications.run();
                    }))
                    .exceptionally(error -> {
                        showError(error);
                        return null;
                    });

        } catch (NumberFormatException exception) {
            alert("Invalid recipient ID. Use a numeric user ID or leave it empty.");
        } catch (Exception exception) {
            alert("Could not prepare the notification.");
        }
    });

    VBox form = new VBox(
            10,
            heading,
            new Label("Recipient"),
            recipient,
            new Label("Title"),
            notificationTitle,
            new Label("Message"),
            message,
            new Label("Notification type"),
            type,
            send,
            new Label("Notification History"),
            refresh,
            table
    );

    form.setPadding(new Insets(12));
    VBox.setVgrow(table, Priority.ALWAYS);
    workspace.setCenter(form);

    loadNotifications.run();
}



    private void load(
            String endpoint,
            java.util.function.Consumer<JsonNode> success
    ) {
        status.setText("Loading " + endpoint + "...");

        api.get(endpoint)
                .thenAccept(body -> {
                    try {
                        JsonNode result = mapper.readTree(body);
                        Platform.runLater(() -> {
                            success.accept(result);
                            status.setText("Loaded successfully.");
                        });
                    } catch (Exception exception) {
                        Platform.runLater(() ->
                                status.setText("Could not read server response.")
                        );
                    }
                })
                .exceptionally(error -> {
                    showError(error);
                    return null;
                });
    }

    private VBox informationCard(String title, String value) {
        Label name = new Label(title);
        name.setStyle(
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #475569;"
        );

        Label data = new Label(value);
        data.setWrapText(true);
        data.setStyle(
                "-fx-font-size: 18px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #0f172a;"
        );

        VBox card = new VBox(8, name, data);
        card.setPadding(new Insets(16));
        card.setStyle(
                "-fx-background-color: #f1f5f9;" +
                "-fx-background-radius: 9;"
        );

        return card;
    }

    private Label pageTitle(String text) {
        Label label = new Label(text);
        label.setStyle(
                "-fx-font-size: 22px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #0f172a;"
        );
        return label;
    }

    private String readable(String value) {
        String spaced = value.replaceAll("([a-z])([A-Z])", "$1 $2");
        return spaced.substring(0, 1).toUpperCase()
                + spaced.substring(1);
    }

    private String display(JsonNode value) {
        if (value == null || value.isNull()) {
            return "";
        }
        if (value.isValueNode()) {
            return value.asText();
        }
        return value.toString();
    }

    private void showError(Throwable error) {
        Platform.runLater(() -> {
            Throwable cause = error.getCause() == null
                    ? error
                    : error.getCause();

            status.setText("Error: " + cause.getMessage());

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Administration error");
            alert.setHeaderText("The server request failed");
            alert.setContentText(cause.getMessage());
            alert.showAndWait();
        });
    }

    private void alert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
