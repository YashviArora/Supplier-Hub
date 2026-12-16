package com.supplierhub.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:supplier_hub_complete.db";

    public static Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(DB_URL);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    public static void initializeDatabase() throws SQLException {
        String createSuppliersTable = """
                CREATE TABLE IF NOT EXISTS suppliers (
                    supplier_id TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    phone TEXT NOT NULL,
                    email TEXT NOT NULL,
                    category TEXT NOT NULL
                );
                """;

        String createPurchaseOrdersTable = """
                CREATE TABLE IF NOT EXISTS purchase_orders (
                    order_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    supplier_id TEXT NOT NULL,
                    expected_date TEXT NOT NULL,
                    status TEXT NOT NULL,
                    FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id) ON DELETE RESTRICT
                );
                """;

        String createOrderItemsTable = """
                CREATE TABLE IF NOT EXISTS order_items (
                    item_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    order_id INTEGER NOT NULL,
                    product_name TEXT NOT NULL,
                    quantity INTEGER NOT NULL,
                    unit_price REAL NOT NULL,
                    received_quantity INTEGER NOT NULL DEFAULT 0,
                    FOREIGN KEY (order_id) REFERENCES purchase_orders(order_id) ON DELETE CASCADE
                );
                """;

        String createDeliveriesTable = """
                CREATE TABLE IF NOT EXISTS deliveries (
                    delivery_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    item_id INTEGER NOT NULL,
                    quantity INTEGER NOT NULL,
                    delivery_date TEXT NOT NULL,
                    FOREIGN KEY (item_id) REFERENCES order_items(item_id) ON DELETE CASCADE
                );
                """;

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(createSuppliersTable);
            stmt.execute(createPurchaseOrdersTable);
            stmt.execute(createOrderItemsTable);
            stmt.execute(createDeliveriesTable);
        }
    }
}
