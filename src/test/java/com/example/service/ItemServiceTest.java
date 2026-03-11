package com.example.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;

import com.example.domain.Item;
import com.example.domain.Topping;
import com.example.repository.ItemRepository;
import com.example.repository.ToppingRepository;

@ExtendWith(MockitoExtension.class)
public class ItemServiceTest {

    @Mock
    private ItemRepository itemRepository;

    @Mock
    private ToppingRepository toppingRepository;

    @InjectMocks
    private ItemService itemService;

    private Item item1;
    private Item item2;
    private Topping topping1;

    @BeforeEach
    void setUp() {
        item1 = new Item();
        item1.setId(1);
        item1.setName("カツカレー");
        
        item2 = new Item();
        item2.setId(2);
        item2.setName("ビーフカレー");

        topping1 = new Topping();
        topping1.setId(1);
        topping1.setName("チーズ");
    }

    @Test
    @DisplayName("全商品検索のテスト")
    void testFindAll() {
        List<Item> itemList = Arrays.asList(item1, item2);
        when(itemRepository.findAll()).thenReturn(itemList);

        List<Item> result = itemService.findAll();

        assertEquals(2, result.size());
        assertEquals("カツカレー", result.get(0).getName());
        verify(itemRepository, times(1)).findAll();
    }

    @Test
    @DisplayName("商品名検索のテスト（名前指定あり）")
    void testFindByNameWithName() {
        List<Item> itemList = Arrays.asList(item1);
        when(itemRepository.findByName("カツ")).thenReturn(itemList);

        List<Item> result = itemService.findByName("カツ");

        assertEquals(1, result.size());
        assertEquals("カツカレー", result.get(0).getName());
        verify(itemRepository, times(1)).findByName("カツ");
    }

    @Test
    @DisplayName("商品名検索のテスト（名前が空文字の場合は全件検索される）")
    void testFindByNameWithEmptyName() {
        List<Item> itemList = Arrays.asList(item1, item2);
        when(itemRepository.findAll()).thenReturn(itemList);

        List<Item> result = itemService.findByName("");

        assertEquals(2, result.size());
        verify(itemRepository, times(1)).findAll();
        verify(itemRepository, never()).findByName(anyString());
    }

    @Test
    @DisplayName("商品名検索のテスト（名前がnullの場合は全件検索される）")
    void testFindByNameWithNullName() {
        List<Item> itemList = Arrays.asList(item1, item2);
        when(itemRepository.findAll()).thenReturn(itemList);

        List<Item> result = itemService.findByName(null);

        assertEquals(2, result.size());
        verify(itemRepository, times(1)).findAll();
        verify(itemRepository, never()).findByName(anyString());
    }

    @Test
    @DisplayName("商品詳細取得のテスト")
    void testShowItemDetail() {
        when(itemRepository.showItemDetail(1)).thenReturn(item1);

        Item result = itemService.showItemDetail(1);

        assertNotNull(result);
        assertEquals("カツカレー", result.getName());
        verify(itemRepository, times(1)).showItemDetail(1);
    }

    @Test
    @DisplayName("全トッピング検索のテスト")
    void testFindAllTopping() {
        List<Topping> toppingList = Arrays.asList(topping1);
        when(toppingRepository.findAllTopping()).thenReturn(toppingList);

        List<Topping> result = itemService.findAllTopping();

        assertEquals(1, result.size());
        assertEquals("チーズ", result.get(0).getName());
        verify(toppingRepository, times(1)).findAllTopping();
    }

    @Test
    @DisplayName("全商品名取得のテスト")
    void testGetAllNames() {
        List<String> names = Arrays.asList("カツカレー", "ビーフカレー");
        when(itemRepository.getAllNames()).thenReturn(names);

        List<String> result = itemService.getAllNames();

        assertEquals(2, result.size());
        assertTrue(result.contains("カツカレー"));
        verify(itemRepository, times(1)).getAllNames();
    }

    @Test
    @DisplayName("ページング処理のテスト")
    void testShowListPaging() {
        List<Item> itemList = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            Item item = new Item();
            item.setId(i);
            itemList.add(item);
        }

        // 1ページ目、3件ずつ表示
        Page<Item> resultPage = itemService.showListPaging(1, 3, itemList);

        assertEquals(3, resultPage.getContent().size());
        assertEquals(10, resultPage.getTotalElements());
        assertEquals(0, resultPage.getNumber()); //内部で page-- されるため
        assertEquals(1, resultPage.getContent().get(0).getId());

        // 4ページ目（最後の1件が表示されるはず）
        resultPage = itemService.showListPaging(4, 3, itemList);
        assertEquals(1, resultPage.getContent().size());
        assertEquals(10, resultPage.getContent().get(0).getId());
    }

    @Test
    @DisplayName("ページング処理のテスト（範囲外のページ指定）")
    void testShowListPagingOutOfRange() {
        List<Item> itemList = Arrays.asList(item1);
        
        // 2ページ目（1件しかないのに3件ずつで2ページ目）
        Page<Item> resultPage = itemService.showListPaging(2, 3, itemList);

        assertTrue(resultPage.getContent().isEmpty());
        assertEquals(1, resultPage.getTotalElements());
    }
}
