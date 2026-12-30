package com.mivorashop.service;

import com.mivorashop.config.AuthContext;
import com.mivorashop.dto.Dtos.*;
import com.mivorashop.entity.*;
import com.mivorashop.exception.ApiException;
import com.mivorashop.repository.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepo;
    private final CustomerRepository customerRepo;
    private final SellerRepository sellerRepo;
    private final AdminRepository adminRepo;
    private final CartRepository cartRepo;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    public AuthService(UserRepository userRepo,
                       CustomerRepository customerRepo,
                       SellerRepository sellerRepo,
                       AdminRepository adminRepo,
                       CartRepository cartRepo,
                       PasswordEncoder passwordEncoder,
                       NotificationService notificationService) {
        this.userRepo = userRepo;
        this.customerRepo = customerRepo;
        this.sellerRepo = sellerRepo;
        this.adminRepo = adminRepo;
        this.cartRepo = cartRepo;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
    }

    @Transactional
    public UserSessionView registerCustomer(CustomerRegisterRequest req, HttpServletRequest httpReq) {
        if (!req.password().equals(req.confirmPassword())) {
            throw ApiException.badRequest("Password and confirm password do not match.");
        }
        String email = req.email().trim().toLowerCase();
        if (userRepo.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("An account with this email already exists.");
        }

        User user = new User(req.fullName().trim(), email, req.phone().trim(),
                passwordEncoder.encode(req.password()), "CUSTOMER", "ACTIVE");
        user = userRepo.save(user);

        Customer customer = new Customer(user, req.address().trim());
        customer = customerRepo.save(customer);

        cartRepo.save(new Cart(customer));

        notificationService.notify(user, "Welcome to MivoraShop!",
                "Your customer account is ready. Sign in to explore fashion, watches, footwear, jewellery, decor & more.",
                "SYSTEM", customer.getId());

        // Strictly NO auto-login after registration per requirement
        return buildSessionView(user);
    }

    @Transactional
    public UserSessionView registerSeller(SellerRegisterRequest req) {
        if (!req.password().equals(req.confirmPassword())) {
            throw ApiException.badRequest("Password and confirm password do not match.");
        }
        String email = req.email().trim().toLowerCase();
        if (userRepo.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("An account with this email already exists.");
        }

        User user = new User(req.sellerName().trim(), email, req.phone().trim(),
                passwordEncoder.encode(req.password()), "SELLER", "APPROVED");
        user = userRepo.save(user);

        Seller seller = new Seller(user, req.shopName().trim(), req.address().trim(),
                req.businessDetails() != null ? req.businessDetails().trim() : null, "APPROVED");
        if (req.businessDocument() != null && !req.businessDocument().isBlank()) {
            seller.setBusinessDocument(req.businessDocument().trim());
        }
        seller = sellerRepo.save(seller);

        notificationService.notify(user, "Seller Account Ready!",
                "Thank you for registering " + seller.getShopName()
                        + ". Sign in with your registered email and password to open your Seller Dashboard.",
                "SELLER", seller.getId());

        // Notify all active admins
        for (User admin : userRepo.findByRoleOrderByCreatedAtDesc("ADMIN")) {
            notificationService.notify(admin, "New Seller Registered",
                    seller.getShopName() + " (" + user.getFullName() + ") registered as an active seller.",
                    "SELLER", seller.getId());
        }

        // Strictly NO auto-login after seller registration — redirect to Seller Login
        return buildSessionView(user);
    }

    @Transactional(readOnly = true)
    public UserSessionView login(LoginRequest req, HttpServletRequest httpReq) {
        String email = req.email().trim().toLowerCase();
        User user = userRepo.findByEmailIgnoreCase(email)
                .orElseThrow(() -> ApiException.unauthorized("Invalid email or password."));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid email or password.");
        }

        if (req.expectedRole() != null && !req.expectedRole().isBlank()
                && !req.expectedRole().equalsIgnoreCase(user.getRole())) {
            throw ApiException.forbidden("Please use the " + user.getRole().toLowerCase() + " login page for this account.");
        }

        if ("DEACTIVATED".equalsIgnoreCase(user.getStatus())) {
            throw ApiException.forbidden("This account has been deactivated by an administrator.");
        }
        if ("REJECTED".equalsIgnoreCase(user.getStatus())) {
            throw ApiException.forbidden("This seller application was rejected. Contact support for details.");
        }

        if ("SELLER".equalsIgnoreCase(user.getRole())) {
            Seller seller = sellerRepo.findByUserId(user.getId()).orElse(null);
            if (seller != null && "REJECTED".equalsIgnoreCase(seller.getApprovalStatus())) {
                throw ApiException.forbidden("Your seller account was rejected. Please contact support for details.");
            }
        }

        establishSession(httpReq, user);
        return buildSessionView(user);
    }

    @Transactional
    public UserSessionView updateProfile(User user, ProfileUpdateRequest req) {
        user.setFullName(req.fullName().trim());
        if (req.phone() != null && !req.phone().isBlank()) {
            user.setPhone(req.phone().trim());
        }
        userRepo.save(user);

        if ("CUSTOMER".equalsIgnoreCase(user.getRole())) {
            Customer c = customerRepo.findByUserId(user.getId()).orElse(null);
            if (c != null && req.defaultAddress() != null) {
                c.setDefaultAddress(req.defaultAddress().trim());
                customerRepo.save(c);
            }
        } else if ("SELLER".equalsIgnoreCase(user.getRole())) {
            Seller s = sellerRepo.findByUserId(user.getId()).orElse(null);
            if (s != null) {
                if (req.shopName() != null && !req.shopName().isBlank()) s.setShopName(req.shopName().trim());
                if (req.shopAddress() != null && !req.shopAddress().isBlank()) s.setShopAddress(req.shopAddress().trim());
                if (req.businessDetails() != null) s.setBusinessDetails(req.businessDetails().trim());
                sellerRepo.save(s);
            }
        }
        return buildSessionView(user);
    }

    public UserSessionView buildSessionView(User user) {
        Long profileId = null;
        String shopName = null;
        String approvalStatus = null;
        String defaultAddress = null;

        if ("CUSTOMER".equalsIgnoreCase(user.getRole())) {
            Customer c = customerRepo.findByUserId(user.getId()).orElse(null);
            if (c != null) {
                profileId = c.getId();
                defaultAddress = c.getDefaultAddress();
            }
        } else if ("SELLER".equalsIgnoreCase(user.getRole())) {
            Seller s = sellerRepo.findByUserId(user.getId()).orElse(null);
            if (s != null) {
                profileId = s.getId();
                shopName = s.getShopName();
                approvalStatus = s.getApprovalStatus();
            }
        } else if ("ADMIN".equalsIgnoreCase(user.getRole())) {
            Admin a = adminRepo.findByUserId(user.getId()).orElse(null);
            if (a != null) profileId = a.getId();
        }

        long unread = notificationService.unreadCount(user.getId());
        return new UserSessionView(
                user.getId(), profileId, user.getFullName(), user.getEmail(),
                user.getPhone(), user.getRole(), user.getStatus(),
                shopName, approvalStatus, defaultAddress, unread
        );
    }

    private void establishSession(HttpServletRequest req, User user) {
        HttpSession old = req.getSession(false);
        if (old != null) old.invalidate();
        HttpSession session = req.getSession(true);
        session.setAttribute(AuthContext.SESSION_USER_ID, user.getId());
        session.setAttribute(AuthContext.SESSION_USER_ROLE, user.getRole());
    }
}
