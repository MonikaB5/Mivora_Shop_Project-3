package com.mivorashop.controller;

import com.mivorashop.config.AuthContext;
import com.mivorashop.dto.Dtos.*;
import com.mivorashop.entity.User;
import com.mivorashop.service.AuthService;
import com.mivorashop.service.FileStorageService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthContext authContext;
    private final FileStorageService fileStorageService;

    public AuthController(AuthService authService, AuthContext authContext, FileStorageService fileStorageService) {
        this.authService = authService;
        this.authContext = authContext;
        this.fileStorageService = fileStorageService;
    }

    @PostMapping("/register/customer")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiMessage registerCustomer(@Valid @RequestBody CustomerRegisterRequest req,
                                       HttpServletRequest httpReq) {
        UserSessionView view = authService.registerCustomer(req, httpReq);
        return new ApiMessage("Registration successful! Please log in with your registered email and password.", view);
    }

    @PostMapping("/register/seller")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiMessage registerSeller(@Valid @RequestBody SellerRegisterRequest req) {
        UserSessionView view = authService.registerSeller(req);
        return new ApiMessage("Seller registration successful! Please log in with your registered email and password.", view);
    }

    @PostMapping("/upload-document")
    public Map<String, String> uploadBusinessDocument(@RequestParam("file") MultipartFile file) {
        String url = fileStorageService.storeSellerDocument(file);
        return Map.of("documentUrl", url, "message", "Business document uploaded successfully.");
    }

    @PostMapping("/login")
    public UserSessionView login(@Valid @RequestBody LoginRequest req, HttpServletRequest httpReq) {
        return authService.login(req, httpReq);
    }

    @PostMapping("/logout")
    public ApiMessage logout(HttpSession session) {
        session.invalidate();
        return new ApiMessage("Logged out successfully.");
    }

    @GetMapping("/me")
    public UserSessionView me(HttpSession session) {
        User user = authContext.requireUser(session);
        return authService.buildSessionView(user);
    }

    @PutMapping("/profile")
    public UserSessionView updateProfile(@Valid @RequestBody ProfileUpdateRequest req, HttpSession session) {
        User user = authContext.requireUser(session);
        return authService.updateProfile(user, req);
    }
}
