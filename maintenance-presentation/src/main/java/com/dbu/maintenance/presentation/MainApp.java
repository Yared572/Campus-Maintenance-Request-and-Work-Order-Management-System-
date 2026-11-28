package com.dbu.maintenance.presentation;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.CompletableFuture;

public class MainApp extends Application {
    private static final String API_BASE = System.getenv().getOrDefault("MAINTENANCE_SERVER_URL", "http://localhost:8080");
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(5)).build();
    private String user, pass;
    private TextArea output;
    private Button signInButton;
    private PasswordField signInPassword;
    private java.util.List<javafx.scene.Node> authChildren;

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
                                        showDashboard(shell, API_BASE, p);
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
        Button passwordButton = new Button("Change password");
        passwordButton.setOnAction(e -> changePassword(base));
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
        box.getChildren().addAll(new HBox(10, new Label("Signed in: " + profile), passwordButton, signOut), refresh,
                form, new Separator(), workflow, output);
    }

    private void changePassword(String base) {
        PasswordField current = new PasswordField(), next = new PasswordField(), confirm = new PasswordField();
        current.setPromptText("Current password");
        next.setPromptText("New password (8+ characters)");
        confirm.setPromptText("Confirm new password");
        GridPane fields = new GridPane();
        fields.setHgap(8);
        fields.setVgap(8);
        fields.addRow(0, new Label("Current"), current);
        fields.addRow(1, new Label("New"), next);
        fields.addRow(2, new Label("Confirm"), confirm);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Change password");
        dialog.setHeaderText("Choose a new password for your account");
        dialog.getDialogPane().setContent(fields);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.showAndWait().filter(result -> result == ButtonType.OK).ifPresent(result -> {
            if (current.getText().isEmpty() || next.getText().isEmpty() || confirm.getText().isEmpty()) {
                showAlert("Complete all password fields.");
                return;
            }
            if (next.getText().length() < 8) {
                showAlert("Your new password must contain at least 8 characters.");
                return;
            }
            if (!next.getText().equals(confirm.getText())) {
                showAlert("The new passwords do not match.");
                return;
            }
            String newPassword = next.getText();
            String json = "{\"currentPassword\":\"" + escape(current.getText()) + "\",\"newPassword\":\""
                    + escape(newPassword) + "\"}";
            post(base, "/api/auth/password", json).thenAccept(response -> javafx.application.Platform.runLater(() -> {
                if (isSuccess(response)) {
                    pass = newPassword;
                    showAlert("Password changed successfully.");
                } else
                    showAlert(responseText(response));
            }));
        });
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

    private String escape(String s) {
        if (s == null)
            return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
