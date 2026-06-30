package com.bolt.boltops.repository;

import com.bolt.boltops.model.Mandate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MandateRepository extends JpaRepository<Mandate, String> {
}
