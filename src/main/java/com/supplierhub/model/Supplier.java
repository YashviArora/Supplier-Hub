package com.supplierhub.model;

public class Supplier {
    private final String supplierId;
    private final String name;
    private final String phone;
    private final String email;
    private final String category;

    public Supplier(String supplierId, String name, String phone, String email, String category) {
        this.supplierId = supplierId;
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.category = category;
    }

    public String getSupplierId() {
        return supplierId;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getCategory() {
        return category;
    }

    @Override
    public String toString() {
        return supplierId + " - " + name + " (" + category + ")";
    }
}
