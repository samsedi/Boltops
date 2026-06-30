package com.bolt.boltops.controller;

import com.bolt.boltops.service.LightningNodeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/invoices")
@CrossOrigin(origins = "*") // Allow React frontend to connect
public class InvoiceController {

    private final LightningNodeService lightningNodeService;
    private final com.bolt.boltops.websocket.TelemetryWebSocketHandler telemetryWebSocketHandler;

    @Autowired
    public InvoiceController(LightningNodeService lightningNodeService, com.bolt.boltops.websocket.TelemetryWebSocketHandler telemetryWebSocketHandler) {
        this.lightningNodeService = lightningNodeService;
        this.telemetryWebSocketHandler = telemetryWebSocketHandler;
    }

    @PostMapping("/generate")
    public ResponseEntity<Map<String, String>> generateInvoice(@RequestBody Map<String, Object> payload) {
        long amountSats = 1000;
        if (payload.containsKey("amountSats")) {
            amountSats = Long.parseLong(payload.get("amountSats").toString());
        }
        
        String memo = "BoltOps";
        if (payload.containsKey("memo")) {
            memo = payload.get("memo").toString();
        }

        Map<String, String> result = lightningNodeService.createInvoice(amountSats, memo);
        
        if (result != null && result.containsKey("paymentRequest")) {
            telemetryWebSocketHandler.broadcastLog("info", "MANUAL INVOICE GENERATED: " + amountSats + " SATS");
            return ResponseEntity.ok(result);
        } else {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Failed to generate invoice");
            return ResponseEntity.internalServerError().body(error);
        }
    }

    @GetMapping("/status/{rHashHex}")
    public ResponseEntity<Map<String, Object>> checkStatus(@PathVariable String rHashHex) {
        boolean settled = lightningNodeService.isInvoiceSettled(rHashHex);
        Map<String, Object> response = new HashMap<>();
        response.put("settled", settled);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/pay")
    public ResponseEntity<Map<String, Object>> payInvoice(@RequestBody Map<String, String> payload) {
        String paymentRequest = payload.get("paymentRequest");
        Map<String, Object> response = new HashMap<>();
        
        if (paymentRequest == null || paymentRequest.isEmpty()) {
            response.put("success", false);
            response.put("error", "No payment request provided");
            return ResponseEntity.badRequest().body(response);
        }

        boolean success = lightningNodeService.payInvoice(paymentRequest);
        response.put("success", success);
        
        if (success) {
            response.put("message", "Payment settled successfully");
            telemetryWebSocketHandler.broadcastLog("success", "OUTBOUND PAYMENT SETTLED FOR INVOICE");
            return ResponseEntity.ok(response);
        } else {
            response.put("error", "Payment failed or routed incorrectly");
            telemetryWebSocketHandler.broadcastLog("error", "OUTBOUND PAYMENT ROUTING FAILED");
            return ResponseEntity.internalServerError().body(response);
        }
    }
}
