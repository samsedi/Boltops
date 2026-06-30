package com.bolt.boltops.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "mandates")
public class Mandate {

    @Id
    private String id; // E.g., MND-392F-8A

    private String merchantName;
    private String merchantCode;
    private long limitSats;
    private long burnSats;
    private String expires;
    private String webDomain;
    private String destinationAddress;
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public Mandate() {
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getMerchantName() {
        return merchantName;
    }

    public void setMerchantName(String merchantName) {
        this.merchantName = merchantName;
    }

    public String getMerchantCode() {
        return merchantCode;
    }

    public void setMerchantCode(String merchantCode) {
        this.merchantCode = merchantCode;
    }

    public long getLimitSats() {
        return limitSats;
    }

    public void setLimitSats(long limitSats) {
        this.limitSats = limitSats;
    }

    public long getBurnSats() {
        return burnSats;
    }

    public void setBurnSats(long burnSats) {
        this.burnSats = burnSats;
    }

    public String getExpires() {
        return expires;
    }

    public void setExpires(String expires) {
        this.expires = expires;
    }

    public String getWebDomain() {
        return webDomain;
    }

    public void setWebDomain(String webDomain) {
        this.webDomain = webDomain;
    }

    public String getDestinationAddress() {
        return destinationAddress;
    }

    public void setDestinationAddress(String destinationAddress) {
        this.destinationAddress = destinationAddress;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
