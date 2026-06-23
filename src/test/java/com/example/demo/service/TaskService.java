package com.example.demo.service;



import com.example.demo.model.entity.Task;
import com.example.demo.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaskService {

    private final TaskRepository taskRepository;

    @Transactional
    public Task createTask(Long chatId, String description) {
        Task task = Task.builder()
                .chatId(chatId)
                .description(description)
                .build();

        Task saved = taskRepository.save(task);
        log.info("Создана задача {} для пользователя {}", saved.getId(), chatId);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Task> getAllTasks(Long chatId) {
        return taskRepository.findByChatId(chatId);
    }

    @Transactional(readOnly = true)
    public List<Task> getActiveTasks(Long chatId) {
        return taskRepository.findByChatIdAndCompletedFalse(chatId);
    }

    @Transactional
    public boolean completeTask(Long chatId, Long taskId) {
        Optional<Task> taskOpt = taskRepository.findByIdAndChatId(taskId, chatId);

        if (taskOpt.isPresent()) {
            Task task = taskOpt.get();
            task.setCompleted(true);
            taskRepository.save(task);
            log.info("Задача {} отмечена как выполненная", taskId);
            return true;
        }

        return false;
    }

    @Transactional
    public boolean deleteTask(Long chatId, Long taskId) {
        Optional<Task> taskOpt = taskRepository.findByIdAndChatId(taskId, chatId);

        if (taskOpt.isPresent()) {
            taskRepository.delete(taskOpt.get());
            log.info("Задача {} удалена", taskId);
            return true;
        }

        return false;
    }

    @Transactional(readOnly = true)
    public String getStats(Long chatId) {
        long total = taskRepository.countByChatId(chatId);
        long completed = taskRepository.countByChatIdAndCompletedTrue(chatId);
        long active = total - completed;

        return String.format(
                "📊 Статистика:\n" +
                        "Всего задач: %d\n" +
                        "Активных: %d\n" +
                        "Выполнено: %d",
                total, active, completed
        );
    }

    @Transactional
    public Task createTaskWithDueDate(Long chatId, String description, LocalDateTime dueDate) {
        Task task = Task.builder()
                .chatId(chatId)
                .description(description)
                .dueDate(dueDate)
                .build();

        Task saved = taskRepository.save(task);
        log.info("Создана задача {} с напоминанием на {}", saved.getId(), dueDate);
        return saved;
    }
}
