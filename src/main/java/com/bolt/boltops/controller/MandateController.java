package com.bolt.boltops.controller;

import com.bolt.boltops.model.Mandate;
import com.bolt.boltops.repository.MandateRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/mandates")
@CrossOrigin(origins = "*") // Allows React frontend to fetch
public class MandateController {

    @Autowired
    private MandateRepository mandateRepository;

    @GetMapping
    public List<Mandate> getAllMandates() {
        return mandateRepository.findAll();
    }

    @PostMapping
    public Mandate createMandate(@RequestBody Mandate mandate) {
        return mandateRepository.save(mandate);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> revokeMandate(@PathVariable String id) {
        Optional<Mandate> mandate = mandateRepository.findById(id);
        if (mandate.isPresent()) {
            mandateRepository.delete(mandate.get());
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.notFound().build();
    }
    
    @DeleteMapping
    public ResponseEntity<?> revokeAllMandates() {
        mandateRepository.deleteAll();
        return ResponseEntity.ok().build();
    }
}
