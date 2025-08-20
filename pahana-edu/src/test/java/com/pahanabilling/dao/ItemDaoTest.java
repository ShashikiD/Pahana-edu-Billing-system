package com.pahanabilling.dao;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.pahanabilling.dao.impl.ItemDaoImpl;
import com.pahanabilling.model.Item;

public class ItemDaoTest {

    private final ItemDaoImpl dao = new ItemDaoImpl();

    private static String label(String base) {
        return base + "_" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    @DisplayName("Item: create → findById → update → listAll/searchByName → count → delete")
    void endToEnd() {
        // create
        Item i = new Item(0, label("Notebook"), new BigDecimal("250.00"), 5);
        int newId = dao.create(i);
        assertTrue(newId > 0, "create() should return generated id");

        // findById
        Item found = dao.findById(newId).orElseThrow();
        assertEquals("Notebook", found.getLabel().substring(0, "Notebook".length()));

        // update
        found.setUnitPrice(new BigDecimal("275.50"));
        found.setStockQty(9);
        assertTrue(dao.update(found), "update() should return true");
        Item after = dao.findById(newId).orElseThrow();
        assertEquals(new BigDecimal("275.50"), after.getUnitPrice());
        assertEquals(9, after.getStockQty());

        // listAll + searchByName
        List<Item> all = dao.listAll();
        assertTrue(all.stream().anyMatch(it -> it.getId() == newId));
        List<Item> search = dao.searchByName("note");
        assertTrue(search.stream().anyMatch(it -> it.getId() == newId));

        // count (should be >= 1)
        assertTrue(dao.count() >= 1);

        // delete
        assertTrue(dao.delete(newId), "delete() should return true");
        Optional<Item> gone = dao.findById(newId);
        assertTrue(gone.isEmpty(), "deleted item should not be found");
    }
}
