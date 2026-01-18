package ChatBot;

public interface ArrayBuffer {
    void add(ChatMessage message);
    int size();
    ChatMessage[] getLast(int k);
    ChatMessage[] getItems();
    String toPromptText(int lastK);
    void resetBuffer();
}