package com.example.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
import java.text.SimpleDateFormat;

/**
 * orderに関わる内容を行う
 * @author naramasato
 *
 */
@Service
@Transactional
public class OrderService {


    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private OrderToppingRepository orderToppingRepository;

    @Autowired
    private HttpSession session;

    @Autowired
    private MailSender sender;

    @Value("${mail.from}")
    private String mailFrom;

    @Value("${mail.subject}")
    private String mailSubject;

    @Autowired
    private org.springframework.core.io.ResourceLoader resourceLoader;

    /**
     * 注文詳細一件を取得
     *
     * @param orderId 注文ID
     * @return 注文情報リスト
     */
    public List<Order> orderLoad(Integer orderId) {
        return orderRepository.orderLoad(orderId);
    }

    /**
     * 注文詳細全件を取得
     *
     * @param id ユーザーID
     * @return 注文情報リスト
     */
    public List<Order> findByOrder(Integer id) {
        return orderRepository.findByOrdertable(id);
    }

    /**
     * orderドメインに足りない物をセット
     *
     * @param order        注文ドメイン
     * @param userId       ユーザーID
     * @param cartItemList カート商品リスト
     */
    public void order(Order order, Integer userId, List<CartItem> cartItemList) {
        order.setStatus(paymentMethodJudge(order));
        order.setUserId(getUserId());
        Integer orderId = orderRepository.insert(order);
        insertOrderItem(orderId, cartItemList);
    }

    /**
     * statusを判別するメゾット
     *
     * @param order 注文ドメイン
     * @return statusを整数で返す
     */
    public Integer paymentMethodJudge(Order order) {
        if (order.getPaymentMethod() == 1) {
            return 1;
        } else {
            return 2;
        }
    }

    /**
     * ユーザーのIdを返すメゾット
     *
     * @return userId
     */
    public Integer getUserId() {
        User user = (User) session.getAttribute("user");
        return user.getId();
    }

    /**
     * order_itemsテーブルにINSERTするメゾット
     *
     * @param orderId      注文ID
     * @param cartItemList カート商品リスト
     */
    private void insertOrderItem(Integer orderId, List<CartItem> cartItemList) {
        for (CartItem cartItem : cartItemList) {
            OrderItem orderItem = new OrderItem();
            BeanUtils.copyProperties(cartItem, orderItem);
            orderItem.setOrderId(orderId);
            Integer orderItemid = orderItemRepository.order(orderItem);
            InsertOrdertopping(orderItemid, cartItem.getToppingList());
        }
    }

    /**
     * order_toppingsテーブルにセット
     *
     * @param orderItemId 注文商品の主キー
     * @param toppingList 注文商品が持っているtoppingList
     */
    private void InsertOrdertopping(Integer orderItemId, List<Topping> toppingList) {
        for (Topping topping : toppingList) {
            OrderTopping orderTopping = new OrderTopping();
            orderTopping.setOrderItemId(orderItemId);
            orderTopping.setToppingId(topping.getId());
            orderToppingRepository.insert(orderTopping);
        }
    }

    /**
     * 外部テンプレートファイルを使用して注文完了メールを送付する.
     *
     * @param order        注文基本データ
     * @param email        送信先メールアドレス
     * @param cartItemList カート内の商品リスト
     */
    public void sendMail(Order order, String email, List<CartItem> cartItemList) {
        try {
            // 1. テンプレートファイル（.txt）を読み込む
            org.springframework.core.io.Resource resource = resourceLoader.getResource("classpath:mail-template.txt");
            String template = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

            // 2. 商品リストのテキストを作成（トッピング情報も含む）
            String itemsText = "";
            if (cartItemList != null) {
                itemsText = cartItemList.stream()
                        .map(cart -> {
                            // 基本ライン： ・商品名 (サイズ) 数量個
                            StringBuilder sb = new StringBuilder();
                            sb.append("・").append(cart.getName())
                                    .append(" (").append(cart.getSize()).append(") ")
                                    .append(cart.getQuantity()).append("個");

                            // トッピングがあればインデントを下げて追加
                            if (cart.getToppingList() != null && !cart.getToppingList().isEmpty()) {
                                for (Topping t : cart.getToppingList()) {
                                    sb.append("\n └ ").append(t.getName());
                                }
                            }
                            return sb.toString();
                        })
                        .collect(Collectors.joining("\n"));
            }

            // 3. 支払い方法の名称変換
            String paymentMethodText = (order.getPaymentMethod() == 1) ? "代金引換" : "クレジットカード払い";

            // 4. 各種日時のフォーマット
            SimpleDateFormat sdfDelivery = new SimpleDateFormat("yyyy年MM月dd日 HH時");
            String formattedDeliveryTime = sdfDelivery.format(order.getDeliveryTime());

            SimpleDateFormat sdfOrder = new SimpleDateFormat("yyyy年MM月dd日 HH時mm分");
            String now = sdfOrder.format(new java.util.Date());

            // 5. テンプレート内の変数を一括置換
            String mailText = template
                    .replace("${orderDate}", now)
                    .replace("${deliveryDate}", formattedDeliveryTime)
                    .replace("${orderItemsText}", itemsText)
                    .replace("${zipCode}", order.getDestinationZipcode())
                    .replace("${address}", order.getDestinationAddress())
                    .replace("${customerName}", order.getDestinationName())
                    .replace("${paymentMethod}", paymentMethodText)
                    .replace("${totalAmount}", String.format("%,d", order.getTotalPrice()));

            // 6. メールの作成と送信
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(mailFrom);
            msg.setTo(email);
            msg.setSubject(mailSubject);
            msg.setText(mailText);

            this.sender.send(msg);

        } catch (IOException e) {
            throw new RuntimeException("メールテンプレートの読み込みに失敗しました", e);
        }
    }
}
