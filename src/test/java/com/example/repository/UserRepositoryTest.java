package com.example.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.ResultSet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;

import com.example.domain.User;

public class UserRepositoryTest {

	@Mock
	private NamedParameterJdbcTemplate template;

	@InjectMocks
	private UserRepository userRepository;

	@BeforeEach
	public void setUp() {
		MockitoAnnotations.openMocks(this);
	}

	@Test
	@SuppressWarnings("unchecked")
	public void testFindByMailAddress() throws Exception {
		User user = new User();
		user.setEmail("test@example.com");

		// RowMapperをキャプチャするためのCaptor
		ArgumentCaptor<RowMapper<User>> rowMapperCaptor = ArgumentCaptor.forClass(RowMapper.class);

		// queryForObjectの戻り値を設定しつつ、RowMapperをキャプチャ
		when(template.queryForObject(anyString(), any(SqlParameterSource.class), rowMapperCaptor.capture()))
				.thenReturn(user);

		User result = userRepository.findByMailAddress("test@example.com");

		assertNotNull(result);
		assertEquals("test@example.com", result.getEmail());

		// キャプチャしたRowMapperのmapRowメソッドを直接呼び出して、その中身（ラムダ式）を実行する
		// これによりRowMapper内部のカバレッジが100%になる
		RowMapper<User> mapper = rowMapperCaptor.getValue();
		ResultSet rs = mock(ResultSet.class);
		
		when(rs.getInt("id")).thenReturn(1);
		when(rs.getString("name")).thenReturn("テスト太郎");
		when(rs.getString("email")).thenReturn("test@example.com");
		when(rs.getString("password")).thenReturn("password");
		when(rs.getString("zipcode")).thenReturn("123-4567");
		when(rs.getString("address")).thenReturn("東京都");
		when(rs.getString("telephone")).thenReturn("03-1234-5678");

		User mappedUser = mapper.mapRow(rs, 1);
		
		assertNotNull(mappedUser);
		assertEquals(1, mappedUser.getId());
		assertEquals("テスト太郎", mappedUser.getName());
		assertEquals("test@example.com", mappedUser.getEmail());
		assertEquals("password", mappedUser.getPassword());
		assertEquals("123-4567", mappedUser.getZipcode());
		assertEquals("東京都", mappedUser.getAddress());
		assertEquals("03-1234-5678", mappedUser.getTelephone());
	}

	@Test
	@SuppressWarnings("unchecked")
	public void testFindByMailAddress_Exception() {
		// Exceptionを投げてcatchブロックを通るようにする
		when(template.queryForObject(anyString(), any(SqlParameterSource.class), any(RowMapper.class)))
				.thenThrow(new org.springframework.dao.EmptyResultDataAccessException(1));

		User result = userRepository.findByMailAddress("notfound@example.com");

		assertNull(result);
	}

	@Test
	public void testInsert() {
		User user = new User();
		user.setName("テスト太郎");
		user.setEmail("test@example.com");
		user.setPassword("password");
		user.setZipcode("123-4567");
		user.setAddress("東京都");
		user.setTelephone("03-1234-5678");

		userRepository.insert(user);

		// updateメソッドが呼ばれたことを確認
		verify(template, times(1)).update(anyString(), any(SqlParameterSource.class));
	}
}
