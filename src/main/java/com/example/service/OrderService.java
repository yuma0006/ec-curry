package com.example.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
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
import com.example.repository.ToppingRepository;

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

	/** ログ出力用Logger */
	private static final Logger log = LoggerFactory.getLogger(OrderService.class);

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private OrderItemRepository orderItemRepository;

	@Autowired
	private OrderToppingRepository orderToppingRepository;

    @Autowired
    private ToppingRepository toppingRepository;

	@Autowired
	private HttpSession session;

	@Autowired
	private MailSender sender;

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
	public void order(Order order) {
		@SuppressWarnings("unchecked")
    List<CartItem> cartItemList = (List<CartItem>) session.getAttribute("cartItemList");

    // 全商品の全トッピングを最新のDB在庫と比較する
    for (CartItem item : cartItemList) {
        for (Topping topping : item.getToppingList()) {
            // DBに最新の在庫数を聞きに行く
            Topping latest = toppingRepository.findById(topping.getId());

            // もし「注文したい数」が「今の在庫」を超えていたらエラーを投げる
            if (latest.getStockAmount() < item.getQuantity()) {
                // ここで投げたメッセージが画面に表示されます
                throw new RuntimeException("申し訳ございません。ご選択いただいたトッピング [" 
                                            + latest.getName() + "] が在庫切れのため、注文を完了できませんでした。");
            }
        }
    }

    // --- ここから下は在庫OKの場合のみ実行される ---
    order.setStatus(paymentMethodJudge(order));
    order.setUserId(getUserId());
    Integer orderId = orderRepository.insert(order);
    insertOrderItem(orderId);

		log.info("注文処理完了: orderId={}, userId={}", orderId, order.getUserId());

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
	private void insertOrderItem(Integer orderId) {
		@SuppressWarnings("unchecked")
		List<CartItem> cartItemList = (List<CartItem>) session.getAttribute("cartItemList");

		log.debug("注文商品登録開始: orderId={}, itemCount={}", orderId, cartItemList.size());

		for (CartItem cartItem : cartItemList) {
			OrderItem orderItem = new OrderItem();
			BeanUtils.copyProperties(cartItem, orderItem);

			orderItem.setOrderId(orderId);
			Integer orderItemid = orderItemRepository.order(orderItem);

			log.debug("注文商品登録: orderId={}, itemId={}, quantity={}",
					orderId, cartItem.getItemId(), cartItem.getQuantity());

			InsertOrdertopping(orderItemid, cartItem.getToppingList(), cartItem.getQuantity());
		}
	}

	/**
	 * order_toppingsテーブルにセット
	 * 
	 * @param orderItemId 注文商品の主キー
	 * @param toppingList 注文商品が持っているtoppingList
	 */
	private void InsertOrdertopping(Integer orderItemId, List<Topping> toppingList, Integer quantity) {

        log.debug("注文トッピング登録開始: orderItemId={}, toppingCount={}, quantity={}",
                orderItemId, toppingList.size(), quantity);

		for (Topping topping : toppingList) {
            // 1. 注文トッピングテーブルへの登録
            OrderTopping orderTopping = new OrderTopping();
            orderTopping.setOrderItemId(orderItemId);
            orderTopping.setToppingId(topping.getId());
            orderToppingRepository.insert(orderTopping);

            // 【修正箇所②】Repository側のdecrementStock(Integer, Integer)に合わせ、
            // 引数に「トッピングID」と「減らす個数(quantity)」の2つを渡すように修正
            // これにより、商品が9個あれば在庫も一気に9個減ります
            toppingRepository.decrementStock(topping.getId(), quantity);

            log.debug("在庫減算実行: toppingId={}, quantity={}", topping.getId(), quantity);
        }
	}

	/**
	 * 引数で受け取ったemailに完了メールを送付
	 * 
	 * @param email
	 */
	public void sendMail(String email) {
		SimpleMailMessage msg = new SimpleMailMessage();

		msg.setFrom("curry-admin@example.com");
		msg.setTo(email);
		msg.setSubject("注文完了！！！");// タイトルの設定
		msg.setText("ラクラクカリー より　注文完了"); // 本文の設定

		this.sender.send(msg);
		log.info("注文完了メール送信: email={}", email);
	}
}
