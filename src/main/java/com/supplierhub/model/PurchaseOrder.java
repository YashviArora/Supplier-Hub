package com.supplierhub.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PurchaseOrder {
    private int orderId;
    private String supplierId;
    private LocalDate expectedDate;
    private OrderStatus status;
    private List<OrderItem> items;

    // 3-argument constructor for creating a new order
    public PurchaseOrder(String supplierId, LocalDate expectedDate, List<OrderItem> items) {
        this.supplierId = supplierId;
        this.expectedDate = expectedDate;
        this.status = OrderStatus.DRAFT;
        this.items = (items != null) ? items : new ArrayList<>();
    }

    // 5-argument constructor for loading an order from database
    public PurchaseOrder(int orderId, String supplierId, LocalDate expectedDate, OrderStatus status, List<OrderItem> items) {
        this.orderId = orderId;
        this.supplierId = supplierId;
        this.expectedDate = expectedDate;
        this.status = status;
        this.items = (items != null) ? items : new ArrayList<>();
    }

    public int getOrderId() {
        return orderId;
    }

    public void setOrderId(int orderId) {
        this.orderId = orderId;
    }

    public String getSupplierId() {
        return supplierId;
    }

    public LocalDate getExpectedDate() {
        return expectedDate;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public double getTotalAmount() {
        return items.stream()
                .mapToDouble(OrderItem::getTotalPrice)
                .sum();
    }

    public int getTotalOrderedQuantity() {
        return items.stream()
                .mapToInt(OrderItem::getQuantity)
                .sum();
    }

    public int getReceivedQuantity() {
        return items.stream()
                .mapToInt(OrderItem::getReceivedQuantity)
                .sum();
    }

    public int getPendingQuantity() {
        return items.stream()
                .mapToInt(OrderItem::getPendingQuantity)
                .sum();
    }

    public double getOutstandingAmount() {
        return items.stream()
                .mapToDouble(OrderItem::getOutstandingAmount)
                .sum();
    }

    public boolean isDelayed() {
        return getPendingQuantity() > 0
                && expectedDate.isBefore(LocalDate.now())
                && status != OrderStatus.DRAFT;
    }
}
