package com.myproject; // 본인 프로젝트의 패키지 이름

import java.io.BufferedReader;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/api") // "/api" 라는 URL로 이 서블릿에 접근합니다.
public class ApiServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private String apiInfoBasePath;

    @Override
    public void init() throws ServletException {
        // 1. (수정) Project/ 폴더의 실제 경로를 찾습니다.
    	String projectBasePath = getServletContext().getRealPath("/Project");
        File projectDir = new File(projectBasePath);
        if (!projectDir.exists()) {
            projectDir.mkdirs(); // Project/ 폴더 생성
        }

        // 2. API 정보 기본 경로
        apiInfoBasePath = projectBasePath + "/api_info";
        File apiDir = new File(apiInfoBasePath);
        if (!apiDir.exists()) {
            apiDir.mkdirs(); // Project/api_info 폴더 생성
        }
    }

    // API 목록 조회를 위한 (GET)
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String userId = request.getParameter("userId");
        JsonObject jsonResponse = new JsonObject();

        if (userId == null || userId.isEmpty()) {
            jsonResponse.addProperty("success", false);
            jsonResponse.addProperty("message", "사용자 정보가 없습니다.");
            response.getWriter().write(jsonResponse.toString());
            return;
        }

        File userApiDir = new File(apiInfoBasePath + File.separator + userId);
        if (!userApiDir.exists() || !userApiDir.isDirectory()) {
            // 폴더가 없는 경우 (정상이지만, 빈 배열 반환)
             userApiDir.mkdirs(); // 혹시 모르니 생성
        }
        
        File[] apiFiles = userApiDir.listFiles((dir, name) -> name.endsWith(".json"));
        JsonArray apiList = new JsonArray();
        
        if (apiFiles != null) {
            for (File apiFile : apiFiles) {
                try {
                    // 1. 파일 내용 읽기
                    String content = new String(Files.readAllBytes(Paths.get(apiFile.toURI())));
                    JsonObject apiData = JsonParser.parseString(content).getAsJsonObject();

                    // 2. (수정) 파일 이름에서 AI 이름 추출
                    String apiName = apiFile.getName().replace(".json", "");
                    
                    // 3. (수정) API 키, 유형, 모델 정보 추출
                    // (참고: apiKey는 수정 버튼의 'data-key'를 채우기 위해 필요)
                    String apiKey = apiData.has("apiKey") ? apiData.get("apiKey").getAsString() : "";
                    String apiType = apiData.has("apiType") ? apiData.get("apiType").getAsString() : "";
                    String apiModel = apiData.has("apiModel") ? apiData.get("apiModel").getAsString() : "";

                    // 4. (수정) 응답으로 보낼 '안전한' 새 JsonObject 생성
                    // (보안을 위해 원본 파일(apiData) 대신 새 객체를 만듭니다)
                    JsonObject safeApiData = new JsonObject();
                    safeApiData.addProperty("apiName", apiName);
                    safeApiData.addProperty("apiKey", apiKey); // '수정' 버튼용
                    safeApiData.addProperty("apiType", apiType); // (★) 누락되었던 부분
                    safeApiData.addProperty("apiModel", apiModel); // (★) 누락되었던 부분
                    
                    // 5. 리스트에 추가
                    apiList.add(safeApiData);
                    
                } catch (Exception e) {
                    // JSON 파싱 오류 등 무시
                }
            }

        jsonResponse.addProperty("success", true);
        jsonResponse.add("apiList", apiList);
        response.getWriter().write(jsonResponse.toString());
    }
}


 // API 저장 / 삭제를 위한 (POST)
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        StringBuilder sb = new StringBuilder();
        BufferedReader reader = request.getReader();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }

        JsonObject jsonRequest = JsonParser.parseString(sb.toString()).getAsJsonObject();
        String action = jsonRequest.get("action").getAsString();
        String userId = jsonRequest.get("userId").getAsString();
        String apiName = jsonRequest.get("apiName").getAsString();

        JsonObject jsonResponse = new JsonObject();
        
        if (userId.contains(".") || userId.contains("/") || userId.contains("\\") ||
            apiName.contains(".") || apiName.contains("/") || apiName.contains("\\")) {
             jsonResponse.addProperty("success", false);
             jsonResponse.addProperty("message", "이름에 '.', '/', '\\' 문자는 사용할 수 없습니다.");
             response.getWriter().write(jsonResponse.toString());
             return;
        }

        File userApiDir = new File(apiInfoBasePath + File.separator + userId);
        if (!userApiDir.exists()) {
            userApiDir.mkdirs();
        }
        
        File apiFile = new File(userApiDir, apiName + ".json");

        try {
            if ("save".equals(action)) {
                // --- (★수정★) 암호화 로직 제거 ---
                String apiKey = jsonRequest.get("apiKey").getAsString(); // (★) 원본 키
                String apiType = jsonRequest.get("apiType").getAsString();
                String apiModel = jsonRequest.get("apiModel").getAsString();
                
               
                
                JsonObject apiData = new JsonObject();
                apiData.addProperty("apiKey", apiKey);   // (★) 원본 키를 그대로 저장
                apiData.addProperty("apiType", apiType);
                apiData.addProperty("apiModel", apiModel);

                FileWriter writer = new FileWriter(apiFile);
                writer.write(apiData.toString());
                writer.close();

                jsonResponse.addProperty("success", true);
                jsonResponse.addProperty("message", "API가 성공적으로 저장되었습니다.");

            } else if ("delete".equals(action)) {
                // ... (삭제 로직은 동일) ...
                if (apiFile.exists()) {
                    apiFile.delete();
                    jsonResponse.addProperty("success", true);
                    jsonResponse.addProperty("message", "API가 삭제되었습니다.");
                } else {
                    jsonResponse.addProperty("success", false);
                    jsonResponse.addProperty("message", "삭제할 API를 찾을 수 없습니다.");
                }
            } else {
                jsonResponse.addProperty("success", false);
                jsonResponse.addProperty("message", "알 수 없는 요청입니다.");
            }

        } catch (Exception e) {
            e.printStackTrace();
            jsonResponse.addProperty("success", false);
            jsonResponse.addProperty("message", "서버 오류가 발생했습니다: " + e.getMessage());
        }

        response.getWriter().write(jsonResponse.toString());
    }
}