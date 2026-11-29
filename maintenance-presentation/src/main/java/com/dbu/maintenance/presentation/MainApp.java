package com.dbu.maintenance.presentation;

import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.net.URI;
import java.net.http.*;
import java.util.*;
import java.nio.file.Files;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

public class MainApp extends Application {
    private static final String API_BASE = System.getenv().getOrDefault("MAINTENANCE_SERVER_URL", "http://localhost:8080");
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(5)).build();
    private String user, pass;
    private TextArea output;
    private Button signInButton;
    private PasswordField signInPassword;
    private java.util.List<javafx.scene.Node> authChildren;
    private final ObjectMapper mapper = new ObjectMapper();
    private Label dashboardMessage;

    @Override
    public void start(Stage stage) {
        stage.setTitle("Campus Maintenance | DBU");
        Label message = new Label(" ");
        message.setWrapText(true);
        TextField loginName = new TextField();
        loginName.setPromptText("Username or university email");
        PasswordField loginPassword = new PasswordField();
        signInPassword = loginPassword;
        loginPassword.setPromptText("Password");
        Button login = new Button("Sign in");
        signInButton = login;
        login.setMaxWidth(Double.MAX_VALUE);
        login.setDefaultButton(true);
        Button forgotPassword = new Button("Forgot password?");
        forgotPassword.setStyle("-fx-background-color: transparent;-fx-text-fill: #2563eb;-fx-underline: true;");
        VBox loginForm = authForm("Welcome back", "Sign in with your campus account to follow maintenance requests.",
                new Label("Username or email"), loginName, new Label("Password"), loginPassword, login, forgotPassword);
        TextField fullName = new TextField();
        fullName.setPromptText("Your full name");
        TextField username = new TextField();
        username.setPromptText("3–50 characters");
        TextField email = new TextField();
        email.setPromptText("name@university.edu");
        PasswordField password = new PasswordField();
        password.setPromptText("At least 8 characters");
        PasswordField confirmPassword = new PasswordField();
        confirmPassword.setPromptText("Re-enter your password");
        ComboBox<String> role = new ComboBox<>();
        role.getItems().addAll("STUDENT", "STAFF");
        role.setValue("STUDENT");
        role.setMaxWidth(Double.MAX_VALUE);
        Button register = new Button("Create account");
        register.setMaxWidth(Double.MAX_VALUE);
        VBox registerForm = authForm("Create your account",
                "One sign-up form for students and staff. Your account type controls what you can access.",
                new Label("Full name"), fullName, new Label("Username"), username, new Label("University email"), email,
                new Label("Account type"), role, new Label("Password"), password, new Label("Confirm password"),
                confirmPassword, register);
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(new Tab("Sign in", loginForm), new Tab("Register", registerForm));
        tabs.getSelectionModel().selectedIndexProperty().addListener((obs, oldIndex, newIndex) -> {
            boolean signingIn = newIndex.intValue() == 0;
            login.setDefaultButton(signingIn);
            register.setDefaultButton(!signingIn);
        });
        VBox shell = new VBox(10);
        shell.setPadding(new Insets(16));
        shell.setAlignment(Pos.TOP_CENTER);
        shell.setStyle("-fx-background-color: #f3f6fb;");
        Label brand = new Label("DBU  /  CAMPUS CARE");
        brand.setStyle("-fx-font-size: 13px;-fx-font-weight: bold;-fx-text-fill: #2563eb;");
        Label title = new Label("Campus Maintenance");
        title.setStyle("-fx-font-size: 25px;-fx-font-weight: bold;-fx-text-fill: #14213d;");
        Label subtitle = new Label("Request help. Track every repair.");
        subtitle.setStyle("-fx-text-fill: #64748b;");
        shell.getChildren().addAll(brand, title, subtitle, message, tabs);
        authChildren = java.util.List.copyOf(shell.getChildren());
        forgotPassword.setOnAction(e -> resetPassword(message));
        login.setOnAction(e -> {
            String name = loginName.getText().trim();
            if (name.isEmpty() || loginPassword.getText().isEmpty()) {
                showMessage(message, "Enter your username/email and password.", false);
                return;
            }
            login.setDisable(true);
            showMessage(message, "Signing in…", true);
            user = name;
            pass = loginPassword.getText();
            String body = "{\"usernameOrEmail\":\"" + escape(name) + "\",\"password\":\"" + escape(pass) + "\"}";
            call(API_BASE, "POST", "/api/auth/login", body, false)
                    .thenAccept(s -> javafx.application.Platform.runLater(() -> {
                        if (!isSuccess(s)) {
                            user = null;
                            pass = null;
                            loginPassword.clear();
                            login.setDisable(false);
                            showMessage(message, errorText(s), false);
                            return;
                        }
                        call(API_BASE, "GET", "/api/auth/me", null, true)
                                .thenAccept(p -> javafx.application.Platform.runLater(() -> {
                                    if (isSuccess(p)) {
                                        loginPassword.clear();
                                        user = String.valueOf(jsonObject(p).getOrDefault("username", user));
                                        showRoleDashboard(shell, API_BASE, p);
                                    } else {
                                        user = null;
                                        pass = null;
                                        loginPassword.clear();
                                        login.setDisable(false);
                                        showMessage(message,
                                                "Could not load your account profile. Check the server and try again.",
                                                false);
                                    }
                                }));
                    }));
        });
        register.setOnAction(e -> {
            String n = fullName.getText().trim(), u = username.getText().trim(), mail = email.getText().trim(),
                    pw = password.getText();
            if (n.isEmpty() || u.isEmpty() || mail.isEmpty() || pw.isEmpty() || confirmPassword.getText().isEmpty()) {
                showMessage(message, "Complete all required fields.", false);
                return;
            }
            if (!u.matches("[A-Za-z0-9._-]{3,50}")) {
                showMessage(message, "Username must be 3-50 letters, numbers, dots, underscores or hyphens.", false);
                return;
            }
            if (!mail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                showMessage(message, "Enter a valid email address.", false);
                return;
            }
            if (pw.length() < 8) {
                showMessage(message, "Password must contain at least 8 characters.", false);
                return;
            }
            if (!pw.equals(confirmPassword.getText())) {
                showMessage(message, "Passwords do not match.", false);
                return;
            }
            showMessage(message, "Creating your account...", true);
            String body = "{\"username\":\"" + escape(u) + "\",\"email\":\"" + escape(mail) + "\",\"password\":\""
                    + escape(pw) + "\",\"fullName\":\"" + escape(n) + "\",\"role\":\"" + role.getValue() + "\"}";
            call(API_BASE, "POST", "/api/auth/register", body, false)
                    .thenAccept(s -> javafx.application.Platform.runLater(() -> {
                        if (!isSuccess(s)) {
                            showMessage(message, errorText(s), false);
                            return;
                        }
                        showMessage(message, "Account created. Sign in with your new username or email.", true);
                        password.clear();
                        confirmPassword.clear();
                        tabs.getSelectionModel().select(0);
                    }));
        });
        ScrollPane page = new ScrollPane(shell);
        page.setFitToWidth(true);
        page.setStyle("-fx-background: #f3f6fb; -fx-background-color: #f3f6fb;");
        stage.setMinWidth(430);
        stage.setMinHeight(460);
        stage.setScene(new Scene(page, 480, 540));
        stage.show();
    }

    private VBox authForm(String heading, String detail, javafx.scene.Node... fields) {
        Label h = new Label(heading);
        h.setStyle("-fx-font-size: 18px;-fx-font-weight: bold;-fx-text-fill: #14213d;");
        Label d = new Label(detail);
        d.setWrapText(true);
        d.setStyle("-fx-text-fill: #64748b;");
        VBox form = new VBox(8);
        form.setPadding(new Insets(14));
        form.setMaxWidth(430);
        form.setStyle(
                "-fx-background-color: white;-fx-background-radius: 12;-fx-border-color: #e2e8f0;-fx-border-radius: 12;");
        form.getChildren().addAll(h, d);
        form.getChildren().addAll(fields);
        for (var field : fields) {
            if (field instanceof TextField || field instanceof PasswordField || field instanceof ComboBox<?>) {
                field.setStyle("-fx-pref-height: 34px;");
            }
        }
        for (var field : fields) {
            if (field instanceof Button b)
                b.setStyle(
                        "-fx-background-color: #2563eb;-fx-text-fill: white;-fx-font-weight: bold;-fx-pref-height: 36px;-fx-background-radius: 6;");
        }
        return form;
    }

    private void showMessage(Label label, String text, boolean success) {
        label.setText(text);
        label.setStyle(success ? "-fx-text-fill: #15803d;" : "-fx-text-fill: #b91c1c;");
    }

    private boolean isSuccess(String response) {
        try {
            return Integer.parseInt(response.substring(0, response.indexOf('\n'))) >= 200
                    && Integer.parseInt(response.substring(0, response.indexOf('\n'))) < 300;
        } catch (Exception e) {
            return false;
        }
    }

    private String errorText(String response) {
        if (response.startsWith("ERROR:"))
            return "Could not connect to the server. Check that it is running and that the Server address is correct.";
        int status = 0;
        try {
            status = Integer.parseInt(response.substring(0, response.indexOf('\n')));
        } catch (Exception ignored) {
        }
        String body = response.contains("\n") ? response.substring(response.indexOf('\n') + 1) : response;
        var match = java.util.regex.Pattern.compile("\\\"(?:message|detail|title)\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"")
                .matcher(body);
        if (match.find())
            return match.group(1);
        match = java.util.regex.Pattern.compile("\\\"error\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"").matcher(body);
        if (match.find() && status == 0)
            return match.group(1);
        return switch (status) {
            case 400 -> "Some information is missing or invalid. Check the fields and try again.";
            case 401 -> "Sign in failed or your session has expired. Check your username and password, then try again.";
            case 403 -> "You do not have permission to do that with this account.";
            case 404 -> "The requested item was not found. Check the ID and try again.";
            case 409 -> "That account or item already exists. Check the details and try again.";
            case 429 -> "There have been too many attempts. Wait a moment and try again.";
            default -> status >= 500 ? "The server had a problem processing this request. Please try again shortly."
                    : "Something went wrong. Please check the details and try again.";
        };
    }

    private String responseText(String response) {
        if (response.startsWith("ERROR:"))
            return errorText(response);
        try {
            int status = Integer.parseInt(response.substring(0, response.indexOf('\n')));
            String body = response.substring(response.indexOf('\n') + 1);
            return status >= 400 ? errorText(response) : body;
        } catch (Exception e) {
            return "The server returned an unexpected response. Please try again.";
        }
    }

    private boolean isFailure(String response) {
        if (response.startsWith("ERROR:"))
            return true;
        try {
            return Integer.parseInt(response.substring(0, response.indexOf('\n'))) >= 400;
        } catch (Exception e) {
            return true;
        }
    }

    private void resetPassword(Label message) {
        TextInputDialog usernameDialog = new TextInputDialog();
        usernameDialog.setTitle("Forgot password");
        usernameDialog.setHeaderText("Request a password reset code");
        usernameDialog.setContentText("Account username:");
        usernameDialog.showAndWait().ifPresent(accountName -> {
            String account = accountName.trim();
            if (!account.matches("[A-Za-z0-9._-]{3,50}")) {
                showMessage(message, "Enter a valid account username.", false);
                return;
            }
            String body = "{\"username\":\"" + escape(account) + "\"}";
            call(API_BASE, "POST", "/api/auth/password-reset/request", body, false)
                    .thenAccept(response -> javafx.application.Platform.runLater(() -> {
                        if (!isSuccess(response)) {
                            showMessage(message, errorText(response), false);
                            return;
                        }
                        showMessage(message,
                                "If that username belongs to an account, a reset code was issued. Check the server terminal for the local code.",
                                true);
                        TextField code = new TextField();
                        code.setPromptText("6-digit reset code");
                        PasswordField next = new PasswordField();
                        next.setPromptText("New password (8+ characters)");
                        PasswordField confirm = new PasswordField();
                        confirm.setPromptText("Confirm new password");
                        GridPane fields = new GridPane();
                        fields.setHgap(8);
                        fields.setVgap(8);
                        fields.addRow(0, new Label("Code"), code);
                        fields.addRow(1, new Label("New password"), next);
                        fields.addRow(2, new Label("Confirm"), confirm);
                        Dialog<ButtonType> dialog = new Dialog<>();
                        dialog.setTitle("Reset password");
                        dialog.setHeaderText("Enter the code from the server terminal");
                        dialog.getDialogPane().setContent(fields);
                        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
                        dialog.showAndWait().filter(result -> result == ButtonType.OK).ifPresent(result -> {
                            if (code.getText().isBlank() || next.getText().isBlank() || confirm.getText().isBlank()) {
                                showMessage(message, "Complete the reset code and both password fields.", false);
                                return;
                            }
                            if (next.getText().length() < 8) {
                                showMessage(message, "New password must contain at least 8 characters.", false);
                                return;
                            }
                            if (!next.getText().equals(confirm.getText())) {
                                showMessage(message, "The new passwords do not match.", false);
                                return;
                            }
                        String reset = "{\"username\":\"" + escape(account) + "\",\"code\":\"" + escape(code.getText())
                                    + "\",\"newPassword\":\"" + escape(next.getText()) + "\"}";
                            call(API_BASE, "POST", "/api/auth/password-reset/confirm", reset, false)
                                    .thenAccept(done -> javafx.application.Platform.runLater(() -> {
                                        if (isSuccess(done))
                                            showMessage(message,
                                                    "Password reset successfully. Sign in with your new password.",
                                                    true);
                                        else
                                            showMessage(message, errorText(done), false);
                                    }));
                        });
                    }));
        });
    }

    private void showRoleDashboard(VBox box, String base, String profileJson) {
        Stage window = (Stage) box.getScene().getWindow();
        window.setMinWidth(900);
        window.setMinHeight(620);
        window.setWidth(1120);
        window.setHeight(760);
        Map<String, Object> profile = jsonObject(profileJson);
        String role = String.valueOf(profile.getOrDefault("role", "STUDENT"));
        String displayName = String.valueOf(profile.getOrDefault("fullName", profile.getOrDefault("username", user)));
        BorderPane layout = new BorderPane();
        layout.setStyle("-fx-background-color: #f3f6fb;");
        Label brand = new Label("DBU  /  CAMPUS CARE");
        brand.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #2563eb;");
        Label signedIn = new Label(displayName + "  ·  " + role);
        signedIn.setStyle("-fx-font-size: 14px; -fx-text-fill: #475569;");
        HBox header = new HBox(14, brand, new Separator(javafx.geometry.Orientation.VERTICAL), signedIn);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(14, 18, 14, 18));
        header.setStyle("-fx-background-color: white; -fx-border-color: transparent transparent #dbe3ee transparent;");
        StackPane content = new StackPane();
        content.setPadding(new Insets(18));
        dashboardMessage = new Label(" ");
        dashboardMessage.setWrapText(true);
        VBox center = new VBox(10, dashboardMessage, content);
        VBox.setVgrow(content, Priority.ALWAYS);
        layout.setTop(header);
        layout.setCenter(center);
        VBox menu = new VBox(8);
        menu.setPadding(new Insets(16, 10, 16, 10));
        menu.setPrefWidth(205);
        menu.setStyle("-fx-background-color: linear-gradient(to bottom, #14213d, #0f172a); -fx-border-color: transparent #dbe3ee transparent transparent;");
        Label menuTitle = new Label("MENU");
        menuTitle.setStyle("-fx-text-fill: #cbd5e1; -fx-font-weight: bold;");
        menu.getChildren().add(menuTitle);
        Separator menuDivider = new Separator();
        menuDivider.setStyle("-fx-opacity: 0.35; -fx-border-color: #94a3b8;");
        menu.getChildren().add(menuDivider);
        addMenu(menu, "Overview", () -> showRequestList(content, base, role, true));
        if (role.equals("STUDENT") || role.equals("STAFF")) {
            addMenu(menu, "New request", () -> showNewRequest(content, base));
            addMenu(menu, "All requests", () -> showRequestList(content, base, role, false));
        } else if (role.equals("ADMIN")) {
            addMenu(menu, "New request", () -> showNewRequest(content, base));
            addMenu(menu, "Review queue", () -> showReviewQueue(content, base));
            addMenu(menu, "All requests", () -> showRequestList(content, base, role, false));
            addMenu(menu, "Assign technician", () -> showAssignment(content, base));
            addMenu(menu, "Verify completed work", () -> showVerificationQueue(content, base));
            addMenu(menu, "Summary reports", () -> showReport(content, base));
            addMenu(menu, "Technician roster", () -> showTechnicianRoster(content, base));
            addMenu(menu, "Add technician", () -> showCreateTechnician(content, base));
        } else if (role.equals("SUPERVISOR")) {
            addMenu(menu, "Review queue", () -> showReviewQueue(content, base));
            addMenu(menu, "All requests", () -> showRequestList(content, base, role, false));
            addMenu(menu, "Assign technician", () -> showAssignment(content, base));
            addMenu(menu, "Verify completed work", () -> showVerificationQueue(content, base));
            addMenu(menu, "Summary reports", () -> showReport(content, base));
        } else if (role.equals("TECHNICIAN")) {
            addMenu(menu, "Assigned work", () -> showRequestList(content, base, role, false, true));
            addMenu(menu, "All requests", () -> showRequestList(content, base, role, false));
        }
        addMenu(menu, "Notifications", () -> showNotifications(content, base));
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        menu.getChildren().add(spacer);
        addMenu(menu, "Change password", () -> changePassword(base));
        addMenu(menu, "Sign out", () -> {
            user = null;
            pass = null;
            signInPassword.clear();
            signInButton.setDisable(false);
            box.getChildren().setAll(authChildren);
            window.setMinWidth(430);
            window.setMinHeight(460);
            window.setWidth(480);
            window.setHeight(540);
        });
        layout.setLeft(menu);
        box.setAlignment(Pos.TOP_LEFT);
        box.getChildren().setAll(layout);
        if (role.equals("TECHNICIAN")) showRequestList(content, base, role, false, true);
        else showRequestList(content, base, role, true);
    }

    private void changePassword(String base) {
        PasswordField current = new PasswordField();
        PasswordField next = new PasswordField();
        PasswordField confirm = new PasswordField();
        current.setPromptText("Current password");
        next.setPromptText("New password (8+ characters)");
        confirm.setPromptText("Confirm new password");
        GridPane fields = new GridPane();
        fields.setHgap(10);
        fields.setVgap(10);
        fields.addRow(0, new Label("Current password"), current);
        fields.addRow(1, new Label("New password"), next);
        fields.addRow(2, new Label("Confirm password"), confirm);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Change password");
        dialog.setHeaderText("Update your account password");
        dialog.getDialogPane().setContent(fields);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.showAndWait().filter(result -> result == ButtonType.OK).ifPresent(result -> {
            if (current.getText().isBlank() || next.getText().isBlank() || confirm.getText().isBlank()) {
                setStatus("Complete all password fields.", false);
                return;
            }
            if (next.getText().length() < 8) {
                setStatus("New password must contain at least 8 characters.", false);
                return;
            }
            if (!next.getText().equals(confirm.getText())) {
                setStatus("The new passwords do not match.", false);
                return;
            }
            String newPassword = next.getText();
            String body = jsonString(Map.of("currentPassword", current.getText(), "newPassword", newPassword));
            post(base, "/api/auth/password", body).thenAccept(response -> javafx.application.Platform.runLater(() -> {
                if (isFailure(response)) {
                    setStatus(errorText(response), false);
                } else {
                    pass = newPassword;
                    setStatus("Password changed successfully.", true);
                }
            }));
        });
    }

    private void addMenu(VBox menu, String name, Runnable action) {
        Button item = new Button(name);
        item.setMaxWidth(Double.MAX_VALUE);
        item.setAlignment(Pos.CENTER_LEFT);
        item.setStyle("-fx-background-color: transparent; -fx-text-fill: #f8fafc; -fx-font-size: 13px; -fx-padding: 11 12 11 12; -fx-background-radius: 7;");
        item.setEffect(new DropShadow(7, Color.rgb(0, 0, 0, 0.18)));
        item.setOnMouseEntered(e -> item.setStyle("-fx-background-color: #263755; -fx-text-fill: white; -fx-font-size: 13px; -fx-padding: 11 12 11 12; -fx-background-radius: 7;"));
        item.setOnMouseExited(e -> item.setStyle("-fx-background-color: transparent; -fx-text-fill: #f8fafc; -fx-font-size: 13px; -fx-padding: 11 12 11 12; -fx-background-radius: 7;"));
        item.setOnAction(e -> action.run());
        menu.getChildren().add(item);
    }

    private void setDashboardContent(StackPane content, javafx.scene.Node node) {
        if (node instanceof VBox page) {
            page.setPadding(new Insets(20));
            page.setStyle("-fx-background-color: white; -fx-background-radius: 14; -fx-border-color: #e2e8f0; -fx-border-radius: 14;");
            page.setEffect(new DropShadow(18, Color.rgb(15, 23, 42, 0.10)));
        }
        if (node instanceof VBox) {
            content.getChildren().setAll(node);
        } else {
            StackPane card = new StackPane(node);
            card.setPadding(new Insets(8));
            card.setStyle("-fx-background-color: white; -fx-background-radius: 14; -fx-border-color: #e2e8f0; -fx-border-radius: 14;");
            card.setEffect(new DropShadow(18, Color.rgb(15, 23, 42, 0.10)));
            content.getChildren().setAll(card);
        }
    }

    private void showRequestList(StackPane content, String base, String role, boolean overview) {
        showRequestList(content, base, role, overview, false);
    }

    private void showRequestList(StackPane content, String base, String role, boolean overview, boolean assignedOnly) {
        String heading = overview ? "Overview" : assignedOnly ? "Assigned work" : "All maintenance requests";
        Label title = new Label(heading);
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #14213d;");
        Label hint = new Label("Select a request to view its history, status and available actions.");
        TableView<Map<String, Object>> table = requestTable();
        Button refresh = new Button("Refresh");
        refresh.setOnAction(e -> loadRequests(base, role, table, assignedOnly));
        HBox actions = new HBox(8);
        Button details = new Button("View problem details");
        details.setOnAction(e -> withSelected(table, this::showRequestDetails));
        Button history = new Button("View history");
        history.setOnAction(e -> withSelected(table, row -> showHistory(base, row)));
        actions.getChildren().addAll(details, history);
        {
            Button photos = new Button("View photos");
            photos.setOnAction(e -> withSelected(table, row -> showPhotos(base, row)));
            actions.getChildren().add(photos);
            if (role.equals("STUDENT") || role.equals("STAFF") || role.equals("ADMIN")) {
                Button moreInfo = new Button("Submit requested information");
                moreInfo.setOnAction(e -> withSelected(table, row -> submitRequestedInfo(base, row, table, role)));
                actions.getChildren().add(moreInfo);
            }
        }
        if (role.equals("ADMIN") || role.equals("TECHNICIAN") && assignedOnly) {
            ComboBox<String> action = new ComboBox<>(FXCollections.observableArrayList("ACCEPT", "REJECT", "START", "HOLD", "RESUME", "SUBMIT"));
            action.setValue("ACCEPT");
            TextField note = new TextField();
            note.setPromptText("Reason required for REJECT or HOLD");
            Button apply = new Button("Update work status");
            apply.setOnAction(e -> withSelected(table, row -> {
                String id = String.valueOf(row.get("id"));
                String body = "{\"text\":\"" + escape(note.getText()) + "\"}";
                post(base, "/api/requests/" + id + "/progress?action=" + action.getValue(), body)
                        .thenAccept(r -> javafx.application.Platform.runLater(() -> {
                            setStatus(responseText(r), !isFailure(r));
                            if (!isFailure(r)) loadRequests(base, role, table, assignedOnly);
                        }));
            }));
            actions.getChildren().addAll(action, note, apply);
        }
        VBox page = new VBox(10, title, hint, refresh, table, actions);
        VBox.setVgrow(table, Priority.ALWAYS);
        setDashboardContent(content, page);
        loadRequests(base, role, table, assignedOnly);
    }

    private TableView<Map<String, Object>> requestTable() {
        TableView<Map<String, Object>> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        addColumn(table, "Request #", "requestNumber");
        addColumn(table, "Title", "title");
        addColumn(table, "Requester", "requester");
        addColumn(table, "User ID", "requesterId");
        addColumn(table, "Building", "building");
        addColumn(table, "Room", "room");
        addColumn(table, "Category", "category");
        addColumn(table, "Status", "status");
        return table;
    }

    private void addColumn(TableView<Map<String, Object>> table, String heading, String key) {
        TableColumn<Map<String, Object>, String> column = new TableColumn<>(heading);
        column.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().getOrDefault(key, ""))));
        table.getColumns().add(column);
    }

    private void loadRequests(String base, String role, TableView<Map<String, Object>> table) {
        loadRequests(base, role, table, false);
    }

    private void loadRequests(String base, String role, TableView<Map<String, Object>> table, boolean assignedOnly) {
        get(base, "/api/requests").thenAccept(response -> javafx.application.Platform.runLater(() -> {
            if (isFailure(response)) { setStatus(errorText(response), false); return; }
            List<Map<String, Object>> rows = jsonList(response);
            if (assignedOnly) rows = rows.stream().filter(row -> user.equalsIgnoreCase(String.valueOf(row.get("technician")))).toList();
            table.setItems(FXCollections.observableArrayList(rows));
            setStatus("Loaded " + rows.size() + " request(s).", true);
        }));
    }

    private void showNewRequest(StackPane content, String base) {
        Label title = new Label("Submit maintenance request");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #14213d;");
        TextField issue = new TextField(); issue.setPromptText("Short issue title");
        ComboBox<String> building = new ComboBox<>(FXCollections.observableArrayList("Academic Block A", "Academic Block B", "Library", "Administration", "Student Residence", "Laboratory", "Dining Hall", "Other"));
        building.setPromptText("Select building"); building.setMaxWidth(Double.MAX_VALUE);
        TextField otherBuilding = new TextField(); otherBuilding.setPromptText("Building or area name"); otherBuilding.setVisible(false); otherBuilding.setManaged(false);
        building.valueProperty().addListener((o, old, value) -> { boolean other = "Other".equals(value); otherBuilding.setVisible(other); otherBuilding.setManaged(other); });
        TextField room = new TextField(); room.setPromptText("Room number / location");
        ComboBox<String> category = new ComboBox<>(FXCollections.observableArrayList("Electrical", "Plumbing", "Cleaning", "Furniture", "IT / Network", "HVAC", "Structural", "Other"));
        category.setPromptText("Select maintenance category"); category.setMaxWidth(Double.MAX_VALUE);
        TextField otherCategory = new TextField(); otherCategory.setPromptText("Maintenance category"); otherCategory.setVisible(false); otherCategory.setManaged(false);
        category.valueProperty().addListener((o, old, value) -> { boolean other = "Other".equals(value); otherCategory.setVisible(other); otherCategory.setManaged(other); });
        TextArea description = new TextArea(); description.setPromptText("Describe the problem and its impact"); description.setPrefRowCount(4); description.setWrapText(true);
        ComboBox<String> priority = new ComboBox<>(FXCollections.observableArrayList("NORMAL", "HIGH", "URGENT")); priority.setValue("NORMAL"); priority.setMaxWidth(Double.MAX_VALUE);
        Label photoLabel = new Label("No photos selected (up to 4, 5 MB each)");
        List<java.io.File> selectedPhotos = new ArrayList<>();
        Button choosePhotos = new Button("Choose problem photos");
        choosePhotos.setOnAction(e -> { javafx.stage.FileChooser picker = new javafx.stage.FileChooser(); picker.setTitle("Choose problem photos"); picker.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("Image files", "*.jpg", "*.jpeg", "*.png", "*.gif")); List<java.io.File> files = picker.showOpenMultipleDialog(content.getScene().getWindow()); if (files != null) { if (files.size() > 4) { setStatus("Choose no more than 4 photos.", false); return; } if (files.stream().anyMatch(f -> f.length() > 5L * 1024 * 1024)) { setStatus("Each photo must be 5 MB or smaller.", false); return; } selectedPhotos.clear(); selectedPhotos.addAll(files); photoLabel.setText(files.size() + " photo(s) selected"); } });
        Button submit = new Button("Check duplicates and submit");
        submit.setOnAction(e -> {
            String b = "Other".equals(building.getValue()) ? otherBuilding.getText().trim() : building.getValue();
            String c = "Other".equals(category.getValue()) ? otherCategory.getText().trim() : category.getValue();
            if (issue.getText().isBlank() || description.getText().isBlank() || room.getText().isBlank() || b == null || b.isBlank() || c == null || c.isBlank()) { setStatus("Complete the title, building, room, category and description.", false); return; }
            if (issue.getText().trim().length() > 160 || description.getText().trim().length() > 4000) { setStatus("Title is limited to 160 characters and description to 4000 characters.", false); return; }
            Map<String, Object> request = Map.of("title", issue.getText().trim(), "description", description.getText().trim(), "building", b, "room", room.getText().trim(), "category", c, "priority", priority.getValue());
            setStatus("Checking for similar open requests...", true);
            post(base, "/api/requests/duplicates", jsonString(request)).thenAccept(check -> javafx.application.Platform.runLater(() -> {
                if (isFailure(check)) { setStatus(errorText(check), false); return; }
                List<Map<String, Object>> matches = jsonList(check);
                if (matches.isEmpty()) submitRequest(base, request, selectedPhotos);
                else {
                    String summary = matches.stream().map(m -> m.get("requestNumber") + " — " + m.get("title") + " (" + m.get("status") + ")").reduce((a, z) -> a + "\n" + z).orElse("");
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Similar open requests were found:\n" + summary + "\n\nSubmit anyway?", ButtonType.YES, ButtonType.CANCEL);
                    confirm.setHeaderText("Possible duplicate");
                    if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.YES) submitRequest(base, request, selectedPhotos);
                }
            }));
        });
        VBox form = new VBox(9, title, new Label("Issue title"), issue, new Label("Building"), building, otherBuilding, new Label("Room / location"), room, new Label("Maintenance category"), category, otherCategory, new Label("Priority"), priority, new Label("Description"), description, choosePhotos, photoLabel, submit);
        form.setPadding(new Insets(16)); form.setMaxWidth(720); form.setStyle("-fx-background-color: white; -fx-background-radius: 10;");
        setDashboardContent(content, new ScrollPane(form));
    }

    private void submitRequest(String base, Map<String, Object> request, List<java.io.File> photos) {
        post(base, "/api/requests", jsonString(request)).thenAccept(response -> javafx.application.Platform.runLater(() -> {
            if (isFailure(response)) { setStatus(errorText(response), false); return; }
            Map<String, Object> created = jsonObject(response);
            long id = longNumber(String.valueOf(created.get("id")));
            if (photos.isEmpty()) { setStatus("Request " + created.get("requestNumber") + " submitted successfully.", true); return; }
            uploadPhotos(base, id, photos).thenAccept(upload -> javafx.application.Platform.runLater(() -> {
                if (isFailure(upload)) setStatus("Request submitted, but photo upload failed: " + errorText(upload), false);
                else setStatus("Request " + created.get("requestNumber") + " and " + photos.size() + " photo(s) submitted.", true);
            }));
        }));
    }

    private void showReviewQueue(StackPane content, String base) {
        Label title = new Label("Supervisor review queue"); title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        TableView<Map<String, Object>> table = requestTable();
        Button refresh = new Button("Refresh queue");
        refresh.setOnAction(e -> loadReviewRows(base, table));
        Button details = new Button("View request details"); details.setOnAction(e -> withSelected(table, row -> showRequestDetails(row)));
        Button history = new Button("View history"); history.setOnAction(e -> withSelected(table, row -> showHistory(base, row)));
        Button approve = new Button("Approve"); approve.setOnAction(e -> reviewSelected(base, table, "APPROVE", ""));
        Button reject = new Button("Reject"); reject.setOnAction(e -> askReviewReason(base, table, "REJECT", "Reason for rejection"));
        Button askInfo = new Button("Request more information"); askInfo.setOnAction(e -> askReviewReason(base, table, "REQUEST_INFORMATION", "What information is needed?"));
        HBox buttons = new HBox(8, refresh, details, history, approve, reject, askInfo);
        VBox page = new VBox(10, title, new Label("Pending requests can be approved, rejected or returned to the requester."), table, buttons);
        VBox.setVgrow(table, Priority.ALWAYS); setDashboardContent(content, page); loadReviewRows(base, table);
    }

    private void loadReviewRows(String base, TableView<Map<String, Object>> table) {
        get(base, "/api/requests").thenAccept(response -> javafx.application.Platform.runLater(() -> {
            if (isFailure(response)) { setStatus(errorText(response), false); return; }
            List<Map<String, Object>> pending = jsonList(response).stream().filter(r -> "PENDING".equals(r.get("status"))).toList();
            table.setItems(FXCollections.observableArrayList(pending)); setStatus("" + pending.size() + " request(s) need review.", true);
        }));
    }

    private void askReviewReason(String base, TableView<Map<String, Object>> table, String action, String prompt) {
        withSelected(table, row -> { TextInputDialog dialog = new TextInputDialog(); dialog.setTitle("Review request"); dialog.setHeaderText(prompt); dialog.setContentText("Reason / instructions:"); dialog.showAndWait().ifPresent(reason -> { if (reason.isBlank()) { setStatus("Enter a reason or requested information.", false); return; } reviewSelected(base, table, action, reason.trim()); }); });
    }

    private void reviewSelected(String base, TableView<Map<String, Object>> table, String action, String reason) {
        withSelected(table, row -> {
            String body = jsonString(Map.of("action", action, "reason", reason));
            post(base, "/api/requests/" + row.get("id") + "/review-decision", body).thenAccept(response -> javafx.application.Platform.runLater(() -> {
                if (isFailure(response)) setStatus(errorText(response), false);
                else { setStatus("Request " + row.get("requestNumber") + " updated: " + action + ".", true); loadReviewRows(base, table); }
            }));
        });
    }

    private void showAssignment(StackPane content, String base) {
        Label title = new Label("Assign approved requests"); title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        TableView<Map<String, Object>> table = requestTable();
        ComboBox<Map<String, Object>> technician = new ComboBox<>(); technician.setPromptText("Select technician"); technician.setMaxWidth(300);
        technician.setButtonCell(new ListCell<>() { @Override protected void updateItem(Map<String,Object> value, boolean empty) { super.updateItem(value, empty); setText(empty || value == null ? "Select technician" : String.valueOf(value.get("username"))); } });
        technician.setCellFactory(list -> new ListCell<>() { @Override protected void updateItem(Map<String,Object> value, boolean empty) { super.updateItem(value, empty); setText(empty || value == null ? null : value.get("username") + " - " + value.get("fullName") + " | " + value.get("skills") + " | " + value.get("availability") + " | active jobs: " + value.get("activeWorkload")); } });
        table.getSelectionModel().selectedItemProperty().addListener((obs, previous, selected) -> filterTechniciansForRequest(selected, technician));
        TextField instructions = new TextField(); instructions.setPromptText("Work instructions");
        Button assign = new Button("Assign selected request");
        assign.setOnAction(e -> withSelected(table, row -> {
            Map<String,Object> selected = technician.getValue();
            if (selected == null) { setStatus("Select a technician.", false); return; }
            Map<String,Object> body = Map.of("technicianId", longNumber(String.valueOf(selected.get("id"))), "instructions", instructions.getText().trim());
            post(base, "/api/requests/" + row.get("id") + "/assign", jsonString(body)).thenAccept(response -> javafx.application.Platform.runLater(() -> {
                if (isFailure(response)) setStatus(errorText(response), false);
                else { setStatus("Request assigned to " + selected.get("username") + ". A notification was sent to the technician.", true); loadAssignable(base, table); loadTechnicians(base, technician); }
            }));
        }));
        Button refresh = new Button("Refresh"); refresh.setOnAction(e -> { loadAssignable(base, table); loadTechnicians(base, technician); });
        VBox page = new VBox(10, title, new Label("Only approved or reopened requests can be assigned."), refresh, table, technician, instructions, assign);
        VBox.setVgrow(table, Priority.ALWAYS); setDashboardContent(content, page); loadAssignable(base, table); loadTechnicians(base, technician);
    }

    private void loadAssignable(String base, TableView<Map<String, Object>> table) {
        get(base, "/api/requests").thenAccept(response -> javafx.application.Platform.runLater(() -> {
            if (isFailure(response)) { setStatus(errorText(response), false); return; }
            List<Map<String,Object>> rows = jsonList(response).stream().filter(r -> "APPROVED".equals(r.get("status")) || "REOPENED".equals(r.get("status"))).toList();
            table.setItems(FXCollections.observableArrayList(rows)); setStatus(rows.size() + " request(s) ready for assignment.", true);
        }));
    }

    private void loadTechnicians(String base, ComboBox<Map<String, Object>> control) {
        get(base, "/api/technicians").thenAccept(response -> javafx.application.Platform.runLater(() -> {
            if (isFailure(response)) { setStatus(errorText(response), false); return; }
            List<Map<String,Object>> free = jsonList(response).stream().filter(t -> Boolean.TRUE.equals(t.get("availableForAssignment"))).toList();
            control.setUserData(free);
            filterTechniciansForRequest(null, control);
            if (free.isEmpty()) setStatus("No free technicians are available. Check their skills and current assignments.", false);
        }));
    }

    @SuppressWarnings("unchecked")
    private void filterTechniciansForRequest(Map<String,Object> request, ComboBox<Map<String,Object>> control) {
        Object cached = control.getUserData();
        List<Map<String,Object>> free = cached instanceof List<?> values ? (List<Map<String,Object>>) values : List.of();
        if (request == null) { control.setItems(FXCollections.observableArrayList(free)); return; }
        String category = String.valueOf(request.get("category"));
        List<Map<String,Object>> qualified = free.stream().filter(t -> {
            Object skills = t.get("skills");
            if (!(skills instanceof Collection<?> values)) return false;
            return values.stream().map(String::valueOf).anyMatch(skill -> "general".equals(skillKey(skill)) || skillKey(skill).equals(skillKey(category)));
        }).toList();
        control.setValue(null);
        control.setItems(FXCollections.observableArrayList(qualified));
        if (qualified.isEmpty()) setStatus("No free technician has a skill matching " + category + ".", false);
    }

    private String skillKey(String value) {
        String skill = value == null ? "" : value.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
        if (skill.contains("electric")) return "electrical";
        if (skill.contains("plumb") || skill.contains("water") || skill.contains("pipe")) return "plumbing";
        if (skill.contains("carpent") || skill.contains("wood")) return "carpentry";
        if (skill.contains("hvac") || skill.contains("heating") || skill.contains("cooling") || skill.equals("ac")) return "hvac";
        if (skill.equals("it") || skill.startsWith("it") || skill.contains("computer") || skill.contains("network")) return "it";
        return skill;
    }

    private void showCreateTechnician(StackPane content, String base) {
        Label title = new Label("Add technician account");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #14213d;");
        TextField fullName = new TextField(); fullName.setPromptText("Technician full name");
        TextField username = new TextField(); username.setPromptText("Username used to sign in");
        TextField email = new TextField(); email.setPromptText("Email address");
        PasswordField password = new PasswordField(); password.setPromptText("Temporary password (8+ characters)");
        ComboBox<String> skillChoice = new ComboBox<>(FXCollections.observableArrayList("Electrical / Electrician", "Plumbing / Water work", "HVAC / Air conditioning", "Carpentry", "IT / Network", "Cleaning", "Structural", "General", "Other"));
        skillChoice.setPromptText("Select a trade skill"); skillChoice.setMaxWidth(Double.MAX_VALUE);
        TextField otherSkill = new TextField(); otherSkill.setPromptText("Enter another trade skill"); otherSkill.setVisible(false); otherSkill.setManaged(false);
        skillChoice.valueProperty().addListener((obs, old, selected) -> { boolean other = "Other".equals(selected); otherSkill.setVisible(other); otherSkill.setManaged(other); });
        var selectedSkills = FXCollections.<String>observableArrayList();
        ListView<String> skillList = new ListView<>(selectedSkills); skillList.setPrefHeight(90);
        Button addSkill = new Button("Add selected skill");
        addSkill.setOnAction(e -> {
            String selected = skillChoice.getValue();
            String value = "Other".equals(selected) ? otherSkill.getText().trim() : selected;
            if (value == null || value.isBlank()) { setStatus("Select or enter a technician skill first.", false); return; }
            if (!selectedSkills.contains(value)) selectedSkills.add(value);
            otherSkill.clear();
        });
        Button removeSkill = new Button("Remove selected skill");
        removeSkill.setOnAction(e -> { String selected = skillList.getSelectionModel().getSelectedItem(); if (selected != null) selectedSkills.remove(selected); });
        Label help = new Label("The technician signs in with this username and initial password. Assignment is limited to matching skills."); help.setWrapText(true);
        Button create = new Button("Create technician");
        create.setOnAction(e -> {
            if (fullName.getText().isBlank() || username.getText().isBlank() || email.getText().isBlank() || password.getText().length() < 8 || selectedSkills.isEmpty()) {
                setStatus("Complete every field and use a password with at least 8 characters.", false); return;
            }
            Map<String,Object> body = Map.of("fullName", fullName.getText().trim(), "username", username.getText().trim(), "email", email.getText().trim(), "password", password.getText(), "skills", List.copyOf(selectedSkills));
            post(base, "/api/admin/technicians", jsonString(body)).thenAccept(response -> javafx.application.Platform.runLater(() -> {
                if (isFailure(response)) { setStatus(errorText(response), false); return; }
                password.clear(); setStatus("Technician account created. Share the username and temporary password with the technician.", true);
            }));
        });
        VBox form = new VBox(10, title, new Label("Full name"), fullName, new Label("Username"), username, new Label("Email"), email, new Label("Initial password"), password, new Label("Choose technician skill"), skillChoice, otherSkill, addSkill, skillList, removeSkill, help, create);
        form.setPadding(new Insets(22)); form.setMaxWidth(680); setDashboardContent(content, new ScrollPane(form));
    }

    private void showTechnicianRoster(StackPane content, String base) {
        Label title = new Label("Technician roster and availability"); title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #14213d;");
        TableView<Map<String,Object>> table = new TableView<>(); table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        addColumn(table, "Username", "username"); addColumn(table, "Name", "fullName"); addColumn(table, "Skills", "skills");
        addColumn(table, "Availability", "availability"); addColumn(table, "Active jobs", "activeWorkload"); addColumn(table, "Free for work", "availableForAssignment");
        Button refresh = new Button("Refresh roster");
        refresh.setOnAction(e -> get(base, "/api/technicians").thenAccept(response -> javafx.application.Platform.runLater(() -> {
            if (isFailure(response)) { setStatus(errorText(response), false); return; }
            List<Map<String,Object>> technicians = jsonList(response); table.setItems(FXCollections.observableArrayList(technicians));
            setStatus(technicians.size() + " technician account(s). Availability is calculated from current assignments.", true);
        })));
        Button resetPassword = new Button("Reset selected technician password");
        resetPassword.setOnAction(e -> withSelected(table, row -> {
            PasswordField password = new PasswordField(); password.setPromptText("New password (8+ characters)");
            Dialog<ButtonType> dialog = new Dialog<>(); dialog.setTitle("Reset technician password"); dialog.setHeaderText("Set a new sign-in password for " + row.get("username"));
            dialog.getDialogPane().setContent(password); dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            dialog.showAndWait().filter(result -> result == ButtonType.OK).ifPresent(result -> {
                if (password.getText().length() < 8) { setStatus("Password must contain at least 8 characters.", false); return; }
                post(base, "/api/admin/technicians/" + row.get("id") + "/password", jsonString(Map.of("newPassword", password.getText()))).thenAccept(response -> javafx.application.Platform.runLater(() -> setStatus(isFailure(response) ? errorText(response) : "Technician password reset. Share the new password securely.", !isFailure(response))));
            });
        }));
        VBox page = new VBox(10, title, new Label("A technician with an active assignment is not offered another job."), new HBox(8, refresh, resetPassword), table);
        VBox.setVgrow(table, Priority.ALWAYS); setDashboardContent(content, page); refresh.fire();
    }

    private void showNotifications(StackPane content, String base) {
        Label title = new Label("Notifications"); title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #14213d;");
        TableView<Map<String,Object>> table = new TableView<>(); table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        addColumn(table, "Request", "requestNumber"); addColumn(table, "Notification", "title"); addColumn(table, "Message", "message"); addColumn(table, "Created", "createdAt"); addColumn(table, "Read", "read");
        Runnable reload = () -> get(base, "/api/notifications").thenAccept(response -> javafx.application.Platform.runLater(() -> {
            if (isFailure(response)) { setStatus(errorText(response), false); return; }
            List<Map<String,Object>> rows = jsonList(response); table.setItems(FXCollections.observableArrayList(rows));
            long unread = rows.stream().filter(n -> Boolean.FALSE.equals(n.get("read"))).count(); setStatus(unread + " unread notification(s).", true);
        }));
        Button refresh = new Button("Refresh"); refresh.setOnAction(e -> reload.run());
        Button markRead = new Button("Mark selected as read");
        markRead.setOnAction(e -> withSelected(table, row -> post(base, "/api/notifications/" + row.get("id") + "/read", "{}").thenAccept(response -> javafx.application.Platform.runLater(() -> { setStatus(isFailure(response) ? errorText(response) : "Notification marked as read.", !isFailure(response)); reload.run(); }))));
        Button openRequest = new Button("Open related request");
        openRequest.setOnAction(e -> withSelected(table, row -> {
            long id = longNumber(String.valueOf(row.get("requestId")));
            if (id <= 0) { setStatus("This notification has no related request.", false); return; }
            get(base, "/api/requests/" + id).thenAccept(response -> javafx.application.Platform.runLater(() -> { if (isFailure(response)) setStatus(errorText(response), false); else showRequestDetails(jsonObject(response)); }));
        }));
        VBox page = new VBox(10, title, refresh, table, new HBox(8, markRead, openRequest));
        VBox.setVgrow(table, Priority.ALWAYS); setDashboardContent(content, page); reload.run();
    }

    private void showVerificationQueue(StackPane content, String base) {
        Label title = new Label("Verify completed work"); title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        TableView<Map<String, Object>> table = requestTable();
        Button refresh = new Button("Refresh queue"); refresh.setOnAction(e -> loadVerificationRows(base, table));
        Button details = new Button("View details"); details.setOnAction(e -> withSelected(table, this::showRequestDetails));
        Button history = new Button("View history"); history.setOnAction(e -> withSelected(table, row -> showHistory(base, row)));
        Button approve = new Button("Verify complete");
        approve.setOnAction(e -> verificationDecision(base, table, true, ""));
        Button returnWork = new Button("Return for repair");
        returnWork.setOnAction(e -> withSelected(table, row -> {
            TextInputDialog dialog = new TextInputDialog(); dialog.setTitle("Return repair"); dialog.setHeaderText("Explain what still needs to be fixed"); dialog.setContentText("Reason:");
            dialog.showAndWait().ifPresent(reason -> { if (reason.isBlank()) { setStatus("A reason is required.", false); return; } verificationDecision(base, table, false, reason.trim()); });
        }));
        HBox actions = new HBox(8, refresh, details, history, approve, returnWork);
        VBox page = new VBox(10, title, new Label("Review work submitted by technicians before marking it complete."), table, actions);
        VBox.setVgrow(table, Priority.ALWAYS); setDashboardContent(content, page); loadVerificationRows(base, table);
    }

    private void loadVerificationRows(String base, TableView<Map<String, Object>> table) {
        get(base, "/api/requests").thenAccept(response -> javafx.application.Platform.runLater(() -> {
            if (isFailure(response)) { setStatus(errorText(response), false); return; }
            List<Map<String,Object>> rows = jsonList(response).stream().filter(r -> "PENDING_VERIFICATION".equals(r.get("status"))).toList();
            table.setItems(FXCollections.observableArrayList(rows)); setStatus(rows.size() + " work item(s) need verification.", true);
        }));
    }

    private void verificationDecision(String base, TableView<Map<String, Object>> table, boolean approve, String reason) {
        withSelected(table, row -> {
            String body = jsonString(Map.of("approve", approve, "reason", reason));
            post(base, "/api/requests/" + row.get("id") + "/verify", body).thenAccept(response -> javafx.application.Platform.runLater(() -> {
                if (isFailure(response)) setStatus(errorText(response), false);
                else { setStatus(approve ? "Work verified and marked complete." : "Work returned to the technician.", true); loadVerificationRows(base, table); }
            }));
        });
    }

    private void showReport(StackPane content, String base) {
        Label title = new Label("Maintenance summary report"); title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        TextArea report = new TextArea(); report.setEditable(false); report.setWrapText(true);
        Button refresh = new Button("Refresh report"); refresh.setOnAction(e -> get(base, "/api/reports/summary").thenAccept(r -> javafx.application.Platform.runLater(() -> { if (isFailure(r)) setStatus(errorText(r), false); else report.setText(prettyJson(r)); })));
        VBox page = new VBox(10, title, refresh, report); VBox.setVgrow(report, Priority.ALWAYS); setDashboardContent(content, page); refresh.fire();
    }

    private void submitRequestedInfo(String base, Map<String, Object> row, TableView<Map<String, Object>> table, String role) {
        if (!"NEEDS_INFORMATION".equals(row.get("status"))) { setStatus("This request is not waiting for additional information.", false); return; }
        TextInputDialog dialog = new TextInputDialog(); dialog.setTitle("Add information"); dialog.setHeaderText("Provide the information requested by the supervisor"); dialog.setContentText("Additional information:");
        dialog.showAndWait().ifPresent(text -> { if (text.isBlank()) { setStatus("Enter the requested information.", false); return; } post(base, "/api/requests/" + row.get("id") + "/information", jsonString(Map.of("text", text.trim()))).thenAccept(r -> javafx.application.Platform.runLater(() -> { setStatus(isFailure(r) ? errorText(r) : "Information submitted. The request is back in the review queue.", !isFailure(r)); loadRequests(base, role, table); })); });
    }

    private void showRequestDetails(Map<String, Object> row) {
        String text = "Request: " + row.get("requestNumber") + "\nTitle: " + row.get("title") + "\nBuilding: " + row.get("building") + "\nRoom: " + row.get("room") + "\nCategory: " + row.get("category") + "\nPriority: " + row.get("priority") + "\nStatus: " + row.get("status") + "\nRequester: " + row.get("requester") + "\nTechnician: " + row.getOrDefault("technician", "") + "\nInstructions: " + row.getOrDefault("instructions", "") + "\n\nProblem description:\n" + row.get("description") + "\n\nReview note: " + row.getOrDefault("reviewNote", "") + "\nRejection reason: " + row.getOrDefault("rejectionReason", "");
        showAlert("Request details", text);
    }

    private void showHistory(String base, Map<String, Object> row) {
        get(base, "/api/requests/" + row.get("id") + "/history").thenAccept(response -> javafx.application.Platform.runLater(() -> {
            if (isFailure(response)) { showAlert("Request history", errorText(response)); return; }
            TableView<Map<String, Object>> table = new TableView<>();
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
            addColumn(table, "User ID", "actorId");
            addColumn(table, "User", "actor");
            addColumn(table, "Role", "actorRole");
            addColumn(table, "Status", "status");
            addColumn(table, "Message / event", "note");
            addColumn(table, "Time", "createdAt");
            table.setItems(FXCollections.observableArrayList(jsonList(response)));
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Request history");
            dialog.setHeaderText("Request " + row.get("requestNumber") + " · message author IDs are shown for accountability");
            dialog.getDialogPane().setContent(table);
            dialog.getDialogPane().setPrefSize(940, 480);
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            dialog.showAndWait();
        }));
    }

    private void showPhotos(String base, Map<String, Object> row) {
        get(base, "/api/requests/" + row.get("id") + "/photos").thenAccept(response -> javafx.application.Platform.runLater(() -> {
            if (isFailure(response)) { setStatus(errorText(response), false); return; }
            List<Map<String, Object>> photos = jsonList(response);
            if (photos.isEmpty()) { showAlert("Request photos", "No photographs are attached to this request."); return; }
            List<String> names = photos.stream().map(p -> String.valueOf(p.get("fileName"))).toList();
            ChoiceDialog<String> chooser = new ChoiceDialog<>(names.get(0), names); chooser.setTitle("Request photos"); chooser.setHeaderText("Choose a problem photograph");
            chooser.showAndWait().ifPresent(name -> photos.stream().filter(p -> name.equals(p.get("fileName"))).findFirst().ifPresent(p -> loadPhoto(base, row, p)));
        }));
    }

    private void loadPhoto(String base, Map<String, Object> row, Map<String, Object> photo) {
        try {
            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + "/api/requests/" + row.get("id") + "/photos/" + photo.get("id"))).GET();
            addAuth(request);
            client.sendAsync(request.build(), HttpResponse.BodyHandlers.ofByteArray()).thenAccept(response -> javafx.application.Platform.runLater(() -> {
                if (response.statusCode() >= 400) { setStatus("Could not load photo (HTTP " + response.statusCode() + ").", false); return; }
                ImageView image = new ImageView(new Image(new ByteArrayInputStream(response.body()))); image.setPreserveRatio(true); image.setFitWidth(720); image.setFitHeight(520);
                Stage window = new Stage(); window.setTitle(String.valueOf(photo.get("fileName"))); window.setScene(new Scene(new StackPane(image), 740, 540)); window.show();
            })).exceptionally(e -> { javafx.application.Platform.runLater(() -> setStatus("Could not load the photo.", false)); return null; });
        } catch (Exception e) { setStatus("Could not load the photo.", false); }
    }

    private CompletableFuture<String> uploadPhotos(String base, long id, List<java.io.File> files) {
        String boundary = "----CampusCare" + UUID.randomUUID();
        try {
            ByteArrayOutputStream data = new ByteArrayOutputStream();
            for (java.io.File file : files) {
                String safeName = file.getName().replace("\"", "_").replace("\r", "_").replace("\n", "_");
                data.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"files\"; filename=\"" + safeName + "\"\r\nContent-Type: " + imageType(file) + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
                data.write(Files.readAllBytes(file.toPath())); data.write("\r\n".getBytes(StandardCharsets.UTF_8));
            }
            data.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + "/api/requests/" + id + "/photos"))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary).timeout(java.time.Duration.ofSeconds(30))
                    .POST(HttpRequest.BodyPublishers.ofByteArray(data.toByteArray()));
            addAuth(request);
            return client.sendAsync(request.build(), HttpResponse.BodyHandlers.ofString()).thenApply(r -> r.statusCode() + "\n" + r.body()).exceptionally(e -> "ERROR: " + e.getMessage());
        } catch (IOException e) { return CompletableFuture.completedFuture("ERROR: Could not read selected photos"); }
    }

    private String imageType(java.io.File f) { String n = f.getName().toLowerCase(Locale.ROOT); return n.endsWith(".png") ? "image/png" : n.endsWith(".gif") ? "image/gif" : "image/jpeg"; }

    private void withSelected(TableView<Map<String, Object>> table, java.util.function.Consumer<Map<String, Object>> action) {
        Map<String, Object> row = table.getSelectionModel().getSelectedItem();
        if (row == null) { setStatus("Select a request first.", false); return; }
        action.accept(row);
    }

    private void setStatus(String text, boolean success) {
        if (dashboardMessage != null) { dashboardMessage.setText(text); dashboardMessage.setStyle(success ? "-fx-text-fill: #15803d;" : "-fx-text-fill: #b91c1c;"); }
    }

    private void addAuth(HttpRequest.Builder request) {
        if (user != null && pass != null) {
            String auth = Base64.getEncoder().encodeToString((user + ":" + pass).getBytes(StandardCharsets.UTF_8));
            request.header("Authorization", "Basic " + auth);
        }
    }

    private List<Map<String, Object>> jsonList(String response) {
        try { return mapper.readValue(response.substring(response.indexOf('\n') + 1), new TypeReference<List<Map<String, Object>>>() {}); }
        catch (Exception e) { return List.of(); }
    }

    private Map<String, Object> jsonObject(String response) {
        try { String body = response.contains("\n") ? response.substring(response.indexOf('\n') + 1) : response; return mapper.readValue(body, new TypeReference<Map<String, Object>>() {}); }
        catch (Exception e) { return Map.of(); }
    }

    private String jsonString(Object value) { try { return mapper.writeValueAsString(value); } catch (Exception e) { return "{}"; } }

    private String prettyJson(String response) { try { return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(mapper.readTree(response.substring(response.indexOf('\n') + 1))); } catch (Exception e) { return responseText(response); } }

    private void showAlert(String title, String text) { Alert alert = new Alert(Alert.AlertType.INFORMATION, text, ButtonType.OK); alert.setTitle(title); alert.setHeaderText(null); alert.getDialogPane().setPrefWidth(540); alert.showAndWait(); }

    private void showDashboard(VBox box, String base, String profile) {
        box.getChildren().clear();
        Button signOut = new Button("Sign out");
        signOut.setOnAction(e -> {
            user = null;
            pass = null;
            signInPassword.clear();
            signInButton.setDisable(false);
            box.getChildren().setAll(authChildren);
        });
        output = new TextArea();
        output.setEditable(false);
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
        priority.getItems().addAll("NORMAL", "HIGH", "URGENT");
        priority.setValue("NORMAL");
        ComboBox<String> action = new ComboBox<>();
        action.getItems().addAll("ACCEPT", "START", "HOLD", "RESUME", "SUBMIT");
        action.setValue("ACCEPT");
        Button refresh = button("Refresh requests", () -> get(base, "/api/requests"));
        Button send = button("Submit request",
                () -> post(base, "/api/requests",
                        "{\"title\":\"" + escape(title.getText()) + "\",\"category\":\"" + escape(category.getText())
                                + "\",\"building\":\"" + escape(building.getText()) + "\",\"room\":\""
                                + escape(room.getText()) + "\",\"description\":\"" + escape(description.getText())
                                + "\",\"priority\":\"" + priority.getValue() + "\"}"));
        Button history = button("View history", () -> get(base, "/api/requests/" + requestId.getText() + "/history"));
        Button approve = button("Approve", () -> post(base, "/api/requests/" + requestId.getText() + "/review",
                "{\"approve\":true,\"reason\":\"\"}"));
        Button reject = button("Reject", () -> post(base, "/api/requests/" + requestId.getText() + "/review",
                "{\"approve\":false,\"reason\":\"" + escape(note.getText()) + "\"}"));
        Button technicians = button("List technicians", () -> get(base, "/api/technicians"));
        Button assign = button("Assign technician",
                () -> post(base, "/api/requests/" + requestId.getText() + "/assign", "{\"technicianId\":"
                        + number(technicianId.getText()) + ",\"instructions\":\"" + escape(note.getText()) + "\"}"));
        Button progress = button("Apply technician action",
                () -> post(base, "/api/requests/" + requestId.getText() + "/progress?action=" + action.getValue(),
                        "{\"text\":\"" + escape(note.getText()) + "\"}"));
        Button verify = button("Verify complete", () -> post(base, "/api/requests/" + requestId.getText() + "/verify",
                "{\"approve\":true,\"reason\":\"\"}"));
        Button returnWork = button("Return for repair",
                () -> post(base, "/api/requests/" + requestId.getText() + "/verify",
                        "{\"approve\":false,\"reason\":\"" + escape(note.getText()) + "\"}"));
        Button report = button("Summary report", () -> get(base, "/api/reports/summary"));
        VBox form = new VBox(8, new Label("New request"), title, category, building, room, description, priority, send);
        VBox workflow = new VBox(8, new Label("Workflow actions (authorized by server role)"), requestId, history,
                new HBox(8, approve, reject), technicians, technicianId, note, assign, new HBox(8, action, progress),
                new HBox(8, verify, returnWork), report);
        box.getChildren().addAll(new HBox(10, new Label("Signed in: " + profile), signOut), refresh,
                form, new Separator(), workflow, output);
    }

    private void showAlert(String text) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, text, ButtonType.OK);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    private Button button(String label, java.util.function.Supplier<CompletableFuture<String>> fn) {
        Button b = new Button(label);
        b.setOnAction(e -> {
            b.setDisable(true);
            fn.get().thenAccept(s -> javafx.application.Platform.runLater(() -> {
                output.setText(responseText(s));
                output.setStyle(isFailure(s) ? "-fx-text-fill: #b91c1c;" : "-fx-text-fill: #1f2937;");
                b.setDisable(false);
            }));
        });
        return b;
    }

    private CompletableFuture<String> get(String base, String path) {
        return call(base, "GET", path, null);
    }

    private CompletableFuture<String> post(String base, String path, String body) {
        return call(base, "POST", path, body);
    }

    private CompletableFuture<String> call(String base, String method, String path, String body) {
        return call(base, method, path, body, true);
    }

    private CompletableFuture<String> call(String base, String method, String path, String body,
            boolean authenticated) {
        try {
            var b = HttpRequest.newBuilder(URI.create(base + path)).header("Content-Type", "application/json");
            if (authenticated && user != null && pass != null) {
                String auth = Base64.getEncoder().encodeToString((user + ":" + pass).getBytes(StandardCharsets.UTF_8));
                b.header("Authorization", "Basic " + auth);
            }
            if (method.equals("GET"))
                b.GET();
            else
                b.method(method, HttpRequest.BodyPublishers.ofString(body == null ? "{}" : body));
            b.timeout(java.time.Duration.ofSeconds(15));
            return client.sendAsync(b.build(), HttpResponse.BodyHandlers.ofString())
                    .thenApply(r -> r.statusCode() + "\n" + r.body()).exceptionally(
                            e -> "ERROR: " + (e.getCause() == null ? e.getMessage() : e.getCause().getMessage()));
        } catch (Exception e) {
            return CompletableFuture.completedFuture("ERROR: " + e.getMessage());
        }
    }

    private String number(String s) {
        try {
            return Long.toString(Long.parseLong(s));
        } catch (Exception e) {
            return "0";
        }
    }

    private long longNumber(String s) {
        try { return Long.parseLong(s); } catch (Exception e) { return -1L; }
    }

    private String escape(String s) {
        if (s == null)
            return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
