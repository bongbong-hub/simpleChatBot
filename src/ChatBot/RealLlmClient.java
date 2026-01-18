package ChatBot;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

public class RealLlmClient implements LlmClient {

    // 필드 정의 (필수 필드 조건 충족)
    private final String apiKey = "up_LsbjjdHyosx7MQrzXwOseKjdb8Ccq"; // LLM 서비스 API 키
    private String model = "solar-pro2";      // 사용할 모델 이름
    private double temperature = 0.6;         // 샘플링 온도
    private int maxTokens = 256;               // 최대 생성 토큰 수

    // Upstage API의 기본 URL
    private static final String UPSTAGE_API_URL =
            "https://api.upstage.ai/v1/chat/completions";

    // 생성자
    public RealLlmClient() {
    }

    /**
     * 프롬프트를 LLM에 전달하고 응답을 받습니다.
     *
     * @param prompt 사용자의 전체 대화 기록을 포함한 프롬프트 문자열
     * @return LLM의 응답 내용
     */
    @Override
    public String generate(String prompt) {
        if (prompt.isEmpty()) {
            return "Error: No user input found in the prompt.";
        }

        try {
            return getAnswer(prompt);
        } catch (IOException e) {
            System.err.println("API 호출 중 오류 발생: " + e.getMessage());
            return "API 통신 오류: " + e.getMessage();
        }
    }

    /**
     * Upstage Chat Completions API를 호출하고 응답을 받습니다.
     *
     * @param userInpu LLM에 전달할 사용자 메시지
     * @return API 응답 문자열 (JSON 형태)
     * @throws IOException 통신 중 오류가 발생할 경우
     */
    private String getAnswer(String userInpu) throws IOException {
        URL url = new URL(UPSTAGE_API_URL);
        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

        // 1. HTTP 요청 설정
        connection.setRequestMethod("POST");
        connection.setRequestProperty(
                "Authorization", "Bearer " + this.apiKey
        );
        connection.setRequestProperty(
                "Content-Type", "application/json"
        );
        connection.setDoOutput(true);

        // 2. 요청 Body (JSON) 생성
        String escapedUserInput = escapeJsonString(userInpu);

        String jsonInputString = String.format(
                "{\"model\":\"%s\",\"messages\":[{\"role\":\"user\",\"content\":\"%s\"}],\"temperature\":%f,\"max_tokens\":%d}",
                this.model,
                escapedUserInput,
                this.temperature,
                this.maxTokens
        );

        // 3. 요청 Body 전송
        try (OutputStream os = connection.getOutputStream()) {
            byte[] input = jsonInputString.getBytes(StandardCharsets.UTF_8);
            os.write(input);
        }

        // 4. 응답 읽기
        int responseCode = connection.getResponseCode();

        InputStream inputStream =
                (responseCode >= 200 && responseCode < 300)
                        ? connection.getInputStream()
                        : connection.getErrorStream();

        StringBuilder response = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {

            String responseLine;
            while ((responseLine = br.readLine()) != null) {
                response.append(responseLine.trim());
            }
        }

        return response.toString();
    }

    /**
     * JSON 문자열 이스케이프 처리
     */
    private String escapeJsonString(String value) {
        if (value == null) {
            return "";
        }

        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t");
    }
}
