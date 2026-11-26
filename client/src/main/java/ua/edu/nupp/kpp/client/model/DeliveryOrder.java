
package ua.edu.nupp.kpp.client.model;

import java.time.LocalDateTime;

public class DeliveryOrder {

    private Long id;
    private long shipmentId;
    private Long courierId;
    private String originAddress;
    private String destinationAddress;
    private LocalDateTime createdAt;
    private LocalDateTime assignedAt;
    private LocalDateTime deliveredAt;
    private OrderStatus status;

    public DeliveryOrder() {
    }

    public DeliveryOrder(Long id,
                         long shipmentId,
                         Long courierId,
                         String originAddress,
                         String destinationAddress,
                         LocalDateTime createdAt,
                         LocalDateTime assignedAt,
                         LocalDateTime deliveredAt,
                         OrderStatus status) {
        this.id = id;
        this.shipmentId = shipmentId;
        this.courierId = courierId;
        this.originAddress = originAddress;
        this.destinationAddress = destinationAddress;
        this.createdAt = createdAt;
        this.assignedAt = assignedAt;
        this.deliveredAt = deliveredAt;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public long getShipmentId() {
        return shipmentId;
    }

    public void setShipmentId(long shipmentId) {
        this.shipmentId = shipmentId;
    }

    public Long getCourierId() {
        return courierId;
    }

    public void setCourierId(Long courierId) {
        this.courierId = courierId;
    }

    public String getOriginAddress() {
        return originAddress;
    }

    public void setOriginAddress(String originAddress) {
        this.originAddress = originAddress;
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

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }

    public void setAssignedAt(LocalDateTime assignedAt) {
        this.assignedAt = assignedAt;
    }

    public LocalDateTime getDeliveredAt() {
        return deliveredAt;
    }

    public void setDeliveredAt(LocalDateTime deliveredAt) {
        this.deliveredAt = deliveredAt;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }
}
