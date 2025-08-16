package com.pahanabilling.service.impl;

import com.pahanabilling.model.Bill;
import com.pahanabilling.model.Customer;
import com.pahanabilling.service.BillingService;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class BillingServiceImpl implements BillingService {

    @Override
    public BigDecimal calculate(int units) {
        // Tariffs CSV: minInclusive,maxInclusive,ratePerUnit
        List<String[]> slabs = CsvIO.read(StoragePaths.TARIFFS, false);
        if (slabs.isEmpty()) {
            slabs = Arrays.asList(
                new String[]{"0","100","15"},
                new String[]{"101","200","20"},
                new String[]{"201","999999","25"}
            );
        }
        int remaining = Math.max(units, 0);
        BigDecimal total = BigDecimal.ZERO;

        for (String[] s : slabs) {
            if (s.length < 3) continue;
            int min = Integer.parseInt(s[0]);
            int max = Integer.parseInt(s[1]);
            BigDecimal rate = new BigDecimal(s[2]);

            if (units < min) continue;
            int band = Math.min(remaining, max - Math.max(min, 0) + 1);
            if (band <= 0) continue;

            total = total.add(rate.multiply(new BigDecimal(band)));
            remaining -= band;
            if (remaining <= 0) break;
        }
        return total;
    }

    @Override
    public String generateBillId(String accountNo) {
        String ts = java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now());
        String acc = (accountNo == null) ? "ACC" : accountNo.replaceAll("[^A-Za-z0-9]", "");
        return acc + "-" + ts;
    }

    @Override
    public synchronized void saveBill(Bill bill) {
        List<Bill> all = loadAllInternal();
        all.add(bill);
        saveAllInternal(all);
    }

    @Override
    public void exportBillText(Bill bill, Customer customer) {
        try {
            Files.createDirectories(StoragePaths.BILLS_DIR);
            Path out = StoragePaths.BILLS_DIR.resolve(bill.getBillId() + ".txt");
            String content = ""
                + "Pahana Edu - Billing Statement\n"
                + "------------------------------------\n"
                + "Bill ID   : " + bill.getBillId() + "\n"
                + "Account No: " + bill.getCustomerAccountNo() + "\n"
                + "Name      : " + (customer != null ? customer.getFullName() : "") + "\n"
                + "Address   : " + (customer != null ? customer.getStreetAddress() : "") + "\n"
                + "Phone     : " + (customer != null ? customer.getPhoneNumber() : "") + "\n"
                + "Units     : " + bill.getUnits() + "\n"
                + "------------------------------------\n"
                + "Total Due : " + bill.getTotalAmount().toPlainString() + "\n"
                + "Created   : " + bill.getCreatedAt() + "\n"
                + "------------------------------------\n";
            Files.write(out, content.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new RuntimeException("Failed to export bill text: " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized List<Bill> listAll() {
        return loadAllInternal();
    }

    // ------- Internal CSV (bills.csv) -------
    private List<Bill> loadAllInternal() {
        List<Bill> out = new ArrayList<>();
        for (String[] r : CsvIO.read(StoragePaths.BILLS_CSV, true)) {
            if (r.length < 5) continue;
            try {
                Bill b = new Bill(
                    r[0],               // billId
                    r[1],               // customerAccountNo
                    Integer.parseInt(r[2]),
                    new BigDecimal(r[3].isEmpty() ? "0" : r[3]),
                    java.time.LocalDateTime.parse(r[4])
                );
                out.add(b);
            } catch (Exception ignored) {}
        }
        return out;
    }

    private void saveAllInternal(List<Bill> bills) {
        List<String[]> rows = bills.stream().map(b -> new String[] {
                b.getBillId(),
                b.getCustomerAccountNo(),
                String.valueOf(b.getUnits()),
                b.getTotalAmount().toPlainString(),
                b.getCreatedAt().toString()
        }).collect(Collectors.toList());
        CsvIO.write(StoragePaths.BILLS_CSV, "billId,accountNo,units,total,createdAt", rows);
    }
}
