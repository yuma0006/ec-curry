package com.example.repository;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.example.domain.User;

/**
 * UserRepositoryのDB接続テストクラス.
 * @author Sho Toda
 */
@SpringBootTest
@Transactional
@ActiveProfiles("test")
public class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    /**
     * メールアドレス検索テスト
     */
    @Test
    public void testFindByMailAddress() {

        // テストデータINSERT
        User user = new User();
        user.setName("テスト太郎");
        user.setEmail("test" + System.currentTimeMillis() + "@example.com");
        user.setPassword("password");
        user.setZipcode("123-4567");
        user.setAddress("東京都");
        user.setTelephone("03-1234-5678");

        userRepository.insert(user);

        // 検索
        User result = userRepository.findByMailAddress("test@example.com");

        assertNotNull(result);
        assertEquals("test@example.com", result.getEmail());
        assertEquals("テストユーザ", result.getName());
    }

    /**
     * 存在しないメールアドレス検索
     */
    @Test
    public void testFindByMailAddress_NotFound() {

        User result = userRepository.findByMailAddress("notfound@example.com");

        assertNull(result);
    }

    /**
     * insert処理のテスト
     */
    @Test
    public void testInsert() {

        User user = new User();
        user.setName("テスト太郎");
        user.setEmail("insert@example1.com");
        user.setPassword("password");
        user.setZipcode("123-4567");
        user.setAddress("東京都");
        user.setTelephone("03-1234-5678");

        userRepository.insert(user);

        // insertされたか確認
        User result = userRepository.findByMailAddress("insert@example.com");

        assertNotNull(result);
        assertEquals("insert@example.com", result.getEmail());
        assertEquals("テスト太郎", result.getName());
    }
}
