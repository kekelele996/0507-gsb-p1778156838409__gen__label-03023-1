package com.movie.cms.controller;

import com.movie.cms.dto.ApiResponse;
import com.movie.cms.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/register")
    public ApiResponse<Map<String, Object>> register(@RequestBody Map<String, String> request) {
        try {
            Map<String, Object> result = authService.register(
                    request.get("username"),
                    request.get("password"),
                    request.get("nickname")
            );
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error(400, e.getMessage());
        }
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@RequestBody Map<String, String> request) {
        try {
            Map<String, Object> result = authService.login(
                    request.get("username"),
                    request.get("password")
            );
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error(401, e.getMessage());
        }
    }
}
