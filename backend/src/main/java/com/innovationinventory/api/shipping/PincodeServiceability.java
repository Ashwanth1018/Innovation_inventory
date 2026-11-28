package com.innovationinventory.api.shipping;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "pincode_serviceability")
public class PincodeServiceability {

    @Id
    @Column(name = "pincode_prefix", length = 6)
    private String pincodePrefix;

    @Column(name = "cod_available", nullable = false)
    private boolean codAvailable;

    @Column(name = "eta_min_days", nullable = false)
    private int etaMinDays;

    @Column(name = "eta_max_days", nullable = false)
    private int etaMaxDays;

    @Column(name = "hub_name", nullable = false, length = 100)
    private String hubName;

    protected PincodeServiceability() {
    }

    public String getPincodePrefix() {
        return pincodePrefix;
    }

    public boolean isCodAvailable() {
        return codAvailable;
    }

    public int getEtaMinDays() {
        return etaMinDays;
    }

    public int getEtaMaxDays() {
        return etaMaxDays;
    }

    public String getHubName() {
        return hubName;
    }
}
