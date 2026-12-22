package com.payshield.risk.Entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.payshield.risk.Enums.PaymentChannel;
import com.payshield.risk.Enums.PaymentStatus;
import com.payshield.risk.Enums.TransactionType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Entity
@Table(
        name = "transaction_history",
        indexes = {
            @Index(name = "ix_history_customer_time",
                    columnList = "customer_ref, occurred_at DESC"),
            @Index(name = "ix_history_occurred_at",
                    columnList = "occurred_at")
        }
)
public class TransactionHistory {

    @Id
    @Column(name = "transaction_id", nullable = false, updatable = false)
    private UUID transactionId;

    @NotNull
    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @NotBlank
    @Size(max = 64)
    @Column(name = "customer_ref", nullable = false, length = 64)
    private String customerRef;

    @NotBlank
    @Size(max = 64)
    @Column(name = "merchant_ref", nullable = false, length = 64)
    private String merchantRef;

    @NotNull
    @DecimalMin("0.0001")
    @Digits(integer = 15, fraction = 4)
    @Column(name = "amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @NotBlank
    @JdbcTypeCode(SqlTypes.CHAR)
    @Size(min = 3, max = 3)
    @Pattern(regexp = "^[A-Z]{3}$")
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @NotNull
    @Column(name = "transaction_type", nullable = false, length = 20)
    private TransactionType transactionType;

    @Enumerated(EnumType.STRING)
    @NotNull
    @Column(name = "payment_status", nullable = false, length = 20)
    private PaymentStatus paymentStatus;

    @Enumerated(EnumType.STRING)
    @NotNull
    @Column(name = "channel", nullable = false, length = 20)
    private PaymentChannel channel;

    @Size(max = 64)
    @Column(name = "device_ref", length = 64)
    private String deviceRef;

    @NotNull
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @NotNull
    @Column(name = "event_created_at", nullable = false)
    private Instant eventCreatedAt;

    @CreationTimestamp
    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;
    
    @Column(name = "correlation_id", length = 64)
    private String correlationId;

    public TransactionHistory() {
    }

    public TransactionHistory(
            UUID transactionId,
            UUID eventId,
            String customerRef,
            String merchantRef,
            BigDecimal amount,
            String currency,
            TransactionType transactionType,
            PaymentStatus paymentStatus,
            PaymentChannel channel,
            String deviceRef,
            Instant occurredAt,
            Instant eventCreatedAt,
            String correlationId
        ) {

        this.transactionId = transactionId;
        this.eventId = eventId;
        this.customerRef = customerRef;
        this.merchantRef = merchantRef;
        this.amount = amount;
        this.currency = currency;
        this.transactionType = transactionType;
        this.paymentStatus = paymentStatus;
        this.channel = channel;
        this.deviceRef = deviceRef;
        this.occurredAt = occurredAt;
        this.eventCreatedAt = eventCreatedAt;
        this.correlationId = correlationId;
    }

    public UUID getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(UUID transactionId) {
        this.transactionId = transactionId;
    }

    public UUID getEventId() {
        return eventId;
    }

    public void setEventId(UUID eventId) {
        this.eventId = eventId;
    }

    public String getCustomerRef() {
        return customerRef;
    }

    public void setCustomerRef(String customerRef) {
        this.customerRef = customerRef;
    }

    public String getMerchantRef() {
        return merchantRef;
    }

    public void setMerchantRef(String merchantRef) {
        this.merchantRef = merchantRef;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(TransactionType transactionType) {
        this.transactionType = transactionType;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public PaymentChannel getChannel() {
        return channel;
    }

    public void setChannel(PaymentChannel channel) {
        this.channel = channel;
    }

    public String getDeviceRef() {
        return deviceRef;
    }

    public void setDeviceRef(String deviceRef) {
        this.deviceRef = deviceRef;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(Instant occurredAt) {
        this.occurredAt = occurredAt;
    }

    public Instant getEventCreatedAt() {
        return eventCreatedAt;
    }

    public void setEventCreatedAt(Instant eventCreatedAt) {
        this.eventCreatedAt = eventCreatedAt;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(Instant receivedAt) {
        this.receivedAt = receivedAt;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }
}
