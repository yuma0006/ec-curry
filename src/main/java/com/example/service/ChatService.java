package com.example.service;

import com.example.domain.Topping;
import com.example.repository.ToppingRepository;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * AIチャット機能のサービスクラス
 */
@Service
public class ChatService {

    private final ChatClient chatClient;
    private final ToppingRepository toppingRepository;

    // セッションIDごとに会話履歴を保持するMap
    private final ConcurrentHashMap<String, ChatMemory> memoryMap
            = new ConcurrentHashMap<>();

    public ChatService(ChatClient.Builder chatClientBuilder,
                       ToppingRepository toppingRepository) {
        this.chatClient = chatClientBuilder.build();
        this.toppingRepository = toppingRepository;
    }

    /**
     * チャット結果を保持するRecord（sessionId + reply をセットで返す）
     */
    public record ChatResult(String sessionId, String reply) {}

    /**
     * AIにメッセージを送り、返答を返す
     *
     * @param sessionId       会話セッションID（nullの場合は自動生成）
     * @param userMessage     ユーザーの発言
     * @param itemName        表示中の商品名
     * @param itemDescription 表示中の商品説明
     * @return ChatResult（sessionId + AIの返答テキスト）
     */
    public ChatResult chat(String sessionId, String userMessage,
                           String itemName, String itemDescription) {

        // nullまたは空の場合はUUIDを生成（ConcurrentHashMapはnullキー禁止）
        if (sessionId == null || sessionId.isBlank()) {
            sessionId = UUID.randomUUID().toString();
        }

        // セッションIDに対応した会話履歴を取得（なければ新規作成）
        ChatMemory memory = memoryMap.computeIfAbsent(sessionId, id ->
                MessageWindowChatMemory.builder()
                        .chatMemoryRepository(new InMemoryChatMemoryRepository())
                        .maxMessages(10)
                        .build()
        );

        // DBからトッピング一覧を取得してテキスト化
        String toppingInfo = buildToppingInfo();

        // システムプロンプト：AIのキャラクター・知識を定義
        String systemPrompt = """
                あなたはらくらくカレーECサイトのアシスタントです。
                お客様がカレーや商品について質問した際に、丁寧に日本語でお答えください。
                
                【現在表示中の商品】
                商品名：%s
                商品説明：%s
                
                【トッピング一覧】
                %s
                
                回答は簡潔に2〜3文でまとめてください。
                わからないことは「申し訳ありません、その情報はお答えできません」と答えてください。
                """.formatted(itemName, itemDescription, toppingInfo);

        // 会話履歴を引き継ぎながらAIに問い合わせ
        String reply = chatClient.prompt()
                .advisors(MessageChatMemoryAdvisor.builder(memory)
                        .conversationId(sessionId)
                        .build())
                .system(systemPrompt)
                .user(userMessage)
                .call()
                .content();

        return new ChatResult(sessionId, reply);
    }

    /**
     * 指定セッションの会話履歴をリセットする
     *
     * @param sessionId リセット対象のセッションID
     */
    public void clearSession(String sessionId) {
        if (sessionId != null) {
            memoryMap.remove(sessionId);
        }
    }

    /**
     * トッピング一覧をプロンプト用テキストに変換する
     */
    private String buildToppingInfo() {
        List<Topping> toppings = toppingRepository.findAllTopping();
        return toppings.stream()
                .map(t -> "%s: Mサイズ %d円 / Lサイズ %d円"
                        .formatted(t.getName(), t.getPriceM(), t.getPriceL()))
                .collect(Collectors.joining("\n"));
    }
}
