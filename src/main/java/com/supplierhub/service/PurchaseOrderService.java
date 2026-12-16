package com.supplierhub.service;

import com.supplierhub.dao.PurchaseOrderDAO;
import com.supplierhub.exception.ValidationException;
import com.supplierhub.model.OrderItem;
import com.supplierhub.model.OrderStatus;
import com.supplierhub.model.PurchaseOrder;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class PurchaseOrderService {
    private final PurchaseOrderDAO orderDAO;
    private final SupplierService supplierService;

    public PurchaseOrderService(PurchaseOrderDAO orderDAO, SupplierService supplierService) {
        this.orderDAO = orderDAO;
        this.supplierService = supplierService;
    }

    public int createOrder(PurchaseOrder order) throws ValidationException, SQLException {
        if (order == null) {
            throw new ValidationException("Purchase order cannot be null.");
        }
        if (!supplierService.supplierExists(order.getSupplierId())) {
            throw new ValidationException("Selected Supplier ID '" + order.getSupplierId() + "' does not exist.");
        }
        if (order.getExpectedDate() == null) {
            throw new ValidationException("Expected delivery date is required.");
        }
        if (order.getItems() == null || order.getItems().isEmpty()) {
            throw new ValidationException("Purchase order must contain at least one product item.");
        }

        for (OrderItem item : order.getItems()) {
            if (item.getProductName() == null || item.getProductName().trim().isEmpty()) {
                throw new ValidationException("Product name cannot be empty.");
            }
            if (item.getQuantity() <= 0) {
                throw new ValidationException("Quantity for '" + item.getProductName() + "' must be greater than 0.");
            }
            if (item.getUnitPrice() <= 0) {
                throw new ValidationException("Unit price for '" + item.getProductName() + "' must be greater than 0.");
            }
        }

        return orderDAO.createOrder(order);
    }

    public void approveOrder(int orderId) throws ValidationException, SQLException {
        Optional<PurchaseOrder> orderOpt = orderDAO.findById(orderId);
        if (orderOpt.isEmpty()) {
            throw new ValidationException("Purchase Order ID " + orderId + " not found.");
        }
        PurchaseOrder order = orderOpt.get();
        if (order.getStatus() != OrderStatus.DRAFT) {
            throw new ValidationException("Only DRAFT orders can be approved. Current status: " + order.getStatus());
        }
        orderDAO.updateStatus(orderId, OrderStatus.APPROVED);
    }

    public void deleteDraftOrder(int orderId) throws ValidationException, SQLException {
        Optional<PurchaseOrder> orderOpt = orderDAO.findById(orderId);
        if (orderOpt.isEmpty()) {
            throw new ValidationException("Purchase Order ID " + orderId + " not found.");
        }
        if (orderOpt.get().getStatus() != OrderStatus.DRAFT) {
            throw new ValidationException("Only DRAFT orders can be deleted.");
        }
        orderDAO.deleteOrder(orderId);
    }

    public OrderStatus recordDelivery(int orderId, Map<Integer, Integer> deliveredQuantities, LocalDate deliveryDate)
            throws ValidationException, SQLException {
        Optional<PurchaseOrder> orderOpt = orderDAO.findById(orderId);
        if (orderOpt.isEmpty()) {
            throw new ValidationException("Purchase Order ID " + orderId + " not found.");
        }
        PurchaseOrder order = orderOpt.get();
        if (order.getStatus() != OrderStatus.APPROVED && order.getStatus() != OrderStatus.PARTIALLY_RECEIVED) {
            throw new ValidationException("Deliveries can only be recorded for APPROVED or PARTIALLY_RECEIVED orders. Current status: " + order.getStatus());
        }
        if (deliveryDate == null || deliveryDate.isAfter(LocalDate.now())) {
            throw new ValidationException("Actual delivery date cannot be in the future.");
        }
        if (deliveredQuantities == null || deliveredQuantities.isEmpty()) {
            throw new ValidationException("Enter at least one delivered quantity greater than 0.");
        }

        return orderDAO.recordDelivery(orderId, deliveredQuantities, deliveryDate);
    }

    public List<PurchaseOrder> getAllOrders() throws SQLException {
        return orderDAO.getAllOrders();
    }

    public Optional<PurchaseOrder> getOrderById(int orderId) throws SQLException {
        return orderDAO.findById(orderId);
    }

    public List<String[]> getDeliveryHistory() throws SQLException {
        return orderDAO.getDeliveryHistory();
    }
}
