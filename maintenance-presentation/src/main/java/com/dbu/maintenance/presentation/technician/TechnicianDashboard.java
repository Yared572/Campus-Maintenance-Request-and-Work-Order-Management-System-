
package com.dbu.maintenance.presentation.technician;

import com.dbu.maintenance.presentation.shared.ApiClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletionException;

public class TechnicianDashboard {

    private final Stage stage;
    private final ApiClient api;
    private final JsonNode profile;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Button logoutButton;

    // Maintenance jobs
    private final ObservableList<JsonNode> jobs =
            FXCollections.observableArrayList();

    private final FilteredList<JsonNode> filteredJobs =
            new FilteredList<>(jobs, job -> true);

    private final SortedList<JsonNode> sortedJobs =
            new SortedList<>(filteredJobs);

    // Search and filters
    private final TextField searchField = new TextField();

    private final ComboBox<String> statusFilter = new ComboBox<>();
    private final ComboBox<String> priorityFilter = new ComboBox<>();
    private final ComboBox<String> sortOption = new ComboBox<>();
    private final ComboBox<String> sortDirection = new ComboBox<>();

    private final Label filterMessage = new Label();

    // Job table and details
    private final TableView<JsonNode> table = new TableView<>();
    private final TextArea details = new TextArea();
    private final TextField note = new TextField();

    // Summary cards
    private final Label assignedCount = new Label("0");
    private final Label acceptedCount = new Label("0");
    private final Label progressCount = new Label("0");
    private final Label onHoldCount = new Label("0");
    private final Label pendingVerificationCount = new Label("0");
    private final Label completedCount = new Label("0");

    private final Label message =
            new Label("Loading assigned jobs...");

    // Page navigation
    private final StackPane pageContainer = new StackPane();

   private Button assignedWorkNavButton;
private Button profileNavButton;
private Button availabilityNavButton;

    private VBox assignedWorkPage;
    private VBox technicianProfilePage;

    private boolean profileLoaded = false;

    // Professional profile fields
    // Professional profile fields
private final TextField fullNameField = new TextField();
private final ComboBox<String> availabilityStatusField =
        new ComboBox<>();

private final TextField workingDaysField =
        new TextField();

private final TextField workStartTimeField =
        new TextField();

private final TextField workEndTimeField =
        new TextField();
private final Button saveAvailabilityButton =
        new Button("Save Availability");

private final Button refreshAvailabilityButton =
        new Button("Refresh");

private final Label availabilityMessage =
        new Label();
private final TextField phoneNumberField = new TextField();
    private final TextField specializationField = new TextField();

    private final TextArea skillsField = new TextArea();
    private final TextArea qualificationsField = new TextArea();
    private final TextArea experienceField = new TextArea();

    private final Label profileMessage =
            new Label("Open your profile to load your information.");

    private final Button saveProfileButton =
            new Button("Save Profile");

    private final Button refreshProfileButton =
            new Button("Refresh Profile");

    public TechnicianDashboard(
        Stage stage,
        ApiClient api,
        JsonNode profile,
        Button logoutButton
) {
    this.stage = stage;
    this.api = api;
    this.profile = profile;
    this.logoutButton = logoutButton;
}

    // =========================================================
    // MAIN WINDOW
    // =========================================================

    public void show() {

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #f3f6fb;");

        root.setTop(createHeader());
        root.setLeft(createSidebar());
        root.setCenter(pageContainer);

        Scene scene = new Scene(root, 1250, 780);

        stage.setTitle(
                "Campus Maintenance | Technician Dashboard"
        );

        stage.setMinWidth(1000);
        stage.setMinHeight(650);
        stage.setScene(scene);
        stage.show();

        showAssignedWorkPage();
        loadJobs();
    }

    // =========================================================
    // PAGE NAVIGATION
    // =========================================================

    private void showAssignedWorkPage() {

        if (assignedWorkPage == null) {
            assignedWorkPage = createMainContent();
        }

        displayPage(assignedWorkPage);
        updateSidebarSelection(true);
    }

    private void showTechnicianProfilePage() {

        if (technicianProfilePage == null) {

            Label heading = new Label(
                    "My Professional Profile"
            );

            heading.setStyle(
                    "-fx-font-size: 25px;" +
                    "-fx-font-weight: bold;" +
                    "-fx-text-fill: #1b2e45;"
            );

            Label subtitle = new Label(
                    "Maintain your professional skills, qualifications, " +
                    "specialization and experience."
            );

            subtitle.setStyle(
                    "-fx-text-fill: #68798d;"
            );

            technicianProfilePage = new VBox(
                    16,
                    heading,
                    subtitle,
                    createTechnicianProfileSection()
            );

            technicianProfilePage.setPadding(
                    new Insets(25)
            );

            technicianProfilePage.setFillWidth(true);
        }

        displayPage(technicianProfilePage);
        updateSidebarSelection(false);

               if (!profileLoaded) {
            loadTechnicianProfile();
        }
    }

    private void showTechnicianAvailabilityPage() {

    Label heading = new Label("My Availability");

    heading.setStyle(
            "-fx-font-size: 25px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #1b2e45;"
    );

    Label subtitle = new Label(
            "Manage your availability status, working days " +
            "and working hours."
    );

    subtitle.setStyle("-fx-text-fill: #68798d;");

    VBox page = new VBox(
            16,
            heading,
            subtitle,
            createTechnicianAvailabilitySection()
    );

    page.setPadding(new Insets(25));
    page.setFillWidth(true);

    displayPage(page);
    updateSidebarSelection(false);

    loadTechnicianAvailability();
}

    private void displayPage(Region page) {

        ScrollPane scrollPane = new ScrollPane();

        scrollPane.setContent(page);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.setPannable(true);

        scrollPane.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );

        scrollPane.setVbarPolicy(
                ScrollPane.ScrollBarPolicy.AS_NEEDED
        );

        scrollPane.setStyle(
                "-fx-background: #f3f6fb;" +
                "-fx-background-color: #f3f6fb;"
        );

        pageContainer.getChildren().setAll(scrollPane);
    }

    private void updateSidebarSelection(
            boolean assignedWorkSelected
    ) {

        if (assignedWorkNavButton != null) {
            assignedWorkNavButton.setStyle(
                    sidebarButtonStyle(assignedWorkSelected)
            );
        }

        if (profileNavButton != null) {
            profileNavButton.setStyle(
                    sidebarButtonStyle(!assignedWorkSelected)
            );
        }
    }

    // =========================================================
    // HEADER
    // =========================================================

    private HBox createHeader() {

        String fullName = profile.path("fullName")
                .asText("Technician");

        Label brand = new Label(
                "CAMPUS MAINTENANCE"
        );

        brand.setStyle(
                "-fx-font-size: 19px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: white;"
        );

        Label role = new Label("TECHNICIAN");

        role.setStyle(
                "-fx-background-color: #244c78;" +
                "-fx-text-fill: white;" +
                "-fx-padding: 7 12;" +
                "-fx-background-radius: 15;"
        );

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label account = new Label(
                "Welcome, " + fullName
        );

        account.setStyle(
                "-fx-text-fill: white;" +
                "-fx-font-size: 14px;"
        );

        HBox header = new HBox(
        18,
        brand,
        role,
        spacer,
        account,
        logoutButton
);

        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(
                new Insets(18, 25, 18, 25)
        );

        header.setStyle(
                "-fx-background-color: #15365b;"
        );

        return header;
    }

    // =========================================================
    // SIDEBAR
    // =========================================================

    private VBox createSidebar() {

        Label menuTitle = new Label("WORKSPACE");

        menuTitle.setStyle(
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #8da2bb;" +
                "-fx-font-size: 11px;"
        );

        assignedWorkNavButton = new Button(
                "Assigned Maintenance Work"
        );

        assignedWorkNavButton.setMaxWidth(
                Double.MAX_VALUE
        );

        assignedWorkNavButton.setWrapText(true);

        assignedWorkNavButton.setOnAction(
                event -> showAssignedWorkPage()
        );

        profileNavButton = new Button(
                "My Professional Profile"
        );

        profileNavButton.setMaxWidth(
                Double.MAX_VALUE
        );

        profileNavButton.setWrapText(true);

        profileNavButton.setOnAction(
                event -> showTechnicianProfilePage()
        );
        availabilityNavButton = new Button(
        "My Availability"
);

availabilityNavButton.setMaxWidth(
        Double.MAX_VALUE
);

availabilityNavButton.setWrapText(true);

availabilityNavButton.setOnAction(
        event -> showTechnicianAvailabilityPage()
);

        availabilityNavButton = new Button(
        "My Availability"
);

availabilityNavButton.setMaxWidth(
        Double.MAX_VALUE
);

availabilityNavButton.setWrapText(true);

availabilityNavButton.setOnAction(
        event -> showTechnicianAvailabilityPage()
);

        Button refresh = new Button("Refresh Jobs");

        refresh.setMaxWidth(Double.MAX_VALUE);

        refresh.setStyle(
                sidebarButtonStyle(false)
        );

        refresh.setOnAction(
                event -> loadJobs()
        );

        Label information = new Label(
                "Manage your assigned maintenance work " +
                "and professional information."
        );

        information.setWrapText(true);

        information.setStyle(
                "-fx-text-fill: #a9bbcf;" +
                "-fx-font-size: 12px;"
        );

VBox sidebar = new VBox(
        16,
        menuTitle,
        assignedWorkNavButton,
        profileNavButton,
        availabilityNavButton,
        refresh,
        new Separator(),
        information
);
        sidebar.setPadding(
                new Insets(25, 15, 25, 15)
        );

        sidebar.setPrefWidth(220);

        sidebar.setStyle(
                "-fx-background-color: #1c2f47;"
        );

        return sidebar;
    }

    private String sidebarButtonStyle(boolean selected) {

        return
                "-fx-background-color: " +
                (selected ? "#315d89" : "transparent") + ";" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 13px;" +
                "-fx-alignment: CENTER_LEFT;" +
                "-fx-padding: 12 14;" +
                "-fx-background-radius: 7;";
    }

    // =========================================================
    // ASSIGNED MAINTENANCE WORK PAGE
    // =========================================================

    private VBox createMainContent() {

        Label heading = new Label(
                "Technician Dashboard"
        );

        heading.setStyle(
                "-fx-font-size: 25px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #1b2e45;"
        );

        Label subtitle = new Label(
                "Monitor your assigned maintenance work " +
                "and update progress."
        );

        subtitle.setStyle(
                "-fx-text-fill: #68798d;"
        );

        // Summary cards
        HBox firstSummaryRow = new HBox(
                14,
                summaryCard(
                        "Assigned Jobs",
                        assignedCount,
                        "#e9f1fc"
                ),
                summaryCard(
                        "Accepted",
                        acceptedCount,
                        "#e8f5f0"
                ),
                summaryCard(
                        "In Progress",
                        progressCount,
                        "#fff3df"
                )
        );

        HBox secondSummaryRow = new HBox(
                14,
                summaryCard(
                        "On Hold",
                        onHoldCount,
                        "#fceaea"
                ),
                summaryCard(
                        "Pending Verification",
                        pendingVerificationCount,
                        "#f0eafd"
                ),
                summaryCard(
                        "Completed",
                        completedCount,
                        "#e9f5e9"
                )
        );

        firstSummaryRow.setMaxWidth(
                Double.MAX_VALUE
        );

        secondSummaryRow.setMaxWidth(
                Double.MAX_VALUE
        );

        VBox summary = new VBox(
                14,
                firstSummaryRow,
                secondSummaryRow
        );

        // Job table
        configureTable();

        VBox filters = createFilterControls();

        Label jobsHeading = new Label(
                "My Assigned Maintenance Jobs"
        );

        jobsHeading.setStyle(
                "-fx-font-size: 17px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #20354e;"
        );

        // IMPORTANT: Give the table a visible size.
        table.setMinHeight(280);
        table.setPrefHeight(380);

        table.setMaxWidth(Double.MAX_VALUE);

        // Job details
        Label detailsHeading = new Label(
                "Job Details and Work Actions"
        );

        detailsHeading.setStyle(
                "-fx-font-size: 17px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #20354e;"
        );

        details.setEditable(false);
        details.setWrapText(true);

        details.setPromptText(
                "Select a maintenance job from the table " +
                "to view its details."
        );

        details.setPrefRowCount(6);
        details.setPrefHeight(160);
        details.setMinHeight(130);

        details.setStyle(
                "-fx-control-inner-background: white;" +
                "-fx-background-color: white;"
        );

        // Work note
        note.setPromptText(
                "Add a work note (required when placing work on hold)"
        );

        note.setMaxWidth(Double.MAX_VALUE);
        note.setPrefHeight(38);

        // Workflow actions
        Button acceptButton = actionButton(
                "Accept",
                "ACCEPT"
        );

        Button startButton = actionButton(
                "Start",
                "START"
        );

        Button holdButton = actionButton(
                "Hold",
                "HOLD"
        );

        Button resumeButton = actionButton(
                "Resume",
                "RESUME"
        );

        Button submitButton = actionButton(
                "Submit for Verification",
                "SUBMIT"
        );

        FlowPane actions = new FlowPane(
                8,
                8,
                acceptButton,
                startButton,
                holdButton,
                resumeButton,
                submitButton
        );

        actions.setAlignment(Pos.CENTER_LEFT);
        actions.setPrefWrapLength(850);

        message.setWrapText(true);

        message.setStyle(
                "-fx-text-fill: #52677e;"
        );

        // Keep ALL dashboard sections in this page.
        VBox content = new VBox(
                14,
                heading,
                subtitle,
                message,
                summary,
                jobsHeading,
                filters,
                table,
                detailsHeading,
                details,
                note,
                actions
        );

        content.setPadding(
                new Insets(25)
        );

        content.setSpacing(14);
        content.setFillWidth(true);

        content.setMinWidth(0);

        return content;
    }

    // =========================================================
    // PROFESSIONAL PROFILE PAGE
    // =========================================================

    private VBox createTechnicianProfileSection() {

fullNameField.setStyle(
        "-fx-background-color: #eef2f7;" +
        "-fx-text-fill: #34495e;"
);

        phoneNumberField.setPromptText(
                "Enter phone number"
        );

        specializationField.setPromptText(
                "e.g. Electrical Maintenance"
        );

        skillsField.setPromptText(
                "Describe your technical and practical skills"
        );

        skillsField.setPrefRowCount(3);
        skillsField.setWrapText(true);

        qualificationsField.setPromptText(
                "List relevant certificates, diplomas, or qualifications"
        );

        qualificationsField.setPrefRowCount(3);
        qualificationsField.setWrapText(true);

        experienceField.setPromptText(
                "Describe your relevant work experience"
        );

        experienceField.setPrefRowCount(3);
        experienceField.setWrapText(true);

        GridPane fields = new GridPane();

        fields.setHgap(18);
        fields.setVgap(14);

        ColumnConstraints firstColumn =
                new ColumnConstraints();

        firstColumn.setPercentWidth(50);
        firstColumn.setHgrow(Priority.ALWAYS);

        ColumnConstraints secondColumn =
                new ColumnConstraints();

        secondColumn.setPercentWidth(50);
        secondColumn.setHgrow(Priority.ALWAYS);

        fields.getColumnConstraints().addAll(
                firstColumn,
                secondColumn
        );

        fields.add(
        profileField(
                "Full Name",
                fullNameField
        ),
        0,
        0
);
GridPane.setColumnSpan(fields.getChildren().get(
        fields.getChildren().size() - 1
), 2);

fields.add(
        profileField(
                "Phone Number",
                phoneNumberField
        ),
        0,
        1
);
       fields.add(
        profileField(
                "Specialization",
                specializationField
        ),
        1,
        1
);

        VBox skillsBox = profileField(
                "Skills",
                skillsField
        );

        fields.add(skillsBox, 0, 2);
        GridPane.setColumnSpan(skillsBox, 2);

        VBox qualificationsBox = profileField(
                "Qualifications",
                qualificationsField
        );

       fields.add(qualificationsBox, 0, 3);
        GridPane.setColumnSpan(qualificationsBox, 2);

        VBox experienceBox = profileField(
                "Experience",
                experienceField
        );

       fields.add(experienceBox, 0, 4);
        GridPane.setColumnSpan(experienceBox, 2);

        saveProfileButton.setStyle(
                "-fx-background-color: #244e78;" +
                "-fx-text-fill: white;" +
                "-fx-font-weight: bold;" +
                "-fx-padding: 9 16;"
        );

        refreshProfileButton.setStyle(
                "-fx-background-color: #e8eef5;" +
                "-fx-text-fill: #203b59;" +
                "-fx-padding: 9 16;"
        );

        saveProfileButton.setOnAction(
                event -> saveTechnicianProfile()
        );

        refreshProfileButton.setOnAction(
                event -> loadTechnicianProfile()
        );

        profileMessage.setWrapText(true);

        profileMessage.setStyle(
                "-fx-text-fill: #52677e;"
        );

        HBox buttons = new HBox(
                10,
                saveProfileButton,
                refreshProfileButton
        );

        buttons.setAlignment(
                Pos.CENTER_LEFT
        );

        VBox panel = new VBox(
                16,
                fields,
                buttons,
                profileMessage
        );

        panel.setPadding(
                new Insets(20)
        );

        panel.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #dbe4ee;" +
                "-fx-border-radius: 8;"
        );

        return panel;
    }

    private VBox profileField(
            String labelText,
            Control input
    ) {

        Label label = new Label(labelText);

        label.setStyle(
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #344b63;"
        );

        input.setMaxWidth(
                Double.MAX_VALUE
        );

        if (input instanceof TextField textField) {
            textField.setPrefHeight(38);
        }

        return new VBox(
                6,
                label,
                input
        );
    }

    // =========================================================
    // SUMMARY CARDS
    // =========================================================

    private VBox summaryCard(
            String title,
            Label value,
            String background
    ) {

        Label heading = new Label(title);

        heading.setStyle(
                "-fx-text-fill: #61748b;" +
                "-fx-font-size: 12px;"
        );

        value.setStyle(
                "-fx-font-size: 25px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #203b59;"
        );

        VBox card = new VBox(
                9,
                heading,
                value
        );

        card.setPadding(
                new Insets(16)
        );

        card.setBackground(
                new Background(
                        new BackgroundFill(
                                Color.web(background),
                                new CornerRadii(9),
                                Insets.EMPTY
                        )
                )
        );

        HBox.setHgrow(
                card,
                Priority.ALWAYS
        );

        card.setMaxWidth(
                Double.MAX_VALUE
        );

        return card;
    }

    // =========================================================
    // SEARCH, FILTERS AND SORTING
    // =========================================================

    private VBox createFilterControls() {

        searchField.setPromptText(
                "Search request number or title..."
        );

        searchField.setPrefWidth(260);

        statusFilter.getItems().setAll(
                "All Statuses",
                "PENDING",
                "APPROVED",
                "ASSIGNED",
                "ACCEPTED",
                "IN_PROGRESS",
                "ON_HOLD",
                "PENDING_VERIFICATION",
                "COMPLETED",
                "REJECTED",
                "REOPENED"
        );

        statusFilter.setValue("All Statuses");

        priorityFilter.getItems().setAll(
                "All Priorities",
                "NORMAL",
                "HIGH",
                "URGENT"
        );

        priorityFilter.setValue("All Priorities");

        sortOption.getItems().setAll(
                "Assignment Date",
                "Priority",
                "Status"
        );

        sortOption.setValue("Assignment Date");

        sortDirection.getItems().setAll(
                "Newest First",
                "Oldest First"
        );

        sortDirection.setValue("Newest First");

        searchField.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        applyFiltersAndSorting()
        );

        statusFilter.setOnAction(
                event -> applyFiltersAndSorting()
        );

        priorityFilter.setOnAction(
                event -> applyFiltersAndSorting()
        );

        sortOption.setOnAction(
                event -> applyFiltersAndSorting()
        );

        sortDirection.setOnAction(
                event -> applyFiltersAndSorting()
        );

        filterMessage.setStyle(
                "-fx-text-fill: #68798d;"
        );

        FlowPane controls = new FlowPane(
                10,
                10,
                searchField,
                statusFilter,
                priorityFilter,
                sortOption,
                sortDirection
        );

        controls.setAlignment(
                Pos.CENTER_LEFT
        );

        controls.setPadding(
                new Insets(8, 0, 8, 0)
        );

        return new VBox(
                6,
                controls,
                filterMessage
        );
    }

    private void applyFiltersAndSorting() {

        String search = searchField.getText() == null
                ? ""
                : searchField.getText()
                        .trim()
                        .toLowerCase(Locale.ROOT);

        String selectedStatus = statusFilter.getValue();
        String selectedPriority = priorityFilter.getValue();

        filteredJobs.setPredicate(job -> {

            String requestNumber = job.path("requestNumber")
                    .asText("")
                    .toLowerCase(Locale.ROOT);

            String title = job.path("title")
                    .asText("")
                    .toLowerCase(Locale.ROOT);

            String status = job.path("status").asText("");
            String priority = job.path("priority").asText("");

            boolean matchesSearch =
                    search.isBlank()
                    || requestNumber.contains(search)
                    || title.contains(search);

            boolean matchesStatus =
                    selectedStatus == null
                    || selectedStatus.equals("All Statuses")
                    || selectedStatus.equals(status);

            boolean matchesPriority =
                    selectedPriority == null
                    || selectedPriority.equals("All Priorities")
                    || selectedPriority.equals(priority);

            return matchesSearch
                    && matchesStatus
                    && matchesPriority;
        });

        boolean descending =
                "Newest First".equals(sortDirection.getValue());

        Comparator<JsonNode> comparator;

        String selectedSort = sortOption.getValue();

        if ("Priority".equals(selectedSort)) {

            comparator = Comparator.comparingInt(
                    job -> priorityRank(
                            job.path("priority").asText("")
                    )
            );

            if (descending) {
                comparator = comparator.reversed();
            }

        } else if ("Status".equals(selectedSort)) {

            comparator = Comparator.comparing(
                    job -> job.path("status").asText("")
            );

            if (descending) {
                comparator = comparator.reversed();
            }

        } else {

            Comparator<Instant> dateComparator =
                    descending
                    ? Comparator.nullsLast(
                            Comparator.reverseOrder()
                    )
                    : Comparator.nullsLast(
                            Comparator.naturalOrder()
                    );

            comparator = Comparator.comparing(
                    this::assignmentInstant,
                    dateComparator
            );
        }

        sortedJobs.setComparator(comparator);

        filterMessage.setText(
                filteredJobs.size()
                + " of "
                + jobs.size()
                + " job(s) displayed."
        );

        updateTablePlaceholder();
    }

    private int priorityRank(String priority) {

        return switch (priority) {
            case "URGENT" -> 0;
            case "HIGH" -> 1;
            case "NORMAL" -> 2;
            default -> 3;
        };
    }

    private Instant assignmentInstant(JsonNode job) {

        String value = job.path("assignedAt").asText("");

        if (value.isBlank()
                || "null".equalsIgnoreCase(value)) {
            return null;
        }

        try {
            return Instant.parse(value);
        } catch (Exception exception) {
            return null;
        }
    }

    private void updateTablePlaceholder() {

        if (jobs.isEmpty()) {

            table.setPlaceholder(
                    new Label(
                            "No maintenance jobs have been assigned to you yet."
                    )
            );

        } else if (filteredJobs.isEmpty()) {

            table.setPlaceholder(
                    new Label(
                            "No jobs match your search or selected filters."
                    )
            );
        }
    }

    // =========================================================
    // JOB TABLE
    // =========================================================

    private void configureTable() {

        TableColumn<JsonNode, String> number =
                column("Request No.", "requestNumber");

        TableColumn<JsonNode, String> title =
                column("Title", "title");

        TableColumn<JsonNode, String> category =
                column("Category", "category");

        TableColumn<JsonNode, String> location =
                new TableColumn<>("Location");

        location.setCellValueFactory(cell -> {

            JsonNode job = cell.getValue();

            String building = job.path("building").asText("");
            String room = job.path("room").asText("");

            return new SimpleStringProperty(
                    building
                    + (room.isBlank() ? "" : " / " + room)
            );
        });

        TableColumn<JsonNode, String> assignedDate =
                new TableColumn<>("Assigned Date");

        assignedDate.setCellValueFactory(cell -> {

            Instant assigned =
                    assignmentInstant(cell.getValue());

            String display = assigned == null
                    ? "Unavailable"
                    : DateTimeFormatter
                            .ofPattern("dd MMM yyyy, HH:mm")
                            .withZone(ZoneId.systemDefault())
                            .format(assigned);

            return new SimpleStringProperty(display);
        });

        TableColumn<JsonNode, String> priority =
                column("Priority", "priority");

        TableColumn<JsonNode, String> status =
                column("Status", "status");

        status.setCellFactory(col ->
                new TableCell<>() {

                    @Override
                    protected void updateItem(
                            String value,
                            boolean empty
                    ) {

                        super.updateItem(value, empty);

                        if (empty
                                || value == null
                                || value.isBlank()) {

                            setText(null);
                            setStyle("");
                            return;
                        }

                        setText(
                                value.replace("_", " ")
                        );

                        String color = switch (value) {
                            case "ASSIGNED" -> "#2563eb";
                            case "ACCEPTED" -> "#0d9488";
                            case "IN_PROGRESS" -> "#16a34a";
                            case "ON_HOLD" -> "#d97706";
                            case "PENDING_VERIFICATION" -> "#7c3aed";
                            case "COMPLETED" -> "#15803d";
                            case "REJECTED" -> "#dc2626";
                            default -> "#64748b";
                        };

                        setStyle(
                                "-fx-text-fill: " + color + ";" +
                                "-fx-font-weight: bold;"
                        );
                    }
                }
        );

        table.getColumns().setAll(
                number,
                title,
                category,
                location,
                assignedDate,
                priority,
                status
        );

        table.setItems(sortedJobs);

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        );

        table.setPlaceholder(
                new Label(
                        "No maintenance jobs assigned yet."
                )
        );

        table.getSelectionModel()
                .selectedItemProperty()
                .addListener(
                        (observable, oldJob, newJob) -> {

                            if (newJob != null) {
                                showJobDetails(newJob);
                            } else {
                                details.clear();
                            }
                        }
                );
    }

    private TableColumn<JsonNode, String> column(
            String heading,
            String field
    ) {

        TableColumn<JsonNode, String> column =
                new TableColumn<>(heading);

        column.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        cell.getValue()
                                .path(field)
                                .asText("")
                )
        );

        return column;
    }

    // =========================================================
    // LOAD ASSIGNED JOBS
    // =========================================================

    private void loadJobs() {

        message.setText(
                "Loading assigned maintenance jobs..."
        );

        api.get("/api/requests")
                .whenComplete((response, error) ->

                        Platform.runLater(() -> {

                            if (error != null) {

                                message.setText(
                                        "Unable to load jobs: "
                                        + errorMessage(error)
                                );

                                return;
                            }

                            try {

                                JsonNode result =
                                        mapper.readTree(response);

                                if (!result.isArray()) {
                                    throw new IllegalStateException(
                                            "Unexpected maintenance request response."
                                    );
                                }

                                // Remember selected job.
                                JsonNode selectedJob =
                                        table.getSelectionModel()
                                                .getSelectedItem();

                                long selectedJobId =
                                        selectedJob == null
                                        ? -1
                                        : selectedJob.path("id")
                                                .asLong(-1);

                                // Replace job data.
                                jobs.setAll();

                                result.forEach(jobs::add);

                                // Apply filters and sorting.
                                applyFiltersAndSorting();

                                // Restore selection if still visible.
                                boolean selectionRestored = false;

                                if (selectedJobId != -1) {

                                    for (JsonNode job : sortedJobs) {

                                        if (job.path("id")
                                                .asLong(-2) == selectedJobId) {

                                            table.getSelectionModel()
                                                    .select(job);

                                            selectionRestored = true;
                                            break;
                                        }
                                    }
                                }

                                if (!selectionRestored) {
                                    table.getSelectionModel().clearSelection();
                                    details.clear();
                                }

                                updateSummary();
                                updateTablePlaceholder();

                                message.setText(
                                        jobs.isEmpty()
                                        ? "No jobs have been assigned to your account."
                                        : jobs.size()
                                                + " job(s) loaded successfully."
                                );

                            } catch (Exception exception) {

                                message.setText(
                                        "Could not read jobs: "
                                        + exception.getMessage()
                                );
                            }
                        })
                );
    }

    // =========================================================
    // JOB SUMMARY
    // =========================================================

    private void updateSummary() {

        int assigned = 0;
        int accepted = 0;
        int inProgress = 0;
        int onHold = 0;
        int pendingVerification = 0;
        int completed = 0;

        for (JsonNode job : jobs) {

            String status = job.path("status").asText();

            switch (status) {

                case "ASSIGNED" -> assigned++;
                case "ACCEPTED" -> accepted++;
                case "IN_PROGRESS" -> inProgress++;
                case "ON_HOLD" -> onHold++;
                case "PENDING_VERIFICATION" -> pendingVerification++;
                case "COMPLETED" -> completed++;

                default -> {
                    // Other statuses are not included in these cards.
                }
            }
        }

        assignedCount.setText(String.valueOf(assigned));
        acceptedCount.setText(String.valueOf(accepted));
        progressCount.setText(String.valueOf(inProgress));
        onHoldCount.setText(String.valueOf(onHold));

        pendingVerificationCount.setText(
                String.valueOf(pendingVerification)
        );

        completedCount.setText(
                String.valueOf(completed)
        );
    }

    // =========================================================
    // JOB DETAILS
    // =========================================================

    private void showJobDetails(JsonNode job) {

        details.setText(
                "Request Number: " + value(job, "requestNumber") + "\n" +
                "Title: " + value(job, "title") + "\n" +
                "Description: " + value(job, "description") + "\n" +
                "Category: " + value(job, "category") + "\n" +
                "Building: " + value(job, "building") + "\n" +
                "Room: " + value(job, "room") + "\n" +
                "Priority: " + value(job, "priority") + "\n" +
                "Status: " + value(job, "status") + "\n" +
                "Instructions: " + value(job, "instructions")
        );
    }

    private String value(
            JsonNode job,
            String field
    ) {

        JsonNode fieldValue = job.path(field);

        if (fieldValue.isMissingNode()
                || fieldValue.isNull()
                || fieldValue.asText().isBlank()) {

            return "Not provided";
        }

        return fieldValue.asText();
    }

    // =========================================================
    // WORKFLOW ACTIONS
    // =========================================================

    private Button actionButton(
            String label,
            String action
    ) {

        Button button = new Button(label);

        button.setStyle(
                "-fx-background-color: #244e78;" +
                "-fx-text-fill: white;" +
                "-fx-padding: 9 12;" +
                "-fx-background-radius: 5;"
        );

        button.setOnAction(
                event -> applyAction(action)
        );

        return button;
    }

    private void applyAction(String action) {

        JsonNode selected =
                table.getSelectionModel().getSelectedItem();

        if (selected == null) {

            message.setText(
                    "Select a maintenance job first."
            );

            return;
        }

        long id = selected.path("id").asLong(-1);

        if (id < 0) {

            message.setText(
                    "The selected job has an invalid ID."
            );

            return;
        }

        String workNote = note.getText().trim();

        if ("HOLD".equals(action)
                && workNote.isBlank()) {

            message.setText(
                    "A note is required when placing work on hold."
            );

            return;
        }

        String body;

        try {

            body = mapper.createObjectNode()
                    .put("text", workNote)
                    .toString();

        } catch (Exception exception) {

            message.setText(
                    "Could not prepare the action."
            );

            return;
        }

        message.setText(
                "Submitting " + action + " action..."
        );

        api.post(
                "/api/requests/" + id
                + "/progress?action=" + action,
                body
        ).whenComplete((response, error) ->

                Platform.runLater(() -> {

                    if (error != null) {

                        message.setText(
                                "Action failed: "
                                + errorMessage(error)
                        );

                    } else {

                        message.setText(
                                action
                                + " action completed successfully."
                        );

                        note.clear();
                        loadJobs();
                    }
                })
        );
    }

    // =========================================================
    // LOAD TECHNICIAN PROFILE
    // =========================================================

    private void loadTechnicianProfile() {

        profileMessage.setText(
                "Loading technician profile..."
        );

        saveProfileButton.setDisable(true);
        refreshProfileButton.setDisable(true);

        api.get("/api/technician/profile")
                .whenComplete((response, error) ->

                        Platform.runLater(() -> {

                            if (error != null) {

                                profileMessage.setText(
                                        "Unable to load profile: "
                                        + errorMessage(error)
                                );

                                saveProfileButton.setDisable(false);
                                refreshProfileButton.setDisable(false);

                                return;
                            }

                            try {

                                JsonNode result =
                                        mapper.readTree(response);

                                populateTechnicianProfile(result);

                                profileLoaded = true;

                                profileMessage.setText(
                                        "Technician profile loaded successfully."
                                );

                            } catch (Exception exception) {

                                profileMessage.setText(
                                        "Could not read profile: "
                                        + exception.getMessage()
                                );

                            } finally {

                                saveProfileButton.setDisable(false);
                                refreshProfileButton.setDisable(false);
                            }
                        })
                );
    }
    private void loadTechnicianAvailability() {

    availabilityMessage.setText(
            "Loading technician availability..."
    );

    saveAvailabilityButton.setDisable(true);
    refreshAvailabilityButton.setDisable(true);

    api.get("/api/technician/availability")
            .whenComplete((response, error) ->

                    Platform.runLater(() -> {

                        if (error != null) {

                            availabilityMessage.setText(
                                    "Unable to load availability: "
                                    + errorMessage(error)
                            );

                            saveAvailabilityButton.setDisable(false);
                            refreshAvailabilityButton.setDisable(false);

                            return;
                        }

                        try {

                            JsonNode result =
                                    mapper.readTree(response);

                            availabilityStatusField.setValue(
                                    result.path("availabilityStatus")
                                            .asText("AVAILABLE")
                            );

                            workingDaysField.setText(
                                    result.path("workingDays").asText("")
                            );

                            workStartTimeField.setText(
                                    result.path("workStartTime").asText("")
                            );

                            workEndTimeField.setText(
                                    result.path("workEndTime").asText("")
                            );

                            availabilityMessage.setText(
                                    "Technician availability loaded successfully."
                            );

                        } catch (Exception exception) {

                            availabilityMessage.setText(
                                    "Could not read availability: "
                                    + exception.getMessage()
                            );

                        } finally {

                            saveAvailabilityButton.setDisable(false);
                            refreshAvailabilityButton.setDisable(false);
                        }
                    })
            );
}
private VBox createTechnicianAvailabilitySection() {

    Label sectionTitle = new Label("Availability Settings");
    sectionTitle.setStyle(
            "-fx-font-size: 18px;" +
            "-fx-font-weight: bold;"
    );

    availabilityStatusField.getItems().setAll(
            "AVAILABLE",
            "UNAVAILABLE"
    );

    availabilityStatusField.setPromptText(
            "Select availability status"
    );

    workingDaysField.setPromptText(
            "MONDAY, TUESDAY, WEDNESDAY"
    );

    workStartTimeField.setPromptText("08:00");
    workEndTimeField.setPromptText("17:00");

    GridPane form = new GridPane();
    form.setHgap(15);
    form.setVgap(15);

    form.add(new Label("Availability Status:"), 0, 0);
    form.add(availabilityStatusField, 1, 0);

    form.add(new Label("Working Days:"), 0, 1);
    form.add(workingDaysField, 1, 1);

    form.add(new Label("Work Start Time:"), 0, 2);
    form.add(workStartTimeField, 1, 2);

    form.add(new Label("Work End Time:"), 0, 3);
    form.add(workEndTimeField, 1, 3);

    availabilityStatusField.setMaxWidth(
            Double.MAX_VALUE
    );

    workingDaysField.setMaxWidth(
            Double.MAX_VALUE
    );

    workStartTimeField.setMaxWidth(
            Double.MAX_VALUE
    );

    workEndTimeField.setMaxWidth(
            Double.MAX_VALUE
    );

    saveAvailabilityButton.setDisable(false);
    refreshAvailabilityButton.setDisable(false);

    HBox buttons = new HBox(
            10,
            saveAvailabilityButton,
            refreshAvailabilityButton
    );

    refreshAvailabilityButton.setOnAction(
            event -> loadTechnicianAvailability()
    );
    saveAvailabilityButton.setOnAction(
        event -> saveTechnicianAvailability()
);

    VBox section = new VBox(
            18,
            sectionTitle,
            form,
            buttons,
            availabilityMessage
    );

    section.setPadding(new Insets(20));
    section.setFillWidth(true);

    return section;
}
private void saveTechnicianAvailability() {

    String status = availabilityStatusField.getValue();
    String days = workingDaysField.getText().trim();
    String startTime = workStartTimeField.getText().trim();
    String endTime = workEndTimeField.getText().trim();

    if (status == null || status.isBlank()) {
        availabilityMessage.setText(
                "Please select an availability status."
        );
        return;
    }

    Map<String, String> availability = new HashMap<>();
    availability.put("availabilityStatus", status);
    availability.put("workingDays", days);
    availability.put("workStartTime", startTime);
    availability.put("workEndTime", endTime);

    saveAvailabilityButton.setDisable(true);
    refreshAvailabilityButton.setDisable(true);

    availabilityMessage.setText(
            "Saving technician availability..."
    );

    try {

        String json = mapper.writeValueAsString(availability);

        api.put("/api/technician/availability", json)
                .whenComplete((response, error) ->

                        Platform.runLater(() -> {

                            if (error != null) {

                                availabilityMessage.setText(
                                        "Unable to save availability: "
                                        + errorMessage(error)
                                );

                            } else {

                                availabilityMessage.setText(
                                        "Availability saved successfully."
                                );
                            }

                            saveAvailabilityButton.setDisable(false);
                            refreshAvailabilityButton.setDisable(false);
                        })
                );

    } catch (Exception exception) {

        availabilityMessage.setText(
                "Could not prepare availability data: "
                + exception.getMessage()
        );

        saveAvailabilityButton.setDisable(false);
        refreshAvailabilityButton.setDisable(false);
    }
}

    private void populateTechnicianProfile(
            JsonNode result
    ) {
        fullNameField.setText(
        result.path("fullName").asText("")
);

        phoneNumberField.setText(
                result.path("phoneNumber").asText("")
        );

        specializationField.setText(
                result.path("specialization").asText("")
        );

        skillsField.setText(
                result.path("skills").asText("")
        );

        qualificationsField.setText(
                result.path("qualifications").asText("")
        );

        experienceField.setText(
                result.path("experience").asText("")
        );
    }

    // =========================================================
    // SAVE TECHNICIAN PROFILE
    // =========================================================


private void saveTechnicianProfile() {

    String fullName =
            fullNameField.getText().trim();

    String phoneNumber =
            phoneNumberField.getText().trim();

    String specialization =
            specializationField.getText().trim();

    String skills =
            skillsField.getText().trim();

    String qualifications =
            qualificationsField.getText().trim();

    String experience =
            experienceField.getText().trim();

    // Validate Full Name
    if (fullName.isBlank()) {

        profileMessage.setText(
                "Full Name is required."
        );

        return;
    }

    if (fullName.length() > 255
            || phoneNumber.length() > 30
            || specialization.length() > 100
            || skills.length() > 2000
            || qualifications.length() > 2000
            || experience.length() > 2000) {

        profileMessage.setText(
                "Please check field lengths: Full Name (255), " +
                "phone (30), specialization (100), and skills, " +
                "qualifications, and experience (2,000 characters each)."
        );

        return;
    }

    // Include Full Name in the request
    String requestBody = mapper.createObjectNode()
            .put("fullName", fullName)
            .put("phoneNumber", phoneNumber)
            .put("specialization", specialization)
            .put("skills", skills)
            .put("qualifications", qualifications)
            .put("experience", experience)
            .toString();

    saveProfileButton.setDisable(true);
    refreshProfileButton.setDisable(true);

    profileMessage.setText(
            "Saving technician profile..."
    );

    api.put(
            "/api/technician/profile",
            requestBody
    ).whenComplete((response, error) ->

            Platform.runLater(() -> {

                if (error != null) {

                    profileMessage.setText(
                            "Unable to save profile: "
                            + errorMessage(error)
                    );

                } else {

                    try {

                        JsonNode result =
                                mapper.readTree(response);

                        populateTechnicianProfile(result);

                        profileLoaded = true;

                        profileMessage.setText(
                                "Profile saved successfully."
                        );

                    } catch (Exception exception) {

                        profileMessage.setText(
                                "The server saved the request, but " +
                                "the response could not be read: "
                                + exception.getMessage()
                        );
                    }
                }

                saveProfileButton.setDisable(false);
                refreshProfileButton.setDisable(false);
            })
    );
}


    // =========================================================
    // ERROR HANDLING
    // =========================================================

    private String errorMessage(Throwable error) {

        Throwable cause = error;

        while (cause instanceof CompletionException
                && cause.getCause() != null) {

            cause = cause.getCause();
        }

        return cause.getMessage() == null
                ? "Unknown error"
                : cause.getMessage();
    }
}
