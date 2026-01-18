package ChatBot;

public interface ChatMessage {
    String getRole();
    String getContent();
    String toPromptLine();
}