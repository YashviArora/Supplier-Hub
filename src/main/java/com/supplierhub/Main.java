package com.supplierhub;

import com.supplierhub.dao.PurchaseOrderDAO;
import com.supplierhub.dao.SupplierDAO;
import com.supplierhub.db.DatabaseManager;
import com.supplierhub.service.PurchaseOrderService;
import com.supplierhub.service.ReportService;
import com.supplierhub.service.SupplierService;
import com.supplierhub.ui.SupplierHubFrame;

import javax.swing.*;
import java.sql.SQLException;

public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        try {
            DatabaseManager.initializeDatabase();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null,
                    "Database initialization failed:\n" + e.getMessage(),
                    "Startup Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        SupplierDAO supplierDAO = new SupplierDAO();
        PurchaseOrderDAO orderDAO = new PurchaseOrderDAO();
        SupplierService supplierService = new SupplierService(supplierDAO);
        PurchaseOrderService orderService = new PurchaseOrderService(orderDAO, supplierService);
        ReportService reportService = new ReportService(orderService);

        SwingUtilities.invokeLater(() -> {
            SupplierHubFrame frame = new SupplierHubFrame(supplierService, orderService, reportService);
            frame.setVisible(true);
        });
    }
}
