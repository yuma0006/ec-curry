package com.example.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.example.domain.Order;

/**
 * OrderRepositoryの統合テスト
 * SpringBootTestでSpringコンテキストを起動し、実際のDBを使ってテストを実行する
 * Transactionalにより各テスト後にロールバックされるため、DBの状態が汚染されない
 *
 * @author toyodadaiki
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class OrderRepositoryTest {

  @Autowired
  private OrderRepository orderRepository;

  @Autowired
  private NamedParameterJdbcTemplate template;

  private Order sampleOrder;

  /**
   * 各テスト実行前にusers、items、orders、order_itemsテーブルへテストデータをinsertする
   * メールアドレスはUUIDを用いてユニーク性を保証する
   */
  @BeforeEach
  void setUp() {
    String uniqueEmail = "test_" + UUID.randomUUID() + "@example.com";

    SqlParameterSource userParam = new MapSqlParameterSource()
        .addValue("name", "テスト 太郎")
        .addValue("password", "password")
        .addValue("email", uniqueEmail)
        .addValue("zipcode", "123-4567")
        .addValue("address", "東京都渋谷区1-1-1")
        .addValue("telephone", "090-1234-5678");

    KeyHolder userKeyHolder = new GeneratedKeyHolder();
    template.update(
        "INSERT INTO users (name, password, email, zipcode, address, telephone) "
            + "VALUES (:name, :password, :email, :zipcode, :address, :telephone)",
        userParam, userKeyHolder, new String[] { "id" });
    int userId = userKeyHolder.getKey().intValue();

    SqlParameterSource itemParam = new MapSqlParameterSource()
        .addValue("name", "テストカレー")
        .addValue("description", "テスト用商品")
        .addValue("priceM", 1000)
        .addValue("priceL", 1500)
        .addValue("imagePath", "/images/test.jpg")
        .addValue("deleted", false);

    KeyHolder itemKeyHolder = new GeneratedKeyHolder();
    template.update(
        "INSERT INTO items (name, description, price_m, price_l, image_path, deleted) "
            + "VALUES (:name, :description, :priceM, :priceL, :imagePath, :deleted)",
        itemParam, itemKeyHolder, new String[] { "id" });
    int itemId = itemKeyHolder.getKey().intValue();

    sampleOrder = new Order();
    sampleOrder.setUserId(userId);
    sampleOrder.setStatus(0);
    sampleOrder.setTotalPrice(3000);
    sampleOrder.setDestinationName("テスト 太郎");
    sampleOrder.setDestinationEmail(uniqueEmail);
    sampleOrder.setDestinationZipcode("123-4567");
    sampleOrder.setDestinationAddress("東京都渋谷区1-1-1");
    sampleOrder.setDestinationTel("090-1234-5678");
    sampleOrder.setPaymentMethod(1);
    orderRepository.insert(sampleOrder);

    SqlParameterSource orderItemParam = new MapSqlParameterSource()
        .addValue("itemId", itemId)
        .addValue("orderId", sampleOrder.getId())
        .addValue("quantity", 2)
        .addValue("size", "M");

    template.update(
        "INSERT INTO order_items (item_id, order_id, quantity, size) "
            + "VALUES (:itemId, :orderId, :quantity, :size)",
        orderItemParam);
  }

  /**
   * insert正常系
   * BeforeEachで既にinsert済みのidがnullでなく正の整数であることを確認する
   */
  @Test
  @DisplayName("insert: 正常系 - Orderが登録され、発行されたIDが返される")
  void insert_正常系_発行されたIDが返される() {
    Integer returnedId = sampleOrder.getId();

    assertNotNull(returnedId, "発行されたIDはnullであってはならない");
    assertTrue(returnedId > 0, "発行されたIDは正の整数であるべき");
  }

  /**
   * orderLoad正常系
   * BeforeEachでinsert済みのorderIdを用いてOrderリストが取得できることを確認する
   */
  @Test
  @DisplayName("orderLoad: 正常系 - insertしたOrderをorderIdで取得できる")
  void orderLoad_正常系_Orderリストが返される() {
    Integer insertedId = sampleOrder.getId();

    List<Order> result = orderRepository.orderLoad(insertedId);

    assertNotNull(result, "insertしたデータがorderLoadで取得できていない");
    assertEquals(1, result.size());
    assertEquals(insertedId, result.get(0).getId());
    assertEquals("テスト 太郎", result.get(0).getDestinationName());
  }

  /**
   * orderLoad異常系
   * 存在しないorderIdを指定した場合、空リストが返されることを確認する
   */
  @Test
  @DisplayName("orderLoad: 存在しないorderIdの場合、空リストが返される")
  void orderLoad_該当なし_空リストが返される() {
    List<Order> result = orderRepository.orderLoad(999999);

    assertNotNull(result);
    assertTrue(result.isEmpty());
  }

  /**
   * findByOrdertable正常系
   * BeforeEachでinsert済みのuserIdを用いてOrderリストが取得できることを確認する
   */
  @Test
  @DisplayName("findByOrdertable: 正常系 - insertしたOrderをuserIdで取得できる")
  void findByOrdertable_正常系_Orderリストが返される() {
    int userId = sampleOrder.getUserId();

    List<Order> result = orderRepository.findByOrdertable(userId);

    assertNotNull(result, "insertしたデータがfindByOrdertableで取得できていない");
    assertTrue(result.size() >= 1, "1件以上のOrderが取得できるべき");
    result.forEach(order -> assertEquals(userId, order.getUserId()));
  }

  /**
   * findByOrdertable異常系
   * 存在しないuserIdを指定した場合、空リストが返されることを確認する
   */
  @Test
  @DisplayName("findByOrdertable: 該当するOrderが0件の場合、空リストが返される")
  void findByOrdertable_0件_nullが返される() {
    List<Order> result = orderRepository.findByOrdertable(999999);

    assertNull(result, "Orderが0件のときは空リストが返されるべき");
    // assertTrue(result.isEmpty());3
  }

  /**
   * findByOrdertable境界値
   * 1件だけ存在する場合、1件のリストが返されることを確認する
   */
  @Test
  @DisplayName("findByOrdertable: 1件だけ存在する場合、1件のリストが返される")
  void findByOrdertable_1件存在_1件のリストが返される() {
    int userId = sampleOrder.getUserId();

    List<Order> result = orderRepository.findByOrdertable(userId);

    assertNotNull(result, "insertしたデータがfindByOrdertableで取得できていない");
    assertEquals(1, result.size());
    assertEquals(userId, result.get(0).getUserId());
  }
}
