package com.example.demo.bot;


import lombok.extern.slf4j.Slf4j;
import com.example.demo.model.entity.Task;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import com.example.demo.service.TaskService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
@Slf4j
public class TaskManagerBot extends TelegramLongPollingBot {

    private final String botUsername;

    @Autowired
    private TaskService taskService;

    public TaskManagerBot(String botToken, String botUsername) {
        super(botToken);
        this.botUsername = botUsername;
    }

    @Override
    public String getBotUsername() {
        return botUsername;
    }

    @Override
    public void onUpdateReceived(Update update) {
        // Обработка текстовых сообщений
        if (update.hasMessage() && update.getMessage().hasText()) {
            Long chatId = update.getMessage().getChatId();
            String messageText = update.getMessage().getText();

            log.info("Получено сообщение от {}: {}", chatId, messageText);
            handleCommand(chatId, messageText);
        }

        // Обработка нажатий на inline-кнопки
        if (update.hasCallbackQuery()) {
            Long chatId = update.getCallbackQuery().getMessage().getChatId();
            String callbackData = update.getCallbackQuery().getData();
            Long messageId = Long.valueOf(update.getCallbackQuery().getMessage().getMessageId());

            log.info("Получен callback от {}: {}", chatId, callbackData);
            handleCallback(chatId, callbackData, messageId);
        }
    }

    private void handleCommand(Long chatId, String messageText) {
        String response;

        if (messageText.startsWith("/")) {
            response = processCommand(chatId, messageText);
        } else {
            response = "Я понимаю только команды. Напиши /help для списка команд.";
        }

        sendMessage(chatId, response);
    }

    private String processCommand(Long chatId, String messageText) {
        String[] parts = messageText.split(" ", 2);
        String command = parts[0];
        String args = parts.length > 1 ? parts[1] : "";

        switch (command) {
            case "/start":
                return getStartMessage();

            case "/help":
                return getHelpMessage();

            case "/add":
                return addTask(chatId, args);

            case "/list":
                listTasks(chatId);
                return "";  // Пустая строка, чтобы показать, что команда обработана

            case "/done":
                return completeTask(chatId, args);

            case "/delete":
                return deleteTask(chatId, args);

            case "/stats":
                return taskService.getStats(chatId);

            case "/remind":
                return remindTask(chatId, args);

            default:
                return "Неизвестная команда. Напиши /help для списка команд.";
        }
    }

    private String getStartMessage() {
        return "👋 Привет! Я бот для управления задачами.\n\n" +
                "Напиши /help, чтобы узнать, что я умею!";
    }

    private String getHelpMessage() {
        return "📋 Доступные команды:\n\n" +
                "/add <описание> — добавить задачу\n" +
                "/list — показать все задачи\n" +
                "/done <номер> — отметить задачу выполненной\n" +
                "/delete <номер> — удалить задачу\n" +
                "/stats — показать статистику\n" +
                "/remind <время> <описание> — создать напоминание\n" +
                "/help — показать эту справку";
    }

    private String addTask(Long chatId, String description) {
        if (description.isEmpty()) {
            return "❌ Укажи описание задачи:\n/add Купить молоко";
        }



        Task task = taskService.createTask(chatId, description);
        return String.format("✅ Задача добавлена!\nID: %d\nОписание: %s",
                task.getId(), task.getDescription());
    }

    private void listTasks(Long chatId) {
        List<Task> tasks = taskService.getAllTasks(chatId);

        if (tasks.isEmpty()) {
            sendMessage(chatId, "📭 У тебя пока нет задач.\nДобавь первую: /add <описание>");
            return;
        }

        String text = buildTasksText(tasks);
        InlineKeyboardMarkup keyboard = buildInlineKeyboard(tasks);

        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText(text);
        message.setReplyMarkup(keyboard);

        try {
            execute(message);
        } catch (TelegramApiException e) {
            log.error("Ошибка отправки сообщения: {}", e.getMessage());
        }
    }

    private String completeTask(Long chatId, String args) {
        if (args.isEmpty()) {
            return "❌ Укажи номер задачи:\n/done 1";
        }

        try {
            Long taskId = Long.parseLong(args);
            boolean success = taskService.completeTask(chatId, taskId);

            if (success) {
                return "✅ Задача отмечена как выполненная!";
            } else {
                return "❌ Задача не найдена.";
            }
        } catch (NumberFormatException e) {
            return "❌ Неверный формат. Укажи номер задачи числом:\n/done 1";
        }
    }

    private String deleteTask(Long chatId, String args) {
        if (args.isEmpty()) {
            return "❌ Укажи номер задачи:\n/delete 1";
        }

        try {
            Long taskId = Long.parseLong(args);
            boolean success = taskService.deleteTask(chatId, taskId);

            if (success) {
                return "🗑 Задача удалена!";
            } else {
                return "❌ Задача не найдена.";
            }
        } catch (NumberFormatException e) {
            return "❌ Неверный формат. Укажи номер задачи числом:\n/delete 1";
        }
    }

    private void sendMessage(Long chatId, String text) {
        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText(text);

        try {
            execute(message);
        } catch (TelegramApiException e) {
            log.error("Ошибка отправки сообщения: {}", e.getMessage());
        }
    }
    private String remindTask(Long chatId, String args) {
        // Формат: /remind 15:30 Купить молоко
        // Или: /remind 2024-06-22 15:30 Купить молоко

        if (args.isEmpty()) {
            return "❌ Укажи время и описание:\n/remind 15:30 Купить молоко";
        }

        try {
            // Парсим время (простой формат: HH:mm)
            String[] parts = args.split(" ", 2);
            String timeStr = parts[0];
            String description = parts.length > 1 ? parts[1] : "";

            if (description.isEmpty()) {
                return "❌ Укажи описание задачи";
            }

            // Парсим время
            java.time.LocalTime time = java.time.LocalTime.parse(timeStr);
            LocalDateTime dueDate = LocalDateTime.now()
                    .withHour(time.getHour())
                    .withMinute(time.getMinute());

            // Если время уже прошло сегодня, ставим на завтра
            if (dueDate.isBefore(LocalDateTime.now())) {
                dueDate = dueDate.plusDays(1);
            }

            // Создаем задачу
            Task task = taskService.createTaskWithDueDate(chatId, description, dueDate);

            return String.format(
                    "✅ Напоминание создано!\n" +
                            "📝 %s\n" +
                            "⏰ Напомню: %s",
                    task.getDescription(),
                    formatDateTime(task.getDueDate())
            );

        } catch (Exception e) {
            return "❌ Ошибка формата. Пример:\n/remind 15:30 Купить молоко";
        }
    }

    private String formatDateTime(LocalDateTime dateTime) {
        return dateTime.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
    }

    private void handleCallback(Long chatId, String callbackData, Long messageId) {
        String response;

        // Формат callbackData: "done:1" или "delete:1"
        String[] parts = callbackData.split(":");
        String action = parts[0];
        Long taskId = Long.parseLong(parts[1]);

        switch (action) {
            case "done":
                boolean completed = taskService.completeTask(chatId, taskId);
                response = completed ? "✅ Задача отмечена как выполненная!" : "❌ Задача не найдена.";
                break;

            case "delete":
                boolean deleted = taskService.deleteTask(chatId, taskId);
                response = deleted ? "🗑 Задача удалена!" : " Задача не найдена.";
                break;

            default:
                response = " Неизвестное действие";
        }

        // Отправляем уведомление
        sendMessage(chatId, response);

        // Обновляем сообщение с кнопками
        try {
            updateMessageWithButtons(chatId, messageId);
        } catch (Exception e) {
            log.error("Ошибка обновления сообщения: {}", e.getMessage());
        }
    }
    private void updateMessageWithButtons(Long chatId, Long messageId) {
        List<Task> tasks = taskService.getAllTasks(chatId);

        if (tasks.isEmpty()) {
            return;
        }

        // Создаем клавиатуру
        InlineKeyboardMarkup keyboard = buildInlineKeyboard(tasks);

        // Формируем текст сообщения
        String text = buildTasksText(tasks);

        // Обновляем сообщение
        EditMessageText editMessage = new EditMessageText();
        editMessage.setChatId(chatId.toString());
        editMessage.setMessageId(messageId.intValue());
        editMessage.setText(text);
        editMessage.setReplyMarkup(keyboard);

        try {
            execute(editMessage);
        } catch (TelegramApiException e) {
            log.error("Ошибка обновления сообщения: {}", e.getMessage());
        }
    }
    private InlineKeyboardMarkup buildInlineKeyboard(List<Task> tasks) {
        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        for (Task task : tasks) {
            if (!task.getCompleted()) {
                List<InlineKeyboardButton> row = new ArrayList<>();

                // Кнопка "Выполнено"
                InlineKeyboardButton doneButton = new InlineKeyboardButton();
                doneButton.setText("✅ Выполнено");
                doneButton.setCallbackData("done:" + task.getId());

                // Кнопка "Удалить"
                InlineKeyboardButton deleteButton = new InlineKeyboardButton();
                deleteButton.setText("🗑 Удалить");
                deleteButton.setCallbackData("delete:" + task.getId());

                row.add(doneButton);
                row.add(deleteButton);
                rows.add(row);
            }
        }

        markup.setKeyboard(rows);
        return markup;
    }

    private String buildTasksText(List<Task> tasks) {
        StringBuilder sb = new StringBuilder("📝 Твои задачи:\n\n");

        for (Task task : tasks) {
            String status = task.getCompleted() ? "✅" : "⏳";
            sb.append(String.format("%s [%d] %s\n",
                    status, task.getId(), task.getDescription()));
        }

        return sb.toString();
    }
}
