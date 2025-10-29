package com.lottery;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public class LotteryApp extends Application {
    private Stage primaryStage;
    private Connection conn;
    private String currentUser;
    private String currentUserName;

    private static final String DB_URL = "jdbc:mysql://localhost:3306/lottery_db";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "";
    private static final String ADMIN_PASSWORD = "admin123";

    @Override
    public void start(Stage stage) {
        primaryStage = stage;
        primaryStage.setTitle("Lottery Application");
        connectDatabase();
        showUserLoginPage();
        primaryStage.show();
    }

    private void applyDarkTheme(Scene scene) {
        scene.getStylesheets().add(getClass().getResource("/dark-theme.css").toExternalForm());
    }

    private void stylizeDialog(Dialog<?> dialog) {
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("/dark-theme.css").toExternalForm());
        dialog.getDialogPane().getStyleClass().add("custom-alert");
    }

    private void connectDatabase() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        } catch (Exception e) {
            showAlert("Database Error", "Failed to connect to database: " + e.getMessage());
            System.exit(1);
        }
    }

    private void showUserLoginPage() {
        VBox layout = new VBox(18);
        layout.setPadding(new Insets(0));
        layout.setAlignment(Pos.CENTER);

        Label title = new Label("Feeling Lucky?");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 48));
        title.setAlignment(Pos.CENTER);

        TextField phoneField = new TextField();
        phoneField.setPromptText("Enter your phone number");
        phoneField.setMaxWidth(280);

        HBox otpBox = new HBox(12);
        otpBox.setAlignment(Pos.CENTER);

        TextField otpField = new TextField();
        otpField.setPromptText("Enter OTP");
        otpField.setMaxWidth(130);

        Button getOtpBtn = new Button("Get OTP");
        getOtpBtn.setMinWidth(100);
        getOtpBtn.setOnAction(e -> {
            if (phoneField.getText().isEmpty()) {
                showAlert("Error", "Please enter phone number first");
            } else {
                String otp = generateOTP();
                showAlert("Your OTP", "Your OTP is: " + otp);
                otpField.setText(otp);
            }
        });
        otpBox.getChildren().addAll(otpField, getOtpBtn);

        Button signInBtn = new Button("Sign In");
        signInBtn.setMinWidth(160);
        signInBtn.setOnAction(e -> handleUserLogin(phoneField.getText(), otpField.getText()));

        Button adminBtn = new Button("Go to Admin Login");
        adminBtn.setMinWidth(220);
        adminBtn.setOnAction(e -> showAdminLoginPage());

        layout.getChildren().addAll(title, phoneField, otpBox, signInBtn, adminBtn);

        Scene scene = new Scene(layout, 800, 600);
        applyDarkTheme(scene);
        primaryStage.setScene(scene);
    }

    private String generateOTP() {
        return String.format("%04d", (int) (Math.random() * 10000));
    }

    private void handleUserLogin(String phone, String otp) {
        if (phone.isEmpty() || otp.isEmpty()) {
            showAlert("Error", "Please fill in all fields");
            return;
        }
        if (otp.length() != 4) {
            showAlert("Error", "Invalid OTP - must be 4 digits");
            return;
        }
        try {
            String query = "SELECT name FROM users WHERE phone = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setString(1, phone);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                currentUser = phone;
                currentUserName = rs.getString("name");
                showUserMainMenu();
            } else {
                TextInputDialog dialog = new TextInputDialog();
                stylizeDialog(dialog);
                dialog.setTitle("Welcome!");
                dialog.setHeaderText("First time user");
                dialog.setContentText("Please enter your name:");
                Optional<String> result = dialog.showAndWait();

                if (result.isPresent() && !result.get().isEmpty()) {
                    String name = result.get();
                    String insertQuery = "INSERT INTO users (phone, name) VALUES (?, ?)";
                    PreparedStatement insertStmt = conn.prepareStatement(insertQuery);
                    insertStmt.setString(1, phone);
                    insertStmt.setString(2, name);
                    insertStmt.executeUpdate();

                    currentUser = phone;
                    currentUserName = name;
                    showUserMainMenu();
                }
            }
        } catch (SQLException e) {
            showAlert("Database Error", e.getMessage());
        }
    }

    private void showAdminLoginPage() {
        VBox layout = new VBox(18);
        layout.setPadding(new Insets(0));
        layout.setAlignment(Pos.CENTER);

        Label title = new Label("Admin Login");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 40));

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Enter admin password");
        passwordField.setMaxWidth(280);

        Button signInBtn = new Button("Sign In");
        signInBtn.setMinWidth(160);
        signInBtn.setOnAction(e -> {
            if (passwordField.getText().equals(ADMIN_PASSWORD)) {
                showAdminMenu();
            } else {
                showAlert("Error", "Invalid password");
            }
        });

        Button userBtn = new Button("Go to User Login");
        userBtn.setMinWidth(220);
        userBtn.setOnAction(e -> showUserLoginPage());

        layout.getChildren().addAll(title, passwordField, signInBtn, userBtn);
        Scene scene = new Scene(layout, 800, 600);
        applyDarkTheme(scene);
        primaryStage.setScene(scene);
    }

    private void showUserMainMenu() {
        VBox layout = new VBox(18);
        layout.setPadding(new Insets(0));
        layout.setAlignment(Pos.CENTER);

        Label welcome = new Label("Welcome, " + currentUserName + "!");
        welcome.setFont(Font.font("Segoe UI", FontWeight.BOLD, 40));
        welcome.setAlignment(Pos.CENTER);

        VBox buttonBox = new VBox(18);
        buttonBox.setAlignment(Pos.CENTER);

        Button eventListBtn = new Button("Event List");
        eventListBtn.setMinWidth(220);
        eventListBtn.setOnAction(e -> showEventListMenu());

        Button liveStatsBtn = new Button("Live Statistics");
        liveStatsBtn.setMinWidth(220);
        liveStatsBtn.setOnAction(e -> showLiveStatisticsMenu());

        Button signOutBtn = new Button("Sign Out");
        signOutBtn.setMinWidth(220);
        signOutBtn.setOnAction(e -> showUserLoginPage());

        buttonBox.getChildren().addAll(eventListBtn, liveStatsBtn, signOutBtn);
        layout.getChildren().addAll(welcome, buttonBox);

        Scene scene = new Scene(layout, 800, 600);
        applyDarkTheme(scene);
        primaryStage.setScene(scene);
    }

    private void showEventListMenu() {
        BorderPane layout = new BorderPane();

        Label title = new Label("Available Events");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        title.setPadding(new Insets(20));

        ScrollPane scrollPane = new ScrollPane();
        VBox eventList = new VBox(12);
        eventList.setPadding(new Insets(20));

        try {
            String query = "SELECT * FROM events WHERE draw_date >= CURDATE() ORDER BY draw_date";
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            while (rs.next()) {
                int eventId = rs.getInt("id");
                String eventName = rs.getString("event_name");
                double ticketPrice = rs.getDouble("ticket_price");
                double milestone1 = rs.getDouble("milestone1");
                double milestone2 = rs.getDouble("milestone2");
                LocalDate drawDate = rs.getDate("draw_date").toLocalDate();

                double totalSales = getTotalSales(eventId);
                double prizePool = totalSales * 0.7;
                int milestonesUnlocked = 0;
                if (prizePool >= milestone2) {
                    milestonesUnlocked = 2;
                } else if (prizePool >= milestone1) {
                    milestonesUnlocked = 1;
                }

                VBox eventBox = createEventCard(eventId, eventName, ticketPrice, prizePool, milestonesUnlocked, drawDate);
                eventBox.getStyleClass().add("event-card");
                eventList.getChildren().add(eventBox);
            }
        } catch (SQLException e) {
            showAlert("Error", e.getMessage());
        }

        scrollPane.setContent(eventList);
        scrollPane.setFitToWidth(true);

        Button backBtn = new Button("Back to Main Menu");
        backBtn.setMinWidth(220);
        backBtn.setOnAction(e -> showUserMainMenu());

        HBox bottomBox = new HBox(backBtn);
        bottomBox.setAlignment(Pos.CENTER);
        bottomBox.setPadding(new Insets(20));

        layout.setTop(title);
        layout.setCenter(scrollPane);
        layout.setBottom(bottomBox);

        Scene scene = new Scene(layout, 800, 600);
        applyDarkTheme(scene);
        primaryStage.setScene(scene);
    }

    private VBox createEventCard(int eventId, String name, double price, double prizePool, int milestones, LocalDate drawDate) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(15));

        Label nameLabel = new Label(name);
        nameLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));

        Label priceLabel = new Label("Ticket Price: ₹" + price);
        Label poolLabel = new Label("Prize Pool: ₹" + String.format("%.2f", prizePool));
        Label milestonesLabel = new Label("Milestones Unlocked: " + milestones);
        Label dateLabel = new Label("Draw Date: " + drawDate.toString());

        HBox buyBox = new HBox(10);
        buyBox.setAlignment(Pos.CENTER_LEFT);

        Spinner<Integer> ticketSpinner = new Spinner<>(1, 100, 1);
        ticketSpinner.setPrefWidth(80);

        Button buyBtn = new Button("Buy Tickets");
        buyBtn.setMinWidth(120);
        buyBtn.setOnAction(e -> buyTickets(eventId, ticketSpinner.getValue()));

        buyBox.getChildren().addAll(new Label("Quantity:"), ticketSpinner, buyBtn);

        card.getChildren().addAll(nameLabel, priceLabel, poolLabel, milestonesLabel, dateLabel, buyBox);
        return card;
    }

    private void buyTickets(int eventId, int quantity) {
        try {
            String query = "INSERT INTO purchases (user_phone, event_id, quantity, purchase_date) VALUES (?, ?, ?, CURDATE())";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setString(1, currentUser);
            stmt.setInt(2, eventId);
            stmt.setInt(3, quantity);
            stmt.executeUpdate();

            showAlert("Success", "Successfully purchased " + quantity + " ticket(s)!");
            showEventListMenu();
        } catch (SQLException e) {
            showAlert("Error", "Failed to purchase tickets: " + e.getMessage());
        }
    }

    private void showLiveStatisticsMenu() {
        BorderPane layout = new BorderPane();

        Label title = new Label("My Live Statistics");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        title.setPadding(new Insets(20));

        ScrollPane scrollPane = new ScrollPane();
        VBox statsList = new VBox(12);
        statsList.setPadding(new Insets(20));

        try {
            String query = "SELECT e.*, p.quantity, w.won FROM events e " +
                    "JOIN purchases p ON e.id = p.event_id " +
                    "LEFT JOIN winners w ON e.id = w.event_id AND p.user_phone = w.user_phone " +
                    "WHERE p.user_phone = ? ORDER BY e.draw_date";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setString(1, currentUser);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                String eventName = rs.getString("event_name");
                double ticketPrice = rs.getDouble("ticket_price");
                double milestone1 = rs.getDouble("milestone1");
                double milestone2 = rs.getDouble("milestone2");
                LocalDate drawDate = rs.getDate("draw_date").toLocalDate();
                int quantity = rs.getInt("quantity");
                boolean won = rs.getBoolean("won");

                int eventId = rs.getInt("id");
                double totalSales = getTotalSales(eventId);
                double prizePool = totalSales * 0.7;
                int milestonesUnlocked = 0;
                if (prizePool >= milestone2) {
                    milestonesUnlocked = 2;
                } else if (prizePool >= milestone1) {
                    milestonesUnlocked = 1;
                }

                VBox statBox = createStatCard(eventName, ticketPrice, prizePool, milestonesUnlocked, drawDate, quantity, won);
                statBox.getStyleClass().add("stat-card");
                statsList.getChildren().add(statBox);
            }
        } catch (SQLException e) {
            showAlert("Error", e.getMessage());
        }

        scrollPane.setContent(statsList);
        scrollPane.setFitToWidth(true);

        Button backBtn = new Button("Back to Main Menu");
        backBtn.setMinWidth(220);
        backBtn.setOnAction(e -> showUserMainMenu());

        HBox bottomBox = new HBox(backBtn);
        bottomBox.setAlignment(Pos.CENTER);
        bottomBox.setPadding(new Insets(20));

        layout.setTop(title);
        layout.setCenter(scrollPane);
        layout.setBottom(bottomBox);

        Scene scene = new Scene(layout, 800, 600);
        applyDarkTheme(scene);
        primaryStage.setScene(scene);
    }

    private VBox createStatCard(String name, double price, double prizePool, int milestones, LocalDate drawDate, int quantity, boolean won) {
    VBox card = new VBox(10);
    card.setPadding(new Insets(20));
    card.getStyleClass().add("stat-card");

    Label nameLabel = new Label("🎲 " + name);
    nameLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
    nameLabel.setStyle("-fx-text-fill: #ffd700;"); // gold accent

    HBox priceBox = new HBox(12, emojiLabel("💸"), styledValue("Ticket Price", "₹" + price));
    HBox poolBox = new HBox(12, emojiLabel("🏆"), styledValue("Prize Pool", "₹" + String.format("%.2f", prizePool)));
    HBox milestoneBox = new HBox(12, emojiLabel("🎯"), styledValue("Milestones Unlocked", String.valueOf(milestones)));
    HBox ticketsBox = new HBox(12, emojiLabel("🎟️"), styledValue("Tickets Purchased", String.valueOf(quantity)));
    HBox dateBox = new HBox(12, emojiLabel("📅"), styledValue("Draw Date", drawDate.toString()));

    Label wonLabel = new Label(won ? "🎉 YOU WON! 🎉" : "Not yet drawn");
    wonLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 17));
    wonLabel.setStyle(won ? "-fx-text-fill: #2ecc40;" : "-fx-text-fill: #888;");

    card.getChildren().addAll(nameLabel, priceBox, poolBox, milestoneBox, ticketsBox, dateBox, wonLabel);
    return card;
}

private HBox styledValue(String label, String value) {
    Label labelNode = new Label(label + ": ");
    labelNode.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
    labelNode.setStyle("-fx-text-fill: #f3f3fa;");

    Label valueNode = new Label(value);
    valueNode.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 16));
    valueNode.setStyle("-fx-text-fill: #b3b7ee;");

    return new HBox(2, labelNode, valueNode);
}

private Label emojiLabel(String emoji) {
    Label l = new Label(emoji);
    l.setFont(Font.font("Segoe UI Emoji", FontWeight.NORMAL, 18));
    l.setStyle("-fx-text-fill: #ffd700;");
    return l;
}

    private void showAdminMenu() {
        BorderPane layout = new BorderPane();

        Label title = new Label("Admin Panel");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 32));
        title.setPadding(new Insets(20));

        VBox centerBox = new VBox(18);
        centerBox.setPadding(new Insets(20));
        centerBox.setAlignment(Pos.TOP_CENTER);

        VBox addEventBox = new VBox(8);
        addEventBox.setPadding(new Insets(20));

        Label addEventTitle = new Label("Add New Event");
        addEventTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));

        TextField eventNameField = new TextField();
        eventNameField.setPromptText("Event Name");
        eventNameField.setMaxWidth(220);

        TextField ticketPriceField = new TextField();
        ticketPriceField.setPromptText("Ticket Price");
        ticketPriceField.setMaxWidth(220);

        TextField milestone1Field = new TextField();
        milestone1Field.setPromptText("Milestone 1 Goal Amount");
        milestone1Field.setMaxWidth(220);

        TextField milestone2Field = new TextField();
        milestone2Field.setPromptText("Milestone 2 Goal Amount");
        milestone2Field.setMaxWidth(220);

        DatePicker drawDatePicker = new DatePicker();
        drawDatePicker.setPromptText("Draw Date");
        drawDatePicker.setMaxWidth(220);

        Button addEventBtn = new Button("Add Event");
        addEventBtn.setMinWidth(160);
        addEventBtn.setOnAction(e -> addEvent(eventNameField.getText(), ticketPriceField.getText(),
                milestone1Field.getText(), milestone2Field.getText(),
                drawDatePicker.getValue()));

        addEventBox.getChildren().addAll(addEventTitle, eventNameField, ticketPriceField,
                milestone1Field, milestone2Field, drawDatePicker, addEventBtn);

        HBox actionsBox = new HBox(18);
        actionsBox.setAlignment(Pos.CENTER);

        Button drawWinnerBtn = new Button("Draw Winner");
        drawWinnerBtn.setMinWidth(160);
        drawWinnerBtn.setOnAction(e -> showDrawWinnerDialog());

        Button deleteEventBtn = new Button("Delete Event");
        deleteEventBtn.setMinWidth(160);
        deleteEventBtn.setOnAction(e -> showDeleteEventDialog());

        Button signOutBtn = new Button("Sign Out");
        signOutBtn.setMinWidth(160);
        signOutBtn.setOnAction(e -> showAdminLoginPage());

        actionsBox.getChildren().addAll(drawWinnerBtn, deleteEventBtn, signOutBtn);

        centerBox.getChildren().addAll(addEventBox, actionsBox);

        layout.setTop(title);
        layout.setCenter(centerBox);

        Scene scene = new Scene(layout, 800, 600);
        applyDarkTheme(scene);
        primaryStage.setScene(scene);
    }

    private void addEvent(String name, String priceStr, String milestone1Str, String milestone2Str, LocalDate drawDate) {
        if (name.isEmpty() || priceStr.isEmpty() || milestone1Str.isEmpty() ||
                milestone2Str.isEmpty() || drawDate == null) {
            showAlert("Error", "Please fill in all fields");
            return;
        }

        try {
            double price = Double.parseDouble(priceStr);
            double milestone1 = Double.parseDouble(milestone1Str);
            double milestone2 = Double.parseDouble(milestone2Str);

            String query = "INSERT INTO events (event_name, ticket_price, milestone1, milestone2, draw_date) VALUES (?, ?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setString(1, name);
            stmt.setDouble(2, price);
            stmt.setDouble(3, milestone1);
            stmt.setDouble(4, milestone2);
            stmt.setDate(5, java.sql.Date.valueOf(drawDate));
            stmt.executeUpdate();

            showAlert("Success", "Event added successfully!");
            showAdminMenu();
        } catch (NumberFormatException e) {
            showAlert("Error", "Invalid number format");
        } catch (SQLException e) {
            showAlert("Error", "Failed to add event: " + e.getMessage());
        }
    }

    private void showDrawWinnerDialog() {
        Dialog<Integer> dialog = new Dialog<>();
        stylizeDialog(dialog);
        dialog.setTitle("Draw Winner");
        dialog.setHeaderText("Select event to draw winner");

        VBox content = new VBox(10);
        ComboBox<String> eventCombo = new ComboBox<>();

        try {
            String query = "SELECT id, event_name FROM events WHERE draw_date <= CURDATE() " +
                    "AND id NOT IN (SELECT DISTINCT event_id FROM winners WHERE position = 1)";
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            while (rs.next()) {
                eventCombo.getItems().add(rs.getInt("id") + " - " + rs.getString("event_name"));
            }
        } catch (SQLException e) {
            showAlert("Error", e.getMessage());
        }

        content.getChildren().add(eventCombo);
        dialog.getDialogPane().setContent(content);

        ButtonType drawButtonType = new ButtonType("Draw", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(drawButtonType, ButtonType.CANCEL);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == drawButtonType && eventCombo.getValue() != null) {
                String selected = eventCombo.getValue();
                return Integer.parseInt(selected.split(" - ")[0]);
            }
            return null;
        });

        Optional<Integer> result = dialog.showAndWait();
        result.ifPresent(this::drawWinners);
    }

    private void drawWinners(int eventId) {
        try {
            String query = "SELECT user_phone, quantity FROM purchases WHERE event_id = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, eventId);
            ResultSet rs = stmt.executeQuery();

            List<String> participants = new ArrayList<>();
            while (rs.next()) {
                String phone = rs.getString("user_phone");
                int quantity = rs.getInt("quantity");
                for (int i = 0; i < quantity; i++) {
                    participants.add(phone);
                }
            }

            if (participants.isEmpty()) {
                showAlert("Error", "No participants for this event");
                return;
            }

            double totalSales = getTotalSales(eventId);
            double prizePool = totalSales * 0.7;

            Collections.shuffle(participants);

            double[] prizeDistribution = {0.5, 0.3, 0.2};
            int[] positions = {1, 2, 3};

            
            List<String> uniqueWinners = new ArrayList<>();
            Set<String> selectedWinnersSet = new HashSet<>();
            int participantIndex = 0;

            while (uniqueWinners.size() < 3 && participantIndex < participants.size()) {
                String potentialWinner = participants.get(participantIndex);
                
                if (selectedWinnersSet.add(potentialWinner)) {
                    uniqueWinners.add(potentialWinner); 
                }
                participantIndex++; 
            }
            
            for (int i = 0; i < uniqueWinners.size(); i++) {
                String winner = uniqueWinners.get(i);
                double prizeAmount = prizePool * prizeDistribution[i];
                int position = positions[i];

                String insertQuery = "INSERT INTO winners (event_id, user_phone, position, prize_amount, draw_date, won) VALUES (?, ?, ?, ?, CURDATE(), true)";
                PreparedStatement insertStmt = conn.prepareStatement(insertQuery);
                insertStmt.setInt(1, eventId);
                insertStmt.setString(2, winner);
                insertStmt.setInt(3, position);
                insertStmt.setDouble(4, prizeAmount);
                insertStmt.executeUpdate();
            }

            showAlert("Success", "Winners drawn successfully!\n" +
                    "1st Place: 50% of ₹" + String.format("%.2f", prizePool) + "\n" +
                    "2nd Place: 30% of ₹" + String.format("%.2f", prizePool) + "\n" +
                    "3rd Place: 20% of ₹" + String.format("%.2f", prizePool));

        } catch (SQLException e) {
            showAlert("Error", "Failed to draw winners: " + e.getMessage());
        }
    }

    private void showDeleteEventDialog() {
        Dialog<Integer> dialog = new Dialog<>();
        stylizeDialog(dialog);
        dialog.setTitle("Delete Event");
        dialog.setHeaderText("Select event to delete");

        VBox content = new VBox(10);
        ComboBox<String> eventCombo = new ComboBox<>();

        try {
            String query = "SELECT id, event_name FROM events ORDER BY draw_date DESC";
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            while (rs.next()) {
                eventCombo.getItems().add(rs.getInt("id") + " - " + rs.getString("event_name"));
            }
        } catch (SQLException e) {
            showAlert("Error", e.getMessage());
        }

        content.getChildren().add(eventCombo);
        dialog.getDialogPane().setContent(content);

        ButtonType deleteButtonType = new ButtonType("Delete", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(deleteButtonType, ButtonType.CANCEL);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == deleteButtonType && eventCombo.getValue() != null) {
                String selected = eventCombo.getValue();
                return Integer.parseInt(selected.split(" - ")[0]);
            }
            return null;
        });

        Optional<Integer> result = dialog.showAndWait();
        result.ifPresent(eventId -> {
            try {
                String deletePurchases = "DELETE FROM purchases WHERE event_id = ?";
                PreparedStatement stmt1 = conn.prepareStatement(deletePurchases);
                stmt1.setInt(1, eventId);
                stmt1.executeUpdate();

                String deleteWinners = "DELETE FROM winners WHERE event_id = ?";
                PreparedStatement stmt2 = conn.prepareStatement(deleteWinners);
                stmt2.setInt(1, eventId);
                stmt2.executeUpdate();

                String deleteEvent = "DELETE FROM events WHERE id = ?";
                PreparedStatement stmt3 = conn.prepareStatement(deleteEvent);
                stmt3.setInt(1, eventId);
                stmt3.executeUpdate();

                showAlert("Success", "Event deleted successfully!");
                showAdminMenu();
            } catch (SQLException e) {
                showAlert("Error", "Failed to delete event: " + e.getMessage());
            }
        });
    }

    private double getTotalSales(int eventId) {
        try {
            String query = "SELECT SUM(e.ticket_price * p.quantity) as total FROM purchases p " +
                    "JOIN events e ON p.event_id = e.id WHERE e.id = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, eventId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getDouble("total");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        stylizeDialog(alert);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    @Override
    public void stop() {
        try {
            if (conn != null && !conn.isClosed()) {
                conn.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}