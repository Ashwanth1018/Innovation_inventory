package com.innovationinventory.api.shipping;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PincodeServiceabilityRepository extends JpaRepository<PincodeServiceability, String> {

    @Query("""
            select p from PincodeServiceability p
            where :pincode like concat(p.pincodePrefix, '%')
            order by length(p.pincodePrefix) desc
            """)
    List<PincodeServiceability> findMatchingPrefixes(@Param("pincode") String pincode);
}
