package com.example.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

import com.example.domain.CartItem;
import com.example.domain.User;
import com.example.form.LoginForm;
import com.example.service.UserService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("")
public class LoginController {

	/** ログ出力用Logger */
	private static final Logger log = LoggerFactory.getLogger(LoginController.class);

	@Autowired
	private UserService service;

	@Autowired
	private HttpSession session;

	@ModelAttribute
	public LoginForm setUpLoginForm() {
		LoginForm loginForm = new LoginForm();
		return loginForm;// リクエストパラメーターにloginFormが格納された
	}
	
	/**
	 * ログイン画面に遷移
	 * @return ログイン画面
	 */
	@RequestMapping("/toLogin")
	public String toLogin() {
		return "login/login";
	}

	@RequestMapping("/login")
	public String login(LoginForm form, Model model) {
		log.info("ログイン試行: email={}", form.getEmail());

		User user = service.login(form.getPassword(), form.getEmail());
		// ↓ PWなども出る可能性があるため、まるごと出さない
		// log.debug("user={}です", user);

		if (user == null) {
			log.warn("ログイン失敗: email={}", form.getEmail());
			model.addAttribute("loginError", "メールアドレス、またはパスワードが間違っています");
			return toLogin();// RequestMappingのアドレスを指定
		}

		log.info("ログイン成功: userId={}", user.getId());
		session.setAttribute("user", user);

		@SuppressWarnings("unchecked")
		List<CartItem> cartItemList = (List<CartItem>) session.getAttribute("cartItemList");

		if (cartItemList == null || cartItemList.size() == 0) {
			log.info("ログイン後遷移: 商品一覧へ userId={}", user.getId());
			return "forward:/showList";
		} else {
			log.info("ログイン後遷移: 注文確認へ userId={}, cartSize={}", user.getId(), cartItemList.size());
			return "redirect:/orderCo";
		}
	}

	/**
	 * ログアウト処理
	 * @return　ログアウト後の画面商品一覧画面
	 */

	@RequestMapping("/logout")
	public String logout() {
		User user = (User) session.getAttribute("user");
		if (user != null) {
			log.info("ログアウト: userId={}", user.getId());
		} else {
			log.info("ログアウト: userなし");
		}
		session.invalidate();
		return "forward:/showList";
	}
}
