package com.example.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Date;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.example.domain.OrderItem;

/**
 * OrderItemRepositoryをテストするクラス.
 * 
 * @author watanabe
 */
@SpringBootTest
@Transactional // DBに保存されないようにつける
@ActiveProfiles("test")
public class OrderItemRepositoryTest {

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    public void setUp() {
        jdbcTemplate.execute("TRUNCATE TABLE order_toppings RESTART IDENTITY CASCADE");
        jdbcTemplate.execute("TRUNCATE TABLE order_items RESTART IDENTITY CASCADE");
        jdbcTemplate.execute("TRUNCATE TABLE orders RESTART IDENTITY CASCADE");

        // order_items の外部キー制約を満たすため、orders に親データを入れておく
        jdbcTemplate.update(
            "INSERT INTO orders ("
                + "id, user_id, status, total_price, order_date, "
                + "destination_name, destination_email, destination_zipcode, "
                + "destination_address, destination_tel, delivery_time, payment_method"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            1,
            1,
            1,
            1000,
            Date.valueOf(LocalDate.now()),
            null,
            null,
            null,
            null,
            null,
            null,
            null
        );
    }

    @Test
    @DisplayName("正常系: 注文商品を登録すると採番されたIDが返り、DBに保存される")
    void order_insertedAndGeneratedIdReturned() {
        OrderItem orderItem = new OrderItem();
        orderItem.setItemId(500);
        orderItem.setOrderId(1);
        orderItem.setQuantity(1);
        orderItem.setSize("L");

        Integer resultId = orderItemRepository.order(orderItem);

        assertNotNull(resultId);
        assertTrue(resultId > 0);

        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM order_items "
                + "WHERE id = ? AND item_id = ? AND order_id = ? AND quantity = ? AND size = ?",
            Integer.class,
            resultId,
            500,
            1,
            1,
            "L"
        );

        assertEquals(1, count);
    }
}
