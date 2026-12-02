package com.sleep.system.common;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.deepseek.DeepSeekChatModel;
import org.springframework.ai.deepseek.DeepSeekChatOptions;
import org.springframework.ai.deepseek.api.DeepSeekApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring AI 配置：DeepSeek 对话模型与 ChatClient
 */
@Configuration
public class AiConfig {

    @Bean
    public DeepSeekApi deepSeekApi(@Value("${sleep.ai.deepseek.api-key:}") String apiKey,
                                   @Value("${sleep.ai.deepseek.base-url:https://api.deepseek.com}") String baseUrl) {
        if (apiKey == null || apiKey.isBlank()) {
            System.err.println("[AI] 未检测到 DEEPSEEK_API，请检查项目根目录的 .env.local");
            apiKey = "missing-api-key";
        }
        return DeepSeekApi.builder()
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .build();
    }

    @Bean
    public DeepSeekChatModel deepSeekChatModel(DeepSeekApi deepSeekApi,
                                               @Value("${sleep.ai.deepseek.model:deepseek-chat}") String model,
                                               @Value("${sleep.ai.deepseek.temperature:0.4}") Double temperature) {
        DeepSeekChatOptions options = DeepSeekChatOptions.builder()
                .model(model)
                .temperature(temperature)
                .build();
        return DeepSeekChatModel.builder()
                .deepSeekApi(deepSeekApi)
                .defaultOptions(options)
                .build();
    }

    @Bean
    public ChatClient chatClient(DeepSeekChatModel deepSeekChatModel) {
        return ChatClient.builder(deepSeekChatModel).build();
    }
}
