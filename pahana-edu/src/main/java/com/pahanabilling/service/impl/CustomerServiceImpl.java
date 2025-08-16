package com.pahanabilling.service.impl;

import com.pahanabilling.model.Customer;
import com.pahanabilling.service.CustomerService;

import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

public class CustomerServiceImpl implements CustomerService {
    private final Path file = StoragePaths.CUSTOMERS;

    private synchronized List<Customer> loadAll() {
        List<Customer> out = new ArrayList<>();
        for (String[] r : CsvIO.read(file, true)) {
            if (r.length < 6) continue;
            try {
                Customer c = new Customer(
                        Integer.parseInt(r[0]),
                        r[1], r[2], r[3], r[4],
                        Integer.parseInt(r[5])
                );
                out.add(c);
            } catch (NumberFormatException ignored) {}
        }
        return out;
    }

    private synchronized void saveAll(List<Customer> customers) {
        List<String[]> rows = customers.stream().map(c -> new String[] {
                String.valueOf(c.getCustomerId()),
                c.getAccountNumber(),
                c.getFullName(),
                c.getStreetAddress(),
                c.getPhoneNumber(),
                String.valueOf(c.getUnitsConsumed())
        }).collect(Collectors.toList());
        CsvIO.write(file, "customerId,accountNo,fullName,address,phone,units", rows);
    }

    @Override
    public synchronized void create(Customer customer) {
        List<Customer> all = loadAll();
        boolean exists = all.stream().anyMatch(c -> Objects.equals(c.getAccountNumber(), customer.getAccountNumber()));
        if (exists) throw new IllegalArgumentException("Account number already exists");
        int nextId = all.stream().map(Customer::getCustomerId).max(Comparator.naturalOrder()).orElse(0) + 1;
        customer.setCustomerId(nextId);
        all.add(customer);
        saveAll(all);
    }

    @Override
    public synchronized Optional<Customer> findByAccount(String accountNo) {
        return loadAll().stream().filter(c -> Objects.equals(c.getAccountNumber(), accountNo)).findFirst();
    }

    @Override
    public synchronized void update(Customer customer) {
        List<Customer> all = loadAll();
        boolean changed = false;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getCustomerId() == customer.getCustomerId()) {
                all.set(i, customer);
                changed = true; break;
            }
        }
        if (!changed) throw new NoSuchElementException("Customer not found");
        saveAll(all);
    }

    @Override
    public synchronized void deleteByAccount(String accountNo) {
        List<Customer> all = loadAll();
        List<Customer> keep = all.stream()
                .filter(c -> !Objects.equals(c.getAccountNumber(), accountNo))
                .collect(Collectors.toList());
        if (keep.size() == all.size()) throw new NoSuchElementException("Customer not found");
        saveAll(keep);
    }

    @Override
    public synchronized List<Customer> listAll() { return loadAll(); }

    @Override
    public synchronized List<Customer> searchByName(String query) {
        String q = query == null ? "" : query.toLowerCase();
        return loadAll().stream()
                .filter(c -> (c.getFullName() != null) && c.getFullName().toLowerCase().contains(q))
                .collect(Collectors.toList());
    }

    @Override
    public synchronized int count() { return loadAll().size(); }
}
