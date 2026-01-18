import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;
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
import javafx.util.Duration;
import javafx.scene.control.ScrollPane;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.Node;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ChatBot.ConversationArrayBuffer;
import ChatBot.BasicChatBot;
import ChatBot.ChatMessage;
import ChatBot.SystemArrayBuffer;
import ChatBot.ArrayBuffer;
import ChatBot.LlmClient;
import ChatBot.MockLlmClient;
import ChatBot.RealLlmClient;
import ChatBot.SimpleChatMessage;

public class ChatBotUIAsync extends Application {

    private static final String SAVE_FILE = "./ChatHistory/chat_history.txt";

    private LlmClient client;
    private BasicChatBot bot;
    private ArrayBuffer conservationBuffer;
    private ArrayBuffer systemBuffer;

    private VBox messageContainer = new VBox(10); 
    private ScrollPane scrollPane = new ScrollPane(messageContainer);
    private TextField inputField = new TextField();
    private Button btnSend = new Button("Send");
    private Button btnSave = new Button("Save");
    private Button btnLoad = new Button("Load");
    private PauseTransition pause = new PauseTransition(Duration.seconds(0.1));

    private boolean canSave = true;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    public void start(Stage primaryStage) {

        conservationBuffer = new ConversationArrayBuffer();
        systemBuffer = new SystemArrayBuffer();
        client = new RealLlmClient();

        bot = new BasicChatBot(
            "MyBot", systemBuffer, 
            conservationBuffer, client, 8
        );

        scrollPane.setFitToWidth(true);
        scrollPane.setPadding(new Insets(10));
        messageContainer.setPadding(new Insets(5));

        messageContainer.heightProperty().addListener((observable, oldValue, newValue) -> {
            scrollPane.setVvalue(1.0);
        });

        HBox fileBox = new HBox(10);
        fileBox.setPadding(new Insets(5, 5, 5, 5));
        fileBox.getChildren().addAll(btnSave, btnLoad);

        HBox inputBox = new HBox(10);
        inputBox.setPadding(new Insets(5, 5, 5, 5));
        inputBox.getChildren().addAll(inputField, btnSend);

        VBox bottomBox = new VBox();
        bottomBox.getChildren().addAll(fileBox, inputBox);

        btnSend.setOnAction(e -> handleSend());
        inputField.setOnAction(e -> handleSend());

        btnSave.setOnAction(e -> handleSave());
        btnLoad.setOnAction(e -> handleLoad());

        BorderPane root = new BorderPane();
        root.setCenter(scrollPane);
        root.setBottom(bottomBox);

        Scene scene = new Scene(root, 500, 400);
        primaryStage.setTitle("ChatBot UI");
        primaryStage.setScene(scene);
        primaryStage.show();

        addMessage("Bot: Hi! This is a chatbot UI.", Color.BLACK, false);
        addMessage("Bot: Messages are handled asynchronously.", Color.BLACK, false);
    }

    private void addMessage(String fullText, Color color, boolean isBold) {

        Platform.runLater(() -> {
            Text textNode = new Text(fullText + "\n");
            textNode.setFill(color);
            textNode.setFont(Font.font("System", isBold ? FontWeight.BOLD : FontWeight.NORMAL, 14));
            
            TextFlow flow = new TextFlow(textNode);
            messageContainer.getChildren().add(flow);
            
            scrollPane.setVvalue(1.0);
        });
    }

private void handleSend() {
        String userText = inputField.getText().trim();
        if (userText.isEmpty()) return;

        addMessage("User: " + userText, Color.BLUE, true);
        addMessage("Bot: (thinking...)", Color.GRAY, false);
        
        inputField.clear();
        generateResponseAsync(userText);
    }

    private void generateResponseAsync(String userText) {
        canSave = false;
        btnSend.setDisable(true);
        inputField.setDisable(true);

        executor.submit(() -> {
            try {
                Thread.sleep(500);
                String reply = generateResponse(userText);

                Platform.runLater(() -> {
                    // 마지막 (thinking...) 제거
                    int size = messageContainer.getChildren().size();
                    if (size > 0) messageContainer.getChildren().remove(size - 1);
                    
                    // 봇의 실제 답변 추가 (검정색)
                    addMessage("Bot: " + reply, Color.BLACK, false);

                    canSave = true;
                    btnSend.setDisable(false);
                    inputField.setDisable(false);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    int size = messageContainer.getChildren().size();
                    if (size > 0) messageContainer.getChildren().remove(size - 1);
                    addMessage("Bot: Error - " + ex.getMessage(), Color.RED, false);

                    canSave = true;
                    btnSend.setDisable(false);
                    inputField.setDisable(false);
                });
            }
        });
    }

    // have to fix
    private String generateResponse(String message) {

        String reply = clearReply(bot.reply(message));
        return reply;
    }

    private String clearReply(String respond) {
        int first = respond.indexOf(",\"content\":");
        int last = respond.lastIndexOf(",\"logprobs\":");
        String cuttedReply = respond.substring(first+12, last-2);
        String clearReply = unescapeJsonString(cuttedReply);
        return clearReply;
    }

    private String unescapeJsonString(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\\\", "\\")
                    .replace("\\\"", "\"")
                    .replace("\\n", "\n")
                    .replace("\\r", "\r")
                    .replace("\\t", "\t")
                    .replace("\\u003e", ">") 
                    .replace("\\u003c", "<");
        // TODO: make a code can continue all situation
    }

    private void handleSave() {
        if (!canSave) {
            showError("Save Error", "Can not save when make reply:\n");
            return;
        }

        Path path = Paths.get(SAVE_FILE);
        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            StringBuilder sb = new StringBuilder();
            for (int i=0; i<conservationBuffer.size(); i++) {
                ChatMessage msg = conservationBuffer.getItems()[i];
                // System.out.println("DEBUG 2: "+msg.toString()+conservationBuffer);
                if (msg.getRole().equals("user")) {
                    sb.append("User").append(": ").append(msg.getContent()).append("\n");
                } else sb.append("Bot").append(": ").append(msg.getContent()).append("\n");
            }
            Files.write(path, sb.toString().getBytes(StandardCharsets.UTF_8));
            showInfo("Save Chat", "Chat history saved to:\n" + path.toAbsolutePath());
        } catch (IOException ex) {
            showError("Save Error", "Failed to save chat history:\n" + ex.getMessage());
        }
    }

    private void handleLoad() {
        Path path = Paths.get(SAVE_FILE);
        if (!Files.exists(path)) {
            showError("Load Error", "No saved chat history found.");
            return;
        }

        try {
            messageContainer.getChildren().clear();
            conservationBuffer.resetBuffer();
            
            List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            
            for (String line : lines) {
                if (line.trim().isEmpty()) continue;

                if (line.startsWith("User:")) {
                    conservationBuffer.add(new SimpleChatMessage("user", line.substring(6)));
                    addMessage(line, Color.BLUE, true);
                } else if (line.startsWith("Bot:")) {
                    conservationBuffer.add(new SimpleChatMessage("assistant", line.substring(5)));
                    addMessage(clearReply(line), Color.BLACK, false);
                } else {
                    addMessage(line, Color.BLACK, false);
                }
            }
            
            addMessage("Bot: Loaded previous chat history.", Color.GREEN, false);
            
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

// TODO: makeing setting interface and user setter
// TODO: make CSS 
// TODO: prompt engineering and auto determind role
// TODO: \u003e 해결