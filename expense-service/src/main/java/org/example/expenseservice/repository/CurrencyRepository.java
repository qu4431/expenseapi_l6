package org.example.expenseservice.repository;

import org.example.expenseservice.model.Currency;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CurrencyRepository extends JpaRepository<Currency, Long> {
    Optional<Currency> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
}
