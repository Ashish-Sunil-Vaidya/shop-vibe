package com.ecommerce.shopvibe.address.service;

import com.ecommerce.shopvibe.address.dto.AddressDto;
import com.ecommerce.shopvibe.address.dto.AddressRequest;
import com.ecommerce.shopvibe.address.model.Address;
import com.ecommerce.shopvibe.address.repository.AddressRepository;
import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.user.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AddressService {

    private final AddressRepository addressRepository;

    public AddressService(AddressRepository addressRepository) {
        this.addressRepository = addressRepository;
    }

    @Transactional(readOnly = true)
    public List<AddressDto> getAddresses(User user) {
        return addressRepository.findByUserOrderByIsDefaultDescCreatedAtDesc(user)
                .stream()
                .map(AddressDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public AddressDto createAddress(User user, AddressRequest req) {
        List<Address> existing = addressRepository.findByUserOrderByIsDefaultDescCreatedAtDesc(user);
        boolean shouldBeDefault = req.isDefault() || existing.isEmpty();

        if (shouldBeDefault && !existing.isEmpty()) {
            for (Address a : existing) {
                if (a.isDefault()) {
                    a.setDefault(false);
                    addressRepository.save(a);
                }
            }
        }

        Address address = new Address(
                user,
                req.getFullName().trim(),
                req.getPhone().trim(),
                req.getStreetAddress().trim(),
                req.getCity().trim(),
                req.getState().trim(),
                req.getPostalCode().trim(),
                req.getCountry() != null ? req.getCountry().trim() : "India",
                req.getType(),
                shouldBeDefault
        );

        Address saved = addressRepository.save(address);
        return AddressDto.fromEntity(saved);
    }

    @Transactional
    public AddressDto updateAddress(User user, Long id, AddressRequest req) {
        Address address = addressRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found with id: " + id));

        if (req.isDefault() && !address.isDefault()) {
            addressRepository.findByUserAndIsDefaultTrue(user).ifPresent(prev -> {
                prev.setDefault(false);
                addressRepository.save(prev);
            });
        }

        address.setFullName(req.getFullName().trim());
        address.setPhone(req.getPhone().trim());
        address.setStreetAddress(req.getStreetAddress().trim());
        address.setCity(req.getCity().trim());
        address.setState(req.getState().trim());
        address.setPostalCode(req.getPostalCode().trim());
        if (req.getCountry() != null) address.setCountry(req.getCountry().trim());
        if (req.getType() != null) address.setType(req.getType());
        address.setDefault(req.isDefault());

        Address saved = addressRepository.save(address);
        return AddressDto.fromEntity(saved);
    }

    @Transactional
    public void deleteAddress(User user, Long id) {
        Address address = addressRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found with id: " + id));

        boolean wasDefault = address.isDefault();
        addressRepository.delete(address);

        if (wasDefault) {
            List<Address> remaining = addressRepository.findByUserOrderByIsDefaultDescCreatedAtDesc(user);
            if (!remaining.isEmpty()) {
                remaining.get(0).setDefault(true);
                addressRepository.save(remaining.get(0));
            }
        }
    }

    @Transactional
    public AddressDto setDefaultAddress(User user, Long id) {
        Address address = addressRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found with id: " + id));

        addressRepository.findByUserAndIsDefaultTrue(user).ifPresent(prev -> {
            if (!prev.getId().equals(id)) {
                prev.setDefault(false);
                addressRepository.save(prev);
            }
        });

        address.setDefault(true);
        Address saved = addressRepository.save(address);
        return AddressDto.fromEntity(saved);
    }
}
