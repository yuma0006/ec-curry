package com.example.controller;

import com.example.service.ChatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/**
 * AIチャット機能のRestControllerクラス
 * /api/chat への POST リクエストを受け取り、AIの返答をJSONで返す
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
     *   sessionId       : 会話セッションID（省略時は自動生成）
     *   message         : ユーザーの発言（必須）
     *   itemName        : 表示中の商品名（省略可）
     *   itemDescription : 表示中の商品説明（省略可）
     *
     * レスポンスボディ（JSON）:
     *   reply     : AIの返答テキスト
     *   sessionId : セッションID（次回リクエスト時に引き継ぐ）
     *
     * @param body リクエストボディ
     * @return AIの返答
     */
    @PostMapping
    public ResponseEntity<Map<String, String>> chat(
            @RequestBody Map<String, String> body) {

        String sessionId = body.getOrDefault("sessionId",
                UUID.randomUUID().toString());
        String message = body.get("message");
        String itemName = body.getOrDefault("itemName", "");
        String itemDescription = body.getOrDefault("itemDescription", "");

        log.info("チャットリクエスト: sessionId={}, message={}", sessionId, message);

        // メッセージが空の場合はエラーを返す
        if (message == null || message.isBlank()) {
            log.warn("メッセージが空のリクエスト: sessionId={}", sessionId);
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "メッセージが空です"));
        }

        String reply = chatService.chat(sessionId, message, itemName, itemDescription);

        log.info("チャットレスポンス: sessionId={}, reply={}", sessionId, reply);

        return ResponseEntity.ok(Map.of(
                "reply", reply,
                "sessionId", sessionId
        ));
    }

    /**
     * 指定セッションの会話履歴をリセットする
     *
     * リクエストボディ（JSON）:
     *   sessionId : リセット対象のセッションID
     *
     * @param body リクエストボディ
     * @return リセット完了メッセージ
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
