package com.mivorashop.service;

import com.mivorashop.dto.Dtos.AddressRequest;
import com.mivorashop.dto.Dtos.AddressView;
import com.mivorashop.entity.Address;
import com.mivorashop.entity.Customer;
import com.mivorashop.exception.ApiException;
import com.mivorashop.repository.AddressRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AddressService {

    private final AddressRepository addressRepo;

    public AddressService(AddressRepository addressRepo) {
        this.addressRepo = addressRepo;
    }

    @Transactional(readOnly = true)
    public List<AddressView> list(Customer customer) {
        return addressRepo.findByCustomerIdOrderByIsDefaultDescCreatedAtDesc(customer.getId())
                .stream().map(this::toView).toList();
    }

    @Transactional
    public AddressView create(Customer customer, AddressRequest req) {
        Address a = new Address();
        a.setCustomer(customer);
        apply(a, req);
        if (Boolean.TRUE.equals(req.isDefault())) {
            clearDefaults(customer.getId());
            a.setIsDefault(true);
        } else if (addressRepo.findByCustomerIdOrderByIsDefaultDescCreatedAtDesc(customer.getId()).isEmpty()) {
            a.setIsDefault(true);
        }
        return toView(addressRepo.save(a));
    }

    @Transactional
    public AddressView update(Customer customer, Long addressId, AddressRequest req) {
        Address a = addressRepo.findById(addressId)
                .orElseThrow(() -> ApiException.notFound("Address not found."));
        if (!a.getCustomer().getId().equals(customer.getId())) {
            throw ApiException.forbidden("You do not have permission to edit this address.");
        }
        if (Boolean.TRUE.equals(req.isDefault())) {
            clearDefaults(customer.getId());
        }
        apply(a, req);
        return toView(addressRepo.save(a));
    }

    @Transactional
    public void delete(Customer customer, Long addressId) {
        Address a = addressRepo.findById(addressId)
                .orElseThrow(() -> ApiException.notFound("Address not found."));
        if (!a.getCustomer().getId().equals(customer.getId())) {
            throw ApiException.forbidden("You do not have permission to delete this address.");
        }
        addressRepo.delete(a);
    }

    private void clearDefaults(Long customerId) {
        List<Address> existing = addressRepo.findByCustomerIdOrderByIsDefaultDescCreatedAtDesc(customerId);
        for (Address e : existing) {
            if (Boolean.TRUE.equals(e.getIsDefault())) {
                e.setIsDefault(false);
            }
        }
        addressRepo.saveAll(existing);
    }

    private void apply(Address a, AddressRequest req) {
        a.setRecipientName(req.recipientName().trim());
        a.setPhone(req.phone().trim());
        a.setAddressLine1(req.addressLine1().trim());
        a.setAddressLine2(req.addressLine2() != null ? req.addressLine2().trim() : null);
        a.setCity(req.city().trim());
        a.setState(req.state().trim());
        a.setPincode(req.pincode().trim());
        if (req.isDefault() != null) {
            a.setIsDefault(req.isDefault());
        }
    }

    private AddressView toView(Address a) {
        return new AddressView(
                a.getId(), a.getRecipientName(), a.getPhone(),
                a.getAddressLine1(), a.getAddressLine2(), a.getCity(),
                a.getState(), a.getPincode(), a.getIsDefault(), a.formatted()
        );
    }
}
