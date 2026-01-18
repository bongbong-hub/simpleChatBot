package ChatBot;

public class SimpleChatMessage implements ChatMessage{
    private final String role; // "system", "user", "assistant" 중 하나라고 가정
    private final String content;

    public SimpleChatMessage(String role, String content) {
        this.role = role;
        this.content = content;
    }

    public String getRole() {return this.role;}
    public String getContent() {return this.content;}

    public String toPromptLine() {
        return this.getRole().toUpperCase() + ": " + this.getContent();
    }

    @Override
    public String toString() {
        return this.getRole()+" "+this.getContent();
    }
}
