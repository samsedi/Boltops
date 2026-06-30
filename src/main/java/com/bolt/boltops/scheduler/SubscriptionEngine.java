package com.bolt.boltops.scheduler;

import com.bolt.boltops.model.Mandate;
import com.bolt.boltops.repository.MandateRepository;
import com.bolt.boltops.service.LightningNodeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import com.bolt.boltops.service.LnurlResolver;

@Component
public class SubscriptionEngine {

    private static final Logger logger = Logger.getLogger(SubscriptionEngine.class.getName());

    @Autowired
    private MandateRepository mandateRepository;

    @Autowired
    private LightningNodeService lightningNodeService;

    @Autowired
    private LnurlResolver lnurlResolver;

    @Autowired
    private com.bolt.boltops.websocket.TelemetryWebSocketHandler telemetryWebSocketHandler;

    // Run every minute for demonstration purposes (in reality, maybe hourly or daily)
    @Scheduled(fixedRate = 60000)
    public void processSubscriptions() {
        logger.info("Running Subscription Engine...");
        List<Mandate> activeMandates = mandateRepository.findAll();

        if (activeMandates.isEmpty()) {
            logger.info("No active mandates found.");
            return;
        }

        for (Mandate mandate : activeMandates) {
            logger.info("Processing mandate: " + mandate.getId() + " for merchant " + mandate.getMerchantName());
            
            // Generate invoice dynamically from the destination lightning address
            // We want to send 10 sats (which is 10,000 millisats) for this subscription tick
            long millisats = 10 * 1000L;
            String invoice = null;
            
            String destAddress = mandate.getDestinationAddress() != null ? mandate.getDestinationAddress().trim() : "";

            if (destAddress.equalsIgnoreCase("internal@boltops.com")) {
                logger.info("Intercepted internal dummy address. Generating internal invoice for LNbits self-payment.");
                Map<String, String> generated = lightningNodeService.createInvoice(10, "Subscription for " + mandate.getMerchantName(), true);
                if (generated != null) {
                    invoice = generated.get("paymentRequest");
                }
            } else {
                invoice = lnurlResolver.fetchInvoice(destAddress, millisats);
            }

            if (invoice == null) {
                logger.warning("Mandate " + mandate.getId() + " failed to resolve a valid Lightning Invoice. Skipping.");
                telemetryWebSocketHandler.broadcastLog("warn", "MANDATE " + mandate.getId() + " LNURL RESOLUTION FAILED");
                continue;
            }
            
            // Check limits before paying
            if (mandate.getBurnSats() + 10 <= mandate.getLimitSats()) {
                boolean success = lightningNodeService.payInvoice(invoice);
                
                if (success) {
                    // Update burn rate in DB
                    mandate.setBurnSats(mandate.getBurnSats() + 10);
                    mandateRepository.save(mandate);
                    logger.info("Mandate " + mandate.getId() + " payment succeeded and burn rate updated.");
                    telemetryWebSocketHandler.broadcastLog("success", "AUTOMATED MANDATE PAYMENT SENT: 10 SATS FOR " + mandate.getMerchantName());
                } else {
                    logger.warning("Mandate " + mandate.getId() + " payment failed in LND.");
                    telemetryWebSocketHandler.broadcastLog("error", "AUTOMATED PAYMENT ROUTING FAILED FOR MANDATE: " + mandate.getId());
                }
            } else {
                logger.warning("Mandate " + mandate.getId() + " exceeded limit. Payment blocked.");
                telemetryWebSocketHandler.broadcastLog("error", "MANDATE LIMIT EXCEEDED FOR: " + mandate.getId());
            }
        }
    }
}
