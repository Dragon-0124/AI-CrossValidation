package com.myproject; // 본인 프로젝트의 패키지 이름

import java.io.BufferedReader;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
// (세션 사용을 원한다면) import jakarta.servlet.http.HttpSession;


@WebServlet("/auth")
public class AuthServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private String loginInfoPath;
    private String apiInfoBasePath; // (추가) API 정보 기본 경로

    @Override
    public void init() throws ServletException {
        // 1. (수정) Project/ 폴더의 실제 경로를 찾습니다.
    	String projectBasePath = getServletContext().getRealPath("/Project");
        File projectDir = new File(projectBasePath);
        if (!projectDir.exists()) {
            projectDir.mkdirs(); // Project/ 폴더 생성
        }
        
        // 2. 로그인 정보 경로
        loginInfoPath = projectBasePath + "/login_info";
        File loginDir = new File(loginInfoPath);
        if (!loginDir.exists()) {
            loginDir.mkdirs(); // Project/login_info 폴더 생성
        }
        
        // 3. API 정보 기본 경로
        apiInfoBasePath = projectBasePath + "/api_info";
        File apiDir = new File(apiInfoBasePath);
        if (!apiDir.exists()) {
            apiDir.mkdirs(); // Project/api_info 폴더 생성
        }
    }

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
        String id = jsonRequest.get("id").getAsString();
        String password = jsonRequest.get("password").getAsString();

        JsonObject jsonResponse = new JsonObject();
        
        if (id.contains(".") || id.contains("/") || id.contains("\\")) {
             jsonResponse.addProperty("success", false);
             jsonResponse.addProperty("message", "아이디에 '.', '/', '\\' 문자는 사용할 수 없습니다.");
             response.getWriter().write(jsonResponse.toString());
             return;
        }

        File userFile = new File(loginInfoPath + File.separator + id + ".txt");

        try {
            if ("signup".equals(action)) {
                // --- 회원가입 처리 ---
                if (userFile.exists()) {
                    jsonResponse.addProperty("success", false);
                    jsonResponse.addProperty("message", "이미 사용 중인 아이디입니다.");
                } else {
                    // 1. 비밀번호 파일 생성
                    FileWriter writer = new FileWriter(userFile);
                    writer.write(password); // 🚨 보안 경고: 비밀번호를 그대로 저장!
                    writer.close();
                    
                    // 2. (추가) 사용자의 개인 API 폴더 생성
                    File userApiDir = new File(apiInfoBasePath + File.separator + id);
                    if (!userApiDir.exists()) {
                        userApiDir.mkdirs(); // 예: /Project/api_info/testuser/
                    }
                    
                    jsonResponse.addProperty("success", true);
                    jsonResponse.addProperty("message", "회원가입이 완료되었습니다.");
                }
                
            } else if ("login".equals(action)) {
                // --- 로그인 처리 ---
                if (!userFile.exists()) {
                    jsonResponse.addProperty("success", false);
                    jsonResponse.addProperty("message", "존재하지 않는 아이디입니다.");
                } else {
                    String storedPassword = new String(Files.readAllBytes(Paths.get(userFile.toURI())));
                    
                    if (password.equals(storedPassword)) {
                        // 로그인 성공
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "로그인 성공!");
                        jsonResponse.addProperty("userId", id); // (추가) 사용자 아이디 반환
                        
                        // (추가) API 개수 세기
                        File userApiDir = new File(apiInfoBasePath + File.separator + id);
                        int apiCount = 0;
                        if (userApiDir.exists() && userApiDir.isDirectory()) {
                            File[] apiFiles = userApiDir.listFiles();
                            if (apiFiles != null) {
                                apiCount = apiFiles.length; // 폴더 안의 파일 개수
                            }
                        }
                        jsonResponse.addProperty("apiCount", apiCount); // (추가) API 개수 반환
                        
                        // (세션) 세션 생성
                        // HttpSession session = request.getSession();
                        // session.setAttribute("userId", id);
                        
                    } else {
                        // 비밀번호 불일치
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "비밀번호가 일치하지 않습니다.");
                    }
                }
            } else {
                jsonResponse.addProperty("success", false);
                jsonResponse.addProperty("message", "잘못된 요청입니다.");
            }

        } catch (Exception e) {
            e.printStackTrace();
            jsonResponse.addProperty("success", false);
            jsonResponse.addProperty("message", "서버 오류가 발생했습니다: " + e.getMessage());
        }

        response.getWriter().write(jsonResponse.toString());
    }
}