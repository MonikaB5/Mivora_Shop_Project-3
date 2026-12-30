package com.mivorashop.controller;

import com.mivorashop.config.AuthContext;
import com.mivorashop.dao.AnalyticsJdbcDao;
import com.mivorashop.dto.Dtos.*;
import com.mivorashop.entity.Customer;
import com.mivorashop.service.AddressService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CustomerController {

    private final AuthContext authContext;
    private final AddressService addressService;
    private final AnalyticsJdbcDao analyticsDao;

    public CustomerController(AuthContext authContext, AddressService addressService, AnalyticsJdbcDao analyticsDao) {
        this.authContext = authContext;
        this.addressService = addressService;
        this.analyticsDao = analyticsDao;
    }

    @GetMapping("/customer/dashboard")
    public Map<String, Object> dashboard(HttpSession session) {
        Customer customer = authContext.requireCustomer(session);
        return analyticsDao.getCustomerDashboardStats(customer.getId());
    }

    @GetMapping("/addresses")
    public List<AddressView> listAddresses(HttpSession session) {
        return addressService.list(authContext.requireCustomer(session));
    }

    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressView createAddress(@Valid @RequestBody AddressRequest req, HttpSession session) {
        return addressService.create(authContext.requireCustomer(session), req);
    }

    @PutMapping("/addresses/{id}")
    public AddressView updateAddress(@PathVariable Long id, @Valid @RequestBody AddressRequest req, HttpSession session) {
        return addressService.update(authContext.requireCustomer(session), id, req);
    }

    @DeleteMapping("/addresses/{id}")
    public ApiMessage deleteAddress(@PathVariable Long id, HttpSession session) {
        addressService.delete(authContext.requireCustomer(session), id);
        return new ApiMessage("Address deleted successfully.");
    }
}
