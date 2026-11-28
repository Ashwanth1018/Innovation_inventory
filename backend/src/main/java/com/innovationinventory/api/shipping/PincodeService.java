package com.innovationinventory.api.shipping;

import org.springframework.stereotype.Service;

@Service
public class PincodeService {

    private final PincodeServiceabilityRepository repository;

    public PincodeService(PincodeServiceabilityRepository repository) {
        this.repository = repository;
    }

    public PincodeAvailability lookup(String pincode) {
        if (pincode == null || !pincode.matches("\\d{6}")) {
            throw new IllegalArgumentException("Pincode must contain exactly 6 digits");
        }

        return repository.findMatchingPrefixes(pincode).stream()
                .findFirst()
                .map(rule -> new PincodeAvailability(
                        pincode,
                        true,
                        rule.isCodAvailable(),
                        rule.getEtaMinDays(),
                        rule.getEtaMaxDays(),
                        rule.getHubName()))
                .orElseGet(() -> new PincodeAvailability(
                        pincode,
                        false,
                        false,
                        7,
                        12,
                        "Availability not confirmed"));
    }

    public record PincodeAvailability(
            String pincode,
            boolean serviceable,
            boolean codAvailable,
            int etaMinDays,
            int etaMaxDays,
            String hubName) {
    }
}
