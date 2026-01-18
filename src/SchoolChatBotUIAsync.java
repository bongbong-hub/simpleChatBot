import javafx.application.Application;
import javafx.application.Platform;
import javafx.event.ActionEvent;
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

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ChatBot.ConversationArrayBuffer;
import ChatBot.BasicChatBot;
import ChatBot.ArrayBuffer;
import ChatBot.LlmClient;
import ChatBot.MockLlmClient;
import ChatBot.RealLlmClient;
import ChatBot.SystemArrayBuffer;

public class SchoolChatBotUIAsync extends Application {

    private static final String SAVE_M = "middle.txt";
    private static final String SAVE_H = "high.txt";
    private static final String SAVE_U = "university.txt";
    private static String CURRENT_PATH;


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

        // send event로 묶는다
        btnSend.setOnAction(e -> handleSend());
        inputField.setOnAction(e -> handleSend());

        // save와 load 로직
        btnMiddle.setOnAction(e -> {handleSave(); handleLoad(e);});
        btnHigh.setOnAction(e -> {handleSave(); handleLoad(e);});
        btnUniversity.setOnAction(e -> {handleSave(); handleLoad(e);});

        primaryStage.setOnHidden(e -> handleSave());

        // - 버튼 입력이 아무것도 없는 창에서 들어올 때
        // only load
        // - 버튼 입력이 다른 버튼이 눌려있는 상태에서 눌릴 때
        // save previous and load
        // - 프로그래밍 규칙이 기대하는 것
        // if field is change then save, and load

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


    // Send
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

    // Respond go to user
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

    // mock Respond
    private String generateMockResponse(String message) {
        // LlmClient mockClient = new MockLlmClient();
        LlmClient client = new RealLlmClient();
        ArrayBuffer systemBuffer = new SystemArrayBuffer();
        ArrayBuffer conservationBuffer = new ConversationArrayBuffer();
        
        BasicChatBot basicBot = new BasicChatBot(
            "MyBot", systemBuffer, 
            conservationBuffer, client, 8
        );
        BasicChatBot middleBot = new BasicChatBot(
            "MiddleSchooler", systemBuffer, 
            conservationBuffer, client, 6
        );
        BasicChatBot highBot = new BasicChatBot(
            "HighSchooler", systemBuffer, 
            conservationBuffer, client, 8
        );
        BasicChatBot universityBot = new BasicChatBot(
            "UniversitySchooler", systemBuffer, 
            conservationBuffer, client, 10
        );
        
        String reply;
        if (CURRENT_PATH == SAVE_M) reply = middleBot.reply(message);
        else if (CURRENT_PATH == SAVE_H) reply = highBot.reply(message);
        else if (CURRENT_PATH == SAVE_U) reply = universityBot.reply(message);
        else reply = basicBot.reply(message);

        String clearReply = clearReply(reply);
        return clearReply;
    }

    private String clearReply(String respond) {
        int first = respond.indexOf(",\"content\":");
        int last = respond.lastIndexOf(",\"logprobs\":");
        String clearReply = respond.substring(first+12, last-2);
        return clearReply;
    }

    // Save
    private void handleSave() {
        if (CURRENT_PATH != null) { // current path에 정보가 있을 때 실행
            Path path = Paths.get(CURRENT_PATH);
            try {
                Files.write(path,
                    conversationArea.getText().getBytes(StandardCharsets.UTF_8));
                showInfo("Save Chat", "Chat history saved to:\n" + path.toAbsolutePath());
            } catch (IOException ex) {
                showError("Save Error", "Failed to save chat history:\n" + ex.getMessage());
            }
        }
    }

    // Load
    private void handleLoad(ActionEvent e) {
        // 입력받은 grade를 currrnt path로 setting
        // 모든 grade button 실행 시 save 다음으로 Load수행
        Object source = e.getSource();
        if (source instanceof Button) {
            Button sourceButton = (Button)source;
        
            if (sourceButton == btnMiddle) CURRENT_PATH = SAVE_M;
            else if (sourceButton == btnHigh) CURRENT_PATH = SAVE_H;
            else if (sourceButton == btnUniversity) CURRENT_PATH = SAVE_U;
        }

        // 입력받은 grade를 load
        Path path = Paths.get(CURRENT_PATH);
        if (!Files.exists(path)) {
            try {
                Files.write(path, new byte[0]);
                conversationArea.appendText("\nBot: created chat history.\n");
            } catch(IOException ex) {
                showError("Load Error", "Failed to create new chat history:\n" + ex.getMessage());
            }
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

    // Save file로 tilte 바꾸고 init
    private void showInfo(String title, String message) {
        Alert alert = new Alert(AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @Override
    public void stop() throws Exception {
        executor.shutdownNow(); // 뭔갈 override함 어떤 기능인지는 모르겠음
        super.stop();
    }

    public static void main(String[] args) {
        launch(args);
    }
}