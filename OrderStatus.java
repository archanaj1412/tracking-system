package com.ordertracking.model;

import java.time.LocalDateTime;

public class OrderStatus {
    private int statusId;
    private int orderId;
    private String status; // ORDERED, SHIPPED, OUT_FOR_DELIVERY, DELIVERED, CANCELLED
    private String location;
    private String description;
    private LocalDateTime timestamp;
    private int updatedBy;

    public OrderStatus() {}

    public OrderStatus(int orderId, String status, String location, String description) {
        this.orderId = orderId;
        this.status = status;
        this.location = location;
        this.description = description;
    }

    // Getters and Setters
    public int getStatusId() { return statusId; }
    public void setStatusId(int statusId) { this.statusId = statusId; }

    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public int getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(int updatedBy) { this.updatedBy = updatedBy; }

    @Override
    public String toString() {
        return "OrderStatus{" +
                "statusId=" + statusId +
                ", orderId=" + orderId +
                ", status='" + status + '\'' +
                ", location='" + location + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }
}