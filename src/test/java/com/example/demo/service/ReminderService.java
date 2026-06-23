package com.example.demo.service;

import com.example.demo.model.entity.Task;
import com.example.demo.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import java.util.List;



@Service
@RequiredArgsConstructor
@Slf4j
public class ReminderService {

    private final TaskRepository taskRepository;

    // Ссылка на бота (устанавливается при инициализации)
    private TelegramLongPollingBot bot;

    /**
     * Проверяем задачи каждую минуту
     */
    @Scheduled(cron = "0 * * * * *") // Каждую минуту
    public void checkReminders() {
        log.info("🔔 Проверка напоминаний...");

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime from = now.minusMinutes(1);
        LocalDateTime to = now.plusMinutes(1);

        // Находим задачи, у которых дедлайн в ближайшие 2 минуты
        List<Task> tasksToRemind = taskRepository.findByCompletedFalseAndDueDateBetween(from, to);

        for (Task task : tasksToRemind) {
            sendReminder(task);
        }

        if (!tasksToRemind.isEmpty()) {
            log.info("Отправлено {} напоминаний", tasksToRemind.size());
        }
    }

    private void sendReminder(Task task) {
        log.info("📢 Отправка напоминания для задачи {}: {}", task.getId(), task.getDescription());

        String message = String.format(
                "⏰ Напоминание о задаче!\n\n" +
                        "📝 %s\n" +
                        "⏱ Время: %s",
                task.getDescription(),
                formatDateTime(task.getDueDate())
        );

        // Отправляем уведомление через бота
        if (bot != null) {
            SendMessage sendMessage = new SendMessage();
            sendMessage.setChatId(task.getChatId().toString());
            sendMessage.setText(message);

            try {
                bot.execute(sendMessage);
            } catch (TelegramApiException e) {
                log.error("Ошибка отправки напоминания: {}", e.getMessage());
            }
        }
    }

    private String formatDateTime(LocalDateTime dateTime) {
        return dateTime.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
    }

    // Метод для установки бота (вызовем из BotInitializer)
    public void setBot(TelegramLongPollingBot bot) {
        this.bot = bot;
    }
}