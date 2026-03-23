package com.myproject;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.net.URI;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * (신규) API 호출에 필요한 모든 정보를 담는 DTO (Data Transfer Object)
 */
class ApiConfig {
    String apiKey;
    String apiType;
    String apiModel;

    public ApiConfig(String apiKey, String apiType, String apiModel) {
        this.apiKey = apiKey;
        this.apiType = apiType;
        this.apiModel = (apiModel == null || apiModel.isEmpty()) ? null : apiModel;
    }
}


@WebServlet("/chat")
public class ChatServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private String apiInfoBasePath;

    @Override
    public void init() throws ServletException {
        apiInfoBasePath = getServletContext().getRealPath("/Project/api_info");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        JsonObject jsonResponse = new JsonObject();
        String aiMessage = null;
        String errorMessage = null;

        try {
            // 1. 프론트엔드에서 보낸 JSON 읽기
            JsonObject jsonRequest = JsonParser.parseString(request.getReader().readLine()).getAsJsonObject();
            String userId = jsonRequest.get("userId").getAsString();
            String apiName = jsonRequest.get("aiName").getAsString();
            String userPrompt = jsonRequest.get("prompt").getAsString();

            // 2. (수정) API 키가 아닌, "API 설정 정보" 전체를 로드
            ApiConfig config = getApiConfig(userId, apiName);
            
            if (config == null) {
                errorMessage = "API 설정 파일을 찾을 수 없습니다. (" + apiName + ")";
            } else if (config.apiType == null) {
                errorMessage = "API 유형(apiType)이 저장되지 않았습니다. AI 관리에서 API를 다시 저장하세요.";
            } else {
                
                // 3. (핵심) apiType에 따라 라우팅
                switch (config.apiType) {
                    case "gemini":
                        aiMessage = callGeminiApi(userPrompt, config);
                        break;
                    case "openai":
                        aiMessage = callOpenAiApi(userPrompt, config);
                        break;
                    case "deepseek":
                        // DeepSeek는 OpenAI와 API 형식이 거의 99% 동일합니다.
                        // "gpt-4o" 대신 DeepSeek 모델명을 사용하도록 callOpenAiApi를 재활용
                        aiMessage = callOpenAiApi(userPrompt, config, "https://api.deepseek.com/chat/completions");
                        break;
                    case "ollama":
                        aiMessage = callOllamaApi(userPrompt, config);
                        break;
                    case "anthropic":
                        errorMessage = "Claude API는 아직 구현되지 않았습니다.";
                        break;
                    default:
                        errorMessage = "지원하지 않는 API 유형입니다: " + config.apiType;
                }
            }

            // 4. 최종 응답 전송 (기존과 동일)
            if (errorMessage != null) {
                jsonResponse.addProperty("success", false);
                jsonResponse.addProperty("message", errorMessage);
            } else if (aiMessage.startsWith("Error:")) {
                jsonResponse.addProperty("success", false);
                jsonResponse.addProperty("message", aiMessage);
            } else {
                jsonResponse.addProperty("success", true);
                jsonResponse.addProperty("message", aiMessage);
            }

        } catch (Exception e) {
            e.printStackTrace();
            jsonResponse.addProperty("success", false);
            jsonResponse.addProperty("message", "서버 처리 중 오류 발생: " + e.getMessage());
        }

        response.getWriter().write(jsonResponse.toString());
    }

    /**
     * Gemini API 호출 (수정: ApiConfig 사용)
     */
    private String callGeminiApi(String userPrompt, ApiConfig config) {
        try {
            // "gemini-1.0-pro" 또는 사용자가 폼에 입력한 모델 사용
            String model = (config.apiModel != null) ? config.apiModel : "gemini-1.0-pro";
            URL url = URI.create("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent?key=" + config.apiKey).toURL();
            
            
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            // ... (이하 Gemini 호출 로직은 기존과 동일) ...
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);
            String jsonInputString = "{\"contents\": [{\"parts\": [{\"text\": \"" + userPrompt.replace("\"", "\\\"") + "\"}]}]}";
            try(OutputStream os = conn.getOutputStream()) { os.write(jsonInputString.getBytes(StandardCharsets.UTF_8)); }
            
            if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder apiResponse = new StringBuilder();
                String inputLine;
                while ((inputLine = in.readLine()) != null) { apiResponse.append(inputLine); }
                in.close(); conn.disconnect();
                JsonObject geminiJson = JsonParser.parseString(apiResponse.toString()).getAsJsonObject();
                return geminiJson.get("candidates").getAsJsonArray().get(0).getAsJsonObject().get("content").getAsJsonObject().get("parts").getAsJsonArray().get(0).getAsJsonObject().get("text").getAsString();
            } else {
                BufferedReader in_err = new BufferedReader(new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8));
                StringBuilder apiError = new StringBuilder();
                String errLine;
                while ((errLine = in_err.readLine()) != null) { apiError.append(errLine); }
                in_err.close(); conn.disconnect();
                return "Error: (Gemini) AI 서버 응답 실패. (코드: " + conn.getResponseCode() + ") " + apiError.toString();
            }
        } catch (Exception e) {
            e.printStackTrace();
            return "Error: (Gemini) API 호출 중 예외 발생: " + e.getMessage();
        }
    }

    /**
     * OpenAI / DeepSeek API 호출 (수정: URL과 Model을 인자로 받음)
     */
    // (기본값) OpenAI 호출
    private String callOpenAiApi(String userPrompt, ApiConfig config) {
        return callOpenAiApi(userPrompt, config, "https://api.openai.com/v1/chat/completions");
    }
    
    // (오버로딩) DeepSeek 등 다른 주소 호출
    private String callOpenAiApi(String userPrompt, ApiConfig config, String apiUrl) {
        try {
            URL url = URI.create(apiUrl).toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + config.apiKey); // (중요)
            conn.setDoOutput(true);

            // "gpt-4o" 또는 사용자가 폼에 입력한 모델 사용
            String model = (config.apiModel != null) ? config.apiModel : "gpt-4o";
            if (apiUrl.contains("deepseek")) {
                 model = (config.apiModel != null) ? config.apiModel : "deepseek-chat"; // DeepSeek 기본 모델
            }

            String jsonInputString = "{"
                + "\"model\": \"" + model + "\", "
                + "\"messages\": [{\"role\": \"user\", \"content\": \"" + userPrompt.replace("\"", "\\\"") + "\"}],"
                + "\"max_tokens\": 1024"
                + "}";

            // ... (이하 OpenAI 호출 로직은 기존과 동일) ...
            try(OutputStream os = conn.getOutputStream()) { os.write(jsonInputString.getBytes(StandardCharsets.UTF_8)); }

            if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder apiResponse = new StringBuilder();
                String inputLine;
                while ((inputLine = in.readLine()) != null) { apiResponse.append(inputLine); }
                in.close(); conn.disconnect();
                JsonObject openAiJson = JsonParser.parseString(apiResponse.toString()).getAsJsonObject();
                return openAiJson.get("choices").getAsJsonArray().get(0).getAsJsonObject().get("message").getAsJsonObject().get("content").getAsString();
            } else {
                BufferedReader in_err = new BufferedReader(new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8));
                StringBuilder apiError = new StringBuilder();
                String errLine;
                while ((errLine = in_err.readLine()) != null) { apiError.append(errLine); }
                in_err.close(); conn.disconnect();
                return "Error: (OpenAI/DeepSeek) AI 서버 응답 실패. (코드: " + conn.getResponseCode() + ") " + apiError.toString();
            }
        } catch (Exception e) {
            e.printStackTrace();
            return "Error: (OpenAI/DeepSeek) API 호출 중 예외 발생: " + e.getMessage();
        }
    }

    /**
     * (신규) Ollama API 호출 (로컬)
     */
    private String callOllamaApi(String userPrompt, ApiConfig config) {
        try {
            // Ollama는 보통 로컬호스트에서 실행됩니다.
            URL url = URI.create("http://localhost:11434/api/chat").toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            // (Ollama는 보통 API 키가 필요 없습니다. config.apiKey는 무시)
            conn.setDoOutput(true);

            // Ollama는 폼에 입력한 모델 이름(예: "llama3")이 필수입니다.
            String model = (config.apiModel != null) ? config.apiModel : "llama3"; // 기본값 "llama3"

            String jsonInputString = "{"
                + "\"model\": \"" + model + "\", "
                + "\"messages\": [{\"role\": \"user\", \"content\": \"" + userPrompt.replace("\"", "\\\"") + "\"}],"
                + "\"stream\": false" // (스트리밍 끔)
                + "}";

            try(OutputStream os = conn.getOutputStream()) { os.write(jsonInputString.getBytes(StandardCharsets.UTF_8)); }

            if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder apiResponse = new StringBuilder();
                String inputLine;
                while ((inputLine = in.readLine()) != null) { apiResponse.append(inputLine); }
                in.close(); conn.disconnect();

                JsonObject ollamaJson = JsonParser.parseString(apiResponse.toString()).getAsJsonObject();
                // (Ollama의 응답 경로는 OpenAI와 다릅니다)
                return ollamaJson.get("message").getAsJsonObject()
                                 .get("content").getAsString();
            } else {
                BufferedReader in_err = new BufferedReader(new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8));
                StringBuilder apiError = new StringBuilder();
                String errLine;
                while ((errLine = in_err.readLine()) != null) { apiError.append(errLine); }
                in_err.close(); conn.disconnect();
                return "Error: (Ollama) AI 서버 응답 실패. (코드: " + conn.getResponseCode() + ") " + apiError.toString()
                + " (Ollama가 로컬에서 실행 중인지, '"+model+"' 모델이 설치되었는지 확인하세요)";
            }
        } catch (Exception e) {
            e.printStackTrace();
            return "Error: (Ollama) API 호출 중 예외 발생: " + e.getMessage() + " (Ollama가 http://localhost:11434 에서 실행 중인지 확인하세요)";
        }
    }


    /**
     * (수정) API 설정 정보 전체를 읽어오는 함수
     */
    private ApiConfig getApiConfig(String userId, String apiName) {
        try {
            File apiFile = new File(apiInfoBasePath + File.separator + userId + File.separator + apiName + ".json");
            if (!apiFile.exists()) {
                return null;
            }
            String content = new String(Files.readAllBytes(Paths.get(apiFile.toURI())));
            JsonObject apiData = JsonParser.parseString(content).getAsJsonObject();
            
            // (★수정★) 복호화 로직 제거
            String apiKey = apiData.has("apiKey") ? apiData.get("apiKey").getAsString() : null;
            
            // (★) CryptoUtil.decrypt() 호출 제거
            
            String apiType = apiData.has("apiType") ? apiData.get("apiType").getAsString() : null;
            String apiModel = apiData.has("apiModel") ? apiData.get("apiModel").getAsString() : null;
            
            return new ApiConfig(apiKey, apiType, apiModel); // (★) 원본 키를 반환

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    
    }
}