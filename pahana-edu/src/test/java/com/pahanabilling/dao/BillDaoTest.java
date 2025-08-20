package com.pahanabilling.dao;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.pahanabilling.dao.impl.BillDaoImpl;
import com.pahanabilling.model.Bill;

public class BillDaoTest {

    private final BillDaoImpl dao = new BillDaoImpl();

    private static String billId() { return "B" + UUID.randomUUID().toString().substring(0, 10); }
    private static String acc() { return "C" + UUID.randomUUID().toString().substring(0, 8); }

    @Test
    @DisplayName("Bill: save → listAll (sanity, mapping)")
    void saveAndList() {
        String accountNo = acc();

        int before = dao.listAll().size();

        Bill b1 = new Bill(
            billId(),                  // bill_id
            accountNo,                 // account_no
            25,                        // units
            new BigDecimal("375.00"),  // total
            LocalDateTime.now()        // created_at
        );
        dao.save(b1);

        Bill b2 = new Bill(
            billId(),
            accountNo,
            10,
            new BigDecimal("150.00"),
            LocalDateTime.now()
        );
        dao.save(b2);

        List<Bill> all = dao.listAll();
        assertTrue(all.size() >= before + 2, "listAll should include newly saved bills");

        // Basic field mapping check: at least one saved bill for the account exists
        boolean anyForAccount = all.stream()
                .anyMatch(x -> accountNo.equals(x.getCustomerAccountNo()));
        assertTrue(anyForAccount, "at least one bill should map account_no correctly");
    }
}

