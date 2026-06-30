package com.bolt.boltops.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;

import java.util.*;
import java.util.logging.Logger;

@Service
public class LightningNodeService {

    private static final Logger logger = Logger.getLogger(LightningNodeService.class.getName());

    @Value("${lnbits.url}")
    private String lnbitsUrl;

    @Value("${lnbits.admin.key}")
    private String adminKey;

    @Value("${lnbits.invoice.key}")
    private String invoiceKey;

    @Value("${lnbits.receiver.invoice.key:${lnbits.invoice.key}}")
    private String receiverInvoiceKey;

    private final RestTemplate restTemplate = new RestTemplate();

    public boolean payInvoice(String paymentRequest) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Api-Key", adminKey);
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> body = new HashMap<>();
            body.put("out", true);
            body.put("bolt11", paymentRequest);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(lnbitsUrl + "/api/v1/payments", request, Map.class);
            
            return response.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            logger.severe("Payment exception: " + e.getMessage());
            return false;
        }
    }

    public Map<String, String> createInvoice(long amountSats, String memo) {
        return createInvoice(amountSats, memo, false);
    }

    public Map<String, String> createInvoice(long amountSats, String memo, boolean useReceiverKey) {
        Map<String, String> result = new HashMap<>();
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Api-Key", useReceiverKey ? receiverInvoiceKey : invoiceKey);
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> body = new HashMap<>();
            body.put("out", false);
            body.put("amount", amountSats);
            body.put("memo", memo);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(lnbitsUrl + "/api/v1/payments", request, Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                result.put("paymentRequest", (String) response.getBody().get("payment_request"));
                result.put("rHashHex", (String) response.getBody().get("payment_hash"));
                return result;
            }
        } catch (Exception e) {
            logger.severe("Invoice generation exception: " + e.getMessage());
        }
        return null;
    }

    public boolean isInvoiceSettled(String rHashHex) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Api-Key", invoiceKey);
            HttpEntity<String> request = new HttpEntity<>(headers);
            
            ResponseEntity<Map> response = restTemplate.exchange(lnbitsUrl + "/api/v1/payments/" + rHashHex, HttpMethod.GET, request, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return (Boolean) response.getBody().getOrDefault("paid", false);
            }
        } catch (Exception e) {
            logger.severe("Failed to lookup invoice: " + e.getMessage());
        }
        return false;
    }

    public Map<String, Object> getNodeStatus() {
        Map<String, Object> status = new HashMap<>();
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Api-Key", invoiceKey);
            HttpEntity<String> request = new HttpEntity<>(headers);
            
            ResponseEntity<Map> response = restTemplate.exchange(lnbitsUrl + "/api/v1/wallet", HttpMethod.GET, request, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                status.put("isOnline", true);
                status.put("alias", response.getBody().getOrDefault("name", "LNbits Wallet"));
                status.put("pubkey", "LNBITS_NODE");
                // LNbits returns balance in millisats
                long balanceMsat = ((Number) response.getBody().getOrDefault("balance", 0)).longValue();
                status.put("capacityBtc", (balanceMsat / 1000.0) / 100000000.0);
                return status;
            }
        } catch (Exception e) {
            logger.severe("Failed to get node status: " + e.getMessage());
        }
        status.put("isOnline", false);
        return status;
    }

    public List<Map<String, Object>> getChannels() {
        // LNbits wallets don't have direct channels, mock a fake channel for the UI
        List<Map<String, Object>> channels = new ArrayList<>();
        Map<String, Object> channelData = new HashMap<>();
        channelData.put("remotePubkey", "LNBITS_HOSTED_NODE_PUBKEY_MOCK_1234567890abcdef");
        channelData.put("capacity", 50000000L); // 0.5 BTC mock capacity
        channelData.put("localBalance", 25000000L);
        channelData.put("remoteBalance", 25000000L);
        channels.add(channelData);
        return channels;
    }

    public List<Map<String, Object>> getTransactionHistory() {
        List<Map<String, Object>> history = new ArrayList<>();
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Api-Key", invoiceKey);
            HttpEntity<String> request = new HttpEntity<>(headers);
            
            ResponseEntity<List> response = restTemplate.exchange(lnbitsUrl + "/api/v1/payments", HttpMethod.GET, request, List.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                for (Object itemObj : response.getBody()) {
                    Map<String, Object> payment = (Map<String, Object>) itemObj;
                    Map<String, Object> item = new HashMap<>();
                    
                    // LNbits amounts are in millisats
                    long amountMsat = ((Number) payment.getOrDefault("amount", 0)).longValue();
                    long feeMsat = ((Number) payment.getOrDefault("fee", 0)).longValue();
                    
                    item.put("type", amountMsat > 0 ? "INBOUND_PAYMENT" : "OUTBOUND_PAYMENT");
                    item.put("amountSats", Math.abs(amountMsat / 1000));
                    item.put("fee", Math.abs(feeMsat / 1000));
                    item.put("memo", payment.get("memo"));
                    item.put("rHash", payment.get("checking_id"));
                    item.put("timestamp", payment.get("time")); // Unix timestamp
                    history.add(item);
                }
            }
        } catch (Exception e) {
            logger.severe("Failed to fetch transaction history: " + e.getMessage());
        }
        return history;
    }
}
