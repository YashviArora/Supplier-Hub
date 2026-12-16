package com.supplierhub.model;

public class OrderItem {
    private int itemId;
    private String productName;
    private int quantity;
    private double unitPrice;
    private int receivedQuantity;

    // 3-argument constructor for new order line items
    public OrderItem(String productName, int quantity, double unitPrice) {
        this.productName = productName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.receivedQuantity = 0;
    }

    // 5-argument constructor for items loaded from SQLite database
    public OrderItem(int itemId, String productName, int quantity, double unitPrice, int receivedQuantity) {
        this.itemId = itemId;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.receivedQuantity = receivedQuantity;
    }

    public int getItemId() {
        return itemId;
    }

    public String getProductName() {
        return productName;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public int getReceivedQuantity() {
        return receivedQuantity;
    }

    public int getPendingQuantity() {
        return quantity - receivedQuantity;
    }

    public double getTotalPrice() {
        return quantity * unitPrice;
    }

    public double getOutstandingAmount() {
        return getPendingQuantity() * unitPrice;
    }
}
