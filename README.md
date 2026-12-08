## Expense Tracker RESTful API

Мікросервісна система обліку витрат на базі **Spring Boot**, побудована за патерном **Database-per-Service** із міжсервісною взаємодією через **gRPC** (`:proto`), безсесійною **JWT**-аутентифікацією, хешуванням паролів за стандартом **Argon2**, рольовою моделлю контролю доступу (**RBAC**), збереженням даних у **PostgreSQL 16** через **Spring Data JPA**, міграціями **Flyway**, DTO-валідацією, автотестами у **GitHub Actions CI** та колекцією запитів у форматі **Bruno OpenCollection**.

---

### Архітектура проєкту

Проєкт організовано як багатомодульну збірку Gradle:

- **`user-service`** (`HTTP :8080`, `gRPC :50051`) — реєстрація та аутентифікація користувачів (JWT + Argon2), керування профілями, ролями та валютами; виступає gRPC-сервером для перевірки користувачів і їхніх налаштувань валют.
- **`expense-service`** (`HTTP :8081`) — керування категоріями та записами витрат; взаємодіє з `user-service` через gRPC-клієнт для валідації користувачів та отримання валюти за замовчуванням.
- **`proto`** — спільний модуль із `.proto`-контрактами та згенерованими gRPC/Protobuf-класами.
- **`user-db` та `expense-db`** — ізольовані екземпляри **PostgreSQL 16** для кожного мікросервісу з незалежними міграціями **Flyway**.

---

### Спостережуваність (Observability Stack)

Система інструментована за стандартом **CNCF OpenTelemetry** та включає повний стек моніторингу:

- **OpenTelemetry Collector** (`4317` gRPC / `4318` HTTP) — прийом, агрегація та маршрутизація трейсів і метрик;
- **Jaeger UI** (`http://localhost:16686`) — розподілене трасування запитів між `expense-service` та `user-service` із передачею **W3C Trace Context** через HTTP та gRPC Metadata;
- **Prometheus** (`http://localhost:9090`) — збір системних та бізнес-метрик (`expenses_created_total`, `users_registered_total`, `expense_creation_duration_milliseconds`);
- **Grafana** (`http://localhost:3000`, логін/пароль: `admin` / `admin`) — візуалізація метрик із автоматичним розгортанням джерел даних та дашборду (`monitoring/grafana/dashboards/expense_dashboard.json`) через **Grafana Provisioning**;
- **Кореляційне JSON-логування** — обидва сервіси виводять логи у структурованому форматі JSON (`LogstashEncoder`) з автоматичною прив'язкою `trace_id` та `span_id` із контексту OpenTelemetry.

___

### Вимоги до запуску

Для збірки та запуску застосунку на локальній машині необхідні:

- Java Development Kit **25**
- **Docker Compose** (для запуску PostgreSQL)
- API-клієнт **Bruno**

### Встановлення та запуск програми

Клонуйте репозиторій та перейдіть у директорію проєкту:

```sh
git clone https://github.com/qu4431/expenseapi_l5.git
cd expenseapi_l5
```

Зберіть образи та запустіть обидва мікросервіси разом із базами даних PostgreSQL:

```sh
docker compose up --build -d
```

Після запуску сервіси будуть доступні за адресами:
- **`user-service` (REST API):** `http://localhost:8080`
- **`user-service` (gRPC):** `localhost:50051`
- **`expense-service` (REST API):** `http://localhost:8081`

#### Варіант 2. Локальний запуск для розробки

Підніміть лише контейнери баз даних:

```sh
docker compose up -d user-db expense-db
```

Запустіть обидва мікросервіси в окремих терміналах:

*Linux / macOS*:
```sh
./gradlew :user-service:bootRun
./gradlew :expense-service:bootRun
```

*Windows*:
```sh
gradlew.bat :user-service:bootRun
gradlew.bat :expense-service:bootRun
```

Або запустіть головні класи `UserServiceApplication` та `ExpenseServiceApplication` безпосередньо з IDE.

---

### Аутентифікація та рольова модель (RBAC)

1. Після реєстрації (`POST /register` на `user-service`) пароль зберігається у базі даних у вигляді криптографічного хешу **Argon2**, а користувачеві автоматично призначається роль `user`.
2. Після входу (`POST /login` на `user-service`) сервер повертає JWT Access Token із зашифрованими у Claims ідентифікатором користувача та роллю.
3. Обидва сервіси (`user-service` та `expense-service`) валідують JWT самостійно. Для доступу до захищених ендпоінтів передавайте токен у заголовку:
   ```http
   Authorization: Bearer <access_token>
   ```
   Запити без валідного токена повертають `401 Unauthorized`.

#### Матриця ролей доступу

| Роль | Права доступу |
|------|---------------|
| `user` | Створення та перегляд власних витрат і персональних категорій, перегляд глобальних категорій та валют, перегляд власного профілю. Спроба доступу до чужих записів повертає `404 Not Found`, до адміністративних ендпоінтів — `403 Forbidden`. |
| `auditor` | Режим «тільки для читання» (Read-Only): перегляд списку всіх користувачів, профілів, категорій та фільтрація витрат за будь-якими користувачами. Спроба створення, зміни або видалення даних повертає `403 Forbidden`. |
| `admin` | Повний доступ: створення та видалення глобальних категорій, керування валютами, зміна ролей користувачів, видалення будь-яких облікових записів, категорій і записів витрат. |

---

### Основні можливості та ендпоінти

Обидва сервіси дотримуються стандартної семантики HTTP-статус-кодів (`200 OK`, `201 Created`, `204 No Content`, `400 Bad Request`, `401 Unauthorized`, `403 Forbidden`, `404 Not Found`, `503 Service Unavailable`). Усі JSON-поля серіалізуються у форматі `snake_case`.

#### User Service (`http://localhost:8080`)

**Аутентифікація та стан сервісу (публічні):**
- `POST /register` — реєстрація користувача (`{"username": "roman", "password": "StrongPassword123", "default_currency_id": 1}`).
- `POST /login` — аутентифікація та отримання JWT (`{"username": "roman", "password": "StrongPassword123"}`).
- `GET /healthz/live` — перевірка життєздатності сервісу (`status: "alive"` та поточний `timestamp`).
- `GET /healthz/ready` — перевірка готовності сервісу та з'єднання з `user-db` (`status: "ready"`).

**Валюти (`Currency`):**
- `GET /currency` — отримати список усіх доступних валют (доступно всім авторизованим ролям).
- `POST /currency` — створити нову валюту (`{"code": "PLN", "rate": 10.25}`) *(тільки `admin`)*.
- `DELETE /currency/{currency_id}` — видалити валюту за ID *(тільки `admin`)*.

**Користувачі (`User`):**
- `GET /users` — отримати список усіх користувачів *(доступно `auditor` та `admin`)*.
- `GET /user/{user_id}` — отримати профіль користувача (`user` — тільки свій; `auditor` та `admin` — будь-який).
- `PATCH /user/{user_id}/role` — змінити роль користувача (`{"role": "auditor"}`) *(тільки `admin`)*.
- `DELETE /user/{user_id}` — видалити користувача за ID *(тільки `admin`)*.

#### Expense Service (`http://localhost:8081`)

**Стан сервісу (публічні):**
- `GET /healthz/live` — перевірка життєздатності сервісу (`status: "alive"` та поточний `timestamp`).
- `GET /healthz/ready` — перевірка готовності сервісу та з'єднання з `expense-db` (`status: "ready"`).

**Категорії витрат (`Category`):**
- `GET /category` — отримати доступні категорії (`user` бачить глобальні та власні; `auditor` і `admin` — усі).
- `POST /category` — створити персональну категорію поточного користувача (`{"name": "Transport"}`).
- `POST /category/global` — створити глобальну категорію (`{"name": "Food"}`) *(тільки `admin`)*.
- `DELETE /category/{category_id}` — видалити категорію за ID (`user` — лише власну; `admin` — будь-яку).

**Записи витрат (`Record`):**
- `POST /record` — створити новий запис витрати (валюта користувача за замовчуванням підтягується з `user-service` через gRPC):
    - із валютою користувача за замовчуванням: `{"category_id": 1, "amount": 150.50}`;
    - із явним зазначенням валюти: `{"category_id": 1, "amount": 25.00, "currency_code": "USD"}`;
    - поле `created_at` (ISO-8601) підставляється автоматично, якщо не передане клієнтом.
- `GET /record/{record_id}` — отримати запис витрати за ID.
- `DELETE /record/{record_id}` — видалити запис витрати за ID (`user` — тільки власний; `admin` — будь-який).
- `GET /record` — фільтрація записів за query-параметрами:
    - `GET /record?user_id=1` — фільтрація за користувачем;
    - `GET /record?category_id=1` — фільтрація за категорією;
    - `GET /record?user_id=1&category_id=1` — комбінована фільтрація;
    - запит без жодного query-параметра повертає статус `400 Bad Request` з описовим JSON-повідомленням про помилку.

---

### Автоматизоване тестування та CI

Проєкт містить інтеграційні тести, що перевіряють:
- роботу health-ендпоінтів `/healthz/live` та `/healthz/ready` в обох сервісах;
- реєстрацію з хешуванням паролів за допомогою **Argon2** та генерацію **JWT** при вході;
- міжсервісну взаємодію через **gRPC** між `expense-service` та `user-service`;
- повернення `401 Unauthorized` без токена та розмежування прав доступу (`403 Forbidden` / `404 Not Found`) для ролей `user`, `auditor` і `admin`.

Запуск тестів локально (за умови запущених контейнерів `user-db` та `expense-db`):

```sh
./gradlew test
```

У репозиторії налаштовано **GitHub Actions** pipeline (`.github/workflows/ci.yml`), який при кожному `push` та `pull_request` автоматично піднімає бази даних **PostgreSQL 16**, застосовує міграції **Flyway** та запускає набір тестів `./gradlew test`.

---

### Тестування API за допомогою Bruno

У корені репозиторію знаходиться готова колекція запитів у директорії `bruno_collection/`.

1. Відкрийте клієнт **Bruno** та натисніть **Open Collection**.

2. Вкажіть шлях до папки `bruno_collection/` у корені цього проєкту.

3. У правому верхньому куті інтерфейсу **Bruno** оберіть середовище `Local` (містить змінну `baseUrl = http://localhost:8080`).

4. Запустіть тести, натиснувши **Send** або через **Runner**(`expenseapi -> ... -> Run`) для запуску всіх запитів колекції.