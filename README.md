# Supplier Purchase Order Hub (JAVA-P021) — Complete Swing + JDBC Edition

Complete 100% implementation of **Supplier Purchase Order Hub (JAVA-P021)** built with **Java 17**, **Java Swing (`javax.swing`)**, **SQLite JDBC**, **Collections**, **Custom Exceptions**, **Stream API**, and **CSV Export**.

## Features Implemented (All 5 CHO Functional Requirements + Attractive GUI)
1. **Dashboard Overview:** Live KPI summary cards (Total Suppliers, Total Orders, Active/Pending Orders, Delayed Orders, Total Purchase Value) + Quick Overview.
2. **Supplier Management (Full CRUD):** Register, View (`JTable` with live search), Update, and Delete suppliers with strict input validation.
3. **Purchase Order Builder & Lifecycle (`DRAFT` -> `APPROVED`):** Create multi-product purchase orders for registered suppliers, view line items, and approve `DRAFT` orders.
4. **Delivery Recording (`PARTIALLY_RECEIVED` -> `COMPLETED`):** Record actual deliveries per line item with JDBC transactions (`commit`/`rollback`), excess-quantity rejection, and automatic status recalculation.
5. **Stream API Analytical Reports + CSV Export:**
   - Report 1: Supplier-wise Purchase Totals
   - Report 2: Pending Deliveries & Outstanding Value
   - Report 3: Delayed Orders
   - One-click Export Report to `.csv` file.

## How to Run in VS Code
1. Extract `SupplierPurchaseOrderHub-Complete.zip` and open the `SupplierPurchaseOrderHub-Complete` folder in VS Code.
2. Wait for the Java extension to configure Maven & SQLite JDBC.
3. Open `src/main/java/com/supplierhub/Main.java` and click **Run** above `public static void main`.
