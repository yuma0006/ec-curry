package com.example.domain;

import java.util.List;

/**
 * カート情報を表すドメインクラス。
 */
public class Cart {
    private Integer id;
    private Integer userId;
    private String sessionId;
    private List<CartItem> cartItemList;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public List<CartItem> getCartItemList() {
        return cartItemList;
    }

    public void setCartItemList(List<CartItem> cartItemList) {
        this.cartItemList = cartItemList;
    }

    @Override
    public String toString() {
        return "Cart [id=" + id + ", userId=" + userId + ", sessionId=" + sessionId + ", cartItemList=" + cartItemList
                + "]";
    }
}
