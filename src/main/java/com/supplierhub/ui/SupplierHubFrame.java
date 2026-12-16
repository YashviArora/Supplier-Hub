package com.supplierhub.ui;

import com.supplierhub.exception.ValidationException;
import com.supplierhub.model.OrderItem;
import com.supplierhub.model.OrderStatus;
import com.supplierhub.model.PurchaseOrder;
import com.supplierhub.model.Supplier;
import com.supplierhub.service.PurchaseOrderService;
import com.supplierhub.service.ReportService;
import com.supplierhub.service.SupplierService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.io.File;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class SupplierHubFrame extends JFrame {
    // Attractive Brand Palette
    private static final Color PRIMARY_RED = new Color(185, 28, 36);
    private static final Color DARK_SLATE = new Color(30, 41, 59);
    private static final Color ACCENT_BLUE = new Color(37, 99, 235);
    private static final Color SUCCESS_GREEN = new Color(22, 130, 65);
    private static final Color WARNING_AMBER = new Color(217, 119, 6);
    private static final Color BG_LIGHT = new Color(248, 250, 252);
    private static final Color CARD_WHITE = Color.WHITE;
    private static final Color BORDER_GRAY = new Color(220, 226, 234);

    private final SupplierService supplierService;
    private final PurchaseOrderService orderService;
    private final ReportService reportService;

    // Dashboard KPI Labels
    private JLabel lblKpiSuppliers;
    private JLabel lblKpiOrders;
    private JLabel lblKpiPending;
    private JLabel lblKpiDelayed;
    private JLabel lblKpiSpend;
    private DefaultTableModel dashRecentOrdersModel;

    // Tab 2: Suppliers Components
    private JTextField txtSupplierId, txtSupName, txtSupPhone, txtSupEmail, txtSupSearch;
    private JComboBox<String> cmbSupCategory;
    private DefaultTableModel supplierTableModel;
    private JTable supplierTable;

    // Tab 3: Create Purchase Order Components
    private JComboBox<String> cmbOrderSupplier;
    private JTextField txtExpectedDate;
    private JTextField txtItemProduct, txtItemQty, txtItemPrice;
    private DefaultTableModel draftItemsModel;
    private final List<OrderItem> currentDraftItems = new ArrayList<>();
    private JLabel lblDraftOrderTotal;

    // Tab 4: Orders & Deliveries Components
    private DefaultTableModel ordersTableModel;
    private JTable ordersTable;
    private DefaultTableModel orderItemsTableModel;
    private JTable orderItemsTable;
    private JTextField txtDeliveryDate;
    private DefaultTableModel deliveryHistoryModel;

    // Tab 5: Reports Components
    private DefaultTableModel repSupplierTotalsModel;
    private DefaultTableModel repPendingModel;
    private DefaultTableModel repDelayedModel;

    private JLabel lblStatusBar;

    public SupplierHubFrame(SupplierService supplierService,
                            PurchaseOrderService orderService,
                            ReportService reportService) {
        this.supplierService = supplierService;
        this.orderService = orderService;
        this.reportService = reportService;

        initFrame();
        refreshAllData();
    }

    private void initFrame() {
        setTitle("Supplier Purchase Order Hub (JAVA-P021) — Desktop Management Suite");
        setSize(1180, 740);
        setMinimumSize(new Dimension(1050, 660));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG_LIGHT);

        // Top Header Banner
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(PRIMARY_RED);
        headerPanel.setBorder(new EmptyBorder(14, 22, 14, 22));

        JPanel titleStack = new JPanel(new GridLayout(2, 1, 0, 3));
        titleStack.setOpaque(false);

        JLabel lblAppTitle = new JLabel("SUPPLIER PURCHASE ORDER HUB  (JAVA-P021)");
        lblAppTitle.setFont(new Font("SansSerif", Font.BOLD, 20));
        lblAppTitle.setForeground(Color.WHITE);

        JLabel lblSub = new JLabel("Java Swing & SQLite JDBC Desktop System  |  Yashvi Arora (2510990871) — B.E. CSE");
        lblSub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblSub.setForeground(new Color(255, 225, 225));

        titleStack.add(lblAppTitle);
        titleStack.add(lblSub);

        JButton btnGlobalRefresh = createStyledButton("Refresh All", DARK_SLATE);
        btnGlobalRefresh.addActionListener(e -> {
            refreshAllData();
            setStatus("All tables, KPIs, and reports refreshed from SQLite.");
        });

        headerPanel.add(titleStack, BorderLayout.WEST);
        headerPanel.add(btnGlobalRefresh, BorderLayout.EAST);
        add(headerPanel, BorderLayout.NORTH);

        // Main Tabbed Navigation
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("SansSerif", Font.BOLD, 13));
        tabs.setBackground(BG_LIGHT);
        tabs.setBorder(new EmptyBorder(8, 12, 8, 12));

        tabs.addTab("  1. Dashboard  ", buildDashboardTab());
        tabs.addTab("  2. Suppliers (CRUD)  ", buildSuppliersTab());
        tabs.addTab("  3. Create Purchase Order  ", buildCreateOrderTab());
        tabs.addTab("  4. Orders & Deliveries  ", buildOrdersAndDeliveriesTab());
        tabs.addTab("  5. Analytical Reports  ", buildReportsTab());

        tabs.addChangeListener(e -> refreshAllData());
        add(tabs, BorderLayout.CENTER);

        // Bottom Status Bar
        JPanel statusPanel = new JPanel(new BorderLayout());
        statusPanel.setBackground(DARK_SLATE);
        statusPanel.setBorder(new EmptyBorder(6, 18, 6, 18));
        lblStatusBar = new JLabel("Connected to SQLite Database (supplier_hub_complete.db) | Ready.");
        lblStatusBar.setForeground(Color.WHITE);
        lblStatusBar.setFont(new Font("SansSerif", Font.PLAIN, 12));
        statusPanel.add(lblStatusBar, BorderLayout.WEST);
        add(statusPanel, BorderLayout.SOUTH);
    }

    // =========================================================================
    // TAB 1: DASHBOARD OVERVIEW
    // =========================================================================
    private JPanel buildDashboardTab() {
        JPanel panel = new JPanel(new BorderLayout(14, 14));
        panel.setBackground(BG_LIGHT);
        panel.setBorder(new EmptyBorder(14, 14, 14, 14));

        // Top KPI Cards Grid
        JPanel kpiGrid = new JPanel(new GridLayout(1, 5, 12, 0));
        kpiGrid.setOpaque(false);

        lblKpiSuppliers = new JLabel("0");
        lblKpiOrders = new JLabel("0");
        lblKpiPending = new JLabel("0");
        lblKpiDelayed = new JLabel("0");
        lblKpiSpend = new JLabel("Rs. 0");

        kpiGrid.add(createKpiCard("Total Suppliers", lblKpiSuppliers, ACCENT_BLUE));
        kpiGrid.add(createKpiCard("Total Orders", lblKpiOrders, DARK_SLATE));
        kpiGrid.add(createKpiCard("Pending Orders", lblKpiPending, WARNING_AMBER));
        kpiGrid.add(createKpiCard("Delayed Orders", lblKpiDelayed, PRIMARY_RED));
        kpiGrid.add(createKpiCard("Total Order Value", lblKpiSpend, SUCCESS_GREEN));

        panel.add(kpiGrid, BorderLayout.NORTH);

        // Center Split: Recent Orders Snapshot + Workflow Guide
        JPanel centerSplit = new JPanel(new BorderLayout(14, 14));
        centerSplit.setOpaque(false);

        String[] cols = {"Order ID", "Supplier ID", "Expected Date", "Status", "Total (Rs.)", "Pending Qty", "Delayed?"};
        dashRecentOrdersModel = createReadOnlyModel(cols);
        JTable recentTable = new JTable(dashRecentOrdersModel);
        styleTable(recentTable);

        JPanel recentCard = wrapInCard("Recent Purchase Orders Overview", new JScrollPane(recentTable));
        centerSplit.add(recentCard, BorderLayout.CENTER);

        JTextArea guideArea = new JTextArea(
                "QUICK WORKFLOW GUIDE (JAVA-P021):\n" +
                "  Step 1 -> Go to '2. Suppliers (CRUD)' to register, update, or search suppliers.\n" +
                "  Step 2 -> Go to '3. Create Purchase Order' to add multiple product lines (saved as DRAFT).\n" +
                "  Step 3 -> Go to '4. Orders & Deliveries' to Approve DRAFT orders & record partial/full deliveries.\n" +
                "  Step 4 -> Go to '5. Analytical Reports' to view Stream API reports or export CSV."
        );
        guideArea.setEditable(false);
        guideArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        guideArea.setBackground(new Color(255, 248, 248));
        guideArea.setBorder(new EmptyBorder(10, 14, 10, 14));

        JPanel guideCard = wrapInCard("System Lifecycle & CHO Feature Summary", guideArea);
        centerSplit.add(guideCard, BorderLayout.SOUTH);

        panel.add(centerSplit, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createKpiCard(String title, JLabel valueLabel, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(4, 6));
        card.setBackground(CARD_WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(4, 1, 1, 1, accentColor),
                new EmptyBorder(12, 14, 12, 14)
        ));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblTitle.setForeground(new Color(100, 116, 139));

        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 22));
        valueLabel.setForeground(accentColor);

        card.add(lblTitle, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    // =========================================================================
    // TAB 2: SUPPLIERS MANAGEMENT (FULL CRUD + LIVE SEARCH)
    // =========================================================================
    private JPanel buildSuppliersTab() {
        JPanel panel = new JPanel(new BorderLayout(14, 14));
        panel.setBackground(BG_LIGHT);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Left Form Card
        JPanel formFields = new JPanel(new GridBagLayout());
        formFields.setBackground(CARD_WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 6, 7, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        txtSupplierId = new JTextField();
        txtSupName = new JTextField();
        txtSupPhone = new JTextField();
        txtSupEmail = new JTextField();
        cmbSupCategory = new JComboBox<>(new String[]{
                "Electronics", "Raw Materials", "Packaging", "Hardware", "Office Supplies", "Logistics"
        });
        cmbSupCategory.setEditable(true);

        addRow(formFields, gbc, 0, "Supplier ID:", txtSupplierId);
        addRow(formFields, gbc, 1, "Supplier Name:", txtSupName);
        addRow(formFields, gbc, 2, "Phone (10 digits):", txtSupPhone);
        addRow(formFields, gbc, 3, "Email Address:", txtSupEmail);
        addRow(formFields, gbc, 4, "Category:", cmbSupCategory);

        JPanel btnGrid = new JPanel(new GridLayout(2, 2, 8, 8));
        btnGrid.setBackground(CARD_WHITE);
        btnGrid.setBorder(new EmptyBorder(12, 4, 4, 4));

        JButton btnAdd = createStyledButton("Add Supplier", SUCCESS_GREEN);
        JButton btnUpdate = createStyledButton("Update", ACCENT_BLUE);
        JButton btnDelete = createStyledButton("Delete", PRIMARY_RED);
        JButton btnClear = createStyledButton("Clear", new Color(100, 116, 139));

        btnAdd.addActionListener(e -> handleAddSupplier());
        btnUpdate.addActionListener(e -> handleUpdateSupplier());
        btnDelete.addActionListener(e -> handleDeleteSupplier());
        btnClear.addActionListener(e -> clearSupplierForm());

        btnGrid.add(btnAdd);
        btnGrid.add(btnUpdate);
        btnGrid.add(btnDelete);
        btnGrid.add(btnClear);

        JPanel leftWrapper = new JPanel(new BorderLayout());
        leftWrapper.setBackground(CARD_WHITE);
        leftWrapper.add(formFields, BorderLayout.NORTH);
        leftWrapper.add(btnGrid, BorderLayout.SOUTH);

        JPanel leftCard = wrapInCard("Supplier Registration & Edit Form", leftWrapper);
        leftCard.setPreferredSize(new Dimension(350, 0));
        panel.add(leftCard, BorderLayout.WEST);

        // Right Table + Search Card
        JPanel rightInner = new JPanel(new BorderLayout(8, 8));
        rightInner.setBackground(CARD_WHITE);

        JPanel searchBar = new JPanel(new BorderLayout(8, 0));
        searchBar.setBackground(CARD_WHITE);
        searchBar.add(new JLabel("Search by ID / Name / Category: "), BorderLayout.WEST);
        txtSupSearch = new JTextField();
        txtSupSearch.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyReleased(java.awt.event.KeyEvent e) {
                loadSuppliersTable(txtSupSearch.getText().trim().toLowerCase());
            }
        });
        searchBar.add(txtSupSearch, BorderLayout.CENTER);
        rightInner.add(searchBar, BorderLayout.NORTH);

        supplierTableModel = createReadOnlyModel(new String[]{"Supplier ID", "Name", "Phone", "Email", "Category"});
        supplierTable = new JTable(supplierTableModel);
        styleTable(supplierTable);

        supplierTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && supplierTable.getSelectedRow() != -1) {
                int r = supplierTable.getSelectedRow();
                txtSupplierId.setText(supplierTableModel.getValueAt(r, 0).toString());
                txtSupplierId.setEditable(false);
                txtSupName.setText(supplierTableModel.getValueAt(r, 1).toString());
                txtSupPhone.setText(supplierTableModel.getValueAt(r, 2).toString());
                txtSupEmail.setText(supplierTableModel.getValueAt(r, 3).toString());
                cmbSupCategory.setSelectedItem(supplierTableModel.getValueAt(r, 4).toString());
            }
        });

        rightInner.add(new JScrollPane(supplierTable), BorderLayout.CENTER);
        panel.add(wrapInCard("Registered Suppliers Directory (Click row to Edit/Delete)", rightInner), BorderLayout.CENTER);
        return panel;
    }

    // =========================================================================
    // TAB 3: CREATE PURCHASE ORDER (MULTI-ITEM BUILDER)
    // =========================================================================
    private JPanel buildCreateOrderTab() {
        JPanel panel = new JPanel(new BorderLayout(14, 14));
        panel.setBackground(BG_LIGHT);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Top Order Header Controls
        JPanel headerControls = new JPanel(new GridBagLayout());
        headerControls.setBackground(CARD_WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        cmbOrderSupplier = new JComboBox<>();
        txtExpectedDate = new JTextField(LocalDate.now().plusDays(7).toString());

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.15;
        headerControls.add(boldLabel("Select Supplier:"), gbc);
        gbc.gridx = 1; gbc.gridy = 0; gbc.weightx = 0.35;
        headerControls.add(cmbOrderSupplier, gbc);

        gbc.gridx = 2; gbc.gridy = 0; gbc.weightx = 0.2;
        headerControls.add(boldLabel("Expected Date (YYYY-MM-DD):"), gbc);
        gbc.gridx = 3; gbc.gridy = 0; gbc.weightx = 0.3;
        headerControls.add(txtExpectedDate, gbc);

        // Line Item Entry Row
        txtItemProduct = new JTextField();
        txtItemQty = new JTextField();
        txtItemPrice = new JTextField();
        JButton btnAddItemLine = createStyledButton("+ Add Product Line", ACCENT_BLUE);
        btnAddItemLine.addActionListener(e -> handleAddDraftLine());

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.15;
        headerControls.add(boldLabel("Product Name:"), gbc);
        gbc.gridx = 1; gbc.gridy = 1; gbc.weightx = 0.35;
        headerControls.add(txtItemProduct, gbc);

        JPanel qtyPriceBox = new JPanel(new GridLayout(1, 4, 6, 0));
        qtyPriceBox.setBackground(CARD_WHITE);
        qtyPriceBox.add(boldLabel("Qty:"));
        qtyPriceBox.add(txtItemQty);
        qtyPriceBox.add(boldLabel("Unit Price:"));
        qtyPriceBox.add(txtItemPrice);

        gbc.gridx = 2; gbc.gridy = 1; gbc.weightx = 0.3;
        headerControls.add(qtyPriceBox, gbc);
        gbc.gridx = 3; gbc.gridy = 1; gbc.weightx = 0.2;
        headerControls.add(btnAddItemLine, gbc);

        panel.add(wrapInCard("Step 1: Choose Supplier & Add Product Lines", headerControls), BorderLayout.NORTH);

        // Center Draft Items Table
        draftItemsModel = createReadOnlyModel(new String[]{"#", "Product Name", "Ordered Qty", "Unit Price (Rs.)", "Line Total (Rs.)"});
        JTable draftTable = new JTable(draftItemsModel);
        styleTable(draftTable);
        panel.add(wrapInCard("Step 2: Order Line Items Preview", new JScrollPane(draftTable)), BorderLayout.CENTER);

        // Bottom Submit Bar
        JPanel bottomBar = new JPanel(new BorderLayout(12, 0));
        bottomBar.setBackground(CARD_WHITE);
        bottomBar.setBorder(new EmptyBorder(10, 14, 10, 14));

        lblDraftOrderTotal = new JLabel("Total Order Amount: Rs. 0.00");
        lblDraftOrderTotal.setFont(new Font("SansSerif", Font.BOLD, 16));
        lblDraftOrderTotal.setForeground(DARK_SLATE);

        JPanel actionBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionBtns.setBackground(CARD_WHITE);
        JButton btnClearDraft = createStyledButton("Clear Items", new Color(100, 116, 139));
        JButton btnSubmitOrder = createStyledButton("Save Purchase Order (DRAFT)", SUCCESS_GREEN);

        btnClearDraft.addActionListener(e -> clearDraftOrderBuilder());
        btnSubmitOrder.addActionListener(e -> handleCreatePurchaseOrder());

        actionBtns.add(btnClearDraft);
        actionBtns.add(btnSubmitOrder);

        bottomBar.add(lblDraftOrderTotal, BorderLayout.WEST);
        bottomBar.add(actionBtns, BorderLayout.EAST);
        panel.add(bottomBar, BorderLayout.SOUTH);

        return panel;
    }

    // =========================================================================
    // TAB 4: ORDERS LIFECYCLE & ACTUAL DELIVERY RECORDING
    // =========================================================================
    private JPanel buildOrdersAndDeliveriesTab() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(BG_LIGHT);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Top: All Purchase Orders Table + Approve / Delete Draft Buttons
        ordersTableModel = createReadOnlyModel(new String[]{
                "Order ID", "Supplier ID", "Expected Date", "Status", "Total (Rs.)", "Pending Qty", "Outstanding (Rs.)"
        });
        ordersTable = new JTable(ordersTableModel);
        styleTable(ordersTable);

        ordersTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && ordersTable.getSelectedRow() != -1) {
                int orderId = Integer.parseInt(ordersTableModel.getValueAt(ordersTable.getSelectedRow(), 0).toString());
                loadItemsForSelectedOrder(orderId);
            }
        });

        JPanel orderActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        orderActions.setBackground(CARD_WHITE);
        JButton btnApprove = createStyledButton("Approve Selected DRAFT Order", SUCCESS_GREEN);
        JButton btnDeleteDraft = createStyledButton("Delete Selected DRAFT", PRIMARY_RED);

        btnApprove.addActionListener(e -> handleApproveSelectedOrder());
        btnDeleteDraft.addActionListener(e -> handleDeleteDraftOrder());
        orderActions.add(btnApprove);
        orderActions.add(btnDeleteDraft);

        JPanel topOrdersInner = new JPanel(new BorderLayout(6, 6));
        topOrdersInner.setBackground(CARD_WHITE);
        topOrdersInner.add(new JScrollPane(ordersTable), BorderLayout.CENTER);
        topOrdersInner.add(orderActions, BorderLayout.SOUTH);

        JPanel topOrdersCard = wrapInCard("Purchase Orders (Select an Order to Approve or Record Delivery)", topOrdersInner);
        topOrdersCard.setPreferredSize(new Dimension(0, 260));
        panel.add(topOrdersCard, BorderLayout.NORTH);

        // Bottom Split: Left = Order Items + Delivery Input | Right = Delivery Log
        JSplitPane bottomSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        bottomSplit.setResizeWeight(0.58);
        bottomSplit.setBorder(null);

        // Editable column 5 ("Deliver Now Qty")
        orderItemsTableModel = new DefaultTableModel(
                new String[]{"Item ID", "Product", "Ordered", "Received", "Pending", "Deliver Now Qty"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 5;
            }
        };
        orderItemsTable = new JTable(orderItemsTableModel);
        styleTable(orderItemsTable);

        JPanel deliverySubmitBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        deliverySubmitBar.setBackground(CARD_WHITE);
        deliverySubmitBar.add(boldLabel("Delivery Date (YYYY-MM-DD):"));
        txtDeliveryDate = new JTextField(LocalDate.now().toString(), 10);
        deliverySubmitBar.add(txtDeliveryDate);

        JButton btnRecordDelivery = createStyledButton("Record Delivery", ACCENT_BLUE);
        btnRecordDelivery.addActionListener(e -> handleRecordDelivery());
        deliverySubmitBar.add(btnRecordDelivery);

        JPanel leftItemsInner = new JPanel(new BorderLayout(6, 6));
        leftItemsInner.setBackground(CARD_WHITE);
        leftItemsInner.add(new JScrollPane(orderItemsTable), BorderLayout.CENTER);
        leftItemsInner.add(deliverySubmitBar, BorderLayout.SOUTH);

        bottomSplit.setLeftComponent(wrapInCard("Order Items (Enter 'Deliver Now Qty' in last column)", leftItemsInner));

        deliveryHistoryModel = createReadOnlyModel(new String[]{"Del ID", "Order ID", "Supplier", "Product", "Qty", "Date"});
        JTable delHistoryTable = new JTable(deliveryHistoryModel);
        styleTable(delHistoryTable);
        bottomSplit.setRightComponent(wrapInCard("Recorded Deliveries Log", new JScrollPane(delHistoryTable)));

        panel.add(bottomSplit, BorderLayout.CENTER);
        return panel;
    }

    // =========================================================================
    // TAB 5: STREAM API ANALYTICAL REPORTS + CSV EXPORT
    // =========================================================================
    private JPanel buildReportsTab() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(BG_LIGHT);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(CARD_WHITE);
        topBar.setBorder(new EmptyBorder(10, 14, 10, 14));

        JLabel lblRepInfo = new JLabel("Generated dynamically using Java Stream API (groupingBy, summingDouble, filter)");
        lblRepInfo.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblRepInfo.setForeground(DARK_SLATE);

        JButton btnExportCsv = createStyledButton("Export All Orders Report (.CSV)", PRIMARY_RED);
        btnExportCsv.addActionListener(e -> handleExportCsv());

        topBar.add(lblRepInfo, BorderLayout.WEST);
        topBar.add(btnExportCsv, BorderLayout.EAST);
        panel.add(topBar, BorderLayout.NORTH);

        JPanel reportsGrid = new JPanel(new GridLayout(1, 3, 12, 0));
        reportsGrid.setOpaque(false);

        repSupplierTotalsModel = createReadOnlyModel(new String[]{"Supplier ID", "Total Purchase (Rs.)"});
        JTable t1 = new JTable(repSupplierTotalsModel);
        styleTable(t1);
        reportsGrid.add(wrapInCard("Report 1: Supplier-wise Totals", new JScrollPane(t1)));

        repPendingModel = createReadOnlyModel(new String[]{"Order ID", "Supplier", "Pending Qty", "Outstanding (Rs.)", "Status"});
        JTable t2 = new JTable(repPendingModel);
        styleTable(t2);
        reportsGrid.add(wrapInCard("Report 2: Pending Deliveries", new JScrollPane(t2)));

        repDelayedModel = createReadOnlyModel(new String[]{"Order ID", "Supplier", "Expected Date", "Pending Qty", "Status"});
        JTable t3 = new JTable(repDelayedModel);
        styleTable(t3);
        reportsGrid.add(wrapInCard("Report 3: Delayed Orders", new JScrollPane(t3)));

        panel.add(reportsGrid, BorderLayout.CENTER);
        return panel;
    }

    // =========================================================================
    // EVENT HANDLERS & DATA SYNC
    // =========================================================================
    private void refreshAllData() {
        loadSuppliersTable("");
        loadSupplierDropdown();
        loadOrdersAndDashboard();
        loadReports();
    }

    private void handleAddSupplier() {
        try {
            Supplier s = new Supplier(
                    txtSupplierId.getText(),
                    txtSupName.getText(),
                    txtSupPhone.getText(),
                    txtSupEmail.getText(),
                    cmbSupCategory.getSelectedItem() != null ? cmbSupCategory.getSelectedItem().toString() : ""
            );
            supplierService.addSupplier(s);
            clearSupplierForm();
            refreshAllData();
            setStatus("Supplier '" + s.getSupplierId().trim() + "' registered.");
            JOptionPane.showMessageDialog(this, "Supplier added successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (ValidationException ex) {
            showWarn(ex.getMessage());
        } catch (SQLException ex) {
            showErr("Database Error: " + ex.getMessage());
        }
    }

    private void handleUpdateSupplier() {
        try {
            Supplier s = new Supplier(
                    txtSupplierId.getText(),
                    txtSupName.getText(),
                    txtSupPhone.getText(),
                    txtSupEmail.getText(),
                    cmbSupCategory.getSelectedItem() != null ? cmbSupCategory.getSelectedItem().toString() : ""
            );
            supplierService.updateSupplier(s);
            clearSupplierForm();
            refreshAllData();
            setStatus("Supplier '" + s.getSupplierId().trim() + "' updated.");
            JOptionPane.showMessageDialog(this, "Supplier updated successfully!", "Updated", JOptionPane.INFORMATION_MESSAGE);
        } catch (ValidationException ex) {
            showWarn(ex.getMessage());
        } catch (SQLException ex) {
            showErr("Database Error: " + ex.getMessage());
        }
    }

    private void handleDeleteSupplier() {
        String id = txtSupplierId.getText().trim();
        if (id.isEmpty()) {
            showWarn("Select a supplier row from the table first.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Delete Supplier ID: " + id + "?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                supplierService.deleteSupplier(id);
                clearSupplierForm();
                refreshAllData();
                setStatus("Deleted supplier '" + id + "'.");
            } catch (ValidationException ex) {
                showWarn(ex.getMessage());
            } catch (SQLException ex) {
                showErr("Database Error: " + ex.getMessage());
            }
        }
    }

    private void clearSupplierForm() {
        txtSupplierId.setText("");
        txtSupplierId.setEditable(true);
        txtSupName.setText("");
        txtSupPhone.setText("");
        txtSupEmail.setText("");
        cmbSupCategory.setSelectedIndex(0);
        supplierTable.clearSelection();
    }

    private void handleAddDraftLine() {
        try {
            String prod = txtItemProduct.getText().trim();
            if (prod.isEmpty()) {
                showWarn("Enter a product name.");
                return;
            }
            int qty = Integer.parseInt(txtItemQty.getText().trim());
            double price = Double.parseDouble(txtItemPrice.getText().trim());
            if (qty <= 0 || price <= 0) {
                showWarn("Quantity and Unit Price must be greater than 0.");
                return;
            }
            currentDraftItems.add(new OrderItem(prod, qty, price));
            txtItemProduct.setText("");
            txtItemQty.setText("");
            txtItemPrice.setText("");
            refreshDraftItemsPreview();
        } catch (NumberFormatException ex) {
            showWarn("Enter valid numbers for Quantity and Unit Price.");
        }
    }

    private void refreshDraftItemsPreview() {
        draftItemsModel.setRowCount(0);
        double total = 0;
        for (int i = 0; i < currentDraftItems.size(); i++) {
            OrderItem item = currentDraftItems.get(i);
            total += item.getTotalPrice();
            draftItemsModel.addRow(new Object[]{
                    i + 1,
                    item.getProductName(),
                    item.getQuantity(),
                    String.format("%.2f", item.getUnitPrice()),
                    String.format("%.2f", item.getTotalPrice())
            });
        }
        lblDraftOrderTotal.setText(String.format("Total Order Amount: Rs. %,.2f", total));
    }

    private void clearDraftOrderBuilder() {
        currentDraftItems.clear();
        refreshDraftItemsPreview();
    }

    private void handleCreatePurchaseOrder() {
        try {
            if (cmbOrderSupplier.getSelectedItem() == null) {
                showWarn("Register a supplier first before creating a purchase order.");
                return;
            }
            String selected = cmbOrderSupplier.getSelectedItem().toString();
            String supplierId = selected.split(" - ")[0].trim();
            LocalDate expectedDate = LocalDate.parse(txtExpectedDate.getText().trim());

            PurchaseOrder order = new PurchaseOrder(supplierId, expectedDate, new ArrayList<>(currentDraftItems));
            int orderId = orderService.createOrder(order);

            clearDraftOrderBuilder();
            refreshAllData();
            setStatus("Created Purchase Order #" + orderId + " in DRAFT status.");
            JOptionPane.showMessageDialog(this,
                    "Purchase Order #" + orderId + " created successfully!\nStatus: DRAFT (Go to Tab 4 to Approve).",
                    "Order Created", JOptionPane.INFORMATION_MESSAGE);
        } catch (DateTimeParseException ex) {
            showWarn("Enter Expected Date in YYYY-MM-DD format.");
        } catch (ValidationException ex) {
            showWarn(ex.getMessage());
        } catch (SQLException ex) {
            showErr("Database Error: " + ex.getMessage());
        }
    }

    private void handleApproveSelectedOrder() {
        int row = ordersTable.getSelectedRow();
        if (row == -1) {
            showWarn("Select a DRAFT order from the Purchase Orders table first.");
            return;
        }
        int orderId = Integer.parseInt(ordersTableModel.getValueAt(row, 0).toString());
        try {
            orderService.approveOrder(orderId);
            refreshAllData();
            setStatus("Order #" + orderId + " approved.");
            JOptionPane.showMessageDialog(this, "Order #" + orderId + " is now APPROVED!", "Approved", JOptionPane.INFORMATION_MESSAGE);
        } catch (ValidationException ex) {
            showWarn(ex.getMessage());
        } catch (SQLException ex) {
            showErr("Database Error: " + ex.getMessage());
        }
    }

    private void handleDeleteDraftOrder() {
        int row = ordersTable.getSelectedRow();
        if (row == -1) {
            showWarn("Select a DRAFT order to delete.");
            return;
        }
        int orderId = Integer.parseInt(ordersTableModel.getValueAt(row, 0).toString());
        try {
            orderService.deleteDraftOrder(orderId);
            orderItemsTableModel.setRowCount(0);
            refreshAllData();
            setStatus("Deleted DRAFT Order #" + orderId + ".");
        } catch (ValidationException ex) {
            showWarn(ex.getMessage());
        } catch (SQLException ex) {
            showErr("Database Error: " + ex.getMessage());
        }
    }

    private void handleRecordDelivery() {
        int row = ordersTable.getSelectedRow();
        if (row == -1) {
            showWarn("Select an APPROVED or PARTIALLY_RECEIVED order first.");
            return;
        }
        if (orderItemsTable.isEditing()) {
            orderItemsTable.getCellEditor().stopCellEditing();
        }

        int orderId = Integer.parseInt(ordersTableModel.getValueAt(row, 0).toString());
        Map<Integer, Integer> deliveredMap = new HashMap<>();

        try {
            for (int i = 0; i < orderItemsTableModel.getRowCount(); i++) {
                int itemId = Integer.parseInt(orderItemsTableModel.getValueAt(i, 0).toString());
                Object valObj = orderItemsTableModel.getValueAt(i, 5);
                String valStr = (valObj == null) ? "0" : valObj.toString().trim();
                if (!valStr.isEmpty()) {
                    int qty = Integer.parseInt(valStr);
                    if (qty > 0) {
                        deliveredMap.put(itemId, qty);
                    } else if (qty < 0) {
                        showWarn("Delivery quantity cannot be negative.");
                        return;
                    }
                }
            }

            LocalDate deliveryDate = LocalDate.parse(txtDeliveryDate.getText().trim());
            OrderStatus newStatus = orderService.recordDelivery(orderId, deliveredMap, deliveryDate);

            refreshAllData();
            loadItemsForSelectedOrder(orderId);
            setStatus("Delivery recorded for Order #" + orderId + " | New Status: " + newStatus);
            JOptionPane.showMessageDialog(this,
                    "Delivery recorded successfully!\nUpdated Order Status: " + newStatus,
                    "Delivery Saved", JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException ex) {
            showWarn("Enter valid integer quantities in the 'Deliver Now Qty' column.");
        } catch (DateTimeParseException ex) {
            showWarn("Enter Actual Delivery Date in YYYY-MM-DD format.");
        } catch (ValidationException ex) {
            showWarn(ex.getMessage());
        } catch (SQLException ex) {
            showErr("Database Error: " + ex.getMessage());
        }
    }

    private void handleExportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("Supplier_Orders_Report.csv"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                File file = chooser.getSelectedFile();
                reportService.exportSummaryToCsv(file.getAbsolutePath());
                setStatus("Exported CSV report to " + file.getName());
                JOptionPane.showMessageDialog(this, "Report exported successfully to:\n" + file.getAbsolutePath(),
                        "CSV Exported", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                showErr("Failed to export CSV: " + ex.getMessage());
            }
        }
    }

    private void loadSuppliersTable(String filter) {
        try {
            supplierTableModel.setRowCount(0);
            List<Supplier> list = supplierService.getAllSuppliers();
            lblKpiSuppliers.setText(String.valueOf(list.size()));
            for (Supplier s : list) {
                if (filter.isEmpty()
                        || s.getSupplierId().toLowerCase().contains(filter)
                        || s.getName().toLowerCase().contains(filter)
                        || s.getCategory().toLowerCase().contains(filter)) {
                    supplierTableModel.addRow(new Object[]{
                            s.getSupplierId(), s.getName(), s.getPhone(), s.getEmail(), s.getCategory()
                    });
                }
            }
        } catch (SQLException ex) {
            showErr("Failed to load suppliers: " + ex.getMessage());
        }
    }

    private void loadSupplierDropdown() {
        try {
            cmbOrderSupplier.removeAllItems();
            for (Supplier s : supplierService.getAllSuppliers()) {
                cmbOrderSupplier.addItem(s.toString());
            }
        } catch (SQLException ignored) {
        }
    }

    private void loadOrdersAndDashboard() {
        try {
            List<PurchaseOrder> orders = orderService.getAllOrders();
            ordersTableModel.setRowCount(0);
            dashRecentOrdersModel.setRowCount(0);

            int pendingCount = 0;
            int delayedCount = 0;
            double totalSpend = 0;

            for (PurchaseOrder o : orders) {
                totalSpend += o.getTotalAmount();
                if (o.getPendingQuantity() > 0) pendingCount++;
                if (o.isDelayed()) delayedCount++;

                ordersTableModel.addRow(new Object[]{
                        o.getOrderId(),
                        o.getSupplierId(),
                        o.getExpectedDate(),
                        o.getStatus(),
                        String.format("%.2f", o.getTotalAmount()),
                        o.getPendingQuantity(),
                        String.format("%.2f", o.getOutstandingAmount())
                });

                dashRecentOrdersModel.addRow(new Object[]{
                        o.getOrderId(),
                        o.getSupplierId(),
                        o.getExpectedDate(),
                        o.getStatus(),
                        String.format("%.2f", o.getTotalAmount()),
                        o.getPendingQuantity(),
                        o.isDelayed() ? "YES (OVERDUE)" : "No"
                });
            }

            lblKpiOrders.setText(String.valueOf(orders.size()));
            lblKpiPending.setText(String.valueOf(pendingCount));
            lblKpiDelayed.setText(String.valueOf(delayedCount));
            lblKpiSpend.setText(String.format("Rs. %,.0f", totalSpend));

            deliveryHistoryModel.setRowCount(0);
            for (String[] row : orderService.getDeliveryHistory()) {
                deliveryHistoryModel.addRow(row);
            }
        } catch (SQLException ex) {
            showErr("Failed to load orders: " + ex.getMessage());
        }
    }

    private void loadItemsForSelectedOrder(int orderId) {
        try {
            orderItemsTableModel.setRowCount(0);
            Optional<PurchaseOrder> opt = orderService.getOrderById(orderId);
            if (opt.isPresent()) {
                for (OrderItem item : opt.get().getItems()) {
                    orderItemsTableModel.addRow(new Object[]{
                            item.getItemId(),
                            item.getProductName(),
                            item.getQuantity(),
                            item.getReceivedQuantity(),
                            item.getPendingQuantity(),
                            0
                    });
                }
            }
        } catch (SQLException ex) {
            showErr("Failed to load order items: " + ex.getMessage());
        }
    }

    private void loadReports() {
        try {
            repSupplierTotalsModel.setRowCount(0);
            Map<String, Double> totals = reportService.getSupplierPurchaseTotals();
            totals.forEach((supId, sum) ->
                    repSupplierTotalsModel.addRow(new Object[]{supId, String.format("Rs. %,.2f", sum)}));

            repPendingModel.setRowCount(0);
            for (PurchaseOrder o : reportService.getPendingDeliveryOrders()) {
                repPendingModel.addRow(new Object[]{
                        o.getOrderId(), o.getSupplierId(), o.getPendingQuantity(),
                        String.format("Rs. %.2f", o.getOutstandingAmount()), o.getStatus()
                });
            }

            repDelayedModel.setRowCount(0);
            for (PurchaseOrder o : reportService.getDelayedOrders()) {
                repDelayedModel.addRow(new Object[]{
                        o.getOrderId(), o.getSupplierId(), o.getExpectedDate(),
                        o.getPendingQuantity(), o.getStatus()
                });
            }
        } catch (SQLException ex) {
            showErr("Failed to load reports: " + ex.getMessage());
        }
    }

    // =========================================================================
    // UI STYLING HELPERS
    // =========================================================================
    private JPanel wrapInCard(String title, JComponent content) {
        JPanel card = new JPanel(new BorderLayout(6, 6));
        card.setBackground(CARD_WHITE);
        TitledBorder tb = BorderFactory.createTitledBorder(
                new LineBorder(BORDER_GRAY, 1, true),
                " " + title + " ",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("SansSerif", Font.BOLD, 13),
                DARK_SLATE
        );
        card.setBorder(BorderFactory.createCompoundBorder(tb, new EmptyBorder(8, 10, 10, 10)));
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JButton createStyledButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 14, 8, 14));
        return btn;
    }

    private void styleTable(JTable table) {
        table.setRowHeight(26);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.setSelectionBackground(new Color(219, 234, 254));
        table.setSelectionForeground(DARK_SLATE);
        table.setGridColor(BORDER_GRAY);
        table.setShowVerticalLines(false);

        JTableHeader header = table.getTableHeader();
        header.setBackground(DARK_SLATE);
        header.setForeground(Color.WHITE);
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        ((DefaultTableCellRenderer) header.getDefaultRenderer()).setHorizontalAlignment(JLabel.LEFT);
    }

    private DefaultTableModel createReadOnlyModel(String[] cols) {
        return new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent comp) {
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.35;
        panel.add(boldLabel(label), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 0.65;
        panel.add(comp, gbc);
    }

    private JLabel boldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        lbl.setForeground(DARK_SLATE);
        return lbl;
    }

    private void setStatus(String msg) {
        lblStatusBar.setText(msg);
    }

    private void showWarn(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Validation Notice", JOptionPane.WARNING_MESSAGE);
    }

    private void showErr(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
