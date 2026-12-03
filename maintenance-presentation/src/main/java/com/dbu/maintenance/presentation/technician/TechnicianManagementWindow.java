package com.dbu.maintenance.presentation.technician;

import com.dbu.maintenance.presentation.shared.ApiClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.Map;

public class TechnicianManagementWindow {

    private final Stage owner;
    private final ApiClient api;
    private final ObjectMapper mapper = new ObjectMapper();

    private final TableView<JsonNode> table = new TableView<>();
    private final TextField fullName = new TextField();
    private final TextField email = new TextField();
    private final TextField phone = new TextField();
    private final TextField specialization = new TextField();
private final TextArea skills = new TextArea();
private final TextArea qualifications = new TextArea();
private final TextArea experience = new TextArea();
private final TextArea workloadDetails = new TextArea();
    private final Label statusLabel = new Label("Select a technician.");

    private final Button saveButton = new Button("Save changes");
    private final Button statusButton = new Button("Activate / Deactivate");

    public TechnicianManagementWindow(Stage owner, ApiClient api) {
        this.owner = owner;
        this.api = api;
    }

    public void show() {
        Stage window = new Stage();
        window.setTitle("Manage Technicians | Campus Maintenance");
        window.initModality(Modality.NONE);
        window.setResizable(true);
        configureTable();

        fullName.setPromptText("Technician full name");
        email.setPromptText("Email address");
        phone.setPromptText("Phone number");

       specialization.setPromptText("Technician specialization");

skills.setPromptText("Enter technician skills");
skills.setWrapText(true);
skills.setPrefRowCount(3);

qualifications.setPromptText("Enter qualifications");
qualifications.setWrapText(true);
qualifications.setPrefRowCount(3);

experience.setPromptText("Enter experience");
experience.setWrapText(true);
experience.setPrefRowCount(3);

workloadDetails.setEditable(false);
workloadDetails.setWrapText(true);
workloadDetails.setPrefRowCount(5);

        saveButton.setDisable(true);
        statusButton.setDisable(true);

        saveButton.setOnAction(e -> saveChanges());
        statusButton.setOnAction(e -> changeStatus());

        Button refreshButton = new Button("Refresh technicians");
        refreshButton.setOnAction(e -> refresh());

       VBox editor = new VBox(
        8,
        new Label("Technician account information"),
        new Label("Full name"),
        fullName,
        new Label("Email"),
        email,
        new Label("Phone number"),
        phone,

        new Separator(),

        new Label("Professional skills and qualifications"),
        new Label("Specialization"),
        specialization,
        new Label("Skills"),
        skills,
        new Label("Qualifications"),
        qualifications,
        new Label("Experience"),
        experience,

        saveButton,
        statusButton,

        new Separator(),

        new Label("Workload information (read-only)"),
        workloadDetails,
        statusLabel
);
      editor.setPadding(new Insets(12));
editor.setMinHeight(Region.USE_PREF_SIZE);
editor.setPrefHeight(1200);
editor.setPrefWidth(340);
editor.setMinWidth(320);

VBox left = new VBox(
        10,
        new Label("Technician directory"),
        refreshButton,
        table
);
VBox.setVgrow(table, Priority.ALWAYS);

HBox content = new HBox(12, left, editor);
content.setPadding(new Insets(14));
content.setMinWidth(0);
content.setMinHeight(Region.USE_PREF_SIZE);

HBox.setHgrow(left, Priority.ALWAYS);

// Allow the complete management interface to scroll vertically.
ScrollPane pageScroll = new ScrollPane(content);
pageScroll.setFitToWidth(true);
pageScroll.setFitToHeight(false);
pageScroll.setPannable(true);
pageScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
pageScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

window.setMinWidth(800);
window.setMinHeight(500);
window.setScene(new Scene(pageScroll, 1050, 650));

window.show();

refresh();
    }

    private void configureTable() {
        TableColumn<JsonNode, String> id =
                column("ID", "id", 55);
        TableColumn<JsonNode, String> name =
                column("Name", "fullName", 160);
        TableColumn<JsonNode, String> emailColumn =
                column("Email", "email", 190);
        TableColumn<JsonNode, String> active =
                new TableColumn<>("Account");
        active.setPrefWidth(90);
        active.setCellValueFactory(cell ->
                new javafx.beans.property.ReadOnlyStringWrapper(
                        cell.getValue().path("active").asBoolean()
                                ? "ACTIVE" : "INACTIVE"
                )
        );

        TableColumn<JsonNode, String> workload =
                new TableColumn<>("Active jobs");
        workload.setPrefWidth(90);
        workload.setCellValueFactory(cell ->
                new javafx.beans.property.ReadOnlyStringWrapper(
                        cell.getValue().path("activeWorkload").asText("0")
                )
        );

        table.getColumns().setAll(
                id, name, emailColumn, active, workload
        );
        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        table.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, selected) ->
                        showSelected(selected)
                );
    }

    private TableColumn<JsonNode, String> column(
            String title, String field, double width) {

        TableColumn<JsonNode, String> column =
                new TableColumn<>(title);

        column.setPrefWidth(width);

        column.setCellValueFactory(cell ->
                new javafx.beans.property.ReadOnlyStringWrapper(
                        cell.getValue().path(field).asText("")
                )
        );

        return column;
    }

    private void refresh() {
        statusLabel.setText("Loading technician records...");

        api.get("/api/technicians")
                .whenComplete((response, error) ->
                        Platform.runLater(() -> {
                            if (error != null) {
                                showError("Could not load technicians", error);
                                return;
                            }

                            try {
                                JsonNode records =
                                        mapper.readTree(response);

                                if (!records.isArray()) {
                                    statusLabel.setText(
                                            "Unexpected technician response."
                                    );
                                    return;
                                }

                                table.getItems().setAll(
                                        mapper.readerFor(JsonNode.class)
                                                .<JsonNode>readValues(
                                                        records.toString()
                                                ).readAll()
                                );

                                statusLabel.setText(
                                        records.size() +
                                        " technician account(s) loaded."
                                );

                            } catch (Exception ex) {
                                statusLabel.setText(
                                        "Unable to read technician records: " +
                                        ex.getMessage()
                                );
                            }
                        })
                );
    }


private void showSelected(JsonNode technician) {
    boolean selected = technician != null;

    saveButton.setDisable(!selected);
    statusButton.setDisable(!selected);

    if (!selected) {
        fullName.clear();
        email.clear();
        phone.clear();
        specialization.clear();
        skills.clear();
        qualifications.clear();
        experience.clear();
        workloadDetails.clear();

        statusLabel.setText("Select a technician.");
        return;
    }

    fullName.setText(technician.path("fullName").asText(""));
    email.setText(technician.path("email").asText(""));
    phone.setText(technician.path("phoneNumber").asText(""));

    specialization.setText(
            technician.path("specialization").asText("")
    );

    skills.setText(
            technician.path("skills").asText("")
    );

    qualifications.setText(
            technician.path("qualifications").asText("")
    );

    experience.setText(
            technician.path("experience").asText("")
    );

    boolean active = technician.path("active").asBoolean();

    statusButton.setText(
            active ? "Deactivate technician" : "Activate technician"
    );

    workloadDetails.setText(
            "Username: " + value(technician, "username") + "\n" +
            "Total assigned jobs: " +
            value(technician, "totalAssigned") + "\n" +
            "Active workload: " +
            value(technician, "activeWorkload") + "\n" +
            "Account status: " + (active ? "ACTIVE" : "INACTIVE")
    );

    statusLabel.setText(
            "Selected technician ID: " +
            technician.path("id").asText()
    );
}



private void saveChanges() {
    JsonNode selected = table.getSelectionModel()
            .getSelectedItem();

    if (selected == null) {
        return;
    }

    String name = fullName.getText().trim();
    String technicianEmail = email.getText().trim();

    if (name.isBlank()) {
        statusLabel.setText("Full name is required.");
        return;
    }

    if (technicianEmail.isBlank()) {
        statusLabel.setText("Email address is required.");
        return;
    }

    try {
        String body = mapper.writeValueAsString(Map.of(
                "fullName", name,
                "email", technicianEmail,
                "phoneNumber", phone.getText().trim(),
                "specialization", specialization.getText().trim(),
                "skills", skills.getText().trim(),
                "qualifications", qualifications.getText().trim(),
                "experience", experience.getText().trim()
        ));

        saveButton.setDisable(true);
        statusLabel.setText("Saving technician information...");

        api.put(
                "/api/technicians/" +
                selected.path("id").asLong(),
                body
        ).whenComplete((response, error) ->
                Platform.runLater(() -> {
                    saveButton.setDisable(false);

                    if (error != null) {
                        showError(
                                "Could not save technician information",
                                error
                        );
                        return;
                    }

                    statusLabel.setText(
                            "Technician account and professional skills " +
                            "saved successfully."
                    );

                    refresh();
                })
        );

    } catch (Exception ex) {
        statusLabel.setText(
                "Could not prepare update: " + ex.getMessage()
        );
    }
}


    private void changeStatus() {
        JsonNode selected = table.getSelectionModel()
                .getSelectedItem();

        if (selected == null) return;

        boolean currentlyActive =
                selected.path("active").asBoolean();

        String action = currentlyActive
                ? "deactivate" : "activate";

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Are you sure you want to " + action +
                " technician " +
                selected.path("fullName").asText() + "?",
                ButtonType.YES,
                ButtonType.NO
        );

        confirmation.setHeaderText("Confirm account status change");

        if (confirmation.showAndWait().orElse(ButtonType.NO)
                != ButtonType.YES) {
            return;
        }

        statusButton.setDisable(true);

        String body = "{\"active\":" + !currentlyActive + "}";

        api.put(
                "/api/technicians/" +
                selected.path("id").asLong() + "/status",
                body
        ).whenComplete((response, error) ->
                Platform.runLater(() -> {
                    statusButton.setDisable(false);

                    if (error != null) {
                        showError("Could not change account status", error);
                        return;
                    }

                    statusLabel.setText(
                            "Technician account status updated."
                    );
                    refresh();
                })
        );
    }

    private String value(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() || value.asText().isBlank()
                ? "Not provided"
                : value.asText();
    }

    private void showError(String heading, Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Technician Management");
        alert.setHeaderText(heading);
        alert.setContentText(cause.getMessage());
        alert.showAndWait();

        statusLabel.setText(heading + ": " + cause.getMessage());
    }
}
