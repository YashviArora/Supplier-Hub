package com.supplierhub.dao;

import com.supplierhub.db.DatabaseManager;
import com.supplierhub.exception.ValidationException;
import com.supplierhub.model.OrderItem;
import com.supplierhub.model.OrderStatus;
import com.supplierhub.model.PurchaseOrder;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class PurchaseOrderDAO {

    public int createOrder(PurchaseOrder order) throws SQLException {
        String insertOrderSql = "INSERT INTO purchase_orders (supplier_id, expected_date, status) VALUES (?, ?, ?)";
        String insertItemSql = "INSERT INTO order_items (order_id, product_name, quantity, unit_price, received_quantity) VALUES (?, ?, ?, ?, 0)";

        Connection conn = null;
        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false);

            int generatedOrderId;
            try (PreparedStatement orderStmt = conn.prepareStatement(insertOrderSql, Statement.RETURN_GENERATED_KEYS)) {
                orderStmt.setString(1, order.getSupplierId());
                orderStmt.setString(2, order.getExpectedDate().toString());
                orderStmt.setString(3, OrderStatus.DRAFT.name());
                orderStmt.executeUpdate();

                try (ResultSet keys = orderStmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        generatedOrderId = keys.getInt(1);
                        order.setOrderId(generatedOrderId);
                    } else {
                        throw new SQLException("Creating purchase order failed, no ID obtained.");
                    }
                }
            }

            try (PreparedStatement itemStmt = conn.prepareStatement(insertItemSql)) {
                for (OrderItem item : order.getItems()) {
                    itemStmt.setInt(1, generatedOrderId);
                    itemStmt.setString(2, item.getProductName());
                    itemStmt.setInt(3, item.getQuantity());
                    itemStmt.setDouble(4, item.getUnitPrice());
                    itemStmt.addBatch();
                }
                itemStmt.executeBatch();
            }

            conn.commit();
            return generatedOrderId;
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    e.addSuppressed(ex);
                }
            }
            throw e;
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
                conn.close();
            }
        }
    }

    public List<PurchaseOrder> getAllOrders() throws SQLException {
        List<PurchaseOrder> orders = new ArrayList<>();
        String sql = "SELECT order_id, supplier_id, expected_date, status FROM purchase_orders ORDER BY order_id DESC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                int orderId = rs.getInt("order_id");
                String supplierId = rs.getString("supplier_id");
                LocalDate expectedDate = LocalDate.parse(rs.getString("expected_date"));
                OrderStatus status = OrderStatus.valueOf(rs.getString("status"));
                List<OrderItem> items = getItemsForOrder(conn, orderId);
                orders.add(new PurchaseOrder(orderId, supplierId, expectedDate, status, items));
            }
        }
        return orders;
    }

    public Optional<PurchaseOrder> findById(int orderId) throws SQLException {
        String sql = "SELECT order_id, supplier_id, expected_date, status FROM purchase_orders WHERE order_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, orderId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String supplierId = rs.getString("supplier_id");
                    LocalDate expectedDate = LocalDate.parse(rs.getString("expected_date"));
                    OrderStatus status = OrderStatus.valueOf(rs.getString("status"));
                    List<OrderItem> items = getItemsForOrder(conn, orderId);
                    return Optional.of(new PurchaseOrder(orderId, supplierId, expectedDate, status, items));
                }
            }
        }
        return Optional.empty();
    }

    public void updateStatus(int orderId, OrderStatus status) throws SQLException {
        String sql = "UPDATE purchase_orders SET status = ? WHERE order_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, status.name());
            pstmt.setInt(2, orderId);
            pstmt.executeUpdate();
        }
    }

    public boolean deleteOrder(int orderId) throws SQLException {
        String sql = "DELETE FROM purchase_orders WHERE order_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, orderId);
            return pstmt.executeUpdate() > 0;
        }
    }

    public OrderStatus recordDelivery(int orderId, Map<Integer, Integer> deliveredQuantities, LocalDate deliveryDate)
            throws SQLException, ValidationException {
        String selectItemsSql = "SELECT item_id, quantity, received_quantity FROM order_items WHERE order_id = ?";
        String updateItemSql = "UPDATE order_items SET received_quantity = ? WHERE item_id = ?";
        String insertDeliverySql = "INSERT INTO deliveries (item_id, quantity, delivery_date) VALUES (?, ?, ?)";
        String updateOrderStatusSql = "UPDATE purchase_orders SET status = ? WHERE order_id = ?";

        Connection conn = null;
        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false);

            Map<Integer, int[]> itemTracker = new HashMap<>();
            try (PreparedStatement selectStmt = conn.prepareStatement(selectItemsSql)) {
                selectStmt.setInt(1, orderId);
                try (ResultSet rs = selectStmt.executeQuery()) {
                    while (rs.next()) {
                        int itemId = rs.getInt("item_id");
                        int ordered = rs.getInt("quantity");
                        int received = rs.getInt("received_quantity");
                        itemTracker.put(itemId, new int[]{ordered, received});
                    }
                }
            }

            if (itemTracker.isEmpty()) {
                throw new ValidationException("No order items found for Order ID " + orderId + ".");
            }

            for (Map.Entry<Integer, Integer> entry : deliveredQuantities.entrySet()) {
                int itemId = entry.getKey();
                int deliveredQty = entry.getValue();

                if (!itemTracker.containsKey(itemId)) {
                    throw new ValidationException("Item ID " + itemId + " does not belong to Order ID " + orderId + ".");
                }
                if (deliveredQty <= 0) {
                    throw new ValidationException("Delivered quantity for Item ID " + itemId + " must be greater than 0.");
                }

                int[] counts = itemTracker.get(itemId);
                int orderedQty = counts[0];
                int alreadyReceived = counts[1];
                int newReceived = alreadyReceived + deliveredQty;

                if (newReceived > orderedQty) {
                    int remaining = orderedQty - alreadyReceived;
                    throw new ValidationException("Excess delivery rejected for Item ID " + itemId +
                            "! Ordered: " + orderedQty + ", Already Received: " + alreadyReceived +
                            ", Remaining Due: " + remaining + ", Attempted: " + deliveredQty);
                }

                counts[1] = newReceived;

                try (PreparedStatement updateItemStmt = conn.prepareStatement(updateItemSql)) {
                    updateItemStmt.setInt(1, newReceived);
                    updateItemStmt.setInt(2, itemId);
                    updateItemStmt.executeUpdate();
                }

                try (PreparedStatement insertDelStmt = conn.prepareStatement(insertDeliverySql)) {
                    insertDelStmt.setInt(1, itemId);
                    insertDelStmt.setInt(2, deliveredQty);
                    insertDelStmt.setString(3, deliveryDate.toString());
                    insertDelStmt.executeUpdate();
                }
            }

            boolean anyReceived = false;
            boolean allCompleted = true;
            for (int[] counts : itemTracker.values()) {
                if (counts[1] > 0) {
                    anyReceived = true;
                }
                if (counts[1] < counts[0]) {
                    allCompleted = false;
                }
            }

            OrderStatus newStatus;
            if (allCompleted) {
                newStatus = OrderStatus.COMPLETED;
            } else if (anyReceived) {
                newStatus = OrderStatus.PARTIALLY_RECEIVED;
            } else {
                newStatus = OrderStatus.APPROVED;
            }

            try (PreparedStatement statusStmt = conn.prepareStatement(updateOrderStatusSql)) {
                statusStmt.setString(1, newStatus.name());
                statusStmt.setInt(2, orderId);
                statusStmt.executeUpdate();
            }

            conn.commit();
            return newStatus;
        } catch (SQLException | ValidationException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    e.addSuppressed(ex);
                }
            }
            throw e;
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
                conn.close();
            }
        }
    }

    public List<String[]> getDeliveryHistory() throws SQLException {
        List<String[]> rows = new ArrayList<>();
        String sql = """
                SELECT d.delivery_id, po.order_id, po.supplier_id, oi.product_name, d.quantity, d.delivery_date
                FROM deliveries d
                JOIN order_items oi ON d.item_id = oi.item_id
                JOIN purchase_orders po ON oi.order_id = po.order_id
                ORDER BY d.delivery_id DESC
                """;
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                rows.add(new String[]{
                        String.valueOf(rs.getInt("delivery_id")),
                        String.valueOf(rs.getInt("order_id")),
                        rs.getString("supplier_id"),
                        rs.getString("product_name"),
                        String.valueOf(rs.getInt("quantity")),
                        rs.getString("delivery_date")
                });
            }
        }
        return rows;
    }

    private List<OrderItem> getItemsForOrder(Connection conn, int orderId) throws SQLException {
        List<OrderItem> items = new ArrayList<>();
        String sql = "SELECT item_id, product_name, quantity, unit_price, received_quantity FROM order_items WHERE order_id = ? ORDER BY item_id";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, orderId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    items.add(new OrderItem(
                            rs.getInt("item_id"),
                            rs.getString("product_name"),
                            rs.getInt("quantity"),
                            rs.getDouble("unit_price"),
                            rs.getInt("received_quantity")
                    ));
                }
            }
        }
        return items;
    }
}
