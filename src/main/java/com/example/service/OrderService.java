package com.example.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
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

/**
 * orderに関わる内容を行う
 * 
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

	/**
	 * 注文詳細一件を取得
	 * 
	 * @param orderId
	 * @return
	 */
	public List<Order> orderLoad(Integer orderId) {
		return orderRepository.orderLoad(orderId);
	}

	/**
	 * 注文詳細全件を取得
	 * 
	 * @param id
	 * @return
	 */
	public List<Order> findByOrder(Integer id) {
		return orderRepository.findByOrdertable(id);
	}

	/**
	 * orderドメインに足りない物をセット
	 * 
	 * @param order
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
	 * @param order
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
	 * @param orderId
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
     * * 【修正箇所】
     * 1. 引数に Order オブジェクトを追加（置換用データ取得のため）
     * 2. 外部テキストファイル(mail-template.txt)を読み込み
     * 3. プレースホルダ(${name}等)を動的な値に置換
     * 4. 送信元・件名をapplication.ymlから取得
     * * @param order 注文完了データ
     * @param email 送信先メールアドレス
     */
    public void sendMail(Order order, String email) {
        try {
            // 1. テンプレートファイル（.txt）を読み込む
            ClassPathResource resource = new ClassPathResource("mail-template.txt");
            String template = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

            // 2. 商品リストのテキストを作成（例: ・カレー 1個）
            // ※order.getOrderItemList() がセットされている状態を想定
            String itemsText = "";
            if (order.getOrderItemList() != null) {
                itemsText = order.getOrderItemList().stream()
                    .map(item -> "・" + item.getItem() + " " + item.getQuantity() + "個")
                    .collect(Collectors.joining("\n"));
            }

            // 3. テンプレート内の変数を置換
            String mailText = template
                .replace("${name}", order.getDestinationName())
                .replace("${orderItems}", itemsText)
                .replace("${totalPrice}", String.format("%,d", order.getTotalPrice()))
                .replace("${deliveryTime}", order.getDeliveryTime().toString());

            // 4. メールの作成と送信
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(mailFrom);    // ymlの値
            msg.setTo(email);
            msg.setSubject(mailSubject); // ymlの値
            msg.setText(mailText);

            this.sender.send(msg);

        } catch (IOException e) {
            // ファイル読み込み失敗時のエラーハンドリング
            throw new RuntimeException("メールテンプレートの読み込みに失敗しました", e);
        }
    }

}
