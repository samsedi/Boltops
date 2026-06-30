package com.bolt.boltops.controller;

import com.bolt.boltops.service.LightningNodeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/node")
@CrossOrigin(origins = "*") // Allow React frontend to connect
public class NodeController {

    private final LightningNodeService lightningNodeService;

    @Autowired
    public NodeController(LightningNodeService lightningNodeService) {
        this.lightningNodeService = lightningNodeService;
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getNodeStatus() {
        return ResponseEntity.ok(lightningNodeService.getNodeStatus());
    }

    @GetMapping("/channels")
    public List<Map<String, Object>> getChannels() {
        return lightningNodeService.getChannels();
    }

    @GetMapping("/history")
    public List<Map<String, Object>> getHistory() {
        return lightningNodeService.getTransactionHistory();
    }
}
