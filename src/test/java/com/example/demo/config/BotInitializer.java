package com.example.demo.config;



import com.example.demo.bot.TaskManagerBot;
import com.example.demo.service.ReminderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@Component
@RequiredArgsConstructor
@Slf4j
public class BotInitializer implements CommandLineRunner {

    private final TaskManagerBot bot;
    private final ReminderService reminderService;

    @Override
    public void run(String... args) throws Exception {
        log.info("Запуск бота...");

        try {
            TelegramBotsApi botsApi = new TelegramBotsApi(DefaultBotSession.class);
            botsApi.registerBot(bot);

            // Регистрируем бота в ReminderService
            reminderService.setBot(bot);

            log.info("✅ Бот успешно запущен!");
        } catch (TelegramApiException e) {
            log.error("❌ Ошибка при запуске бота: {}", e.getMessage(), e);
        }
    }
}