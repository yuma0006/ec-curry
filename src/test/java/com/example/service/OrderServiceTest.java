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
import com.example.domain.User;
import com.example.repository.OrderItemRepository;
import com.example.repository.OrderRepository;
import com.example.repository.OrderToppingRepository;

import jakarta.servlet.http.HttpSession;

/**
 * {@link OrderService} の単体テストクラス。
 *
 * <p>
 * Mockito を使用して依存するリポジトリ・セッション・メール送信機能をモック化し、
 * {@code OrderService} のビジネスロジックを単体で検証する。
 * </p>
 *
 * <p>
 * テスト対象メソッド一覧:
 * </p>
 * <ul>
 * <li>{@link OrderService#orderLoad(int)}</li>
 * <li>{@link OrderService#findByOrder(int)}</li>
 * <li>{@link OrderService#paymentMethodJudge(Order)}</li>
 * <li>{@link OrderService#getUserId()}</li>
 * <li>{@link OrderService#order(Order)}</li>
 * <li>{@link OrderService#sendMail(String)}</li>
 * </ul>
 *
 * @author toyodadaiki
 * 
 * @see OrderService
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

  /** 注文情報を操作するリポジトリのモック。 */
  @Mock
  private OrderRepository orderRepository;

  /** 注文明細を操作するリポジトリのモック。 */
  @Mock
  private OrderItemRepository orderItemRepository;

  /** 注文トッピングを操作するリポジトリのモック。 */
  @Mock
  private OrderToppingRepository orderToppingRepository;

  /** HTTPセッションのモック。ユーザー情報やカート情報の取得に使用する。 */
  @Mock
  private HttpSession session;

  /** メール送信機能のモック。 */
  @Mock
  private MailSender sender;

  /**
   * テスト対象の {@link OrderService}。
   * モックが自動的に注入される。
   */
  @InjectMocks
  private OrderService orderService;

  /**
   * {@link OrderService#orderLoad(int)} のテストグループ。
   *
   * <p>
   * 指定されたユーザーIDに紐づく注文一覧を取得する処理を検証する。
   * </p>
   */
  @Nested
  @DisplayName("orderLoad() のテスト")
  class OrderLoad {

    /**
     * リポジトリの {@code orderLoad} が呼び出され、その結果がそのまま返されることを確認する。
     */
    @Test
    @DisplayName("正常系: orderRepositoryのorderLoadを呼び出し結果を返す")
    void delegateToRepository() {
      List<Order> expected = List.of(createSampleOrder(1));
      when(orderRepository.orderLoad(1)).thenReturn(expected);

      List<Order> result = orderService.orderLoad(1);

      assertEquals(expected, result);
      verify(orderRepository, times(1)).orderLoad(1);
    }

    /**
     * リポジトリが空リストを返した場合、空リストがそのまま返されることを確認する。
     */
    @Test
    @DisplayName("正常系: 空リストが返る場合もそのまま返す")
    void returnEmptyList_whenRepositoryReturnsEmpty() {
      when(orderRepository.orderLoad(999)).thenReturn(List.of());

      List<Order> result = orderService.orderLoad(999);

      assertNotNull(result);
      assertTrue(result.isEmpty());
    }
  }

  /**
   * {@link OrderService#findByOrder(int)} のテストグループ。
   *
   * <p>
   * テーブルIDに紐づく注文一覧を取得する処理を検証する。
   * </p>
   */
  @Nested
  @DisplayName("findByOrder() のテスト")
  class FindByOrder {

    /**
     * リポジトリの {@code findByOrdertable} が呼び出され、その結果がそのまま返されることを確認する。
     */
    @Test
    @DisplayName("正常系: orderRepositoryのfindByOrdertableを呼び出し結果を返す")
    void delegateToRepository() {
      List<Order> expected = List.of(createSampleOrder(1), createSampleOrder(2));
      when(orderRepository.findByOrdertable(10)).thenReturn(expected);

      List<Order> result = orderService.findByOrder(10);

      assertEquals(expected, result);
      verify(orderRepository, times(1)).findByOrdertable(10);
    }

    /**
     * リポジトリが {@code null} を返した場合、{@code null} がそのまま返されることを確認する。
     */
    @Test
    @DisplayName("正常系: 空リストが返る場合もそのまま返す")
    void returnEmptyList_whenRepositoryReturnsEmpty() {
      when(orderRepository.findByOrdertable(999)).thenReturn(List.of());

      List<Order> result = orderService.findByOrder(999);

      assertNotNull(result);
      assertTrue(result.isEmpty());
    }
  }

  /**
   * {@link OrderService#paymentMethodJudge(Order)} のテストグループ。
   *
   * <p>
   * 支払い方法に応じたステータス値を返す処理を検証する。
   * </p>
   */
  @Nested
  @DisplayName("paymentMethodJudge() のテスト")
  class PaymentMethodJudge {

    /**
     * 支払い方法が {@code 1}（クレジットカード等）の場合、ステータス {@code 1} が返されることを確認する。
     */
    @Test
    @DisplayName("支払い方法が1のとき、statusが1を返す")
    void returnStatus1_whenPaymentMethodIs1() {
      Order order = createSampleOrder(1);
      order.setPaymentMethod(1);

      Integer result = orderService.paymentMethodJudge(order);

      assertEquals(1, result);
    }

    /**
     * 支払い方法が {@code 2}（代金引換等）の場合、ステータス {@code 2} が返されることを確認する。
     */
    @Test
    @DisplayName("支払い方法が2のとき、statusが2を返す")
    void returnStatus2_whenPaymentMethodIs2() {
      Order order = createSampleOrder(1);
      order.setPaymentMethod(2);

      Integer result = orderService.paymentMethodJudge(order);

      assertEquals(2, result);
    }

    /**
     * 支払い方法が {@code 1} 以外の未定義値の場合、デフォルトとしてステータス {@code 2} が返されることを確認する。
     */
    @Test
    @DisplayName("支払い方法が1以外の場合、statusが2を返す")
    void returnStatus2_whenPaymentMethodIsOther() {
      Order order = createSampleOrder(1);
      order.setPaymentMethod(99);

      Integer result = orderService.paymentMethodJudge(order);

      assertEquals(2, result);
    }
  }

  /**
   * {@link OrderService#getUserId()} のテストグループ。
   *
   * <p>
   * セッションに格納されたユーザー情報からIDを取得する処理を検証する。
   * </p>
   */
  @Nested
  @DisplayName("getUserId() のテスト")
  class GetUserId {

    /**
     * セッションに格納された {@link User} のIDが正しく返されることを確認する。
     */
    @Test
    @DisplayName("正常系: セッションのuserからidを返す")
    void returnUserId_fromSession() {
      User user = new User();
      user.setId(42);
      when(session.getAttribute("user")).thenReturn(user);

      Integer result = orderService.getUserId();

      assertEquals(42, result);
    }

    /**
     * 異なるユーザーIDを持つ {@link User} でも正しいIDが返されることを確認する。
     */
    @Test
    @DisplayName("正常系: 異なるuserIdでも正しく返す")
    void returnCorrectUserId_forDifferentUser() {
      User user = new User();
      user.setId(99);
      when(session.getAttribute("user")).thenReturn(user);

      Integer result = orderService.getUserId();

      assertEquals(99, result);
    }
  }

  /**
   * {@link OrderService#order(Order)} のテストグループ。
   *
   * <p>
   * 注文確定処理全体（ステータス設定・注文登録・明細登録・トッピング登録）を検証する。
   * </p>
   */
  @Nested
  @DisplayName("order() のテスト")
  class OrderMethod {

    /**
     * {@code status} と {@code userId} が正しくセットされ、
     * {@link OrderRepository#insert(Order)} が呼び出されることを確認する。
     */
    @Test
    @DisplayName("正常系: statusとuserIdがセットされorderRepositoryのinsertが呼ばれる")
    void setStatusAndUserIdAndCallInsert() {
      Order order = createSampleOrder(null);
      order.setPaymentMethod(1);

      User user = new User();
      user.setId(10);
      when(session.getAttribute("user")).thenReturn(user);
      when(orderRepository.insert(order)).thenReturn(100);

      List<CartItem> cartItemList = new ArrayList<>();
      when(session.getAttribute("cartItemList")).thenReturn(cartItemList);

      orderService.order(order);

      assertEquals(1, order.getStatus());
      assertEquals(10, order.getUserId());
      verify(orderRepository, times(1)).insert(order);
    }

    /**
     * トッピングなしの {@link CartItem} が存在する場合、
     * {@link OrderItemRepository#order(OrderItem)} が呼び出され、
     * {@link OrderToppingRepository#insert(OrderTopping)} は呼び出されないことを確認する。
     */
    @Test
    @DisplayName("正常系: トッピングなしのCartItemでorderItemRepositoryが呼ばれる")
    void callOrderItemRepository_whenCartItemHasNoTopping() {
      Order order = createSampleOrder(null);
      order.setPaymentMethod(2);

      User user = new User();
      user.setId(5);
      when(session.getAttribute("user")).thenReturn(user);
      when(orderRepository.insert(order)).thenReturn(200);

      CartItem cartItem = new CartItem();
      cartItem.setToppingList(new ArrayList<>());
      List<CartItem> cartItemList = List.of(cartItem);
      when(session.getAttribute("cartItemList")).thenReturn(cartItemList);
      when(orderItemRepository.order(any(OrderItem.class))).thenReturn(300);

      orderService.order(order);

      verify(orderItemRepository, times(1)).order(any(OrderItem.class));
      verify(orderToppingRepository, never()).insert(any(OrderTopping.class));
    }

    /**
     * トッピングありの {@link CartItem} が存在する場合、
     * トッピングの件数分だけ {@link OrderToppingRepository#insert(OrderTopping)}
     * が呼び出されることを確認する。
     */
    @Test
    @DisplayName("正常系: トッピングありのCartItemでorderToppingRepositoryが呼ばれる")
    void callOrderToppingRepository_whenCartItemHasTopping() {
      Order order = createSampleOrder(null);
      order.setPaymentMethod(1);

      User user = new User();
      user.setId(5);
      when(session.getAttribute("user")).thenReturn(user);
      when(orderRepository.insert(order)).thenReturn(200);

      Topping topping1 = new Topping();
      topping1.setId(1);
      Topping topping2 = new Topping();
      topping2.setId(2);

      CartItem cartItem = new CartItem();
      cartItem.setToppingList(List.of(topping1, topping2));
      when(session.getAttribute("cartItemList")).thenReturn(List.of(cartItem));
      when(orderItemRepository.order(any(OrderItem.class))).thenReturn(300);

      orderService.order(order);

      verify(orderToppingRepository, times(2)).insert(any(OrderTopping.class));
    }

    /**
     * 複数の {@link CartItem} が存在する場合、
     * カートアイテムの件数分だけ {@link OrderItemRepository#order(OrderItem)} が呼び出されることを確認する。
     */
    @Test
    @DisplayName("正常系: CartItemが複数の場合、件数分orderItemRepositoryが呼ばれる")
    void callOrderItemRepository_forEachCartItem() {
      Order order = createSampleOrder(null);
      order.setPaymentMethod(1);

      User user = new User();
      user.setId(5);
      when(session.getAttribute("user")).thenReturn(user);
      when(orderRepository.insert(order)).thenReturn(200);

      CartItem cartItem1 = new CartItem();
      cartItem1.setToppingList(new ArrayList<>());
      CartItem cartItem2 = new CartItem();
      cartItem2.setToppingList(new ArrayList<>());
      when(session.getAttribute("cartItemList")).thenReturn(List.of(cartItem1, cartItem2));
      when(orderItemRepository.order(any(OrderItem.class))).thenReturn(300);

      orderService.order(order);

      verify(orderItemRepository, times(2)).order(any(OrderItem.class));
    }
  }

  /**
   * {@link OrderService#sendMail(String)} のテストグループ。
   *
   * <p>
   * 注文完了メールの送信処理（宛先・送信元・件名・本文）を検証する。
   * </p>
   */
  @Nested
  @DisplayName("sendMail() のテスト")
  class SendMail {

    /**
     * {@link MailSender#send(SimpleMailMessage)} が1回だけ呼び出されることを確認する。
     */
    @Test
    @DisplayName("正常系: MailSenderのsendが1回呼ばれる")
    void callSenderSendOnce() {
      orderService.sendMail("test@example.com");

      verify(sender, times(1)).send(any(SimpleMailMessage.class));
    }

    /**
     * 送信先メールアドレスが引数で渡されたアドレスに正しくセットされることを確認する。
     */
    @Test
    @DisplayName("正常系: 送信先メールアドレスが正しくセットされる")
    void setCorrectToAddress() {
      ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);

      orderService.sendMail("user@example.com");

      verify(sender).send(captor.capture());
      SimpleMailMessage msg = captor.getValue();
      assertArrayEquals(new String[] { "user@example.com" }, msg.getTo());
    }

    /**
     * 送信元メールアドレスが {@code curry-admin@example.com} に正しくセットされることを確認する。
     */
    @Test
    @DisplayName("正常系: 送信元アドレスが正しくセットされる")
    void setCorrectFromAddress() {
      ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);

      orderService.sendMail("user@example.com");

      verify(sender).send(captor.capture());
      assertEquals("curry-admin@example.com", captor.getValue().getFrom());
    }

    /**
     * メールの件名が {@code "注文完了！！！"} に正しくセットされることを確認する。
     */
    @Test
    @DisplayName("正常系: 件名が正しくセットされる")
    void setCorrectSubject() {
      ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);

      orderService.sendMail("user@example.com");

      verify(sender).send(captor.capture());
      assertEquals("注文完了！！！", captor.getValue().getSubject());
    }

    /**
     * メールの本文が {@code "ラクラクカリー より　注文完了"} に正しくセットされることを確認する。
     */
    @Test
    @DisplayName("正常系: 本文が正しくセットされる")
    void setCorrectText() {
      ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);

      orderService.sendMail("user@example.com");

      verify(sender).send(captor.capture());
      assertEquals("ラクラクカリー より　注文完了", captor.getValue().getText());
    }
  }

  // =========================================================
  // ヘルパー
  // =========================================================

  /**
   * テスト用のサンプル {@link Order} オブジェクトを生成するヘルパーメソッド。
   *
   * <p>
   * 各テストで共通して使用するダミーデータを持つ {@link Order} を返す。
   * {@code id} が {@code null} の場合はIDをセットしない（INSERT前の状態を想定）。
   * </p>
   *
   * @param id 注文ID。{@code null} の場合はIDをセットしない
   * @return ダミーデータが設定された {@link Order} オブジェクト
   */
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
