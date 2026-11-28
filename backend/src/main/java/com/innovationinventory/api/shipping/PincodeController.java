package com.innovationinventory.api.shipping;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PincodeController {

    private final PincodeService pincodeService;

    public PincodeController(PincodeService pincodeService) {
        this.pincodeService = pincodeService;
    }

    @GetMapping("/api/shipping/pincode/{pincode}")
    public PincodeService.PincodeAvailability getPincodeAvailability(@PathVariable String pincode) {
        return pincodeService.lookup(pincode);
    }
}
