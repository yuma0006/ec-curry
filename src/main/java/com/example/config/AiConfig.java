package com.example.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Spring AI の HTTP クライアント設定クラス
 *
 * Cerebras API は Content-Length ヘッダーが必須。
 * Spring のデフォルト RestClient は chunked 転送のため 411 エラーになる。
 * Apache HTTP Client 5 (HttpComponentsClientHttpRequestFactory) は
 * Content-Length を自動付与するため、この問題を解消できる。
 */
@Configuration
public class AiConfig {

    @Bean
    @Primary  // ← Spring AI が複数の RestClient.Builder から確実にこちらを選ぶ
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder()
                .requestFactory(new HttpComponentsClientHttpRequestFactory());
    }
}
