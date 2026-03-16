package com.example.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.example.domain.Topping;

/**
 * ToppingRepositoryの単体テストクラス.
 * @author watanabe
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional // テスト後にロールバックしてDBを汚さない
class ToppingRepositoryTest {

    @Autowired
    private ToppingRepository toppingRepository;

    @Test
    @DisplayName("トッピングを全件取得")
    void findAllTopping_shouldReturnAllToppings() {
        List<Topping> toppingList = toppingRepository.findAllTopping();

        // nullでないこと、かつ1件以上取得できること
        assertNotNull(toppingList);
        assertFalse(toppingList.isEmpty());
    }

    @Test
    @DisplayName("オニオンのトッピング情報を正しく取得")
    void findAllTopping_shouldContainCorrectOnionTopping() {
        List<Topping> toppingList = toppingRepository.findAllTopping();

        // id・name・priceM・priceLが全て一致するトッピングが存在するかチェック
        boolean exists = toppingList.stream().anyMatch(topping ->
            topping.getId() == 1
            && "オニオン".equals(topping.getName())
            && topping.getPriceM() == 200
            && topping.getPriceL() == 300
        );
        assertTrue(exists);
    }

    @Test
    @DisplayName("チーズ増量のトッピング情報を正しく取得")
    void findAllTopping_shouldContainCorrectExtraCheeseTopping() {
        List<Topping> toppingList = toppingRepository.findAllTopping();

        // id・name・priceM・priceLが全て一致するトッピングが存在するかチェック
        boolean exists = toppingList.stream().anyMatch(topping ->
            topping.getId() == 28
            && "チーズ増量".equals(topping.getName())
            && topping.getPriceM() == 200
            && topping.getPriceL() == 300
        );
        assertTrue(exists);
    }
}
