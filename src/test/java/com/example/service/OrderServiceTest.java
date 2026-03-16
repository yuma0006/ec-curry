package com.example.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.sql.Date;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;

import com.example.domain.CartItem;
import com.example.domain.Order;
import com.example.domain.OrderItem;
import com.example.domain.OrderTopping;
import com.example.domain.Topping;
import com.example.repository.OrderItemRepository;
import com.example.repository.OrderRepository;
import com.example.repository.OrderToppingRepository;

/**
 * {@link OrderService} の単体テストクラス。
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

  @Mock
  private OrderRepository orderRepository;

  @Mock
  private OrderItemRepository orderItemRepository;

  @Mock
  private OrderToppingRepository orderToppingRepository;

  // 【削除】sessionは不要になったため削除

  @Mock
  private MailSender sender;

  @InjectMocks
  private OrderService orderService;

  // --- orderLoad() のテスト (変更なし) ---
  @Nested
  @DisplayName("orderLoad() のテスト")
  class OrderLoad {
    @Test
    @DisplayName("正常系: orderRepositoryのorderLoadを呼び出し結果を返す")
    void delegateToRepository() {
      List<Order> expected = List.of(createSampleOrder(1));
      when(orderRepository.orderLoad(1)).thenReturn(expected);
      List<Order> result = orderService.orderLoad(1);
      assertEquals(expected, result);
      verify(orderRepository, times(1)).orderLoad(1);
    }

    @Test
    @DisplayName("正常系: 空リストが返る場合もそのまま返す")
    void returnEmptyList_whenRepositoryReturnsEmpty() {
      when(orderRepository.orderLoad(999)).thenReturn(List.of());
      List<Order> result = orderService.orderLoad(999);
      assertNotNull(result);
      assertTrue(result.isEmpty());
    }
  }

  // --- findByOrder() のテスト (変更なし) ---
  @Nested
  @DisplayName("findByOrder() のテスト")
  class FindByOrder {
    @Test
    @DisplayName("正常系: orderRepositoryのfindByOrdertableを呼び出し結果を返す")
    void delegateToRepository() {
      List<Order> expected = List.of(createSampleOrder(1), createSampleOrder(2));
      when(orderRepository.findByOrdertable(10)).thenReturn(expected);
      List<Order> result = orderService.findByOrder(10);
      assertEquals(expected, result);
      verify(orderRepository, times(1)).findByOrdertable(10);
    }

    @Test
    @DisplayName("正常系: 空リストが返る場合もそのまま返す")
    void returnEmptyList_whenRepositoryReturnsEmpty() {
      when(orderRepository.findByOrdertable(999)).thenReturn(List.of());
      List<Order> result = orderService.findByOrder(999);
      assertNotNull(result);
      assertTrue(result.isEmpty());
    }
  }

  // --- paymentMethodJudge() のテスト (変更なし) ---
  @Nested
  @DisplayName("paymentMethodJudge() のテスト")
  class PaymentMethodJudge {
    @Test
    @DisplayName("支払い方法が1のとき、statusが1を返す")
    void returnStatus1_whenPaymentMethodIs1() {
      Order order = createSampleOrder(1);
      order.setPaymentMethod(1);
      Integer result = orderService.paymentMethodJudge(order);
      assertEquals(1, result);
    }

    @Test
    @DisplayName("支払い方法が2のとき、statusが2を返す")
    void returnStatus2_whenPaymentMethodIs2() {
      Order order = createSampleOrder(1);
      order.setPaymentMethod(2);
      Integer result = orderService.paymentMethodJudge(order);
      assertEquals(2, result);
    }

    @Test
    @DisplayName("支払い方法が1以外の場合、statusが2を返す")
    void returnStatus2_whenPaymentMethodIsOther() {
      Order order = createSampleOrder(1);
      order.setPaymentMethod(99);
      Integer result = orderService.paymentMethodJudge(order);
      assertEquals(2, result);
    }
  }

  // 【削除】Serviceから getUserId() メソッドが消えたため、
  // この箇所にあった class GetUserId のテストグループは削除しました。

  /**
   * {@link OrderService#order(Order, Integer, List)} のテストグループ。
   */
  @Nested
  @DisplayName("order() のテスト")
  class OrderMethod {

    @Test
    @DisplayName("正常系: statusとuserIdがセットされorderRepositoryのinsertが呼ばれる")
    void setStatusAndUserIdAndCallInsert() {
      Order order = createSampleOrder(null);
      order.setPaymentMethod(1);

      // 【修正】sessionの代わりに直接変数を用意
      Integer userId = 10;
      List<CartItem> cartItemList = new ArrayList<>();

      when(orderRepository.insert(order)).thenReturn(100);

      // 【修正】引数を3つ渡す形に変更
      orderService.order(order, userId, cartItemList);

      assertEquals(1, order.getStatus());
      assertEquals(10, order.getUserId());
      verify(orderRepository, times(1)).insert(order);
    }

    @Test
    @DisplayName("正常系: トッピングなしのCartItemでorderItemRepositoryが呼ばれる")
    void callOrderItemRepository_whenCartItemHasNoTopping() {
      Order order = createSampleOrder(null);
      order.setPaymentMethod(2);

      // 【修正】直接変数を用意
      Integer userId = 5;
      CartItem cartItem = new CartItem();
      cartItem.setToppingList(new ArrayList<>());
      List<CartItem> cartItemList = List.of(cartItem);

      when(orderRepository.insert(order)).thenReturn(200);
      when(orderItemRepository.order(any(OrderItem.class))).thenReturn(300);

      // 【修正】引数を3つ渡す形に変更
      orderService.order(order, userId, cartItemList);

      verify(orderItemRepository, times(1)).order(any(OrderItem.class));
      verify(orderToppingRepository, never()).insert(any(OrderTopping.class));
    }

    @Test
    @DisplayName("正常系: トッピングありのCartItemでorderToppingRepositoryが呼ばれる")
    void callOrderToppingRepository_whenCartItemHasTopping() {
      Order order = createSampleOrder(null);
      order.setPaymentMethod(1);

      // 【修正】直接変数を用意
      Integer userId = 5;
      Topping topping1 = new Topping();
      topping1.setId(1);
      Topping topping2 = new Topping();
      topping2.setId(2);

      CartItem cartItem = new CartItem();
      cartItem.setToppingList(List.of(topping1, topping2));
      List<CartItem> cartItemList = List.of(cartItem);

      when(orderRepository.insert(order)).thenReturn(200);
      when(orderItemRepository.order(any(OrderItem.class))).thenReturn(300);

      // 【修正】引数を3つ渡す形に変更
      orderService.order(order, userId, cartItemList);

      verify(orderToppingRepository, times(2)).insert(any(OrderTopping.class));
    }

    @Test
    @DisplayName("正常系: CartItemが複数の場合、件数分orderItemRepositoryが呼ばれる")
    void callOrderItemRepository_forEachCartItem() {
      Order order = createSampleOrder(null);
      order.setPaymentMethod(1);

      // 【修正】直接変数を用意
      Integer userId = 5;
      CartItem cartItem1 = new CartItem();
      cartItem1.setToppingList(new ArrayList<>());
      CartItem cartItem2 = new CartItem();
      cartItem2.setToppingList(new ArrayList<>());
      List<CartItem> cartItemList = List.of(cartItem1, cartItem2);

      when(orderRepository.insert(order)).thenReturn(200);
      when(orderItemRepository.order(any(OrderItem.class))).thenReturn(300);

      // 【修正】引数を3つ渡す形に変更
      orderService.order(order, userId, cartItemList);

      verify(orderItemRepository, times(2)).order(any(OrderItem.class));
    }
  }

  // --- sendMail() のテスト (変更なし) ---
  @Nested
  @DisplayName("sendMail() のテスト")
  class SendMail {
    @Test
    @DisplayName("正常系: MailSenderのsendが1回呼ばれる")
    void callSenderSendOnce() {
      orderService.sendMail("test@example.com");
      verify(sender, times(1)).send(any(SimpleMailMessage.class));
    }

    @Test
    @DisplayName("正常系: 送信先メールアドレスが正しくセットされる")
    void setCorrectToAddress() {
      ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
      orderService.sendMail("user@example.com");
      verify(sender).send(captor.capture());
      SimpleMailMessage msg = captor.getValue();
      assertArrayEquals(new String[] { "user@example.com" }, msg.getTo());
    }

    @Test
    @DisplayName("正常系: 送信元アドレスが正しくセットされる")
    void setCorrectFromAddress() {
      ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
      orderService.sendMail("user@example.com");
      verify(sender).send(captor.capture());
      assertEquals("curry-admin@example.com", captor.getValue().getFrom());
    }

    @Test
    @DisplayName("正常系: 件名が正しくセットされる")
    void setCorrectSubject() {
      ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
      orderService.sendMail("user@example.com");
      verify(sender).send(captor.capture());
      assertEquals("注文完了！！！", captor.getValue().getSubject());
    }

    @Test
    @DisplayName("正常系: 本文が正しくセットされる")
    void setCorrectText() {
      ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
      orderService.sendMail("user@example.com");
      verify(sender).send(captor.capture());
      assertEquals("ラクラクカリー より　注文完了", captor.getValue().getText());
    }
  }

  // --- ヘルパーメソッド (変更なし) ---
  private Order createSampleOrder(Integer id) {
    Order order = new Order();
    if (id != null) {
      order.setId(id);
    }
    order.setUserId(10);
    order.setStatus(0);
    order.setTotalPrice(1500);
    order.setOrderDate(new Date(System.currentTimeMillis()));
    order.setDestinationName("テスト太郎");
    order.setDestinationEmail("test@example.com");
    order.setDestinationZipcode("123-4567");
    order.setDestinationAddress("東京都渋谷区1-2-3");
    order.setDestinationTel("090-0000-0000");
    order.setDeliveryTime(new Timestamp(System.currentTimeMillis()));
    order.setPaymentMethod(1);
    return order;
  }
}
