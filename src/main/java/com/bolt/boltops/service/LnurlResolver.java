package com.bolt.boltops.service;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.ResponseEntity;
import java.util.Map;
import java.util.logging.Logger;

@Service
public class LnurlResolver {

    private static final Logger logger = Logger.getLogger(LnurlResolver.class.getName());
    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * Resolves a Lightning Address (e.g. satoshi@testnet.wallet) into a Bolt11 Invoice.
     * 
     * @param lightningAddress The address like user@domain.com
     * @param amountMillisats The amount to request in millisatoshis
     * @return The Bolt11 invoice string (pr), or null if it fails.
     */
    public String fetchInvoice(String lightningAddress, long amountMillisats) {
        try {
            lightningAddress = lightningAddress.trim();
            // Basic validation
            if (!lightningAddress.contains("@")) {
                logger.warning("Invalid Lightning Address format: " + lightningAddress);
                return null;
            }

            String[] parts = lightningAddress.split("@");
            String username = parts[0];
            String domain = parts[1];

            // 1. Construct LNURL metadata endpoint
            String lnurlpEndpoint = "https://" + domain + "/.well-known/lnurlp/" + username;
            logger.info("Fetching LNURL metadata from: " + lnurlpEndpoint);

            @SuppressWarnings("unchecked")
            ResponseEntity<Map> metadataResponse = restTemplate.getForEntity(lnurlpEndpoint, Map.class);
            Map<String, Object> metadata = metadataResponse.getBody();

            if (metadata == null || !metadata.containsKey("callback")) {
                logger.warning("Invalid metadata response from LNURL endpoint.");
                return null;
            }

            String callback = (String) metadata.get("callback");
            
            // Check if amount is within bounds (if specified)
            if (metadata.containsKey("minSendable")) {
                long minSendable = Long.parseLong(metadata.get("minSendable").toString());
                if (amountMillisats < minSendable) {
                    logger.warning("Amount is lower than minSendable: " + minSendable);
                    return null;
                }
            }
            if (metadata.containsKey("maxSendable")) {
                long maxSendable = Long.parseLong(metadata.get("maxSendable").toString());
                if (amountMillisats > maxSendable) {
                    logger.warning("Amount is higher than maxSendable: " + maxSendable);
                    return null;
                }
            }

            // 2. Fetch the actual invoice
            String invoiceEndpoint = callback + (callback.contains("?") ? "&" : "?") + "amount=" + amountMillisats;
            logger.info("Fetching Invoice from callback: " + invoiceEndpoint);

            @SuppressWarnings("unchecked")
            ResponseEntity<Map> invoiceResponse = restTemplate.getForEntity(invoiceEndpoint, Map.class);
            Map<String, Object> invoiceData = invoiceResponse.getBody();

            if (invoiceData == null || !invoiceData.containsKey("pr")) {
                logger.warning("Invalid invoice response from callback.");
                return null;
            }

            String pr = (String) invoiceData.get("pr");
            logger.info("Successfully received Invoice: " + pr.substring(0, 15) + "...");
            
            return pr;

        } catch (Exception e) {
            logger.severe("Failed to resolve LNURL: " + e.getMessage());
            return null;
        }
    }
}
