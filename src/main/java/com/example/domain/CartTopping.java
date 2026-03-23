package com.example.domain;

/**
 * カート商品トッピングを表すドメインクラス。
 */
public class CartTopping {
    private Integer id;
    private Integer cartItemId;
    private Integer toppingId;
    private Topping topping;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getCartItemId() {
        return cartItemId;
    }

    public void setCartItemId(Integer cartItemId) {
        this.cartItemId = cartItemId;
    }

    public Integer getToppingId() {
        return toppingId;
    }

    public void setToppingId(Integer toppingId) {
        this.toppingId = toppingId;
    }

    public Topping getTopping() {
        return topping;
    }

    public void setTopping(Topping topping) {
        this.topping = topping;
    }

    @Override
    public String toString() {
        return "CartTopping [id=" + id + ", cartItemId=" + cartItemId + ", toppingId=" + toppingId + ", topping="
                + topping + "]";
    }
}
