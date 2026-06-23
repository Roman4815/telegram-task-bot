package com.example.demo.config;



import com.example.demo.bot.TaskManagerBot;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.bots.DefaultBotOptions;

@Configuration
public class TelegramBotConfig {

    @Value("${telegram.bot.token}")
    private String botToken;

    @Value("${telegram.bot.username}")
    private String botUsername;

    @Bean
    public DefaultBotOptions botOptions() {
        // Просто создаем новый экземпляр вместо ApiContext
        return new DefaultBotOptions();
    }

    @Bean
    public TaskManagerBot taskManagerBot() {
        return new TaskManagerBot(botToken, botUsername);
    }
}