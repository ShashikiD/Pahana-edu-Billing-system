package com.pahanabilling.service.impl;

import com.pahanabilling.model.Item;
import com.pahanabilling.service.ItemService;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

public class ItemServiceImpl implements ItemService {
    private final Path file = StoragePaths.ITEMS;

    private synchronized List<Item> loadAll() {
        List<Item> out = new ArrayList<>();
        for (String[] r : CsvIO.read(file, true)) {
            if (r.length < 4) continue;
            try {
                Item it = new Item(
                        Integer.parseInt(r[0]),
                        r[1],
                        new BigDecimal(r[2].isEmpty() ? "0" : r[2]),
                        Integer.parseInt(r[3])
                );
                out.add(it);
            } catch (Exception ignored) {}
        }
        return out;
    }

    private synchronized void saveAll(List<Item> items) {
        List<String[]> rows = items.stream().map(i -> new String[] {
                String.valueOf(i.getId()),
                i.getLabel(),
                i.getUnitPrice().toPlainString(),
                String.valueOf(i.getStockQty())
        }).collect(Collectors.toList());
        CsvIO.write(file, "id,label,unitPrice,stockQty", rows);
    }

    @Override
    public synchronized void create(Item item) {
        List<Item> all = loadAll();
        int nextId = all.stream().map(Item::getId).max(Comparator.naturalOrder()).orElse(0) + 1;
        item.setId(nextId);
        all.add(item);
        saveAll(all);
    }

    @Override
    public synchronized void update(Item item) {
        List<Item> all = loadAll();
        boolean changed = false;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId() == item.getId()) {
                all.set(i, item); changed = true; break;
            }
        }
        if (!changed) throw new NoSuchElementException("Item not found");
        saveAll(all);
    }

    @Override
    public synchronized void delete(int id) {
        List<Item> all = loadAll();
        List<Item> keep = all.stream().filter(i -> i.getId() != id).collect(Collectors.toList());
        if (keep.size() == all.size()) throw new NoSuchElementException("Item not found");
        saveAll(keep);
    }

    @Override
    public synchronized Optional<Item> findById(int id) {
        return loadAll().stream().filter(i -> i.getId() == id).findFirst();
    }

    @Override
    public synchronized List<Item> listAll() { return loadAll(); }

    @Override
    public synchronized List<Item> searchByName(String query) {
        String q = query == null ? "" : query.toLowerCase();
        return loadAll().stream()
                .filter(i -> i.getLabel() != null && i.getLabel().toLowerCase().contains(q))
                .collect(Collectors.toList());
    }

    @Override
    public synchronized int count() { return loadAll().size(); }
}
