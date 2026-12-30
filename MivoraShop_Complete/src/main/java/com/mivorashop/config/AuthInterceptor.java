package com.mivorashop.config;

import com.mivorashop.entity.User;
import com.mivorashop.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.time.LocalDateTime;

/**
 * Enforces session-based authentication and role-based access control (RBAC)
 * across all protected REST API routes.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final UserRepository userRepository;

    public AuthInterceptor(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            return true;
        }
        String path = req.getRequestURI();

        // Public endpoints
        if (path.startsWith("/api/health")
                || path.startsWith("/api/products")
                || path.startsWith("/api/categories")
                || path.startsWith("/api/auth/login")
                || path.startsWith("/api/auth/register")
                || path.startsWith("/api/auth/upload-document")
                || path.startsWith("/api/auth/logout")) {
            return true;
        }

        // Everything else under /api requires a valid session
        if (!path.startsWith("/api/")) {
            return true;
        }

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute(AuthContext.SESSION_USER_ID) == null) {
            writeError(res, 401, "Unauthorized", "Please log in to access this resource.");
            return false;
        }

        Long userId = (Long) session.getAttribute(AuthContext.SESSION_USER_ID);
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            session.invalidate();
            writeError(res, 401, "Unauthorized", "Session expired. Please log in again.");
            return false;
        }

        if ("DEACTIVATED".equalsIgnoreCase(user.getStatus()) || "REJECTED".equalsIgnoreCase(user.getStatus())) {
            session.invalidate();
            writeError(res, 403, "Forbidden", "Account is deactivated or rejected.");
            return false;
        }

        String role = user.getRole();
        if (path.startsWith("/api/admin/") && !"ADMIN".equalsIgnoreCase(role)) {
            writeError(res, 403, "Forbidden", "Admin access required.");
            return false;
        }
        if (path.startsWith("/api/seller/") && !"SELLER".equalsIgnoreCase(role)) {
            writeError(res, 403, "Forbidden", "Seller access required.");
            return false;
        }
        if ((path.startsWith("/api/customer/")
                || path.startsWith("/api/cart")
                || path.startsWith("/api/addresses")
                || path.startsWith("/api/orders")
                || path.startsWith("/api/payments"))
                && !"CUSTOMER".equalsIgnoreCase(role)) {
            // Allow admins to inspect order payments/details via /api/admin/**, not customer routes
            writeError(res, 403, "Forbidden", "Customer access required.");
            return false;
        }

        return true;
    }

    private void writeError(HttpServletResponse res, int status, String error, String message) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        String json = String.format(
                "{\"timestamp\":\"%s\",\"status\":%d,\"error\":\"%s\",\"message\":\"%s\"}",
                LocalDateTime.now(), status, error, message.replace("\"", "\\\""));
        res.getWriter().write(json);
    }
}
