package com.creatixx.invoice.entity;

import java.time.LocalDate;
import java.util.List;

public record InvoiceData(
    String invoiceNumber,
    LocalDate date,
    String vendor,
    double totalAmount,
    List<Product> products
) {
    public record Product(
        String description,
        int quantity,
        double unitPrice
    ) {}
}