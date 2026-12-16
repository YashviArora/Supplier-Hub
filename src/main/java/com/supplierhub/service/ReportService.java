package com.supplierhub.service;

import com.supplierhub.model.PurchaseOrder;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ReportService {
    private final PurchaseOrderService orderService;

    public ReportService(PurchaseOrderService orderService) {
        this.orderService = orderService;
    }

    // Stream API Report 1: Supplier-wise Purchase Totals
    public Map<String, Double> getSupplierPurchaseTotals() throws SQLException {
        return orderService.getAllOrders().stream()
                .collect(Collectors.groupingBy(
                        PurchaseOrder::getSupplierId,
                        Collectors.summingDouble(PurchaseOrder::getTotalAmount)
                ));
    }

    // Stream API Report 2: Pending Deliveries
    public List<PurchaseOrder> getPendingDeliveryOrders() throws SQLException {
        return orderService.getAllOrders().stream()
                .filter(order -> order.getPendingQuantity() > 0)
                .toList();
    }

    // Stream API Report 3: Delayed Orders
    public List<PurchaseOrder> getDelayedOrders() throws SQLException {
        return orderService.getAllOrders().stream()
                .filter(PurchaseOrder::isDelayed)
                .toList();
    }

    // File Handling (CSV Export per Syllabus)
    public void exportSummaryToCsv(String filePath) throws SQLException, IOException {
        List<PurchaseOrder> orders = orderService.getAllOrders();
        try (PrintWriter writer = new PrintWriter(new FileWriter(filePath))) {
            writer.println("Order ID,Supplier ID,Expected Date,Status,Total Amount (Rs),Pending Qty,Outstanding Amount (Rs),Delayed");
            for (PurchaseOrder o : orders) {
                writer.printf("%d,%s,%s,%s,%.2f,%d,%.2f,%s%n",
                        o.getOrderId(),
                        o.getSupplierId(),
                        o.getExpectedDate(),
                        o.getStatus(),
                        o.getTotalAmount(),
                        o.getPendingQuantity(),
                        o.getOutstandingAmount(),
                        o.isDelayed() ? "YES" : "NO");
            }
        }
    }
}
