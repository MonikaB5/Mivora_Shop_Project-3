package com.mivorashop.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "sellers")
public class Seller {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "shop_name", nullable = false, length = 150)
    private String shopName;

    @Column(name = "shop_address", nullable = false, length = 500)
    private String shopAddress;

    @Column(name = "business_details", length = 2000)
    private String businessDetails;

    @Column(name = "business_document", length = 1000)
    private String businessDocument;

    @Column(name = "approval_status", nullable = false, length = 20)
    private String approvalStatus = "PENDING"; // PENDING, APPROVED, REJECTED

    @Column(name = "total_credited_earnings", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalCreditedEarnings = BigDecimal.ZERO;

    @Column(name = "total_pending_earnings", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalPendingEarnings = BigDecimal.ZERO;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Seller() {}

    public Seller(User user, String shopName, String shopAddress, String businessDetails, String approvalStatus) {
        this.user = user;
        this.shopName = shopName;
        this.shopAddress = shopAddress;
        this.businessDetails = businessDetails;
        this.approvalStatus = approvalStatus;
        this.totalCreditedEarnings = BigDecimal.ZERO;
        this.totalPendingEarnings = BigDecimal.ZERO;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getShopName() { return shopName; }
    public void setShopName(String shopName) { this.shopName = shopName; }
    public String getShopAddress() { return shopAddress; }
    public void setShopAddress(String shopAddress) { this.shopAddress = shopAddress; }
    public String getBusinessDetails() { return businessDetails; }
    public void setBusinessDetails(String businessDetails) { this.businessDetails = businessDetails; }
    public String getBusinessDocument() { return businessDocument; }
    public void setBusinessDocument(String businessDocument) { this.businessDocument = businessDocument; }
    public String getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(String approvalStatus) { this.approvalStatus = approvalStatus; }
    public BigDecimal getTotalCreditedEarnings() { return totalCreditedEarnings; }
    public void setTotalCreditedEarnings(BigDecimal totalCreditedEarnings) { this.totalCreditedEarnings = totalCreditedEarnings; }
    public BigDecimal getTotalPendingEarnings() { return totalPendingEarnings; }
    public void setTotalPendingEarnings(BigDecimal totalPendingEarnings) { this.totalPendingEarnings = totalPendingEarnings; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
