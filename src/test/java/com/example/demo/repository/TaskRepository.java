package com.example.demo.repository;



import com.example.demo.model.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByChatId(Long chatId);

    List<Task> findByChatIdAndCompletedFalse(Long chatId);

    Optional<Task> findByIdAndChatId(Long id, Long chatId);

    long countByChatId(Long chatId);

    long countByChatIdAndCompletedTrue(Long chatId);

    List<Task> findByCompletedFalseAndDueDateBetween(
            LocalDateTime from,
            LocalDateTime to
    );
}
