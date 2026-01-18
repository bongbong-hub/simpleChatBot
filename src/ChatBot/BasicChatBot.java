package ChatBot;

public class BasicChatBot {
    private String name;
    private ArrayBuffer systemBuffer;
    private ArrayBuffer conservationBuffer;
    private LlmClient client;
    private int keepLastK;

    public BasicChatBot(String name, ArrayBuffer systemBuffer, ArrayBuffer conservationBuffer,
        LlmClient client, int keepLastK) {
        this.name = name; this.systemBuffer = systemBuffer; this.conservationBuffer = conservationBuffer;
        this.client = client; this.keepLastK = keepLastK;
    }

    public String getName() {return this.name;}
    public ArrayBuffer getHistory() {return this.conservationBuffer;}
    public ArrayBuffer getSystem() {return this.systemBuffer;}

    protected String buildPrompt(String userInput) {
        String systemPrompt = systemBuffer.toPromptText(keepLastK);
        String conservationPrompt= conservationBuffer.toPromptText(keepLastK);
        String promptString = systemPrompt + "\n" + conservationPrompt;
        return promptString;
    }
    protected String postProcess(String raw) {
        if (raw == null) return "";
        return raw.trim();
    }

    public void reset() {conservationBuffer.resetBuffer();}

    public String reply(String userInput) {
        // 사용자의 입력 대해 history 갱신하고 프롬프트를 생성해서 LlmClient에 보내고
        // 응답을 후처리해서 최종 답변 문자열을 반환
        // userInput은 user한테 전달받은 input string
        ChatMessage userSCM = new SimpleChatMessage("user", userInput);
        conservationBuffer.add(userSCM);
        String prompt = buildPrompt(userInput); 
        System.out.println("DEBUG: \n"+prompt); /////////////////////////////////////////////ㄴ

        String rawResponse = client.generate(prompt);
        String response = postProcess(rawResponse);

        ChatMessage assistantSCM = new SimpleChatMessage("assistant", response);
        conservationBuffer.add(assistantSCM);

        return response;
    }
}
