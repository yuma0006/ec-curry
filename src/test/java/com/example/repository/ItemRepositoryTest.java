package com.example.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.example.domain.Item;

/**
 * ItemRepositoryの単体テストクラス.
 * 商品情報を操作するRepositoryクラスの各メソッドについて、データベースを使用した動作確認を行うテストクラスです。
 * {@code @SpringBootTest} によりSpringのコンテナを起動し、
 * {@code @Transactional} によりテスト終了後にトランザクションをロールバックすることでデータベースの状態を元に戻します。
 *
 * @author Sho Toda
 */
@SpringBootTest
@Transactional
@ActiveProfiles("test")
public class ItemRepositoryTest {

    /**
     * ItemRepositoryのインスタンス.
     * SpringのDIコンテナにより自動的に注入され、商品情報のデータベース操作を行うために使用します。
     */
    @Autowired
    private ItemRepository itemRepository;

    /**
     * insertメソッドとfindAllメソッドのテスト.
     * 商品データを新規登録し、findAll()で取得した一覧に登録した商品が含まれていることを確認します。
     */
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

    /**
     * findByNameメソッドのテスト（部分一致検索）.
     * 商品名に指定した文字列を含む商品が正しく取得できることを確認します。
     */
    @Test
    void testFindByName() {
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

    /**
     * findByNameメソッドのテスト（検索結果なし）.
     * 存在しない商品名で検索した場合に、nullが返却されることを確認します。
     */
    @Test
    void testFindByNameNotFound() {
        List<Item> itemList = itemRepository.findByName("存在しない商品名XXXXX");
        assertNull(itemList, "見つからない場合はnullが返る必要があります");
    }

    /**
     * showItemDetailメソッドのテスト.
     * 商品データを登録した後、そのIDを使用して詳細情報が正しく取得できることを確認します。
     */
    @Test
    void testShowItemDetail() {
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

        Item foundItem = itemRepository.showItemDetail(id);
        assertNotNull(foundItem, "IDによる詳細検索で商品が見つかる必要があります");
        assertEquals("詳細テストカレー", foundItem.getName());
        assertEquals("詳細表示テスト用", foundItem.getDescription());
    }

    /**
     * getAllNamesメソッドのテスト.
     * 登録されているすべての商品名を取得し、nullや空ではないことを確認します。
     */
    @Test
    void testGetAllNames() {
        List<String> names = itemRepository.getAllNames();
        assertNotNull(names, "名前リストがnullであってはなりません");
        assertTrue(names.size() > 0, "名前リストが空であってはなりません");

        assertTrue(names.stream().anyMatch(name -> name.length() > 0),
                "名前リストに空でない文字列が含まれている必要があります");
    }
}
