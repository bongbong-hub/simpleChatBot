import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Button;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.geometry.Insets;
import javafx.geometry.Pos;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.swing.JOptionPane;

public class SchoolTempChatBotMockUIAsync extends Application {

    private static final String SAVE_FILE = "chat_history.txt";

    private TextArea conversationArea = new TextArea();
    private TextField inputField = new TextField();
    private Button btnSend = new Button("Send");
    
    private Button btnMiddle = new Button("중학생");
    private Button btnHigh = new Button("고등학생");
    private Button btnUniversity = new Button("대학생");
    

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    public void start(Stage primaryStage) {

        conversationArea.setEditable(false);
        conversationArea.setWrapText(true);

        HBox fileBox = new HBox(10);
        fileBox.setPadding(new Insets(5, 5, 5, 5));
        fileBox.getChildren().addAll(btnMiddle, btnHigh, btnUniversity);

        HBox inputBox = new HBox(10);
        inputBox.setPadding(new Insets(5, 5, 5, 5));
        inputBox.getChildren().addAll(inputField, btnSend);

        VBox bottomBox = new VBox();
        bottomBox.getChildren().addAll(fileBox, inputBox);

        btnSend.setOnAction(e -> handleSend());
        inputField.setOnAction(e -> handleSend());

        // btnSave.setOnAction(e -> handleSave());
        // btnLoad.setOnAction(e -> handleLoad());

        BorderPane root = new BorderPane();
        root.setCenter(conversationArea);
        root.setBottom(bottomBox);

        Scene scene = new Scene(root, 600, 450);
        primaryStage.setTitle("ChatBot Mock UI");
        primaryStage.setScene(scene);
        primaryStage.show();

        conversationArea.appendText("Bot: Hi! This is a mock chatbot UI.\n");
        conversationArea.appendText("Bot: Messages are handled asynchronously.\n");
    }

    private void handleSend() {
        String userText = inputField.getText().trim();
        if (userText.isEmpty()) {
            return;
        }

        conversationArea.appendText("User: " + userText + "\n");
        conversationArea.appendText("Bot: (thinking...)\n");

        inputField.clear();
        inputField.requestFocus();

        generateMockResponseAsync(userText);
    }

    private void generateMockResponseAsync(String userText) {
        executor.submit(() -> {
            try {
                Thread.sleep(500);
                String reply = generateMockResponse(userText);

                Platform.runLater(() -> {
                    conversationArea.appendText("Bot: " + reply + "\n");
                });

            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    conversationArea.appendText(
                            "Bot: Sorry, something went wrong while processing your request.\n");
                });
            }
        });
    }

    private String generateMockResponse(String message) {
        String lower = message.toLowerCase();
        if (lower.equals("hi") || lower.equals("hello")) {
            return "Hello! How can I help you?";
        } else if (lower.contains("time")) {
            return "I am a mock bot, but it's always coding time!";
        } else if (lower.contains("bye")) {
            return "Goodbye! See you later.";
        } else {
            return "You said: \"" + message + "\" (mock async reply)";
        }
    }

    private void handleSave() {
        Path path = Paths.get(SAVE_FILE);
        try {
            Files.write(path,
                conversationArea.getText().getBytes(StandardCharsets.UTF_8));
            showInfo("Save Chat", "Chat history saved to:\n" + path.toAbsolutePath());
        } catch (IOException ex) {
            showError("Save Error", "Failed to save chat history:\n" + ex.getMessage());
        }
    }

    private void handleLoad() {
        Path path = Paths.get(SAVE_FILE);
        if (!Files.exists(path)) {
            showError("Load Error", "No saved chat history found:\n" + path.toAbsolutePath());
            return;
        }
        try {
            String content = Files.readString(path, StandardCharsets.UTF_8);
            conversationArea.setText(content);
            conversationArea.appendText("\nBot: Loaded previous chat history.\n");
        } catch (IOException ex) {
            showError("Load Error", "Failed to load chat history:\n" + ex.getMessage());
        }
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @Override
    public void stop() throws Exception {
        executor.shutdownNow();
        super.stop();
    }

    public static void main(String[] args) {
        launch(args);
    }
}