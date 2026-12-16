package com.supplierhub.service;

import com.supplierhub.dao.SupplierDAO;
import com.supplierhub.exception.ValidationException;
import com.supplierhub.model.Supplier;

import java.sql.SQLException;
import java.util.List;

public class SupplierService {
    private final SupplierDAO supplierDAO;

    public SupplierService(SupplierDAO supplierDAO) {
        this.supplierDAO = supplierDAO;
    }

    public void addSupplier(Supplier supplier) throws ValidationException, SQLException {
        validateSupplierFields(supplier);
        String cleanId = supplier.getSupplierId().trim();
        if (supplierDAO.findById(cleanId).isPresent()) {
            throw new ValidationException("Supplier ID '" + cleanId + "' already exists!");
        }
        supplierDAO.addSupplier(cleanSupplier(supplier));
    }

    public void updateSupplier(Supplier supplier) throws ValidationException, SQLException {
        validateSupplierFields(supplier);
        String cleanId = supplier.getSupplierId().trim();
        if (supplierDAO.findById(cleanId).isEmpty()) {
            throw new ValidationException("Supplier ID '" + cleanId + "' not found. Select a valid supplier to update.");
        }
        supplierDAO.updateSupplier(cleanSupplier(supplier));
    }

    public void deleteSupplier(String supplierId) throws ValidationException, SQLException {
        if (isBlank(supplierId)) {
            throw new ValidationException("Please select a supplier to delete.");
        }
        String cleanId = supplierId.trim();
        if (supplierDAO.findById(cleanId).isEmpty()) {
            throw new ValidationException("Supplier ID '" + cleanId + "' does not exist.");
        }
        try {
            supplierDAO.deleteSupplier(cleanId);
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().toLowerCase().contains("foreign key")) {
                throw new ValidationException("Cannot delete Supplier '" + cleanId + "' because purchase orders exist for this supplier.");
            }
            throw e;
        }
    }

    public List<Supplier> getAllSuppliers() throws SQLException {
        return supplierDAO.getAllSuppliers();
    }

    public boolean supplierExists(String supplierId) throws SQLException {
        if (isBlank(supplierId)) {
            return false;
        }
        return supplierDAO.findById(supplierId.trim()).isPresent();
    }

    private void validateSupplierFields(Supplier supplier) throws ValidationException {
        if (supplier == null) {
            throw new ValidationException("Supplier details cannot be null.");
        }
        if (isBlank(supplier.getSupplierId()) ||
            isBlank(supplier.getName()) ||
            isBlank(supplier.getPhone()) ||
            isBlank(supplier.getEmail()) ||
            isBlank(supplier.getCategory())) {
            throw new ValidationException("All fields (Supplier ID, Name, Phone, Email, Category) are mandatory.");
        }
        if (!supplier.getEmail().contains("@") || !supplier.getEmail().contains(".")) {
            throw new ValidationException("Please enter a valid Email address (e.g., vendor@company.com).");
        }
        if (!supplier.getPhone().trim().matches("\\d{10}")) {
            throw new ValidationException("Phone number must be exactly 10 digits.");
        }
    }

    private Supplier cleanSupplier(Supplier s) {
        return new Supplier(
                s.getSupplierId().trim(),
                s.getName().trim(),
                s.getPhone().trim(),
                s.getEmail().trim(),
                s.getCategory().trim()
        );
    }

    private boolean isBlank(String val) {
        return val == null || val.trim().isEmpty();
    }
}
