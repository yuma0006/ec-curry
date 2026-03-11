package com.example.config;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.example.domain.User;
import com.example.service.UserDetailData;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
/**
 * 認証成功後の処理をカスタマイズするクラス
 * 認証成功後にユーザー情報をセッションに保存するなどの処理を行う
 * 
 */
@Component
public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {
	@Autowired
	private HttpSession session;
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        // 認証成功後の処理をここに記述
        // 例: ログインユーザーの情報を取得してセッションに保存するなど
        UserDetailData userDetailData = (UserDetailData) authentication.getPrincipal();
        User user = new User();
        user.setPassword(userDetailData.getPassword());
        user.setEmail(userDetailData.getUsername());
        user.setId(userDetailData.getUserId());
      
        session.setAttribute("user", user);

        // デフォルトのリダイレクト先にリダイレクト
        response.sendRedirect("/showList");
    }
}
