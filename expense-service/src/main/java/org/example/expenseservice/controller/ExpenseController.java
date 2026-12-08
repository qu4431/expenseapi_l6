package org.example.expenseservice.controller;

import io.grpc.StatusRuntimeException;
import jakarta.validation.Valid;
import org.example.expenseservice.dto.*;
import org.example.expenseservice.model.Category;
import org.example.expenseservice.model.Currency;
import org.example.expenseservice.model.Record;
import org.example.expenseservice.repository.CategoryRepository;
import org.example.expenseservice.repository.CurrencyRepository;
import org.example.expenseservice.repository.RecordRepository;
import org.example.expenseservice.security.AuthUser;
import org.example.grpc.auth.AuthServiceGrpc;
import org.example.grpc.auth.UserRequest;
import org.example.grpc.auth.UserResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
public class ExpenseController {

    private final CategoryRepository categoryRepository;
    private final RecordRepository recordRepository;
    private final CurrencyRepository currencyRepository;
    private final AuthServiceGrpc.AuthServiceBlockingStub authStub;

    public ExpenseController(
            CategoryRepository categoryRepository,
            RecordRepository recordRepository,
            CurrencyRepository currencyRepository,
            AuthServiceGrpc.AuthServiceBlockingStub authStub
    ) {
        this.categoryRepository = categoryRepository;
        this.recordRepository = recordRepository;
        this.currencyRepository = currencyRepository;
        this.authStub = authStub;
    }

    @GetMapping("/healthz/live")
    public ResponseEntity<?> liveness() {
        return ResponseEntity.ok(Map.of(
                "status", "alive",
                "service", "expense-service",
                "timestamp", Instant.now().toString()
        ));
    }

    @GetMapping("/healthz/ready")
    public ResponseEntity<?> readiness() {
        try {
            currencyRepository.count();
            return ResponseEntity.ok(Map.of(
                    "status", "ready",
                    "service", "expense-service",
                    "timestamp", Instant.now().toString()
            ));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "status", "unavailable",
                    "service", "expense-service",
                    "timestamp", Instant.now().toString()
            ));
        }
    }

    @GetMapping("/currency")
    public List<CurrencyResponse> getCurrencies() {
        return currencyRepository.findAll().stream()
                .map(CurrencyResponse::from)
                .toList();
    }

    @PostMapping("/currency")
    public ResponseEntity<CurrencyResponse> createCurrency(@Valid @RequestBody CurrencyRequest body) {
        String normalizedCode = body.code().trim().toUpperCase(Locale.ROOT);
        if (currencyRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Currency with code '" + normalizedCode + "' already exists");
        }
        Currency saved = currencyRepository.save(new Currency(normalizedCode, body.rate()));
        return ResponseEntity.status(HttpStatus.CREATED).body(CurrencyResponse.from(saved));
    }

    @DeleteMapping("/currency/{currencyId}")
    public ResponseEntity<Void> deleteCurrency(@PathVariable Long currencyId) {
        if (!currencyRepository.existsById(currencyId)) {
            return ResponseEntity.notFound().build();
        }
        currencyRepository.deleteById(currencyId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/category")
    public List<CategoryResponse> getCategories(@AuthenticationPrincipal AuthUser auth) {
        List<Category> list = auth.isUser()
                ? categoryRepository.findByUserIdIsNullOrUserId(auth.id())
                : categoryRepository.findAll();

        return list.stream().map(CategoryResponse::from).toList();
    }

    @PostMapping("/category/global")
    public ResponseEntity<CategoryResponse> createGlobalCategory(@Valid @RequestBody CategoryRequest body) {
        Category saved = categoryRepository.save(new Category(body.name().trim(), null));
        return ResponseEntity.status(HttpStatus.CREATED).body(CategoryResponse.from(saved));
    }

    @PostMapping("/category")
    public ResponseEntity<CategoryResponse> createPersonalCategory(
            @Valid @RequestBody CategoryRequest body,
            @AuthenticationPrincipal AuthUser auth
    ) {
        Category saved = categoryRepository.save(new Category(body.name().trim(), auth.id()));
        return ResponseEntity.status(HttpStatus.CREATED).body(CategoryResponse.from(saved));
    }

    @DeleteMapping("/category/{categoryId}")
    public ResponseEntity<Void> deleteCategory(
            @PathVariable Long categoryId,
            @AuthenticationPrincipal AuthUser auth
    ) {
        if (auth.isAuditor()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Auditor cannot delete categories");
        }

        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));

        if (auth.isUser()) {
            if (category.getUserId() == null) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only admin can delete global categories");
            }
            if (!category.getUserId().equals(auth.id())) {
                return ResponseEntity.notFound().build();
            }
        }

        categoryRepository.delete(category);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/record")
    public ResponseEntity<RecordResponse> createRecord(
            @Valid @RequestBody RecordRequest body,
            @AuthenticationPrincipal AuthUser auth
    ) {
        if (auth.isAuditor()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Auditor cannot create records");
        }

        Long targetUserId;
        if (auth.isUser()) {
            if (body.userId() != null && !body.userId().equals(auth.id())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot create record for another user");
            }
            targetUserId = auth.id();
        } else {
            targetUserId = body.userId() != null ? body.userId() : auth.id();
        }

        UserResponse remoteUser;
        try {
            remoteUser = authStub.validateUser(
                    UserRequest.newBuilder().setUserId(targetUserId).build()
            );
        } catch (StatusRuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ex.getStatus().getDescription());
        }

        if (!remoteUser.getExists()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }

        Category category = categoryRepository.findById(body.categoryId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));

        if (category.getUserId() != null && !category.getUserId().equals(targetUserId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found");
        }

        Currency currency;
        if (body.currencyCode() != null && !body.currencyCode().isBlank()) {
            currency = currencyRepository.findByCodeIgnoreCase(body.currencyCode().trim())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Currency '" + body.currencyCode().trim() + "' not found"
                    ));
        } else if (remoteUser.getDefaultCurrencyId() > 0) {
            currency = currencyRepository.findById(remoteUser.getDefaultCurrencyId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Default currency not found"));
        } else {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Currency code is not provided and user has no default currency set"
            );
        }

        Instant timestamp = body.createdAt() != null ? body.createdAt() : Instant.now();
        Record saved = recordRepository.save(new Record(targetUserId, category, currency, timestamp, body.amount()));
        return ResponseEntity.status(HttpStatus.CREATED).body(RecordResponse.from(saved));
    }

    @GetMapping("/record/{recordId}")
    public ResponseEntity<RecordResponse> getRecord(
            @PathVariable Long recordId,
            @AuthenticationPrincipal AuthUser auth
    ) {
        Record record = recordRepository.findById(recordId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found"));

        if (auth.isUser() && !record.getUserId().equals(auth.id())) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(RecordResponse.from(record));
    }

    @DeleteMapping("/record/{recordId}")
    public ResponseEntity<Void> deleteRecord(
            @PathVariable Long recordId,
            @AuthenticationPrincipal AuthUser auth
    ) {
        if (auth.isAuditor()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Auditor cannot delete records");
        }

        Record record = recordRepository.findById(recordId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found"));

        if (auth.isUser() && !record.getUserId().equals(auth.id())) {
            return ResponseEntity.notFound().build();
        }

        recordRepository.delete(record);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/record")
    public List<RecordResponse> getRecords(
            @RequestParam(name = "user_id", required = false) Long userId,
            @RequestParam(name = "category_id", required = false) Long categoryId,
            @AuthenticationPrincipal AuthUser auth
    ) {
        if (userId == null && categoryId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "At least one query parameter ('user_id' or 'category_id') is required for filtration"
            );
        }

        Long effectiveUserId = userId;
        if (auth.isUser()) {
            if (userId != null && !userId.equals(auth.id())) {
                return List.of();
            }
            effectiveUserId = auth.id();
        }

        List<Record> found;
        if (effectiveUserId != null && categoryId != null) {
            found = recordRepository.findByUserIdAndCategoryId(effectiveUserId, categoryId);
        } else if (effectiveUserId != null) {
            found = recordRepository.findByUserId(effectiveUserId);
        } else {
            found = recordRepository.findByCategoryId(categoryId);
        }

        return found.stream().map(RecordResponse::from).toList();
    }
}
