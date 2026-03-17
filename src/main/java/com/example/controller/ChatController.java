package com.example.controller;

import com.example.service.ChatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * AIチャット機能のRestControllerクラス
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    /**
     * チャットメッセージを受け取り、AIの返答を返す
     *
     * リクエストボディ（JSON）:
     *   sessionId       : 会話セッションID（省略・null可）
     *   message         : ユーザーの発言（必須）
     *   itemName        : 表示中の商品名（省略可）
     *   itemDescription : 表示中の商品説明（省略可）
     *
     * レスポンスボディ（JSON）:
     *   reply     : AIの返答テキスト
     *   sessionId : セッションID（次回リクエスト時に引き継ぐ）
     */
    @PostMapping
    public ResponseEntity<Map<String, String>> chat(
            @RequestBody Map<String, String> body) {

        String sessionId = body.get("sessionId");   // nullのままOK（Service側で生成）
        String message = body.get("message");
        String itemName = body.getOrDefault("itemName", "");
        String itemDescription = body.getOrDefault("itemDescription", "");

        log.info("チャットリクエスト: sessionId={}, message={}", sessionId, message);

        if (message == null || message.isBlank()) {
            log.warn("メッセージが空のリクエスト: sessionId={}", sessionId);
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "メッセージが空です"));
        }

        ChatService.ChatResult result = chatService.chat(
                sessionId, message, itemName, itemDescription);

        log.info("チャットレスポンス: sessionId={}, reply={}",
                result.sessionId(), result.reply());

        return ResponseEntity.ok(Map.of(
                "reply", result.reply(),
                "sessionId", result.sessionId()
        ));
    }

    /**
     * 指定セッションの会話履歴をリセットする
     */
    @PostMapping("/reset")
    public ResponseEntity<Map<String, String>> reset(
            @RequestBody Map<String, String> body) {

        String sessionId = body.get("sessionId");
        if (sessionId != null) {
            chatService.clearSession(sessionId);
            log.info("会話履歴リセット: sessionId={}", sessionId);
        }
        return ResponseEntity.ok(Map.of("status", "reset"));
    }
}
