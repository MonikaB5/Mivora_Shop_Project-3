package com.mivorashop.config;

import com.mivorashop.entity.Customer;
import com.mivorashop.entity.Seller;
import com.mivorashop.entity.User;
import com.mivorashop.exception.ApiException;
import com.mivorashop.repository.CustomerRepository;
import com.mivorashop.repository.SellerRepository;
import com.mivorashop.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

@Component
public class AuthContext {

    public static final String SESSION_USER_ID = "MIVORA_USER_ID";
    public static final String SESSION_USER_ROLE = "MIVORA_USER_ROLE";

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final SellerRepository sellerRepository;

    public AuthContext(UserRepository userRepository,
                       CustomerRepository customerRepository,
                       SellerRepository sellerRepository) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.sellerRepository = sellerRepository;
    }

    public User requireUser(HttpSession session) {
        Object idObj = session.getAttribute(SESSION_USER_ID);
        if (idObj == null) {
            throw ApiException.unauthorized("Please log in to continue.");
        }
        User user = userRepository.findById((Long) idObj)
                .orElseThrow(() -> ApiException.unauthorized("Your session has expired. Please log in again."));
        if ("DEACTIVATED".equals(user.getStatus()) || "REJECTED".equals(user.getStatus())) {
            session.invalidate();
            throw ApiException.forbidden("Your account is not active.");
        }
        return user;
    }

    public User requireRole(HttpSession session, String expectedRole) {
        User user = requireUser(session);
        if (!expectedRole.equalsIgnoreCase(user.getRole())) {
            throw ApiException.forbidden("Access denied. Required role: " + expectedRole);
        }
        return user;
    }

    public Customer requireCustomer(HttpSession session) {
        User user = requireRole(session, "CUSTOMER");
        return customerRepository.findByUserId(user.getId())
                .orElseThrow(() -> ApiException.notFound("Customer profile not found."));
    }

    public Seller requireApprovedSeller(HttpSession session) {
        User user = requireRole(session, "SELLER");
        Seller seller = sellerRepository.findByUserId(user.getId())
                .orElseThrow(() -> ApiException.notFound("Seller profile not found."));
        if (!"APPROVED".equalsIgnoreCase(seller.getApprovalStatus())) {
            throw ApiException.forbidden("Your seller account is " + seller.getApprovalStatus().toLowerCase()
                    + ". Admin approval is required before managing products or orders.");
        }
        return seller;
    }

    public Seller requireAnySeller(HttpSession session) {
        User user = requireRole(session, "SELLER");
        return sellerRepository.findByUserId(user.getId())
                .orElseThrow(() -> ApiException.notFound("Seller profile not found."));
    }

    public User requireAdmin(HttpSession session) {
        return requireRole(session, "ADMIN");
    }
}
