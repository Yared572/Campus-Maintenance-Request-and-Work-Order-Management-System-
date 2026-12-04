
package com.dbu.maintenance.presentation;


import com.dbu.maintenance.presentation.shared.ApiClient;
import com.dbu.maintenance.presentation.technician.TechnicianDashboard;
import com.dbu.maintenance.presentation.technician.TechnicianManagementWindow;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public class MainApp extends Application {

    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    private String user;
    private String pass;
    private String baseUrl;

    private TextArea output;

    // ============================================================
    // APPLICATION START AND LOGIN
    // ============================================================




@Override
public void start(Stage stage) {
    showLogin(stage);
}

private void showLogin(Stage stage) {

    stage.setTitle("Campus Maintenance | DBU");

    // Login fields
    TextField username = new TextField();
    username.setPromptText("Enter your username");
    username.setPrefHeight(44);
    username.setStyle(
            "-fx-background-radius: 7;" +
            "-fx-border-radius: 7;" +
            "-fx-border-color: #cbd5e1;" +
            "-fx-font-size: 14px;"
    );

    PasswordField password = new PasswordField();
    password.setPromptText("Enter your password");
    password.setPrefHeight(44);
    password.setStyle(
            "-fx-background-radius: 7;" +
            "-fx-border-radius: 7;" +
            "-fx-border-color: #cbd5e1;" +
            "-fx-font-size: 14px;"
    );

    TextField visiblePassword = new TextField();
    visiblePassword.setPromptText("Enter your password");
    visiblePassword.setPrefHeight(44);
    visiblePassword.setStyle(password.getStyle());
    visiblePassword.setVisible(false);
    visiblePassword.setManaged(false);

    password.textProperty().addListener((obs, oldValue, newValue) -> {
        if (!visiblePassword.getText().equals(newValue)) {
            visiblePassword.setText(newValue);
        }
    });

    visiblePassword.textProperty().addListener((obs, oldValue, newValue) -> {
        if (!password.getText().equals(newValue)) {
            password.setText(newValue);
        }
    });

    Button showPassword = new Button("Show");
    showPassword.setMinHeight(44);
    showPassword.setStyle(
            "-fx-background-color: #e2e8f0;" +
            "-fx-text-fill: #1e293b;" +
            "-fx-background-radius: 7;" +
            "-fx-cursor: hand;"
    );

    showPassword.setOnAction(event -> {
        boolean show = !visiblePassword.isVisible();

        visiblePassword.setVisible(show);
        visiblePassword.setManaged(show);

        password.setVisible(!show);
        password.setManaged(!show);

        showPassword.setText(show ? "Hide" : "Show");
    });

    StackPane passwordStack = new StackPane(password, visiblePassword);
    HBox passwordRow = new HBox(8, passwordStack, showPassword);
    HBox.setHgrow(passwordStack, Priority.ALWAYS);

    // Backend URL: preserved because your application uses it
    TextField api = new TextField(
            baseUrl == null || baseUrl.isBlank()
                    ? "http://localhost:8080"
                    : baseUrl
    );

    api.setPrefHeight(38);
    api.setStyle(
            "-fx-background-radius: 7;" +
            "-fx-border-radius: 7;" +
            "-fx-border-color: #cbd5e1;"
    );

    // Status messages
    output = new TextArea();
    output.setEditable(false);
    output.setWrapText(true);
    output.setPrefRowCount(3);
    output.setStyle(
            "-fx-font-size: 12px;" +
            "-fx-control-inner-background: #f8fafc;" +
            "-fx-background-radius: 7;"
    );

    // Sign-in button
    Button login = new Button("SIGN IN");
    login.setMaxWidth(Double.MAX_VALUE);
    login.setPrefHeight(48);
    login.setStyle(
            "-fx-background-color: #1d4f91;" +
            "-fx-text-fill: white;" +
            "-fx-font-size: 15px;" +
            "-fx-font-weight: bold;" +
            "-fx-background-radius: 7;" +
            "-fx-cursor: hand;"
    );

    // Forgot Password link
    Button forgotPassword = new Button("Forgot Password?");
    forgotPassword.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: #1d4f91;" +
            "-fx-underline: true;" +
            "-fx-cursor: hand;"
    );

    forgotPassword.setOnAction(event -> {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Password Recovery");
        alert.setHeaderText("Password recovery is not configured yet");
        alert.setContentText(
                "Email-based password recovery will be enabled after " +
                "the university SMTP settings and secure recovery service " +
                "are configured."
        );
        alert.showAndWait();
    });

    // Registration button
    Button register = new Button("REGISTER");
    register.setMaxWidth(Double.MAX_VALUE);
    register.setPrefHeight(42);
    register.setStyle(
            "-fx-background-color: white;" +
            "-fx-text-fill: #1d4f91;" +
            "-fx-border-color: #1d4f91;" +
            "-fx-border-radius: 7;" +
            "-fx-background-radius: 7;" +
            "-fx-font-weight: bold;" +
            "-fx-cursor: hand;"
    );
    // LEFT: University branding panel
    Label university = new Label("DEBRE BERHAN\nUNIVERSITY");
    university.setStyle(
            "-fx-text-fill: white;" +
            "-fx-font-size: 23px;" +
            "-fx-font-weight: bold;"
    );

    Label systemName = new Label("CAMPUS MAINTENANCE");
    systemName.setStyle(
            "-fx-text-fill: #bfdbfe;" +
            "-fx-font-size: 15px;" +
            "-fx-font-weight: bold;"
    );

    Label description = new Label(
            "Request maintenance services.\n" +
            "Track work orders.\n" +
            "Manage campus facilities."
    );
    description.setStyle(
            "-fx-text-fill: white;" +
            "-fx-font-size: 14px;" +
            "-fx-line-spacing: 9px;"
    );

    Region brandingSpacer = new Region();
    VBox.setVgrow(brandingSpacer, Priority.ALWAYS);

    Label brandingFooter = new Label(
            "A better campus through better maintenance."
    );
    brandingFooter.setStyle(
            "-fx-text-fill: #bfdbfe;" +
            "-fx-font-size: 11px;"
    );

    VBox branding = new VBox(
            22,
            university,
            systemName,
            new Separator(),
            description,
            brandingSpacer,
            brandingFooter
    );

    branding.setPadding(new Insets(45, 35, 35, 35));
    branding.setPrefWidth(360);
    branding.setMinWidth(300);
    branding.setStyle("-fx-background-color: #142d4e;");

    // RIGHT: Login form
    Label welcome = new Label("Welcome back");
    welcome.setStyle(
            "-fx-font-size: 27px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #142d4e;"
    );

    Label subtitle = new Label(
            "Sign in to access the Campus Maintenance System."
    );
    subtitle.setWrapText(true);
    subtitle.setStyle(
            "-fx-font-size: 13px;" +
            "-fx-text-fill: #64748b;"
    );

    Label usernameLabel = new Label("Username");
    usernameLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #334155;");

    Label passwordLabel = new Label("Password");
    passwordLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #334155;");

    Label apiLabel = new Label("Backend server URL");
    apiLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #334155;");

    Label registrationTitle = new Label("Don't have an account?");
    registrationTitle.setStyle(
            "-fx-font-size: 14px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #142d4e;"
    );

   // Student registration section
VBox registrationSection = new VBox(
        8,
        new Separator(),
        registrationTitle,
        new Label("Students can create an account to submit requests."),
        register
);

// Existing login fields and controls
VBox loginContent = new VBox(
        12,
        welcome,
        subtitle,
        usernameLabel,
        username,
        passwordLabel,
        passwordRow,
        login,
        forgotPassword,
        output,
        registrationSection,
        new Separator(),
        apiLabel,
        api
);

loginContent.setVisible(true);
loginContent.setManaged(true);

// RIGHT: Display the Login page directly.
VBox form = new VBox(22, loginContent);
form.setPadding(new Insets(35, 55, 35, 55));
form.setAlignment(Pos.CENTER_LEFT);
form.setMaxWidth(570);
form.setStyle("-fx-background-color: white;");
HBox.setHgrow(form, Priority.ALWAYS);
VBox box = new VBox(new HBox(branding, form));
// LOGIN ACTION: Existing authentication and role navigation preserved
    login.setOnAction(event -> {

        user = username.getText().trim();
        pass = password.getText();
        baseUrl = api.getText().trim();

        if (user.isBlank() || pass.isBlank()) {
            output.setText("Enter your username and password.");
            return;
        }

        if (baseUrl.isBlank()) {
            output.setText("Enter the backend API URL.");
            return;
        }

        login.setDisable(true);
        output.setText("Connecting to server...");

        call(baseUrl, "GET", "/api/auth/me", null)
                .whenComplete((response, error) ->
                        Platform.runLater(() -> {

                            login.setDisable(false);

                            if (error != null) {
                                output.setText(
                                        "Cannot connect to the server.\n" +
                                        error.getMessage()
                                );
                                return;
                            }

                            try {
                                JsonNode profile =
                                        parseSuccessfulResponse(response);

                                String role =
                                        profile.path("role").asText("");

                                switch (role) {

                                    case "ADMIN":
                                        showAdminDashboard(stage, profile);
                                        break;

                                    case "TECHNICIAN":

                                        ApiClient technicianApi =
                                                new ApiClient(
                                                        baseUrl,
                                                        user,
                                                        pass
                                                );

                                        new TechnicianDashboard(
                                                stage,
                                                technicianApi,
                                                profile,
                                                createLogoutButton(stage)
                                        ).show();

                                        break;

                                    case "SUPERVISOR":
                                        showSupervisorDashboard(stage, profile);
                                        break;

                                    case "STUDENT":
                                    case "STAFF":

                                        showDashboard(
                                                stage,
                                                box,
                                                baseUrl,
                                                profile.toString()
                                        );

                                        stage.setTitle(
                                                "Campus Maintenance | " + role
                                        );

                                        break;

                                    default:
                                        output.setText(
                                                "Unsupported account role: " + role
                                        );
                                }

                            } catch (Exception exception) {
                                output.setText(
                                        "Unable to open dashboard: " +
                                        exception.getMessage()
                                );
                            }
                        })
                );
    });

    // REGISTRATION OPENS IN A SEPARATE WINDOW
    register.setOnAction(event -> {

        Stage registrationStage = new Stage();
        registrationStage.initOwner(stage);
        registrationStage.setTitle("Account Registration | DBU");

        // Registration fields in the requested order
        TextField firstName = new TextField();
        firstName.setPromptText("Enter your first name");

        TextField lastName = new TextField();
        lastName.setPromptText("Enter your last name");

        TextField regEmail = new TextField();
        regEmail.setPromptText("Enter your email address");

        PasswordField regPassword = new PasswordField();
        regPassword.setPromptText("Create a password (minimum 8 characters)");

        ComboBox<String> regRole = new ComboBox<>();
        regRole.getItems().addAll(
                "Student",
                "Staff",
                "Admin",
                "Technician",
                "Supervisor"
        );
        regRole.setValue("Student");
        regRole.setMaxWidth(Double.MAX_VALUE);

        TextField institutionalId = new TextField();
        institutionalId.setPromptText("Enter your institutional ID (optional)");


        TextField phoneNumber = new TextField();
        phoneNumber.setPromptText("Enter your phone number");

        TextField regUsername = new TextField();
        regUsername.setPromptText("Choose a username for signing in");

        Label regStatus = new Label();
        regStatus.setWrapText(true);

        Button createAccount = new Button("CREATE ACCOUNT");
        createAccount.setMaxWidth(Double.MAX_VALUE);
        createAccount.setPrefHeight(45);
        createAccount.setStyle(
                "-fx-background-color: #1d4f91;" +
                "-fx-text-fill: white;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 7;" +
                "-fx-cursor: hand;"
        );

        createAccount.setOnAction(regEvent -> {

            String registrationApi = api.getText().trim();

            String registrationRole = regRole.getValue();

            if (firstName.getText().trim().isBlank()
                    || lastName.getText().trim().isBlank()
                    || regEmail.getText().trim().isBlank()
                    || regPassword.getText().isBlank()
                    || regUsername.getText().trim().isBlank()
                    || registrationRole == null) {

                regStatus.setText(
                        "Please complete First Name, Last Name, Email, Password, Role and Username."
                );
                return;
            }

            if (regPassword.getText().length() < 8) {
                regStatus.setText(
                        "Password must contain at least 8 characters."
                );
                return;
            }

            String roleValue = registrationRole.toUpperCase();

            if (!roleValue.equals("STUDENT") && !roleValue.equals("STAFF")) {
                regStatus.setText(
                        "This role requires an authorized administrator to create the account. Public registration is available for Student and Staff only."
                );
                return;
            }

            if (registrationApi.isBlank()) {
                regStatus.setText(
                        "Enter the backend API URL on the login page."
                );
                return;
            }

            try {
                Map<String, String> registrationData = new LinkedHashMap<>();

                registrationData.put(
                        "username",
                        regUsername.getText().trim()
                );
                registrationData.put(
                        "email",
                        regEmail.getText().trim()
                );
                registrationData.put(
                        "password",
                        regPassword.getText()
                );
                registrationData.put(
                        "fullName",
                        firstName.getText().trim() + " " + lastName.getText().trim()
                );
                registrationData.put("role", roleValue);
                registrationData.put(
                        "institutionalId",
                        institutionalId.getText().trim()
                );

                registrationData.put(
                        "phoneNumber",
                        phoneNumber.getText().trim()
                );

                String body = mapper.writeValueAsString(registrationData);

                createAccount.setDisable(true);
                regStatus.setText("Creating your account...");

                call(
                        registrationApi,
                        "POST",
                        "/api/auth/register",
                        body
                ).whenComplete((response, error) ->
                        Platform.runLater(() -> {

                            createAccount.setDisable(false);

                            if (error != null) {
                                regStatus.setText(
                                        "Registration failed: " +
                                        error.getMessage()
                                );
                                return;
                            }

                            output.setText(
                                    response + "\nYou can now sign in."
                            );

                            regStatus.setText(
                                    "Registration successful. You can now sign in."
                            );
                        })
                );

            } catch (Exception exception) {
                createAccount.setDisable(false);
                regStatus.setText(
                        "Registration error: " + exception.getMessage()
                );
            }
        });

        Button backToLogin = new Button("Back to Login");
        backToLogin.setMaxWidth(Double.MAX_VALUE);
        backToLogin.setPrefHeight(38);
        backToLogin.setStyle(
                "-fx-background-color: #f1f5f9;" +
                "-fx-text-fill: #1d4f91;" +
                "-fx-font-weight: bold;" +
                "-fx-border-color: #cbd5e1;" +
                "-fx-border-radius: 6;" +
                "-fx-background-radius: 6;" +
                "-fx-cursor: hand;"
        );
        backToLogin.setOnAction(backEvent -> registrationStage.close());
        VBox registrationForm = new VBox(
                10,
                new Label("Create Your Account"),
                new Label("First Name"),
                firstName,
                new Label("Last Name"),
                lastName,
                new Label("Email"),
                regEmail,
                new Label("Username"),
            regUsername,
            new Label("Password"),
                regPassword,
                new Label("Role"),
                regRole,
                new Label("Institutional ID (Optional)"),
                institutionalId,

                new Label("Phone Number"),
                phoneNumber,

                createAccount,
                backToLogin,
                regStatus
        );

        registrationForm.setPadding(new Insets(25));
        registrationForm.setPrefWidth(460);
        registrationForm.setStyle(
                "-fx-background-color: white;" +
                "-fx-font-size: 13px;"
        );

        ScrollPane registrationScroll = new ScrollPane(registrationForm);
        registrationScroll.setFitToWidth(true);
        registrationScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        registrationScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        registrationStage.setScene(
                new Scene(registrationScroll, 500, 750)
        );

        registrationStage.setMinWidth(430);
        registrationStage.setMinHeight(550);
        registrationStage.show();
    });
    stage.setMinWidth(850);
    stage.setMinHeight(600);
    stage.setScene(new Scene(box, 1000, 700));
    stage.show();
}



private Button navigationButton(String text) {

    Button button = new Button(text);

    button.setMaxWidth(Double.MAX_VALUE);
    button.setMinHeight(42);
    button.setAlignment(Pos.CENTER_LEFT);

    button.setStyle(
            "-fx-background-color: white;" +
            "-fx-text-fill: #1e293b;" +
            "-fx-font-size: 13px;" +
            "-fx-background-radius: 7;" +
            "-fx-border-color: #e2e8f0;" +
            "-fx-border-radius: 7;"
    );

    return button;
}

private void loadAdminOverview(
        BorderPane workspace,
        Label status
) {

    status.setText("Loading dashboard overview...");

    CompletableFuture<String> requestsFuture =
            get(baseUrl, "/api/reports/summary");

    CompletableFuture<String> techniciansFuture =
            get(baseUrl, "/api/technicians");

    CompletableFuture.allOf(
            requestsFuture,
            techniciansFuture
    ).whenComplete((ignored, error) ->
            Platform.runLater(() -> {

                if (error != null) {
                    status.setText(
                            "Unable to load overview: " + error.getMessage()
                    );
                    return;
                }

                try {
                    JsonNode report = parseSuccessfulResponse(
                            requestsFuture.join()
                    );

                    JsonNode technicians = parseSuccessfulResponse(
                            techniciansFuture.join()
                    );

                    int total = report.path("total").asInt(0);

                    int pending = report.path("byStatus")
                            .path("PENDING").asInt(0);

                    int completed = report.path("byStatus")
                            .path("COMPLETED").asInt(0);

                    int activeTechnicians = 0;
                    int activeWorkload = 0;

                    if (technicians.isArray()) {
                        for (JsonNode technician : technicians) {

                            if (technician.path("active").asBoolean(false)) {
                                activeTechnicians++;
                            }

                            activeWorkload += technician
                                    .path("activeWorkload").asInt(0);
                        }
                    }

                    GridPane cards = new GridPane();
                    cards.setHgap(14);
                    cards.setVgap(14);

                    cards.add(summaryCard(
                            "TOTAL REQUESTS",
                            String.valueOf(total),
                            "#dbeafe"
                    ), 0, 0);

                    cards.add(summaryCard(
                            "PENDING REQUESTS",
                            String.valueOf(pending),
                            "#fef3c7"
                    ), 1, 0);

                    cards.add(summaryCard(
                            "COMPLETED REQUESTS",
                            String.valueOf(completed),
                            "#dcfce7"
                    ), 0, 1);

                    cards.add(summaryCard(
                            "ACTIVE TECHNICIANS",
                            String.valueOf(activeTechnicians),
                            "#ede9fe"
                    ), 1, 1);

                    cards.add(summaryCard(
                            "ACTIVE WORKLOAD",
                            String.valueOf(activeWorkload),
                            "#e0f2fe"
                    ), 0, 2);

                    ColumnConstraints firstColumn =
                            new ColumnConstraints();

                    firstColumn.setPercentWidth(50);

                    ColumnConstraints secondColumn =
                            new ColumnConstraints();

                    secondColumn.setPercentWidth(50);

                    cards.getColumnConstraints().addAll(
                            firstColumn,
                            secondColumn
                    );

                    Label sectionTitle = sectionHeading(
                            "Campus maintenance overview"
                    );

                    Label description = new Label(
                            "Current request and technician statistics."
                    );

                    VBox content = new VBox(
                            18,
                            sectionTitle,
                            description,
                            cards
                    );

                    content.setPadding(new Insets(10));
                    workspace.setCenter(content);

                    status.setText("Dashboard overview loaded.");

                } catch (Exception exception) {
                    status.setText(
                            "Unable to display overview: " +
                            exception.getMessage()
                    );
                }
            })
    );
}
private void loadSupervisorOverview(
        BorderPane workspace,
        Label status
) {

    status.setText("Loading supervisor operations...");

    CompletableFuture<String> requestsFuture =
            get(baseUrl, "/api/requests");

    CompletableFuture<String> techniciansFuture =
            get(baseUrl, "/api/technicians");

    CompletableFuture.allOf(
            requestsFuture,
            techniciansFuture
    ).whenComplete((ignored, error) ->
            Platform.runLater(() -> {

                if (error != null) {
                    status.setText(
                            "Unable to load supervisor overview: "
                                    + error.getMessage()
                    );
                    return;
                }

                try {

                    JsonNode requests =
                            parseSuccessfulResponse(
                                    requestsFuture.join()
                            );

                    JsonNode technicians =
                            parseSuccessfulResponse(
                                    techniciansFuture.join()
                            );

                    int pending = 0;
                    int approved = 0;
                    int assigned = 0;
                    int inProgress = 0;
                    int onHold = 0;
                    int awaitingVerification = 0;
                    int completed = 0;

                    if (requests.isArray()) {

                        for (JsonNode request : requests) {

                            String requestStatus =
                                    request.path("status").asText("");

                            switch (requestStatus) {

                                case "PENDING":
                                    pending++;
                                    break;

                                case "APPROVED":
                                    approved++;
                                    break;

                                case "ASSIGNED":
                                    assigned++;
                                    break;

                                case "IN_PROGRESS":
                                    inProgress++;
                                    break;

                                case "ON_HOLD":
                                    onHold++;
                                    break;

                                case "PENDING_VERIFICATION":
                                    awaitingVerification++;
                                    break;

                                case "COMPLETED":
                                    completed++;
                                    break;

                                default:
                                    break;
                            }
                        }
                    }

                    int activeTechnicians = 0;

                    if (technicians.isArray()) {

                        for (JsonNode technician : technicians) {

                            if (technician.path("active")
                                    .asBoolean(false)) {

                                activeTechnicians++;
                            }
                        }
                    }

                    GridPane cards = new GridPane();

                    cards.setHgap(14);
                    cards.setVgap(14);

                    cards.add(
                            summaryCard(
                                    "AWAITING REVIEW",
                                    String.valueOf(pending),
                                    "#fef3c7"
                            ),
                            0,
                            0
                    );

                    cards.add(
                            summaryCard(
                                    "READY FOR ASSIGNMENT",
                                    String.valueOf(approved),
                                    "#dbeafe"
                            ),
                            1,
                            0
                    );

                    cards.add(
                            summaryCard(
                                    "ASSIGNED",
                                    String.valueOf(assigned),
                                    "#e0f2fe"
                            ),
                            0,
                            1
                    );

                    cards.add(
                            summaryCard(
                                    "IN PROGRESS",
                                    String.valueOf(inProgress),
                                    "#ede9fe"
                            ),
                            1,
                            1
                    );

                    cards.add(
                            summaryCard(
                                    "ON HOLD",
                                    String.valueOf(onHold),
                                    "#fee2e2"
                            ),
                            0,
                            2
                    );

                    cards.add(
                            summaryCard(
                                    "AWAITING VERIFICATION",
                                    String.valueOf(awaitingVerification),
                                    "#fef3c7"
                            ),
                            1,
                            2
                    );

                    cards.add(
                            summaryCard(
                                    "COMPLETED",
                                    String.valueOf(completed),
                                    "#dcfce7"
                            ),
                            0,
                            3
                    );

                    cards.add(
                            summaryCard(
                                    "ACTIVE TECHNICIANS",
                                    String.valueOf(activeTechnicians),
                                    "#e0e7ff"
                            ),
                            1,
                            3
                    );

                    ColumnConstraints firstColumn =
                            new ColumnConstraints();

                    firstColumn.setPercentWidth(50);

                    ColumnConstraints secondColumn =
                            new ColumnConstraints();

                    secondColumn.setPercentWidth(50);

                    cards.getColumnConstraints().addAll(
                            firstColumn,
                            secondColumn
                    );

                    Label sectionTitle =
                            sectionHeading(
                                    "Maintenance operations"
                            );

                    Label description =
                            new Label(
                                    "Current workload across the maintenance workflow."
                            );

                    description.setStyle(
                            "-fx-text-fill: #64748b;" +
                            "-fx-font-size: 13px;"
                    );

                    Label workflowInfo =
                            new Label(
                                    "Review requests â†’ Approve â†’ Assign technician "
                                            + "â†’ Monitor work â†’ Verify completion"
                            );

                    workflowInfo.setStyle(
                            "-fx-font-size: 13px;" +
                            "-fx-font-weight: bold;" +
                            "-fx-text-fill: #334155;"
                    );

                    VBox content =
                            new VBox(
                                    18,
                                    sectionTitle,
                                    description,
                                    workflowInfo,
                                    cards
                            );

                    content.setPadding(
                            new Insets(10)
                    );

                    workspace.setCenter(content);

                    status.setText(
                            "Supervisor operations loaded."
                    );

                } catch (Exception exception) {

                    status.setText(
                            "Unable to display supervisor overview: "
                                    + exception.getMessage()
                    );
                }
            })
    );
}

private VBox summaryCard(
        String title,
        String value,
        String background
) {

    Label titleLabel = new Label(title);

    titleLabel.setStyle(
            "-fx-font-size: 11px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #475569;"
    );

    Label valueLabel = new Label(value);

    valueLabel.setStyle(
            "-fx-font-size: 30px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #0f172a;"
    );

    VBox card = new VBox(12, titleLabel, valueLabel);

    card.setPadding(new Insets(20));
    card.setMinHeight(115);
    card.setMaxWidth(Double.MAX_VALUE);

    card.setStyle(
            "-fx-background-color: " + background + ";" +
            "-fx-background-radius: 10;"
    );

    return card;
}



    // ============================================================
    // LOGOUT
    // ============================================================

    private void logout(Stage stage) {

        user = null;
        pass = null;

        showLogin(stage);

        stage.setTitle("Campus Maintenance | DBU");
        stage.setWidth(520);
        stage.setHeight(680);
        stage.centerOnScreen();
    }

    private Button createLogoutButton(Stage stage) {

        Button logoutButton = new Button("Logout");

        logoutButton.setStyle(
                "-fx-background-color: #dc2626;" +
                "-fx-text-fill: white;" +
                "-fx-font-weight: bold;" +
                "-fx-padding: 9 20 9 20;" +
                "-fx-background-radius: 6;"
        );

        logoutButton.setOnAction(event -> logout(stage));

        return logoutButton;
    }

    // ============================================================
    // ADMIN DASHBOARD
    // ============================================================



private void showAdminDashboard(
        Stage stage,
        JsonNode profile
) {
    ApiClient adminApi = new ApiClient(baseUrl, user, pass);

    String fullName = profile.path("fullName").asText(user);

    new AdminDashboardWindow(
            stage,
            adminApi,
            fullName,
            createLogoutButton(stage),
            () -> new TechnicianManagementWindow(stage, adminApi).show()
    ).show();
}





private void showSupervisorDashboard(
        Stage stage,
        JsonNode profile
) {

    stage.setTitle("Supervisor Workspace | Campus Maintenance");

    Label heading = new Label("Maintenance Operations");
    heading.setStyle(
            "-fx-font-size: 26px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #0f172a;"
    );

    Label subtitle = new Label(
            "Coordinate maintenance requests, technicians and work progress"
    );

    Label welcome = new Label(
            "Welcome, " + profile.path("fullName").asText(user)
    );

    welcome.setStyle(
            "-fx-font-size: 14px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #334155;"
    );

    Button logoutButton = createLogoutButton(stage);

    HBox welcomeRow = new HBox(15, welcome, logoutButton);
    welcomeRow.setAlignment(Pos.CENTER_LEFT);

    Label status = new Label("Ready");
    status.setStyle("-fx-text-fill: #475569;");

    BorderPane workspace = new BorderPane();
    workspace.setPadding(new Insets(20));
    workspace.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 10;"
    );

    Label initialMessage = new Label(
            "Select an operational function to get started."
    );

    initialMessage.setStyle(
            "-fx-font-size: 16px;" +
            "-fx-text-fill: #64748b;"
    );

    workspace.setCenter(initialMessage);

    Button overviewButton =
            navigationButton("Operations overview");

    Button reviewButton =
            navigationButton("Review maintenance requests");

    Button assignButton =
            navigationButton("Assign work orders");

    Button monitorButton =
            navigationButton("Monitor work orders");

    Button workloadButton =
            navigationButton("Technician workload");

    Button reportsButton =
            navigationButton("Operational reports");

    // SUPERVISOR MUST USE THE EIGHT SUPERVISOR OVERVIEW CARDS.
    overviewButton.setOnAction(event ->
            loadSupervisorOverview(workspace, status)
    );

    reviewButton.setOnAction(event ->
            loadSupervisorReview(workspace, status)
    );

    assignButton.setOnAction(event ->
            loadSupervisorAssignment(workspace, status)
    );

    monitorButton.setOnAction(event ->
            loadAdminRequests(workspace, status)
    );

    workloadButton.setOnAction(event ->
            loadAdminTechnicians(workspace, status)
    );

    reportsButton.setOnAction(event ->
            loadAdminReports(workspace, status)
    );

    Label menuHeading = new Label("SUPERVISOR OPERATIONS");
    menuHeading.setStyle(
            "-fx-font-size: 12px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #64748b;"
    );

    VBox navigation = new VBox(
            12,
            menuHeading,
            overviewButton,
            reviewButton,
            assignButton,
            monitorButton,
            workloadButton,
            reportsButton
    );

    navigation.setPadding(new Insets(18));
    navigation.setPrefWidth(245);
    navigation.setMinWidth(220);

    navigation.setStyle(
            "-fx-background-color: #f1f5f9;" +
            "-fx-background-radius: 10;"
    );

    VBox header = new VBox(
            10,
            heading,
            subtitle,
            welcomeRow
    );

    header.setPadding(new Insets(20));
    header.setStyle(
            "-fx-background-color: white;" +
            "-fx-border-color: transparent transparent #cbd5e1 transparent;"
    );

    HBox mainContent = new HBox(18, navigation, workspace);
    HBox.setHgrow(workspace, Priority.ALWAYS);

    VBox footer = new VBox(status);
    footer.setPadding(new Insets(8, 4, 4, 4));

    VBox page = new VBox(
            15,
            header,
            mainContent,
            footer
    );

    page.setPadding(new Insets(14));
    VBox.setVgrow(mainContent, Priority.ALWAYS);

    ScrollPane scrollPane = new ScrollPane(page);
    scrollPane.setFitToWidth(true);
    scrollPane.setFitToHeight(false);
    scrollPane.setPannable(true);

    scrollPane.setHbarPolicy(
            ScrollPane.ScrollBarPolicy.NEVER
    );

    scrollPane.setVbarPolicy(
            ScrollPane.ScrollBarPolicy.AS_NEEDED
    );

    stage.setMinWidth(900);
    stage.setMinHeight(600);

    stage.setScene(
            new Scene(scrollPane, 1200, 780)
    );

    stage.show();

    // Load the SUPERVISOR overview when the Supervisor Workspace opens.
    loadSupervisorOverview(workspace, status);
}



    // ============================================================
    // ADMIN MAINTENANCE REQUESTS
    // ============================================================

    private void loadAdminRequests(
            BorderPane workspace,
            Label status
    ) {

        status.setText("Loading maintenance requests...");

        get(baseUrl, "/api/requests")
                .whenComplete((response, error) ->
                        Platform.runLater(() -> {

                            if (error != null) {
                                status.setText(
                                        "Request loading failed: " +
                                        error.getMessage()
                                );
                                return;
                            }

                            try {
                                JsonNode data =
                                        parseSuccessfulResponse(response);

                                if (!data.isArray()) {
                                    throw new IllegalStateException(
                                            "The requests endpoint did not return a JSON array."
                                    );
                                }

                                List<Map<String, String>> rows =
                                        new ArrayList<>();

                                for (JsonNode item : data) {

                                    Map<String, String> row =
                                            new LinkedHashMap<>();

                                    row.put("requestNumber",
                                            item.path("requestNumber").asText(""));

                                    row.put("title",
                                            item.path("title").asText(""));

                                    row.put("requester",
                                            item.path("requester").asText(""));

                                    row.put("technician",
                                            item.path("technician").asText(""));

                                    row.put("category",
                                            item.path("category").asText(""));

                                    row.put("priority",
                                            item.path("priority").asText(""));

                                    row.put("status",
                                            item.path("status").asText(""));

                                    row.put("building",
                                            item.path("building").asText(""));

                                    row.put("room",
                                            item.path("room").asText(""));

                                    row.put("createdAt",
                                            item.path("createdAt").asText(""));

                                    rows.add(row);
                                }

                                TableView<Map<String, String>> table =
                                        createTable(rows, new String[][]{
                                                {"Request number", "requestNumber"},
                                                {"Title", "title"},
                                                {"Requester", "requester"},
                                                {"Technician", "technician"},
                                                {"Category", "category"},
                                                {"Priority", "priority"},
                                                {"Status", "status"},
                                                {"Building", "building"},
                                                {"Room", "room"}
                                        });

                                TextField search = new TextField();

                                search.setPromptText(
                                        "Search by request number, title, requester, technician or status..."
                                );

                                ObservableList<Map<String, String>> source =
                                        FXCollections.observableArrayList(rows);

                                FilteredList<Map<String, String>> filtered =
                                        new FilteredList<>(source, item -> true);

                                search.textProperty().addListener(
                                        (observable, oldValue, newValue) -> {

                                            String query = newValue == null
                                                    ? ""
                                                    : newValue.trim().toLowerCase();

                                            filtered.setPredicate(item -> {

                                                if (query.isBlank()) {
                                                    return true;
                                                }

                                                return item.values().stream()
                                                        .anyMatch(value ->
                                                                value.toLowerCase()
                                                                        .contains(query)
                                                        );
                                            });
                                        }
                                );

                                table.setItems(filtered);

                                Label count = new Label(
                                        "Showing " + rows.size() +
                                        " maintenance requests"
                                );

                                filtered.addListener(
                                        (javafx.collections.ListChangeListener<Map<String, String>>) change ->
                                                count.setText(
                                                        "Showing " +
                                                        filtered.size() +
                                                        " of " +
                                                        source.size() +
                                                        " maintenance requests"
                                                )
                                );

                                VBox content = new VBox(
                                        12,
                                        sectionHeading("Maintenance requests"),
                                        search,
                                        count,
                                        table
                                );

                                content.setPadding(new Insets(10));
                                VBox.setVgrow(table, Priority.ALWAYS);

                                workspace.setCenter(content);

                                status.setText(
                                        "Loaded " + rows.size() +
                                        " maintenance requests."
                                );

                            } catch (Exception exception) {
                                status.setText(
                                        "Unable to display requests: " +
                                        exception.getMessage()
                                );
                            }
                        })
                );
    }

    // ============================================================
    // ADMIN TECHNICIAN DIRECTORY
    // ============================================================

    private void loadAdminTechnicians(
            BorderPane workspace,
            Label status
    ) {

        status.setText("Loading technician directory...");

        get(baseUrl, "/api/technicians")
                .whenComplete((response, error) ->
                        Platform.runLater(() -> {

                            if (error != null) {
                                status.setText(
                                        "Technician loading failed: " +
                                        error.getMessage()
                                );
                                return;
                            }

                            try {
                                JsonNode data =
                                        parseSuccessfulResponse(response);

                                if (!data.isArray()) {
                                    throw new IllegalStateException(
                                            "The technician endpoint did not return a JSON array."
                                    );
                                }

                                List<Map<String, String>> rows =
                                        new ArrayList<>();

                                for (JsonNode item : data) {

                                    Map<String, String> row =
                                            new LinkedHashMap<>();

                                    row.put("username",
                                            item.path("username").asText(""));

                                    row.put("fullName",
                                            item.path("fullName").asText(""));

                                    row.put("email",
                                            item.path("email").asText(""));

                                    row.put("phoneNumber",
                                            item.path("phoneNumber").asText(""));

                                    row.put("specialization",
                                            item.path("specialization").asText(""));

                                    row.put("active",
                                            item.path("active").asBoolean()
                                                    ? "Active" : "Inactive");

                                    row.put("totalAssigned",
                                            item.path("totalAssigned").asText("0"));

                                    row.put("activeWorkload",
                                            item.path("activeWorkload").asText("0"));

                                    rows.add(row);
                                }

                                TableView<Map<String, String>> table =
                                        createTable(rows, new String[][]{
                                                {"Username", "username"},
                                                {"Full name", "fullName"},
                                                {"Email", "email"},
                                                {"Phone", "phoneNumber"},
                                                {"Specialization", "specialization"},
                                                {"Account", "active"},
                                                {"Total assigned", "totalAssigned"},
                                                {"Active workload", "activeWorkload"}
                                        });

                                TextField search = new TextField();

                                search.setPromptText(
                                        "Search technicians by name, username, email or specialization..."
                                );

                                ObservableList<Map<String, String>> source =
                                        FXCollections.observableArrayList(rows);

                                FilteredList<Map<String, String>> filtered =
                                        new FilteredList<>(source, item -> true);

                                search.textProperty().addListener(
                                        (observable, oldValue, newValue) -> {

                                            String query = newValue == null
                                                    ? ""
                                                    : newValue.trim().toLowerCase();

                                            filtered.setPredicate(item ->
                                                    query.isBlank() ||
                                                    item.values().stream().anyMatch(
                                                            value -> value.toLowerCase()
                                                                    .contains(query)
                                                    )
                                            );
                                        }
                                );

                                table.setItems(filtered);

                                Label count = new Label(
                                        "Showing " + rows.size() + " technicians"
                                );

                                filtered.addListener(
                                        (javafx.collections.ListChangeListener<Map<String, String>>) change ->
                                                count.setText(
                                                        "Showing " +
                                                        filtered.size() +
                                                        " of " +
                                                        source.size() +
                                                        " technicians"
                                                )
                                );

                                VBox content = new VBox(
                                        12,
                                        sectionHeading("Technician directory"),
                                        search,
                                        count,
                                        table
                                );

                                content.setPadding(new Insets(10));
                                VBox.setVgrow(table, Priority.ALWAYS);

                                workspace.setCenter(content);

                                status.setText(
                                        "Loaded " + rows.size() + " technicians."
                                );

                            } catch (Exception exception) {
                                status.setText(
                                        "Unable to display technicians: " +
                                        exception.getMessage()
                                );
                            }
                        })
                );
    }

    // ============================================================
    // ADMIN REPORTS
    // ============================================================

    private void loadAdminReports(
            BorderPane workspace,
            Label status
    ) {

        status.setText("Loading summary reports...");

        get(baseUrl, "/api/reports/summary")
                .whenComplete((response, error) ->
                        Platform.runLater(() -> {

                            if (error != null) {
                                status.setText(
                                        "Report loading failed: " +
                                        error.getMessage()
                                );
                                return;
                            }

                            try {
                                JsonNode report =
                                        parseSuccessfulResponse(response);

                                VBox content = buildReportContent(report);

                                workspace.setCenter(content);
                                status.setText("Summary reports loaded.");

                            } catch (Exception exception) {
                                status.setText(
                                        "Unable to display reports: " +
                                        exception.getMessage()
                                );
                            }
                        })
                );
    }

    private VBox buildReportContent(JsonNode report) {

        int total = report.path("total").asInt(0);

        JsonNode byStatus = report.path("byStatus");
        JsonNode byCategory = report.path("byCategory");

        VBox content = new VBox(16);
        content.setPadding(new Insets(10));

        content.getChildren().add(
                sectionHeading("Maintenance summary reports")
        );

        GridPane statusCards = new GridPane();
        statusCards.setHgap(12);
        statusCards.setVgap(12);

        int column = 0;
        int row = 0;

        if (byStatus.isObject()) {

            var fields = byStatus.fields();

            while (fields.hasNext()) {

                var entry = fields.next();

                statusCards.add(
                        summaryCard(
                                entry.getKey().replace('_', ' '),
                                entry.getValue().asText("0"),
                                "#e0f2fe"
                        ),
                        column,
                        row
                );

                column++;

                if (column == 2) {
                    column = 0;
                    row++;
                }
            }
        }

        statusCards.add(
                summaryCard(
                        "TOTAL REQUESTS",
                        String.valueOf(total),
                        "#dbeafe"
                ),
                column,
                row
        );

        ColumnConstraints first = new ColumnConstraints();
        first.setPercentWidth(50);

        ColumnConstraints second = new ColumnConstraints();
        second.setPercentWidth(50);

        statusCards.getColumnConstraints().addAll(first, second);

        content.getChildren().addAll(
                new Label("Requests by status"),
                statusCards,
                new Separator(),
                sectionHeading("Requests by category")
        );

        GridPane categoryGrid = new GridPane();
        categoryGrid.setHgap(20);
        categoryGrid.setVgap(10);

        Label categoryHeader = new Label("Category");
        Label amountHeader = new Label("Number of requests");

        categoryHeader.setStyle("-fx-font-weight: bold;");
        amountHeader.setStyle("-fx-font-weight: bold;");

        categoryGrid.add(categoryHeader, 0, 0);
        categoryGrid.add(amountHeader, 1, 0);

        int categoryRow = 1;

        if (byCategory.isObject()) {

            var fields = byCategory.fields();

            while (fields.hasNext()) {

                var entry = fields.next();

                categoryGrid.add(
                        new Label(entry.getKey()),
                        0,
                        categoryRow
                );

                categoryGrid.add(
                        new Label(entry.getValue().asText("0")),
                        1,
                        categoryRow
                );

                categoryRow++;
            }
        }

        if (categoryRow == 1) {
            categoryGrid.add(
                    new Label("No category data available."),
                    0,
                    1,
                    2,
                    1
            );
        }

        content.getChildren().add(categoryGrid);

        return content;
    }

// ============================================================
// SUPERVISOR: REVIEW PENDING REQUESTS
// ============================================================

private void loadSupervisorReview(
        BorderPane workspace,
        Label status
) {

    status.setText("Loading requests for supervisor review...");

    get(baseUrl, "/api/requests")
            .whenComplete((response, error) ->
                    Platform.runLater(() -> {

                        if (error != null) {
                            status.setText(
                                    "Unable to load requests: " +
                                    error.getMessage()
                            );
                            return;
                        }

                        try {
                            JsonNode data =
                                    parseSuccessfulResponse(response);

                            if (!data.isArray()) {
                                throw new IllegalStateException(
                                        "Invalid maintenance request response."
                                );
                            }

                            List<Map<String, String>> rows =
                                    new ArrayList<>();

                            for (JsonNode item : data) {

                                String requestStatus =
                                        item.path("status").asText("");

                                if (!"PENDING".equals(requestStatus)) {
                                    continue;
                                }

                                Map<String, String> row =
                                        new LinkedHashMap<>();

                                row.put("id",
                                        item.path("id").asText(""));

                                row.put("requestNumber",
                                        item.path("requestNumber").asText(""));

                                row.put("title",
                                        item.path("title").asText(""));

                                row.put("category",
                                        item.path("category").asText(""));

                                row.put("priority",
                                        item.path("priority").asText(""));

                                row.put("building",
                                        item.path("building").asText(""));

                                row.put("room",
                                        item.path("room").asText(""));

                                row.put("description",
                                        item.path("description").asText(""));

                               row.put("submissionDate",
        item.path("createdAt").asText(
                item.path("submittedAt").asText("")
        ));

row.put("status", requestStatus);

rows.add(row);
                            }

                            TableView<Map<String, String>> table =
                                    createTable(rows, new String[][]{
                                           {"ID", "id"},
{"Request No.", "requestNumber"},
{"Title", "title"},
{"Category", "category"},
{"Priority", "priority"},
{"Building", "building"},
{"Room", "room"},
{"Submission Date", "submissionDate"},
{"Status", "status"}
                                    });
                                    javafx.scene.control.ScrollPane tableScroll =
        new javafx.scene.control.ScrollPane(table);

tableScroll.setFitToHeight(true);
tableScroll.setFitToWidth(false);
tableScroll.setHbarPolicy(
        javafx.scene.control.ScrollPane.ScrollBarPolicy.ALWAYS
);
tableScroll.setVbarPolicy(
        javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER
);

table.setMinWidth(1100);
table.setPrefWidth(1100);
table.setPrefHeight(350);

                            table.getSelectionModel().setSelectionMode(
                                    SelectionMode.SINGLE
                            );

                            TextArea details = new TextArea();

                            details.setEditable(false);
                            details.setWrapText(true);
                            details.setPromptText(
                                    "Select a pending request to inspect its details."
                            );
                            details.setPrefRowCount(5);

                            table.getSelectionModel()
                                    .selectedItemProperty()
                                    .addListener((observable, oldValue, selected) -> {

                                        if (selected == null) {
                                            details.clear();
                                            return;
                                        }

                                        details.setText(
                                                "Request number: " +
                                                selected.get("requestNumber") +
                                                "\nTitle: " +
                                                selected.get("title") +
                                                "\nCategory: " +
                                                selected.get("category") +
                                                "\nPriority: " +
                                                selected.get("priority") +
                                                "\nBuilding: " +
                                                selected.get("building") +
                                                "\nRoom: " +
selected.get("room") +
"\nSubmission Date: " +
selected.get("submissionDate") +
"\n\nDescription:\n" +
                                                selected.get("description")
                                        );
                                    });

                            TextField reason = new TextField();

                            reason.setPromptText(
                                    "Reason or review comment (required for rejection)"
                            );

                            Button approve = new Button("Approve request");
                            Button reject = new Button("Reject request");
                            Button refresh = new Button("Refresh");

                            approve.setStyle(
                                    "-fx-background-color: #16a34a;" +
                                    "-fx-text-fill: white;" +
                                    "-fx-font-weight: bold;"
                            );

                            reject.setStyle(
                                    "-fx-background-color: #dc2626;" +
                                    "-fx-text-fill: white;" +
                                    "-fx-font-weight: bold;"
                            );


approve.setOnAction(event -> {

    Map<String, String> selected =
            table.getSelectionModel().getSelectedItem();

    if (selected == null) {
        status.setText("Select a pending request first.");
        return;
    }

    String requestId = selected.get("id");

    if (requestId == null || requestId.isBlank()) {
        status.setText("The selected request has no valid ID.");
        return;
    }

    approve.setDisable(true);
    reject.setDisable(true);

    status.setText(
            "Sending approval request for " +
            selected.get("requestNumber") + "..."
    );

    try {
        String body = mapper.writeValueAsString(
                Map.of(
                        "approve", true,
                        "reason", reason.getText().trim()
                )
        );

        post(
                baseUrl,
                "/api/requests/" + requestId + "/review",
                body
        ).whenComplete((result, failure) ->
                Platform.runLater(() -> {

                    approve.setDisable(false);
                    reject.setDisable(false);

                    if (failure != null) {
                        status.setText(
                                "Approval failed: " +
                                failure.getMessage()
                        );
                        return;
                    }

                    try {
    parseSuccessfulResponse(result);

    status.setText(
            "Request " +
            selected.get("requestNumber") +
            " approved successfully."
    );

    loadSupervisorReview(workspace, status);

} catch (Exception exception) {
    status.setText(
            "Approval failed: " +
            exception.getMessage()
    );
                                        }
                })
        );

    } catch (Exception exception) {
        approve.setDisable(false);
        reject.setDisable(false);

        status.setText(
                "Unable to prepare approval request: " +
                exception.getMessage()
        );
    }
});

                            reject.setOnAction(event -> {

                                Map<String, String> selected =
                                        table.getSelectionModel()
                                                .getSelectedItem();

                                if (selected == null) {
                                    status.setText(
                                            "Select a pending request first."
                                    );
                                    return;
                                }

                                if (reason.getText().isBlank()) {
                                    status.setText(
                                            "Enter a reason before rejecting the request."
                                    );
                                    return;
                                }

                                String requestId = selected.get("id");

                                if (requestId == null ||
                                        requestId.isBlank()) {
                                    status.setText(
                                            "The selected request has no valid ID."
                                    );
                                    return;
                                }

                                approve.setDisable(true);
                                reject.setDisable(true);

                                String body =
                                        "{\"approve\":false,\"reason\":\"" +
                                        escape(reason.getText()) +
                                        "\"}";

                                post(
                                        baseUrl,
                                        "/api/requests/" +
                                        requestId +
                                        "/review",
                                        body
                                ).whenComplete((result, failure) ->
                                        Platform.runLater(() -> {

                                            approve.setDisable(false);
                                            reject.setDisable(false);

                                            if (failure != null) {
                                                status.setText(
                                                        "Rejection failed: " +
                                                        failure.getMessage()
                                                );
                                                return;
                                            }

                                            try {
                                                parseSuccessfulResponse(result);

                                                status.setText(
                                                        "Request " +
                                                        selected.get("requestNumber") +
                                                        " rejected."
                                                );

                                                loadSupervisorReview(
                                                        workspace,
                                                        status
                                                );

                                            } catch (Exception exception) {
                                                status.setText(
                                                        "Rejection failed: " +
                                                        exception.getMessage()
                                                );
                                            }
                                        })
                                );
                            });

                            refresh.setOnAction(event ->
                                    loadSupervisorReview(workspace, status)
                            );

                            Label count = new Label(
                                    "Pending requests awaiting review: " +
                                    rows.size()
                            );

                           VBox content = new VBox(
        12,
        sectionHeading("Review pending requests"),
        count,
        tableScroll,
        new Label("Request details"),
        details,
        reason,
        new HBox(10, approve, reject, refresh)
);

                            content.setPadding(new Insets(10));
                            VBox.setVgrow(tableScroll, Priority.ALWAYS);

                            workspace.setCenter(content);

                            if (rows.isEmpty()) {
                                status.setText(
                                        "There are no pending requests awaiting review."
                                );
                            } else {
                                status.setText(
                                        rows.size() +
                                        " pending requests loaded."
                                );
                            }

                        } catch (Exception exception) {
                            status.setText(
                                    "Unable to display review screen: " +
                                    exception.getMessage()
                            );
                        }
                    })
            );
}


// ============================================================
// SUPERVISOR: ASSIGN TECHNICIANS
// ============================================================


private void loadSupervisorAssignment(
        BorderPane workspace,
        Label status
) {

    status.setText(
            "Loading approved requests and active technicians..."
    );

    CompletableFuture<String> requestsFuture =
            get(baseUrl, "/api/requests");

    CompletableFuture<String> techniciansFuture =
            get(baseUrl, "/api/technicians");

    CompletableFuture.allOf(
            requestsFuture,
            techniciansFuture
    ).whenComplete((ignored, error) ->
            Platform.runLater(() -> {

                if (error != null) {
                    status.setText(
                            "Unable to load assignment data: " +
                            error.getMessage()
                    );
                    return;
                }

                try {
                    JsonNode requestsData =
                            parseSuccessfulResponse(requestsFuture.join());

                    JsonNode techniciansData =
                            parseSuccessfulResponse(techniciansFuture.join());

                    if (!requestsData.isArray() ||
                            !techniciansData.isArray()) {
                        throw new IllegalStateException(
                                "Invalid request or technician response."
                        );
                    }

                    List<Map<String, String>> requestRows =
                            new ArrayList<>();

                    for (JsonNode item : requestsData) {

                        String requestStatus =
                                item.path("status").asText("");

                        if (!"APPROVED".equals(requestStatus)) {
                            continue;
                        }

                        Map<String, String> row =
                                new LinkedHashMap<>();

                        row.put("id", item.path("id").asText(""));
                        row.put("requestNumber",
                                item.path("requestNumber").asText(""));
                        row.put("title", item.path("title").asText(""));
                        row.put("category", item.path("category").asText(""));
                        row.put("priority", item.path("priority").asText(""));
                        row.put("building", item.path("building").asText(""));
                        row.put("room", item.path("room").asText(""));
                        row.put("status", requestStatus);

                        requestRows.add(row);
                    }

                    List<JsonNode> activeTechnicians =
                            new ArrayList<>();

                    for (JsonNode technician : techniciansData) {

                        if (technician.path("active").asBoolean(false)) {
                            activeTechnicians.add(technician);
                        }
                    }

                    TableView<Map<String, String>> requestTable =
                            createTable(requestRows, new String[][]{
                                    {"Request No.", "requestNumber"},
                                    {"Title", "title"},
                                    {"Category", "category"},
                                    {"Priority", "priority"},
                                    {"Building", "building"},
                                    {"Room", "room"},
                                    {"Status", "status"}
                            });

                    requestTable.getSelectionModel().setSelectionMode(
                            SelectionMode.SINGLE
                    );

                    ComboBox<JsonNode> technicianChoice =
                            new ComboBox<>();

                    technicianChoice.setMaxWidth(Double.MAX_VALUE);

                    technicianChoice.setItems(
                            FXCollections.observableArrayList(
                                    activeTechnicians
                            )
                    );

                    technicianChoice.setCellFactory(listView ->
                            new ListCell<>() {
                                @Override
                                protected void updateItem(
                                        JsonNode item,
                                        boolean empty
                                ) {
                                    super.updateItem(item, empty);

                                    if (empty || item == null) {
                                        setText(null);
                                    } else {
    setText(
            item.path("fullName")
                    .asText(
                            item.path("username")
                                    .asText("Technician")
                    ) +
            " (ID: " +
            item.path("id").asText() +
            ") - " +
            item.path("availabilityStatus")
                    .asText("STATUS NOT SET")
    );
}
                                }
                            }
                    );

                    technicianChoice.setButtonCell(
                            new ListCell<>() {
                                @Override
                                protected void updateItem(
                                        JsonNode item,
                                        boolean empty
                                ) {
                                    super.updateItem(item, empty);

                                    if (empty || item == null) {
                                        setText("Select a technician");
                                    } else {
    setText(
            item.path("fullName")
                    .asText(
                            item.path("username")
                                    .asText("Technician")
                    ) +
            " (ID: " +
            item.path("id").asText() +
            ") - " +
            item.path("availabilityStatus")
                    .asText("STATUS NOT SET")
    );
}
                                }
                            }
                    );

                    TextArea instructions = new TextArea();

                    instructions.setPromptText(
                            "Enter work instructions for the assigned technician..."
                    );

                    instructions.setWrapText(true);
                    instructions.setPrefRowCount(4);

                    TextArea selectedDetails = new TextArea();

                    selectedDetails.setEditable(false);
                    selectedDetails.setWrapText(true);
                    selectedDetails.setPrefRowCount(3);
                    TextArea technicianDetails = new TextArea();

technicianDetails.setEditable(false);
technicianDetails.setWrapText(true);
technicianDetails.setPrefRowCount(7);
technicianDetails.setPromptText(
        "Select a technician to view their professional details, availability and workload."
);
technicianChoice.valueProperty().addListener(
        (observable, oldTechnician, selectedTechnician) -> {

            if (selectedTechnician == null) {
                technicianDetails.clear();
                return;
            }

            String details =
                    "TECHNICIAN PROFESSIONAL INFORMATION\n\n" +

                    "Name: " +
                    selectedTechnician.path("fullName")
                            .asText("Not provided") +

                    "\nSpecialization: " +
                    selectedTechnician.path("specialization")
                            .asText("Not provided") +

                    "\nSkills: " +
                    selectedTechnician.path("skills")
                            .asText("Not provided") +

                    "\nQualifications: " +
                    selectedTechnician.path("qualifications")
                            .asText("Not provided") +

                    "\nExperience: " +
                    selectedTechnician.path("experience")
                            .asText("Not provided") +

                    "\n\nAVAILABILITY\n\n" +

                    "Status: " +
                    selectedTechnician.path("availabilityStatus")
                            .asText("Not set") +

                    "\nWorking Days: " +
                    selectedTechnician.path("workingDays")
                            .asText("Not specified") +

                    "\nWorking Hours: " +
                    selectedTechnician.path("workStartTime")
                            .asText("--") +
                    " - " +
                    selectedTechnician.path("workEndTime")
                            .asText("--") +

                    "\n\nWORKLOAD\n\n" +

                    "Total Assigned Jobs: " +
                    selectedTechnician.path("totalAssigned")
                            .asText("0") +

                    "\nActive Workload: " +
                    selectedTechnician.path("activeWorkload")
                            .asText("0");

            technicianDetails.setText(details);
        }
);

                    requestTable.getSelectionModel()
                            .selectedItemProperty()
                            .addListener((observable, oldValue, selected) -> {

                                if (selected == null) {
                                    selectedDetails.clear();
                                    return;
                                }

                                selectedDetails.setText(
                                        "Request: " +
                                        selected.get("requestNumber") +
                                        "\nTitle: " +
                                        selected.get("title") +
                                        "\nPriority: " +
                                        selected.get("priority") +
                                        "\nLocation: " +
                                        selected.get("building") +
                                        " / " +
                                        selected.get("room")
                                );
                            });

                    Button assign =
                            new Button("Assign selected technician");

                    Button refresh =
                            new Button("Refresh assignment data");

                    assign.setStyle(
                            "-fx-background-color: #2563eb;" +
                            "-fx-text-fill: white;" +
                            "-fx-font-weight: bold;"
                    );

                    assign.setOnAction(event -> {

                        Map<String, String> selectedRequest =
                                requestTable.getSelectionModel()
                                        .getSelectedItem();

                        JsonNode selectedTechnician =
                                technicianChoice.getValue();

                        if (selectedRequest == null) {
                            status.setText(
                                    "Select an approved request first."
                            );
                            return;
                        }

                        if (selectedTechnician == null) {
                            status.setText(
                                    "Select an active technician."
                            );
                            return;
                        }

                        String requestId = selectedRequest.get("id");

                        long technicianId =
                                selectedTechnician.path("id").asLong(0);

                        if (requestId == null ||
                                requestId.isBlank() ||
                                technicianId <= 0) {
                            status.setText(
                                    "The selected request or technician has an invalid ID."
                            );
                            return;
                        }

                        assign.setDisable(true);

                        status.setText(
                                "Assigning technician to request " +
                                selectedRequest.get("requestNumber") +
                                "..."
                        );

                        try {
                            String body = mapper.writeValueAsString(
                                    Map.of(
                                            "technicianId", technicianId,
                                            "instructions",
                                            instructions.getText()
                                    )
                            );

                            post(
                                    baseUrl,
                                    "/api/requests/" +
                                    requestId +
                                    "/assign",
                                    body
                            ).whenComplete((result, failure) ->
                                    Platform.runLater(() -> {

                                        assign.setDisable(false);

                                        if (failure != null) {
                                            status.setText(
                                                    "Assignment failed: " +
                                                    failure.getMessage()
                                            );
                                            return;
                                        }

                                        try {
                                            parseSuccessfulResponse(result);

                                            String requestNumber =
                                                    selectedRequest.get(
                                                            "requestNumber"
                                                    );

                                            // Remove the successfully assigned
                                            // request from the current table.
                                            requestTable.getItems().remove(
                                                    selectedRequest
                                            );

                                            requestRows.remove(
                                                    selectedRequest
                                            );

                                            requestTable.refresh();

                                            selectedDetails.clear();
                                            instructions.clear();
                                            technicianChoice.getSelectionModel()
                                                    .clearSelection();

                                            status.setText(
                                                    "SUCCESS: Request " +
                                                    requestNumber +
                                                    " assigned successfully. " +
                                                    "The request is now available " +
                                                    "in Monitor Work Orders."
                                            );

                                        } catch (Exception exception) {
                                            status.setText(
                                                    "Assignment failed: " +
                                                    exception.getMessage()
                                            );
                                        }
                                    })
                            );

                        } catch (Exception exception) {
                            assign.setDisable(false);

                            status.setText(
                                    "Unable to prepare assignment: " +
                                    exception.getMessage()
                            );
                        }
                    });

                    refresh.setOnAction(event ->
                            loadSupervisorAssignment(workspace, status)
                    );

                    VBox content = new VBox(
                            12,
                            sectionHeading("Assign technicians"),
                            new Label(
                                    "Approved requests awaiting technician assignment"
                            ),
                            new Label(
                                    "Approved requests: " + requestRows.size()
                            ),
                            requestTable,
                            new Separator(),
                            new Label("Selected request"),
                            selectedDetails,
                           new Label("Choose an active technician"),
technicianChoice,
new Label("Selected Technician Information"),
technicianDetails,
new Label("Work instructions"),
instructions,
                            new HBox(10, assign, refresh)
                    );

                    content.setPadding(new Insets(10));
                    VBox.setVgrow(requestTable, Priority.ALWAYS);

                    workspace.setCenter(content);

                    status.setText(
                            requestRows.size() +
                            " approved requests and " +
                            activeTechnicians.size() +
                            " active technicians loaded."
                    );

                } catch (Exception exception) {
                    status.setText(
                            "Unable to display assignment screen: " +
                            exception.getMessage()
                    );
                }
            })
    );
}



    // ============================================================
    // REUSABLE TABLE CREATION
    // ============================================================

    private TableView<Map<String, String>> createTable(
            List<Map<String, String>> rows,
            String[][] definitions
    ) {

        TableView<Map<String, String>> table = new TableView<>();

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        for (String[] definition : definitions) {

            String heading = definition[0];
            String key = definition[1];

            TableColumn<Map<String, String>, String> column =
                    new TableColumn<>(heading);

            column.setCellValueFactory(cell ->
                    new ReadOnlyStringWrapper(
                            cell.getValue().getOrDefault(key, "")
                    )
            );

            column.setMinWidth(95);
            table.getColumns().add(column);
        }

        table.setItems(
                FXCollections.observableArrayList(rows)
        );

        table.setPlaceholder(
                new Label("No records found.")
        );

        table.setPrefHeight(500);

        return table;
    }

    private Label sectionHeading(String text) {

        Label heading = new Label(text);

        heading.setStyle(
                "-fx-font-size: 19px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #0f172a;"
        );

        return heading;
    }

    // ============================================================
    // STUDENT / STAFF / SUPERVISOR DASHBOARD
    // ============================================================

    private void showDashboard(
            Stage stage,
            VBox box,
            String base,
            String profile
    ) {

        box.getChildren().clear();

        output = new TextArea();
        output.setEditable(false);
        output.setWrapText(true);
        output.setPrefRowCount(12);
        output.setPrefHeight(220);

        TextField title = new TextField();
        title.setPromptText("Issue title");

        TextField category = new TextField("Electrical");
        category.setPromptText("Category");

        TextField building = new TextField();
        building.setPromptText("Building");

        TextField room = new TextField();
        room.setPromptText("Room");

        TextArea description = new TextArea();
        description.setPromptText("Describe the issue and impact");

        TextField requestId = new TextField();
        requestId.setPromptText("Request ID for workflow actions");

        TextField technicianId = new TextField();
        technicianId.setPromptText("Technician user ID");

        TextField note = new TextField();
        note.setPromptText("Instructions, note or decision reason");

        ComboBox<String> priority = new ComboBox<>();

        priority.getItems().addAll(
                "NORMAL",
                "HIGH",
                "URGENT"
        );

        priority.setValue("NORMAL");

        ComboBox<String> action = new ComboBox<>();

        action.getItems().addAll(
                "ACCEPT",
                "START",
                "HOLD",
                "RESUME",
                "SUBMIT"
        );

        action.setValue("ACCEPT");

        Button refresh = button(
                "Refresh requests",
                () -> get(base, "/api/requests")
        );

        Button send = button(
                "Submit request",
                () -> {

                    try {
                        var requestBody = Map.of(
                                "title", title.getText(),
                                "category", category.getText(),
                                "building", building.getText(),
                                "room", room.getText(),
                                "description", description.getText(),
                                "priority", priority.getValue()
                        );

                        String json =
                                mapper.writeValueAsString(requestBody);

                        return post(base, "/api/requests", json);

                    } catch (Exception exception) {
                        return CompletableFuture.completedFuture(
                                "ERROR: " + exception.getMessage()
                        );
                    }
                }
        );

        Button history = button(
                "View history",
                () -> get(
                        base,
                        "/api/requests/" +
                        requestId.getText() +
                        "/history"
                )
        );

        Button approve = button(
                "Approve",
                () -> post(
                        base,
                        "/api/requests/" +
                        requestId.getText() +
                        "/review",
                        "{\"approve\":true,\"reason\":\"\"}"
                )
        );

        Button reject = button(
                "Reject",
                () -> post(
                        base,
                        "/api/requests/" +
                        requestId.getText() +
                        "/review",
                        "{\"approve\":false,\"reason\":\"" +
                        escape(note.getText()) + "\"}"
                )
        );

        Button technicians = button(
                "List technicians",
                () -> get(base, "/api/technicians")
        );

        Button assign = button(
                "Assign technician",
                () -> post(
                        base,
                        "/api/requests/" +
                        requestId.getText() +
                        "/assign",
                        "{\"technicianId\":" +
                        number(technicianId.getText()) +
                        ",\"instructions\":\"" +
                        escape(note.getText()) + "\"}"
                )
        );

        Button progress = button(
                "Apply technician action",
                () -> post(
                        base,
                        "/api/requests/" +
                        requestId.getText() +
                        "/progress?action=" +
                        action.getValue(),
                        "{\"text\":\"" +
                        escape(note.getText()) + "\"}"
                )
        );

        Button verify = button(
                "Verify complete",
                () -> post(
                        base,
                        "/api/requests/" +
                        requestId.getText() +
                        "/verify",
                        "{\"approve\":true,\"reason\":\"\"}"
                )
        );

        Button returnWork = button(
                "Return for repair",
                () -> post(
                        base,
                        "/api/requests/" +
                        requestId.getText() +
                        "/verify",
                        "{\"approve\":false,\"reason\":\"" +
                        escape(note.getText()) + "\"}"
                )
        );

        Button report = button(
                "Summary report",
                () -> get(base, "/api/reports/summary")
        );

        VBox form = new VBox(
                8,
                new Label("New request"),
                title,
                category,
                building,
                room,
                description,
                priority,
                send,
                output
        );

        String signedInRole = "";

        try {
            JsonNode signedInProfile = mapper.readTree(profile);
            signedInRole = signedInProfile.path("role").asText("");
        } catch (Exception ignored) {
            signedInRole = "";
        }

        VBox workflow = new VBox(
                8,
                new Label("Request workflow"),
                requestId,
                history,
                approve,
                reject,
                technicians,
                technicianId,
                note,
                assign,
                action,
                progress,
                verify,
                returnWork,
                report
        );

        if ("SUPERVISOR".equals(signedInRole)) {

            Button manageTechnicians =
                    new Button("Manage technicians");

            manageTechnicians.setOnAction(event -> {

                ApiClient managementApi =
                        new ApiClient(base, user, pass);

                new TechnicianManagementWindow(
                        stage,
                        managementApi
                ).show();
            });

            int technicianIndex =
                    workflow.getChildren().indexOf(technicians);

            workflow.getChildren().add(
                    technicianIndex + 1,
                    manageTechnicians
            );
        }

        Button logoutButton = createLogoutButton(stage);

        HBox dashboardHeader = new HBox(
                15,
                new Label("Signed in: " + profile),
                logoutButton
        );

        dashboardHeader.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(
                10,
                dashboardHeader,
                refresh,
                form,
                new Separator(),
                workflow
        );

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.setPannable(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        box.getChildren().add(scrollPane);
    }

    // ============================================================
    // SHARED BUTTON AND API METHODS
    // ============================================================

    private Button button(
            String label,
            Supplier<CompletableFuture<String>> fn
    ) {

        Button button = new Button(label);

        button.setOnAction(event -> {

            button.setDisable(true);
            output.setText("Loading...");

            try {
                fn.get().whenComplete((response, error) ->
                        Platform.runLater(() -> {

                            button.setDisable(false);

                            if (error != null) {
                                output.setText(
                                        "ERROR: " + error.getMessage()
                                );
                            } else {
                                output.setText(response);
                            }
                        })
                );

            } catch (Exception exception) {
                button.setDisable(false);
                output.setText(
                        "ERROR: " + exception.getMessage()
                );
            }
        });

        return button;
    }

    private CompletableFuture<String> get(
            String base,
            String path
    ) {
        return call(base, "GET", path, null);
    }

    private CompletableFuture<String> post(
            String base,
            String path,
            String body
    ) {
        return call(base, "POST", path, body);
    }

    private CompletableFuture<String> call(
            String base,
            String method,
            String path,
            String body
    ) {

        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(
                    URI.create(base.trim() + path)
            ).header(
                    "Content-Type",
                    "application/json"
            );

            if (!"/api/auth/register".equals(path)) {

                String auth = Base64.getEncoder()
                        .encodeToString(
                                (user + ":" + pass)
                                        .getBytes(StandardCharsets.UTF_8)
                        );

                builder.header(
                        "Authorization",
                        "Basic " + auth
                );
            }

            if ("GET".equalsIgnoreCase(method)) {
                builder.GET();
            } else {
                builder.method(
                        method,
                        HttpRequest.BodyPublishers.ofString(
                                body == null ? "{}" : body
                        )
                );
            }

            return client.sendAsync(
                    builder.build(),
                    HttpResponse.BodyHandlers.ofString()
            ).thenApply(response ->
                    response.statusCode() +
                    "\n" +
                    response.body()
            );

        } catch (Exception exception) {
            return CompletableFuture.completedFuture(
                    "ERROR: " + exception.getMessage()
            );
        }
    }

    // ============================================================
    // RESPONSE PARSING AND SMALL HELPERS
    // ============================================================

    private JsonNode parseSuccessfulResponse(String response)
            throws Exception {

        if (response == null || response.isBlank()) {
            throw new IllegalStateException(
                    "The server returned an empty response."
            );
        }

        String[] parts = response.split("\\R", 2);

        if (parts.length < 2) {
            throw new IllegalStateException(response);
        }

        int statusCode;

        try {
            statusCode = Integer.parseInt(parts[0].trim());
        } catch (NumberFormatException exception) {
            throw new IllegalStateException(response);
        }

        if (statusCode < 200 || statusCode >= 300) {
            throw new IllegalStateException(
                    "HTTP " + statusCode + ": " + parts[1]
            );
        }

        return mapper.readTree(parts[1]);
    }

    private String number(String value) {
        try {
            return Long.toString(Long.parseLong(value));
        } catch (Exception exception) {
            return "0";
        }
    }

    private String escape(String value) {

        if (value == null) {
            return "";
        }

        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
