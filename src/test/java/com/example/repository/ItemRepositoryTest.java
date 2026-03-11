package com.example.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.example.domain.Item;

/**
 * ItemRepositoryの単体テストクラス.
 * 
 * @author item_tester
 */
@SpringBootTest
@Transactional
public class ItemRepositoryTest {

    @Autowired
    private ItemRepository itemRepository;

    @Test
    void testInsertAndFindAll() {
        Item item = new Item();
        item.setName("テストカレー");
        item.setDescription("テスト用の美味しいカレーです");
        item.setPriceM(1000);
        item.setPriceL(2000);
        item.setImagePath("test.jpg");
        item.setDeleted(false);

        itemRepository.insert(item);

        List<Item> itemList = itemRepository.findAll();
        assertNotNull(itemList, "商品リストがnullであってはなりません");
        assertTrue(itemList.size() > 0, "商品リストが空であってはなりません");
        
        // 挿入した商品が含まれているか確認
        boolean found = false;
        for (Item i : itemList) {
            if ("テストカレー".equals(i.getName())) {
                found = true;
                assertEquals("テスト用の美味しいカレーです", i.getDescription());
                assertEquals(1000, i.getPriceM());
                assertEquals(2000, i.getPriceL());
                break;
            }
        }
        assertTrue(found, "挿入した商品がfindAllの結果に含まれている必要があります");
    }

    @Test
    void testFindByName() {
        // 部分一致のテスト
        List<Item> itemList = itemRepository.findByName("カツ");
        assertNotNull(itemList, "カツを含む商品が見つかるはずです");
        assertTrue(itemList.size() >= 1, "少なくとも1つの商品が見つかるはずです");
        
        boolean foundKatsu = false;
        for(Item item : itemList) {
            if(item.getName().contains("カツ")) {
                foundKatsu = true;
                break;
            }
        }
        assertTrue(foundKatsu, "検索結果に「カツ」を含む商品が含まれている必要があります");
    }

    @Test
    void 
    testFindByNameNotFound() {
        // 存在しない名前での検索
        List<Item> itemList = itemRepository.findByName("存在しない商品名XXXXX");
        assertNull(itemList, "見つからない場合はnullが返る必要があります");
    }

    @Test
    void testShowItemDetail() {
        // テスト用のデータを挿入してIDを取得
        Item item = new Item();
        item.setName("詳細テストカレー");
        item.setDescription("詳細表示テスト用");
        item.setPriceM(1200);
        item.setPriceL(2200);
        item.setImagePath("detail.jpg");
        item.setDeleted(false);
        itemRepository.insert(item);

        List<Item> itemList = itemRepository.findByName("詳細テストカレー");
        assertNotNull(itemList);
        Integer id = itemList.get(0).getId();

        // IDで1件検索
        Item foundItem = itemRepository.showItemDetail(id);
        assertNotNull(foundItem, "IDによる詳細検索で商品が見つかる必要があります");
        assertEquals("詳細テストカレー", foundItem.getName());
        assertEquals("詳細表示テスト用", foundItem.getDescription());
    }

    @Test
    void testGetAllNames() {
        List<String> names = itemRepository.getAllNames();
        assertNotNull(names, "名前リストがnullであってはなりません");
        assertTrue(names.size() > 0, "名前リストが空であってはなりません");
        
        // ddldmlで投入されているはずの名前が含まれているか（環境に依存するが、初期データがある前提）
        // 少なくとも名前リストに何か入っていることは確認
        assertTrue(names.stream().anyMatch(name -> name.length() > 0), "名前リストに空でない文字列が含まれている必要があります");
    }
}
