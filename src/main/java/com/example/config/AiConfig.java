package com.example.config;

// Apache HttpClient5（httpclient5）のクライアント生成クラス
// Content-Lengthヘッダーを自動的に付けてHTTPリクエストを送れる
import org.apache.hc.client5.http.impl.classic.HttpClients;

// Spring BootがRestClientを作るときに設定をカスタマイズするためのインターフェース
// アプリ全体のRestClientにまとめて設定を適用できる
import org.springframework.boot.web.client.RestClientCustomizer;

// このメソッドの戻り値をSpringのBean（部品）として登録するアノテーション
import org.springframework.context.annotation.Bean;

// このクラスがSpringの設定クラスであることを示すアノテーション
import org.springframework.context.annotation.Configuration;

// HttpComponentsClientHttpRequestFactory：httpclient5をRestClientに組み込むためのアダプタークラス
// RestClientがHTTPリクエストを送る際の「送り方」を定義する
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;

/**
 * Spring AI（OpenAI API呼び出し）のHTTPクライアント設定クラス
 *
 * 【なぜこの設定が必要か】
 * Spring BootのデフォルトのHTTPクライアントは「chunked転送」を使うため、
 * Content-Lengthヘッダーを付けずにリクエストを送ってしまう。
 * OpenAI APIはContent-Lengthが必須なので、HTTP 411エラーが発生する。
 * この設定でhttpclient5を使うよう切り替え、Content-Lengthを自動付与させる。
 */
@Configuration
public class AiConfig {

    /**
     * アプリ全体のRestClientにhttpclient5を適用するBean
     *
     * RestClientCustomizerはSpring Bootが内部でRestClientを作るときに
     * 自動的に呼び出されるカスタマイズ用インターフェース。
     * ここで設定した内容がSpring AIのAPIリクエストにも適用される。
     */
    @Bean
    public RestClientCustomizer restClientCustomizer() {
        // builderはRestClient.Builderのこと
        // ラムダ式「builder -> 〇〇」で「builderにこの設定を適用する」という意味
        return builder -> builder.requestFactory(

            // HttpComponentsClientHttpRequestFactory：
            // 「httpclient5を使ってHTTPリクエストを送る」という設定のセット
            new HttpComponentsClientHttpRequestFactory(

                // HttpClients.createDefault()：
                // デフォルト設定のhttpclient5インスタンスを生成する
                // Content-Lengthヘッダーを自動で計算・付与してくれる
                HttpClients.createDefault()
            )
        );
    }
}
