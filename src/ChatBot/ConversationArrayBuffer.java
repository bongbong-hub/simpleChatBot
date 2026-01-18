package ChatBot;

public class ConversationArrayBuffer implements ArrayBuffer {
    private ChatMessage[] items;
    private int size;

    public ConversationArrayBuffer() {
        items = new ChatMessage[8];
        size = 0;
    }

    public int size() {return this.size;} // 저장된 messeage개

    public ChatMessage[] getLast(int k) { 
        int actualK = Math.min(k, this.size); 
        
        ChatMessage[] newItems = new ChatMessage[actualK];
        int startIndex = this.size - actualK; 
        for (int i = 0; i < actualK; i++) {
            newItems[i] = this.items[startIndex + i];
        }
        // System.out.println("DEBUG 2: "+newItems.length + " " + actualK);
        return newItems;
    }

    public ChatMessage[] getItems() {return items;}

    public void add(ChatMessage message) { // messeage 추가
        int len = this.items.length;
        int nullIdx = 0;

        if (!message.getRole().equals("system")) {
            if (this.size() == len) {
                ChatMessage[] tempItems = new ChatMessage[len*2];
                for (int i=0; i<len; i++) {
                    tempItems[i] = this.items[i];
                }
                this.items = tempItems;
            }

            while (this.items[nullIdx] != null) nullIdx++;
            this.items[nullIdx] = message;
            this.size++;
        }
    }

    public void resetBuffer() {
        int len = this.items.length;
        ChatMessage[] tempItems = new ChatMessage[len];
        int tempItemsIdx = 0;

        for (int i=0; i<this.size; i++) {
            ChatMessage cm = this.items[i];
            tempItems[tempItemsIdx] = cm;
            tempItemsIdx++;
        }
        this.items = tempItems;
        this.size = tempItemsIdx;
    }

    public String toPromptText(int lastK) {
        // 최근 lastK개의 메시지를 LLM 프롬프트용 문자열로 합쳐서 반환
        // system message는 맨 위에 추가
        String resultSt="";
        ChatMessage[] lastKItems = getLast(lastK);

        for (ChatMessage message : lastKItems) {
            if (message.getRole().equals("user")) {
                resultSt += message.toPromptLine();
                resultSt += "\n";
            } else if (message.getRole().equals("assistant")) {
                ChatMessage clearMessage = clearReply(message);
                resultSt += clearMessage.toPromptLine();
                resultSt += "\n";
            }
        }
        return resultSt;
    }

    private ChatMessage clearReply(ChatMessage rowRespond) {
        String respond = rowRespond.getContent();
        int first = respond.indexOf(",\"content\":");
        int last = respond.lastIndexOf(",\"logprobs\":");
        String cuttedReply = respond.substring(first+12, last-2);
        ChatMessage clearChatMessage = new SimpleChatMessage(rowRespond.getRole(), cuttedReply);
        return clearChatMessage;
    }
}
