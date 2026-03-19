package com.example.controller;

import java.sql.Timestamp; 
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

import com.example.domain.CartItem;
import com.example.domain.Order;
import com.example.domain.User;
import com.example.form.OrderForm;
import com.example.service.OrderService;

import jakarta.servlet.http.HttpSession;

/**
 * 注文確認画面に遷移するためのコントローラー
 * 
 * @author MatsunagaDai,MiyazawaNami
 *
 */
@Controller
@RequestMapping("")
public class OrderControler {

	/** ログ出力用Logger */
	private static final Logger log = LoggerFactory.getLogger(OrderControler.class);

	@ModelAttribute
	public OrderForm setOrderForm() {
		OrderForm form = new OrderForm();
		// 初期値を10時に設定
		form.setDeliveryTime("10");
		return form;
	}

	@Autowired
	private OrderService service;

	@Autowired
	private HttpSession session;

	public OrderForm setUpOrderForm() {
		return new OrderForm();
	}

	@RequestMapping("/toOrder")
	public String toOrder() {

		// セッションにログイン情報があれば確認画面に遷移
		// ログイン情報がなければログイン画面に遷移
		if (session.getAttribute("user") == null) {
			log.warn("注文確認画面遷移不可: 未ログイン");
			return "redirect:/toLogin";
		} else {
			return "order/order_confirm";
		}
	}

	@RequestMapping("/orderCo")
	public String orderCo() {
		return "/order/order_confirm";
	}

	/**
	 * 注文完了画面に遷移
	 * 
	 * @param form
	 * @return 完了画面
	 */
	@RequestMapping("/order")
	public String orderCompletion(@Validated OrderForm form, BindingResult result, Model model) {
		// 昨日の日付を取得し配達日と比較
		Date now = new Date();
		Calendar calYesterday = Calendar.getInstance();
		calYesterday.setTime(now);
        calYesterday.add(Calendar.DAY_OF_MONTH, -1);
        Date yesterday = calYesterday.getTime();

		if (result.hasErrors()) {
			// illigalArgumentExsepsionで捕まるのでif文の中に記載
			if (form.getOrderDate() == null) {
				model.addAttribute("errorDeliveryDate", "配達日を入力してください");
				return "order/order_confirm";
			}
			if (yesterday.after(form.getOrderDate())) {
				model.addAttribute("errorDeliveryDate", "配達日が過去の日付になっています");
				return "order/order_confirm";
			}

			return "order/order_confirm";
		}




		// 本日の日付を入手し配達時間をセット
		Date checkTime = new Date();
		Calendar timePlusThree = Calendar.getInstance();

		timePlusThree.setTime(checkTime);
		timePlusThree.add(Calendar.HOUR_OF_DAY, 3);
		checkTime = timePlusThree.getTime();

		SimpleDateFormat year = new SimpleDateFormat("yyyy");
		SimpleDateFormat month = new SimpleDateFormat("MM");
		SimpleDateFormat day = new SimpleDateFormat("dd");

		Integer deliveryYear = Integer.parseInt(year.format(timePlusThree.getTime()));
		Integer deliveryMonth = Integer.parseInt(month.format(form.getOrderDate().getTime()));
		Integer deliveryDay = Integer.parseInt(day.format(form.getOrderDate().getTime()));

		@SuppressWarnings("deprecation")
		Date deliveryTime = new Date(
				deliveryYear - 1900,
				deliveryMonth - 1,
				deliveryDay,
				form.getIntegerDeliveryTime(),
				0,
				0);

		if (checkTime.after(deliveryTime)) {
			log.warn("注文エラー: 今から3時間後以降でない deliveryDate={}, deliveryHour={}",
					form.getOrderDate(), form.getIntegerDeliveryTime());
			model.addAttribute("errorDeliveryDate", "error.delivery.threeHour");
			return "/order/order_confirm";
		}

		// --- 【修正箇所】配達日時の組み立てロジックの刷新 ---
        /**
         * 1970年問題を解決するため、Calendarクラスを使用して
         * 「ユーザーが選択した日付」と「ユーザーが選択した時間」を正確に合成します。
         */
        Calendar deliveryCal = Calendar.getInstance();
        // ユーザーがフォームで入力した日付をセット (例: 2026/03/16)
        deliveryCal.setTime(form.getOrderDate()); 
        // ユーザーが選択した時間をセット (例: 10時)
        deliveryCal.set(Calendar.HOUR_OF_DAY, form.getIntegerDeliveryTime());
        deliveryCal.set(Calendar.MINUTE, 0);
        deliveryCal.set(Calendar.SECOND, 0);
        deliveryCal.set(Calendar.MILLISECOND, 0);

        // 合成した日時をDate型およびTimestamp型として取得
        Date deliveryDate = deliveryCal.getTime();
        Timestamp deliveryTimestamp = new Timestamp(deliveryCal.getTimeInMillis());

        // 現在時刻から3時間後の時刻を計算してチェック
        Calendar calThreeHoursLater = Calendar.getInstance();
        calThreeHoursLater.setTime(now);
        calThreeHoursLater.add(Calendar.HOUR_OF_DAY, 3);
        
        if (calThreeHoursLater.getTime().after(deliveryDate)) {
            model.addAttribute("errorDeliveryDate", "今から3時間後の日時をご入力ください");
            return "/order/order_confirm";
        }

		Order order = new Order();
		BeanUtils.copyProperties(form, order);

		// 郵便番号のハイフンを消してドメインにセット
		order.setDestinationZipcode(form.getDestinationZipcode().replace("-", ""));




		try {
            // 在庫チェックを含む注文処理を実行
            service.order(order);
        } catch (RuntimeException e) {
            // Serviceで投げられた在庫切れ例外をキャッチ
            log.warn("注文エラー: 在庫不足エラー発生");

            // --- ここから追加：在庫不足の商品を特定してカートから削除 ---
            // セッションから現在のカートリストを取得（CartItemのリストとして取得）
			@SuppressWarnings("unchecked")
            List<com.example.domain.CartItem> cartList = (List<com.example.domain.CartItem>) session.getAttribute("cartItemList");
            
            if (cartList != null) {
                String errorMsg = e.getMessage(); // 例外メッセージ（トッピング名入り）

                // リストから「エラーメッセージに含まれるトッピング名」を持つ商品を削除
                cartList.removeIf(item -> 
                    item.getToppingList() != null && item.getToppingList().stream()
                        .anyMatch(t -> errorMsg.contains(t.getName()))
                );
            }
            

            // 例外メッセージ（トッピング名入り）をモデルにセット
            model.addAttribute("stockError", e.getMessage());
            // 注文確認画面へ戻る
            return "/order/order_confirm";
        }

		// セッションからuser情報を取得し完了メールを送信
		User user = (User) session.getAttribute("user");

        @SuppressWarnings("unchecked")
        List<CartItem> cartItemList = (List<CartItem>) session.getAttribute("cartItemList");

        // ② 引数を増やして呼び出す（パズルのピースを合わせる）
        service.order(order, user.getId(), cartItemList);

        // ③ メール送信も新しいルール (Order, String) で呼び出す
        service.sendMail(order, user.getEmail(), cartItemList);

	    	session.removeAttribute("cartItemList");


		    return "redirect:/orderCompletion";
	}

	@RequestMapping("orderCompletion")
	public String orderCompletion() {
		return "/order/order_finished";
	}

	/**
	 * 注文履歴のページを表示
	 * 
	 * @param model リクエストスコープ
	 * @return 注文履歴
	 */
	@RequestMapping("/orderHistory")
	public String orderHistory(Model model) {

		// ユーザーの情報を拾ってくる
		User user = (User) session.getAttribute("user");

		// もしログインしていなければログインに戻す
		if (user == null) {
			log.warn("注文履歴表示不可: 未ログイン");
			return "forward:/toLogin";
		}

		List<Order> orderList = service.findByOrder(user.getId());
		if (orderList == null) {
			model.addAttribute("orderNothing","error.orderNothing");
		} else {
			model.addAttribute("orderList", orderList);
		}

		log.info("注文履歴表示: userId={}, orderCount={}",
				user.getId(), orderList == null ? 0 : orderList.size());

		return "order/order_history";
	}

	@RequestMapping("orderdetail")
	public String orderDetail(Integer id, Model model) {
		log.info("注文詳細表示: orderId={}", id);
		List<Order> orderList = service.orderLoad(id);
		model.addAttribute("orderList", orderList);
		return "/order/order_detail";
	}
}
