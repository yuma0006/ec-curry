package com.example.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.test.util.ReflectionTestUtils;
import com.example.domain.CartItem;
import com.example.domain.Order;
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
 * Mockito を使用して依存リソースをモック化し、100%のカバレッジを達成する。
 * </p>
 *
 * @author toyodadaiki
 * @see OrderService
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private OrderToppingRepository orderToppingRepository;
    @Mock
    private HttpSession session;
    @Mock
    private MailSender sender;
    @Mock
    private ResourceLoader resourceLoader;
    @Mock
    private Resource resource;

    @InjectMocks
    private OrderService orderService;

    /**
     * 基本的なセットアップ。
     * @author toyodadaiki
     */
    @BeforeEach
    void setUp() throws IOException {
        ReflectionTestUtils.setField(orderService, "mailFrom", "curry-admin@example.com");
        ReflectionTestUtils.setField(orderService, "mailSubject", "注文完了！！！");

        // 正常系のリソース読み込みをデフォルト設定
        lenient().when(resourceLoader.getResource(anyString())).thenReturn(resource);
        lenient().when(resource.getInputStream()).thenReturn(new ByteArrayInputStream("test template".getBytes()));
    }

    /**
     * 注文取得系のテスト。
     * @author toyodadaiki
     */
    @Nested
    @DisplayName("取得系メソッドのテスト")
    class DataFetchTest {
        @Test
        @DisplayName("orderLoadの検証")
        void testOrderLoad() {
            when(orderRepository.orderLoad(1)).thenReturn(new ArrayList<>());
            assertNotNull(orderService.orderLoad(1));
        }

        @Test
        @DisplayName("findByOrderの検証")
        void testFindByOrder() {
            when(orderRepository.findByOrdertable(1)).thenReturn(new ArrayList<>());
            assertNotNull(orderService.findByOrder(1));
        }
    }

    /**
     * 注文実行(order)のテスト。
     * @author toyodadaiki
     */
    @Nested
    @DisplayName("order() メソッドのテスト")
    class OrderExecutionTest {
        @Test
        @DisplayName("正常系: 複数商品・トッピングありのルート")
        void testOrderFull() {
            User user = new User(); user.setId(10);
            when(session.getAttribute("user")).thenReturn(user);
            when(orderRepository.insert(any())).thenReturn(1);
            when(orderItemRepository.order(any())).thenReturn(100);

            Order order = createSampleOrder(null);
            order.setPaymentMethod(1);

            List<CartItem> items = new ArrayList<>();
            CartItem item = new CartItem();
            List<Topping> toppings = List.of(new Topping());
            item.setToppingList(toppings);
            items.add(item);

            orderService.order(order, 10, items);
            verify(orderToppingRepository, times(1)).insert(any());
        }
    }

    /**
     * メール送信(sendMail)のテスト。
     * @author toyodadaiki
     */
    @Nested
    @DisplayName("sendMail() の詳細検証テスト")
    class SendMailDetailTest {

        /**
         * 分岐網羅: 支払い方法2、商品リストnull、例外スロー。
         * @author toyodadaiki
         */
        @Test
        @DisplayName("網羅: 支払い方法2(カード)・商品リストnullのルート")
        void testSendMailCreditAndNullList() {
            Order order = createSampleOrder(1);
            order.setPaymentMethod(2); // クレジットカード払いルート
            orderService.sendMail(order, "test@example.com", null);
            verify(sender).send(any(SimpleMailMessage.class));
        }

        /**
         * 分岐網羅: 商品あり・トッピングリストが空(isEmpty)のルート。
         * @author toyodadaiki
         */
        @Test
        @DisplayName("網羅: 商品あり・トッピングリストが空のルート")
        void testSendMailEmptyTopping() {
            Order order = createSampleOrder(1);
            CartItem item = new CartItem();
            item.setName("カレー");
            item.setToppingList(new ArrayList<>()); // 空リスト
            
            orderService.sendMail(order, "test@example.com", List.of(item));
            verify(sender).send(any(SimpleMailMessage.class));
        }

        /**
         * 分岐網羅: 商品あり・トッピングリストがnullのルート。
         * @author toyodadaiki
         */
        @Test
        @DisplayName("網羅: 商品あり・トッピングリストがnullのルート")
        void testSendMailNullTopping() {
            Order order = createSampleOrder(1);
            CartItem item = new CartItem();
            item.setToppingList(null); // null
            
            orderService.sendMail(order, "test@example.com", List.of(item));
            verify(sender).send(any(SimpleMailMessage.class));
        }

        /**
         * 【最重要】IOException キャッチルートの完全網羅。
         * @author toyodadaiki
         */
        @Test
        @DisplayName("網羅: 216行目の catch (IOException e) ルート")
        void testSendMailIOException() throws IOException {
            // 個別にエラーを投げるモックを作成
            ResourceLoader errorLoader = mock(ResourceLoader.class);
            Resource errorResource = mock(Resource.class);
            when(errorResource.getInputStream()).thenThrow(new IOException("強制エラー"));
            when(errorLoader.getResource(anyString())).thenReturn(errorResource);

            ReflectionTestUtils.setField(orderService, "resourceLoader", errorLoader);
            
            assertThrows(RuntimeException.class, () -> 
                orderService.sendMail(createSampleOrder(1), "err@ex.com", null)
            );
            
            // 注入を戻す
            ReflectionTestUtils.setField(orderService, "resourceLoader", resourceLoader);
        }

        /**
         * 分岐網羅: 日時フォーマット時の例外ルート。
         * @author toyodadaiki
         */
        @Test
        @DisplayName("網羅: SimpleDateFormatでのRuntimeExceptionルート")
        void testSendMailTimeError() {
            Order order = createSampleOrder(1);
            order.setDeliveryTime(null); // format()でぬるぽを誘発
            assertThrows(RuntimeException.class, () -> 
                orderService.sendMail(order, "err@ex.com", null)
            );
        }
    }

    private Order createSampleOrder(Integer id) {
        Order order = new Order();
        if (id != null) order.setId(id);
        order.setUserId(10);
        order.setTotalPrice(1500);
        order.setDeliveryTime(new Timestamp(System.currentTimeMillis()));
        order.setPaymentMethod(1);
        order.setDestinationZipcode("123-4567");
        order.setDestinationAddress("東京都");
        order.setDestinationName("テスト太郎");
        return order;
    }
}
