package org.example.expenseservice.repository;

import org.example.expenseservice.model.Record;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RecordRepository extends JpaRepository<Record, Long> {
    List<Record> findByUserId(Long userId);
    List<Record> findByCategoryId(Long categoryId);
    List<Record> findByUserIdAndCategoryId(Long userId, Long categoryId);
}
