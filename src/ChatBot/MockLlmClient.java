package ChatBot;

public class MockLlmClient implements LlmClient {
    public String generate(String prompt) {
        String serching = "USER: ";
        String[] lines = prompt.split("\n");
        String userInpu = "";
        String result = "";

        for (int i = lines.length - 1; i >= 0; i--) {
            String line = lines[i].trim();
            if (line.startsWith(serching)) {
                userInpu = line.substring(serching.length()).trim();
                break;
            }
        }

        if (userInpu.contains("todo") || userInpu.contains("할 일")) result = "todo";
        if (userInpu.contains("explain") || userInpu.contains("설명")) result = "explain";
        if (userInpu.contains("plan") || userInpu.contains("계획")) result = "plan";

        if (result.equals("")) return userInpu;
        return result;
    }
}
