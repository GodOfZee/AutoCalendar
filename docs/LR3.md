# Лабораторная работа №3. Финализация прототипа, паттерны GoF и тестирование

---

## Содержание

1. [Итоговая архитектура реализации](#1-итоговая-архитектура-реализации)
2. [Соответствие и отклонения от разработанной архитектуры](#2-соответствие-и-отклонения-от-разработанной-архитектуры)
3. [Выполнение Must-have требований](#3-выполнение-must-have-требований)
4. [Паттерны GoF в коде](#4-паттерны-gof-в-коде)
5. [UML-диаграммы последовательности](#5-uml-диаграммы-последовательности)
6. [Тестирование](#6-тестирование)
7. [Ручной чек-лист демонстрации](#7-ручной-чек-лист-демонстрации)
8. [Отчёт о работе с агентом](#8-отчёт-о-работе-с-агентом)
9. [Ограничения и дальнейшие шаги](#9-ограничения-и-дальнейшие-шаги)

---

## 1. Итоговая архитектура реализации

### 1.1. Слои и пакеты

Клиент разделён на три слоя по правилу зависимостей ЛР №2: Presentation → Domain, Domain не зависит от Android, Data реализует интерфейсы Domain.

```mermaid
flowchart TD
    subgraph PRES["Presentation"]
        UI["ui/screens + ui/components<br/>Compose, Material 3"]
        VM["AutoCalendarViewModel<br/>состояние экранов, навигация"]
        APP["AutoCalendarApp<br/>when(AppDestination)"]
    end

    subgraph DOM["Domain (без Android)"]
        MODEL["model/Models.kt<br/>Car, Fluid, Replacement, расчёты"]
        UC["domain/usecase<br/>AddCar, AddReplacement, BuildCalendar,<br/>BuildDashboard, BuildExpenses, Backup,<br/>ExportCsv, Reminders"]
        PORTS["domain/repository<br/>CarRepository, SettingsRepository,<br/>ReminderNotifier"]
        STRAT["domain/strategy<br/>IntervalStrategy"]
        FACT["domain/factory<br/>FluidSetFactory"]
        VALID["domain/validation<br/>коды ошибок"]
    end

    subgraph DATA["Data / Platform"]
        REPO["data/local/PersistentCarRepository"]
        CODEC["JsonCarSnapshotCodec +<br/>CarJsonAdapter"]
        STORE["FileCarSnapshotStore<br/>атомарная запись JSON"]
        DS["DataStoreSettingsRepository<br/>Preferences DataStore"]
        BACKUP["JsonBackupCodec"]
        CSV["CsvHistoryFormatter"]
        NOTIF["NotificationReminderNotifier<br/>NotificationManager"]
        WORK["ReminderWorker<br/>WorkManager"]
        DI["di/AppContainer<br/>ручной DI"]
    end

    APP --> UI
    UI --> VM
    VM --> UC
    VM --> PORTS
    UC --> MODEL
    UC --> PORTS
    MODEL --> STRAT
    UC --> FACT
    UC --> VALID
    PORTS -. реализуют .-> REPO
    PORTS -. реализуют .-> DS
    PORTS -. реализуют .-> NOTIF
    REPO --> CODEC
    REPO --> STORE
    UC --> BACKUP
    UC --> CSV
    NOTIF --> WORK
    DI --> REPO
    DI --> DS
    DI --> UC
```

Ключевые каталоги:

| Пакет | Содержимое |
|---|---|
| `model/` | Доменные модели и чистые расчёты: остаток км/дней, срочность, прогресс, форматирование денег и дат |
| `domain/usecase/` | Сценарии: добавление автомобиля и замены, дашборд, календарь, расходы, напоминания, backup/restore, CSV |
| `domain/repository/` | Порты `CarRepository`, `SettingsRepository`, `ReminderNotifier` и модель настроек `AppSettings` |
| `domain/strategy/`, `domain/factory/` | Паттерны Strategy и Factory Method |
| `domain/export/` | Контракт `BackupCodec`, `CsvHistoryFormatter` |
| `data/local/` | JSON-адаптер и кодеки, файловое хранилище, `PersistentCarRepository` |
| `data/settings/` | `DataStoreSettingsRepository` |
| `platform/notification/`, `platform/work/` | Системные уведомления и периодическая задача WorkManager |
| `di/` | `AppContainer` — единая точка сборки графа зависимостей |
| `ui/` | Compose-экраны, компоненты, `AutoCalendarViewModel`, sealed-навигация |

Точка входа: `AutoCalendarApplication.onCreate()` создаёт `AppContainer` и планирует периодическую проверку напоминаний; `MainActivity` запрашивает разрешение `POST_NOTIFICATIONS` на Android 13+ и передаёт контейнер в ViewModel через фабрику.

### 1.2. Поток данных

1. `AutoCalendarViewModel` подписывается на `CarRepository.observeCars()` и `SettingsRepository.settings`.
2. Действие пользователя вызывает use case (например, `AddReplacementUseCase`).
3. Use case проверяет ввод, меняет доменную модель и вызывает `CarRepository.saveCar()`.
4. `PersistentCarRepository` сериализует снимок через `JsonCarSnapshotCodec` и атомарно пишет файл `filesDir/autocalendar-cars.json` (временный файл + переименование).
5. `MutableStateFlow` репозитория уведомляет ViewModel; Compose перерисовывает экраны.
6. Настройки (выбранный автомобиль, горизонт календаря, флаги) хранятся в Preferences DataStore.
7. `SyncRemindersUseCase` читает настройки и автомобили, выбирает срочные позиции и передаёт их `ReminderNotifier`; задача `ReminderWorker` повторяет это каждые 12 часов.

### 1.3. Локальное хранение и резервное копирование

- **Основные данные:** один JSON-снимок со схемой `{"version":1,"cars":[...]}`. Запись атомарная: сначала `autocalendar-cars.json.tmp`, затем переименование; при сбое старый файл остаётся целым.
- **Настройки:** Preferences DataStore (`autocalendar-settings`), отдельные ключи для выбранного автомобиля, горизонта, флагов синхронизации и уведомлений, порогов напоминаний.
- **Резервная копия:** отдельный формат `{"format":"autocalendar-backup","version":1,"exportedAt":"...","cars":[...],"settings":{...}}`. Кодек проверяет формат, версию и непустой список автомобилей; настройки (выбранный автомобиль, горизонт, флаги, пороги) сохраняются вместе с данными. Импорт атомарен — при ошибке текущие данные не перезаписываются.
- **Обмен файлами:** Storage Access Framework (`CreateDocument`/`OpenDocument`). Domain-слой работает с `InputStream`/`OutputStream` и не зависит от Android `Uri`.
- **CSV:** UTF-8 с BOM, разделитель `;`, экранирование кавычек и переводов строк, окончания строк CRLF — файл открывается в Excel и LibreOffice без настройки кодировки.

---

## 2. Соответствие и отклонения от разработанной архитектуры

### 2.1. Соответствие структурной схеме

| Модуль | Фактическая реализация | Статус |
|---|---|---|
| Presentation / экраны | `ui/screens/*`, `ui/components/*`, `AutoCalendarApp` | Соответствует |
| Presentation / состояние | `AutoCalendarViewModel` (+ Flow из репозиториев) | Соответствует, состояние стало реактивным |
| Domain / модели и расчёт | `model/Models.kt`, `domain/strategy/IntervalStrategy.kt` | Соответствует |
| Domain / use cases | 12 use case-ов в `domain/usecase/` | Соответствует, набор расширен |
| Data / репозитории | `CarRepository`, `PersistentCarRepository` | Соответствует |
| Data / Room | Заменён на JSON-снимок + `FileCarSnapshotStore` | **Отклонение**, см. 3.3 |
| Data / DataStore | `DataStoreSettingsRepository` | Соответствует |
| Data / Export | `JsonBackupCodec`, `CsvHistoryFormatter`, SAF | CSV и backup реализованы; PDF не входит в Must-have |
| Platform / уведомления | `NotificationReminderNotifier`, `ReminderWorker` | Соответствует (локальные, без FCM) |
| Platform / виджет | Не реализован | Could-have (FR-12), вне рамок ЛР №3 |
| Data / Sync-клиент, Backend, PostgreSQL | Не реализованы; переключатель синхронизации — демонстрационный | **Отклонение**, см. 3.3 |
| Reference / каталог интервалов | Не подключён; у нового автомобиля типовые интервалы | Should-have (FR-04), упрощено |

### 2.2. Соответствие программным интерфейсам

| Контракт | Реализация | Примечание |
|---|---|---|
| `CarRepository`: наблюдение, чтение, сохранение | `domain/repository/CarRepository.kt`, `PersistentCarRepository` | Сигнатуры сохранены; добавлен `saveCars()` для импорта и сброса |
| `SettingsRepository` | `SettingsRepository`, `AppSettings`, `DataStoreSettingsRepository` | Добавлены пороги напоминаний |
| Use case добавления замены | `AddReplacementUseCase` + `AddReplacementInput`/`AddReplacementResult` | Валидация перенесена из ViewModel в domain |
| Use case добавления автомобиля | `AddCarUseCase` + `FluidSetFactory` | Набор жидкостей создаётся фабрикой |
| Экспорт/импорт | `BackupCodec`, `ExportBackupUseCase`, `ImportBackupUseCase` | Потоки вместо путей к файлам |
| Уведомления | `ReminderNotifier`, `SelectDueRemindersUseCase`, `SyncRemindersUseCase` | Domain решает «что», платформа — «как показать» |
| REST API `/api/v1` | Не реализован | Серверная часть вне рамок клиентской ЛР; контракты остаются в ЛР №2 |
| Формат ошибок API | Не применим без сервера; локальные ошибки — sealed-результаты use case-ов | Отображаются пользователю по-русски |

Отклонение в интерфейсах: вместо `AppResult<T>`/`AppError` используются конкретные sealed-результаты каждого сценария (`AddReplacementResult`, `AddCarResult`, `ImportBackupResult`). Причина — у сценариев разные наборы ошибок, а общий `AppResult` заставлял бы делать лишние приведения типов. Это не меняет правило зависимостей и не влияет на тестируемость.

### 2.3. Обоснование отклонений

**1. Room → JSON-снимок + DataStore.**

В разработанной архитектуре в качестве целевого хранилища выбрана Room. При финализации прототипа от Room решено отказаться в пользу одного JSON-файла:

- Room требует KSP/annotation processor; проект использует AGP 9.0.1 со встроенным Kotlin 2.0.21, и связка Room+KSP на этой версии создаёт риск нестабильной сборки. Для MVP важнее воспроизводимая сборка, чем SQL-запросы.
- Объём данных одного пользователя — единицы автомобилей и сотни записей; снимок целиком читается за миллисекунды. Запросы по датам и жидкостям выполняются в domain-слое (`BuildCalendarUseCase`, `BuildExpensesReportUseCase`), а не в SQL.
- Контракт `CarRepository` остаётся тем же. Переход на Room в будущем затрагивает только data-слой: достаточно добавить `RoomCarRepository` и подменить его в `AppContainer`.
- NFR-04 («офлайн-режим без потерь») обеспечивается атомарной записью и мьютексом в `PersistentCarRepository`; это проверено интеграционным тестом пересоздания репозитория.

Компромисс: при росте истории до десятков тысяч записей снимок станет тяжёлым, а конкурентная запись из нескольких процессов не поддерживается. Для текущего масштаба это приемлемо и зафиксировано в разделе 11.

**2. Hilt → ручной `AppContainer`.**

Граф зависимостей состоит из ~20 объектов и создаётся один раз. Hilt добавил бы кодогенерацию, ещё один процессор и замедлил сборку; явный контейнер делает связи архитектуры видимыми и упрощает подмену реализаций в тестах (тесты вообще не используют Android и контейнер: они собирают use case-ы напрямую).

**3. Синхронизация и сервер не реализованы.**

FR-10 и серверные NFR-01/NFR-02/NFR-05 относятся к серверной части, которая не разрабатывалась. В клиенте:

- нет HTTP-эндпоинтов и передачи персональных данных, поэтому NFR-05 (TLS 1.3) не нарушается — передавать нечего;
- нет паролей и аккаунтов, поэтому NFR-02 (bcrypt) не применим к клиенту;
- NFR-01 (1000 одновременных пользователей) — требование к API, а не к локальному однопользовательскому приложению.

Переключатель синхронизации сохраняет намерение пользователя в DataStore и показывает честное сообщение «демо-режим, данные остаются на устройстве». Контракты `/sync/pull`, `/sync/push` и правила LWW остаются в `docs/LR2.md` как проект развития. Это осознанное отклонение, а не скрытая заглушка.

**4. FCM → локальные уведомления.**

FR-05 требует напоминаний, а не именно FCM. Локальные уведомления через `NotificationManager` + периодическая задача WorkManager полностью закрывают сценарий офлайн и не требуют сервера и аккаунта. На Android 13+ запрашивается `POST_NOTIFICATIONS`; отказ пользователя не блокирует приложение.

**5. PDF-экспорт не реализован.**

FR-07 — Should-have, в Must-have не входит. Кнопка на экране настроек остаётся демонстрационной и явно помечена как демо. CSV (FR-16) и backup (FR-11) реализованы полностью.

**6. Справочник заводских интервалов не подключён.**

FR-04 — Should-have. Для нового автомобиля `StandardFluidSetFactory` создаёт типовой набор из четырёх жидкостей; интервалы можно изменить в модели данных. Подключение каталога на 300+ моделей требует отдельного источника данных и выходит за рамки ЛР №3.

---

## 3. Выполнение Must-have требований

### 3.1. Функциональные требования

| ID | Реализация | Автоматическая проверка |
|---|---|---|
| FR-01. Остаток км и дней, статус «просрочено» | `Fluid.remainingKm()`, `remainingDays()`, `status()`, `progress()`; используются дашбордом, карточкой жидкости и календарём | `FluidCalculationTest` (4), `BuildDashboardUseCaseTest` (2), `BuildCalendarUseCaseTest` (5), `AddReplacementUseCaseTest` (пересчёт после замены) |
| FR-03. Несколько автомобилей с переключением | `CarRepository` хранит список; `AutoCalendarViewModel.selectCar()`; выбор сохраняется в DataStore и восстанавливается при старте | `AddCarUseCaseTest` (8), `ReplacementPersistenceIntegrationTest` (переживание пересоздания репозитория); переключение — ручной сценарий 8.2 |
| FR-05. Напоминания с настраиваемым порогом и отключением по жидкости | `SelectDueRemindersUseCase`, `SyncRemindersUseCase`, `NotificationReminderNotifier`, `ReminderWorker` (12 ч), `Fluid.notifyEnabled`, настройка порогов в экране настроек (`AppSettings.reminderThresholdKm/Days`) | `SelectDueRemindersUseCaseTest` (5), `ReminderWorkflowIntegrationTest` (2) |
| FR-06. Добавление замены не более чем за 3 действия | Кнопка на карточке жидкости и FAB на главном экране; форма с обязательными полями жидкость/дата/пробег; сохранение через use case | `AddReplacementUseCaseTest` (10), `ReplacementPersistenceIntegrationTest` |
| FR-08. Затраты за месяц и год с разбивкой по категориям | `BuildExpensesReportUseCase`, экран «Расходы» с переключателем «все автомобили / выбранный» | `BuildExpensesReportUseCaseTest` (5) |
| FR-09. Офлайн-работа | Нет сетевых зависимостей; JSON-файл + DataStore; все экраны работают локально | `ReplacementPersistenceIntegrationTest`, `BackupRestoreIntegrationTest`; отсутствие сети проверяется вручную |
| FR-11. Резервное копирование и восстановление | `JsonBackupCodec`, `ExportBackupUseCase`, `ImportBackupUseCase`, SAF, проверка формата/версии, атомарный импорт, восстановление настроек | `BackupCodecTest` (6), `BackupRestoreIntegrationTest` (2) |
| FR-13. Марка, тип и спецификация жидкости, история, подсказки | Поля `brand`, `spec` в `Fluid`/`Replacement`; форма имеет поля «Бренд» и «Вязкость / спецификация»; подсказка берётся из предыдущей замены; история хранится внутри жидкости | `AddReplacementUseCaseTest`, `BackupCodecTest` (round-trip), `CsvHistoryFormatterTest` |

Дополнительно реализованы Should/Could-возможности: FR-02 (коэффициенты города/трассы через Strategy), FR-10 в демо-режиме (флаг синхронизации), FR-16 (CSV), FR-18 (календарь на 30/90 дней), FR-15 (история в карточке жидкости).

### 3.2. Нефункциональные требования

| ID | Статус | Обоснование |
|---|---|---|
| NFR-01. 1000 одновременных пользователей | Не применимо к клиенту | Требование к серверному API; сервер в ЛР №3 не разрабатывается, клиент локальный |
| NFR-02. Хеширование паролей | Не применимо | Аккаунтов и паролей в клиенте нет; секреты не хранятся |
| NFR-04. Офлайн без потерь | Выполнено для локального хранения | Local-first: каждая мутация сразу пишется атомарно; сохранение и восстановление проверены интеграционными тестами. Серверная синхронизация после появления сети не реализована вместе с сервером (см. 3.3) |
| NFR-05. TLS 1.3 | Не применимо | HTTP-эндпоинтов нет; обмен файлами идёт через локальный SAF |

Таким образом, все Must-have FR реализованы в коде и покрыты тестами; Must-have NFR, относящиеся к серверу, обоснованно вынесены за границы клиентской работы, а клиентское NFR-04 выполнено для локального хранения и проверено тестами.

---

## 4. Паттерны GoF в коде

### 4.1. Strategy — расчёт ресурса с поправкой на стиль езды

**Задача:** интервал замены зависит от режима эксплуатации: город сокращает ресурс, трасса продлевает, смешанный цикл оставляет базовый. Если записать `when (mode)` прямо в `Fluid`, добавление нового режима потребует правки доменной модели и всех её тестов.

**Решение:** `domain/strategy/IntervalStrategy.kt` — интерфейс `IntervalStrategy` с методом `effectiveIntervalKm(baseIntervalKm)` и реализации `WearCoefficientIntervalStrategy` для каждого коэффициента. Выбор стратегии инкапсулирован в `IntervalStrategies.forMode()`, а `Fluid.effectiveIntervalKm()` только делегирует вызов.

```kotlin
interface IntervalStrategy {
    fun effectiveIntervalKm(baseIntervalKm: Int): Int
}

object IntervalStrategies {
    fun forMode(mode: DrivingMode): IntervalStrategy = when (mode) {
        DrivingMode.CITY -> city
        DrivingMode.HIGHWAY -> highway
        DrivingMode.MIXED -> mixed
    }
}
```

**Выигрыш:** новая стратегия (например, «с прицепом») добавляется одним классом и одной веткой выбора; `Fluid`, экраны и отчёты не меняются. Стратегии покрыты `IntervalStrategyTest` (4 теста) и косвенно `FluidCalculationTest`.

**Альтернативы:** наследование `Fluid` по режимам (взрыв классов), хранение коэффициента в `enum` и расчёт «в лоб» (менее явно, сложнее тестировать правила округления).

### 4.2. Factory Method — создание набора жидкостей для нового автомобиля

**Задача:** при создании автомобиля нужно получить согласованный набор жидкостей с интервалами. `AddCarUseCase` не должен знать, сколько жидкостей входит в стандартный набор и какие у них идентификаторы.

**Решение:** `domain/factory/FluidSetFactory.kt` — интерфейс `FluidSetFactory.create(carId, mileageKm, today)` и реализация `StandardFluidSetFactory`, создающая моторное масло, тормозную жидкость, антифриз и трансмиссионную жидкость. `AddCarUseCase` получает фабрику через конструктор.

```kotlin
interface FluidSetFactory {
    fun create(carId: String, mileageKm: Int, today: LocalDate): List<Fluid>
}
```

**Выигрыш:** набор жидкостей можно заменить (например, электромобиль без моторного масла) без изменения сценария добавления автомобиля. Тест `AddCarUseCaseTest.validCarCreatesProfileAndStandardFluidSet` фиксирует состав набора.

**Альтернативы:** конструктор `Car` сам создаёт жидкости (жёсткая связь модели с правилами набора), статический список в use case (дублирование при появлении второго сценария).

### 4.3. Adapter — преобразование доменных моделей в JSON и обратно

**Задача:** доменные модели не должны знать про `org.json`, а формат хранения и формат резервной копии должны уметь меняться независимо от модели.

**Решение:** `data/local/CarJsonAdapter.kt` преобразует `Car`/`Fluid`/`Replacement` в `JSONObject` и обратно, проверяя обязательные поля и корректность дат. Адаптер используют и `JsonCarSnapshotCodec` (локальный снимок), и `JsonBackupCodec` (переносимый файл).

```kotlin
class CarJsonAdapter {
    fun toJson(car: Car): JSONObject = JSONObject().apply { /* ... */ }
    fun fromJson(json: JSONObject): Car { /* ... */ }
}
```

**Выигрыш:** смена формата хранения или переход на Room затрагивает только data-слой; ошибки формата превращаются в понятные исключения с русским текстом. Round-trip проверен `BackupCodecTest` и `ReplacementPersistenceIntegrationTest`.

**Альтернативы:** `kotlinx.serialization` (потребовал бы аннотаций в domain-моделях или отдельных DTO), ручная сериализация в каждом use case (дублирование).

### 4.4. Observer — реактивное обновление UI

**Задача:** после добавления замены или импорта копии все экраны должны увидеть новые данные без ручного «обновить» и без передачи колбэков через пол-приложения.

**Решение:** `CarRepository.observeCars()` возвращает `Flow<List<Car>>`; `PersistentCarRepository` хранит `MutableStateFlow` и обновляет его после каждой записи. `AutoCalendarViewModel` подписывается на поток в `viewModelScope`; Compose перерисовывается при изменении состояния. Аналогично устроен `SettingsRepository.settings`.

**Выигрыш:** один источник истины, автоматическая реакция на изменения, отсутствие утечек подписок (область жизни ViewModel). Наблюдаемость репозитория используется и в тестах через `InMemoryCarRepository`.

**Альтернативы:** `LiveData` (менее удобна в domain), ручные слушатели (риск забыть отписаться), опрос (лишние чтения файла).

### 4.5. Дополнительно: Facade / композиционный корень

`di/AppContainer` — не паттерн из обязательного списка, но выполняет роль фасада: Presentation не собирает репозитории и use case-ы вручную, а получает готовый граф. Это упрощает замену реализаций и объясняет архитектурные связи в одном файле.

---

## 5. UML-диаграммы последовательности

Диаграммы соответствуют схеме взаимодействия слоёв из ЛР №2 (раздел 5.1) и показывают фактические классы ЛР №3.

### 5.1. Основной сценарий: добавление записи о замене (FR-01, FR-06, FR-13)

```mermaid
sequenceDiagram
    actor U as Пользователь
    participant UI as AddReplacementScreen
    participant VM as AutoCalendarViewModel
    participant UC as AddReplacementUseCase
    participant Repo as CarRepository
    participant Codec as JsonCarSnapshotCodec
    participant Store as FileCarSnapshotStore
    participant Sync as SyncRemindersUseCase

    U->>UI: Заполняет жидкость, дату, пробег, стоимость
    UI->>VM: addReplacement(fluidId, dateText, mileageText, ...)
    VM->>UC: invoke(AddReplacementInput)
    UC->>Repo: getCars()
    Repo-->>UC: List<Car>
    UC->>UC: Проверка даты, пробега и стоимости

    alt Данные корректны
        UC->>UC: Создать Replacement и обновить Fluid
        UC->>Repo: saveCar(updatedCar)
        Repo->>Codec: encode(cars)
        Codec-->>Repo: JSON
        Repo->>Store: write(json)
        Store-->>Repo: Файл заменён атомарно
        Repo-->>UC: OK
        UC-->>VM: Success(car, fluid, replacement)
        VM->>VM: destination = FluidDetail
        VM->>Sync: invoke()
        Sync->>Repo: getCars()
        Repo-->>Sync: Обновлённые автомобили
        Sync-->>VM: Напоминания доставлены
        VM-->>UI: Новое состояние + сообщение
        UI-->>U: Карточка жидкости с пересчитанным ресурсом
    else Ошибка валидации
        UC-->>VM: Invalid(error)
        VM->>VM: formError = error.message
        VM-->>UI: Состояние с ошибкой
        UI-->>U: Текст ошибки под полем
    end
```

Пояснение: поток ввода не покидает Presentation; разбор и проверка выполняются в domain-слое. Запись на диск происходит до возврата результата, поэтому после успешного ответа данные уже переживут перезапуск процесса. Ошибка валидации не меняет ни модель, ни файл.

### 5.2. Альтернативный сценарий: импорт повреждённой резервной копии (FR-11)

```mermaid
sequenceDiagram
    actor U as Пользователь
    participant UI as SettingsScreen
    participant SAF as Android SAF
    participant VM as AutoCalendarViewModel
    participant UC as ImportBackupUseCase
    participant Codec as JsonBackupCodec
    participant Repo as CarRepository
    participant Settings as SettingsRepository

    U->>UI: Нажимает «Восстановить из копии»
    UI->>SAF: OpenDocument(application/json)
    SAF-->>UI: InputStream(uri)
    UI->>VM: importBackup(input)
    VM->>UC: invoke(input)
    UC->>UC: Прочитать UTF-8
    UC->>Codec: decode(text)
    Codec->>Codec: Проверить format и version

    alt Копия корректна
        Codec-->>UC: List<Car>
        UC->>Repo: saveCars(cars)
        Repo->>Repo: persist(cars) в JSON-снимок
        Repo-->>UC: OK
        UC-->>VM: Success(cars)
        VM->>VM: selectedCarId = cars.first().id
        VM->>Settings: setSelectedCarId(...)
        VM-->>UI: Сообщение «Восстановлено автомобилей: N»
        UI-->>U: Обновлённые экраны
    else Файл повреждён или версия не поддерживается
        Codec-->>UC: BackupFormatException
        UC-->>VM: Invalid(reason)
        VM-->>UI: Сообщение об ошибке
        Note over Repo: saveCars не вызывается —<br/>текущие данные не изменяются
        UI-->>U: Понятный текст ошибки
    end
```

Пояснение: проверка целостности выполняется до записи, поэтому повреждённый файл не может испортить текущее состояние. Это же поведение закреплено тестом `BackupRestoreIntegrationTest.invalidBackupDoesNotOverwriteCurrentData`.

---

## 6. Тестирование

### 6.1. Подход и результат

- Модульные тесты проверяют domain-логику без Android: расчёты, валидацию, стратегии, отчёты, кодеки, CSV.
- Интеграционные тесты собирают несколько реальных компонентов (use case + репозиторий + кодек/файловое хранилище) и проверяют сквозные сценарии.
- Даты фиксированы (`2026-12-11` / `TestFixtures.today`), поэтому тесты не зависят от текущего календаря.
- Android-зависимые компоненты (DataStore, WorkManager, NotificationManager, Compose UI) в JVM-тестах не поднимаются; для них предусмотрены ручные сценарии.

Команда:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Результат на момент сдачи:

```text
> Task :app:testDebugUnitTest
BUILD SUCCESSFUL
```

Итог: **60 тестов, 0 падений** — 54 модульных и 6 интеграционных. Требование ЛР №3 (≥ 15 модульных и ≥ 4 интеграционных) перевыполнено.

### 6.2. Модульные тесты (54)

| Класс | Кол-во | Что проверяет | Требования |
|---|---:|---|---|
| `domain/AddReplacementUseCaseTest` | 10 | Успешное добавление, пересчёт последней замены и пробега, сохранение истории, форматы даты, будущая дата, дата/пробег раньше предыдущей замены, отрицательная стоимость, неизвестная жидкость, нулевая стоимость | FR-01, FR-06, FR-13 |
| `domain/AddCarUseCaseTest` | 8 | Создание профиля и стандартного набора жидкостей, пустые марка/модель, год вне диапазона 1950…today+1, VIN из 17 символов или пустой, отрицательный пробег | FR-03, FR-04 |
| `domain/BuildCalendarUseCaseTest` | 5 | Просроченная позиция вне горизонта, здоровая позиция вне горизонта, позиция внутри горизонта, порядок «просроченные → предстоящие», пустой набор | FR-18, FR-01 |
| `domain/BuildExpensesReportUseCaseTest` | 5 | Суммы за месяц и год, разбивка по категориям, фильтр по автомобилю, сортировка по дате, пустой отчёт | FR-08 |
| `domain/BuildDashboardUseCaseTest` | 2 | Сортировка по срочности и подсчёт «требуют внимания», выбор ближайшей по дате замены | FR-01, FR-03 |
| `domain/SelectDueRemindersUseCaseTest` | 5 | Просроченная жидкость, глобальное отключение уведомлений, отключение по жидкости, настраиваемый порог, порядок «просрочено → скоро» | FR-05 |
| `domain/IntervalStrategyTest` | 4 | Коэффициенты города/трассы/смешанного режима, отказ при неположительном интервале | FR-02 |
| `data/BackupCodecTest` | 6 | Round-trip автомобиля с жидкостями и историей, round-trip настроек, чужой формат, неподдерживаемая версия, пустая копия, битый JSON | FR-11, FR-13 |
| `data/CsvHistoryFormatterTest` | 4 | UTF-8 BOM и заголовок, полная строка истории, экранирование `;` и кавычек, CRLF | FR-16 |
| `FluidCalculationTest` | 4 | Городской режим сокращает интервал, просрочка по времени, «скоро» по пробегу, демо-календарь содержит просрочку | FR-01, FR-02 |
| `ExampleUnitTest` | 1 | Шаблонная проверка окружения JUnit | — |

### 6.3. Интеграционные тесты (6)

| Класс | Кол-во | Сквозной сценарий |
|---|---:|---|
| `integration/ReplacementPersistenceIntegrationTest` | 1 | `AddReplacementUseCase` → `PersistentCarRepository` → JSON-кодек → пересоздание репозитория; замена, пробег и история восстанавливаются |
| `integration/BackupRestoreIntegrationTest` | 2 | Экспорт копии в поток и восстановление в другой репозиторий вместе с настройками; повреждённая копия не перезаписывает текущие данные |
| `integration/ReminderWorkflowIntegrationTest` | 2 | Настройки + выбор срочных позиций + notifier; глобальное отключение и переключение по каждой жидкости |
| `integration/CsvExportIntegrationTest` | 1 | Добавление замены через use case → CSV-экспорт только выбранного автомобиля с BOM и нужными колонками |

### 6.4. Покрытые граничные случаи

- Даты: неверный формат, будущая дата, дата раньше предыдущей замены, просрочка по времени и по пробегу.
- Пробег и деньги: отрицательные значения, ноль, пробег меньше предыдущего, отсутствие жидкости.
- Автомобиль: пустые обязательные поля, год 1949 и 2028, VIN неверной длины, пустой VIN.
- Backup: чужой формат, другая версия схемы, пустой список, синтаксически битый JSON, round-trip настроек.
- CSV: кириллица, BOM, разделитель `;`, кавычки и переводы строк внутри комментария.
- Напоминания: глобальный и локальный выключатели, изменение порога, сортировка.
- Персистентность: данные переживают пересоздание репозитория; ошибка импорта не меняет состояние.

### 6.5. Ограничения тестирования

- Нет instrumented/Compose UI тестов: в окружении сборки нет устройства или эмулятора. Экраны проверяются по состоянию ViewModel и ручному чек-листу.
- DataStore, WorkManager и `NotificationManager` не покрыты JVM-тестами; их контракты изолированы интерфейсами `SettingsRepository` и `ReminderNotifier`, поэтому domain-логика протестирована с поддельными реализациями.
- Производительность (NFR-03) не замерялась на устройстве.

---

## 7. Ручной чек-лист демонстрации

Видео-демонстрация не записывалась. Ниже — сценарии, которые проверяются на устройстве/эмуляторе с Android 9+.

### 7.1. Сборка и установка

```powershell
.\gradlew.bat :app:assembleDebug
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
```

### 7.2. Сценарии

1. **Первый запуск.** Открывается главный экран с демо-автомобилями; на Android 13+ запрашивается разрешение на уведомления. Отказ не блокирует работу.
2. **Переключение автомобиля.** Выбрать другой автомобиль в переключателе; статусы и ближайшая замена меняются. Перезапустить приложение — выбор сохранился (DataStore).
3. **Добавление замены.** Открыть карточку жидкости → «Добавить замену» (1 касание). Ввести дату в формате `дд.мм.гггг`, пробег и стоимость. Проверить: остаток км/дней пересчитан, запись появилась в истории, пробег автомобиля не уменьшился.
4. **Ошибки формы.** Ввести будущую дату, дату раньше предыдущей замены, пробег меньше предыдущего, отрицательную стоимость — форма показывает понятные сообщения, данные не меняются.
5. **Новый автомобиль.** Добавить профиль с маркой, моделью, годом, пробегом, VIN (17 символов или пусто) и режимом езды. Проверить, что создались четыре жидкости и интервалы учитывают режим.
6. **Календарь.** Переключить горизонт 30/90 дней; проверить сортировку и наличие просроченных позиций.
7. **Расходы.** Сравнить суммы за месяц и год с записями истории; переключить «все автомобили / выбранный».
8. **Напоминания.** В настройках включить уведомления и выбрать пороги (например, 1 000 км / 30 дней). Оставить просроченную жидкость; дождаться срабатывания задачи или вызвать проверку вручную. Отключить уведомление по конкретной жидкости — она исчезает из напоминаний.
9. **Резервная копия.** Настройки → «Создать резервную копию» → сохранить JSON. Изменить данные и настройки → «Восстановить из копии» → данные, выбранный автомобиль, горизонт календаря и пороги напоминаний вернулись.
10. **Повреждённая копия.** Выбрать произвольный текстовый файл — приложение сообщает об ошибке, текущие данные не меняются.
11. **CSV.** Настройки → «Экспорт истории в CSV» → открыть файл в Excel/LibreOffice: кириллица и колонки корректны.
12. **Перезапуск.** Закрыть приложение полностью и открыть снова: автомобили, история и настройки на месте.

---

## 8. Отчёт о работе с агентом

### 8.1. Как ставились задачи

Агенту передавались `docs/LR1.md`, `docs/LR2.md`, методические указания ЛР №3 и текущий код прототипа. В каждом запросе фиксировались ограничения: команда из двух человек, Android/Kotlin/Compose, минимум 3 паттерна GoF, две диаграммы последовательности, 15+ модульных и 4+ интеграционных теста, ничего не коммитить. Результат проверялся сборкой, запуском тестов и чтением кода.

| № | Промпт | Что предложил агент | Что скорректировали и почему |
|---|---|---|---|
| 1 | «Проанализируй lab3.pdf и LR1/LR2. Составь план финализации прототипа и проверь покрытие Must-have» | План из 7 шагов, список Must-have, предложение подключить Room и Hilt | Отказались от Room/KSP и Hilt: риск сборки на AGP 9 и малый граф зависимостей; обоснование в 3.3 |
| 2 | «Спроектируй domain-слой: use case-ы, репозитории, стратегии, фабрику» | Набор use case-ов, интерфейсы `CarRepository`, `SettingsRepository`, `ReminderNotifier` | Убрали общий `AppResult`, заменили на sealed-результаты конкретных сценариев; добавили `idGenerator`/`today` для тестируемости |
| 3 | «Добавь постоянное хранение без Room: JSON-снимок, настройки, backup» | JSON-адаптер, атомарная запись, DataStore, SAF | Исправили ошибку типа возврата `write()`, добавили повторную запись seed при пустом файле, проверили round-trip |
| 4 | «Добавь локальные напоминания через WorkManager» | Канал уведомлений, worker, планировщик, разрешение `POST_NOTIFICATIONS` | Учли minSdk 28 и Android 13+, добавили проверку разрешения и отключение по каждой жидкости |
| 5 | «Переведи ViewModel и экраны на use case-ы, подключи CSV/backup через SAF» | Правки ViewModel, экранов, формы замены | Исправили жизненный цикл потоков SAF (закрытие после асинхронной записи), убрали старые in-memory вызовы из экранов |
| 6 | «Напиши 15+ модульных и 4+ интеграционных тестов с фиксированными датами» | Тесты use case-ов, кодеков, CSV, интеграционные сценарии | Исправили ожидание в тесте дашборда (ближайшая по дате ≠ самая срочная), уточнили фикстуры |
| 7 | «Сгенерируй две диаграммы последовательности и раздел паттернов GoF» | Две Mermaid-диаграммы, четыре паттерна с примерами | Проверили соответствие фактическим классам, добавили ветки ошибок и пояснения к компромиссам |

### 8.2. Что агент сделал хорошо

- Быстро выделил domain-слой и перенёс валидацию из ViewModel, что сделало сценарии тестируемыми без Android.
- Предложил рабочую схему local-first хранения без Room и с атомарной записью файла.
- Сгенерировал каркас тестов с фиксированной датой, что сразу выявило зависимость старых тестов от текущего дня.
- Согласовал диаграммы с реальными именами классов и добавил ветки ошибок, а не только happy path.

### 8.3. Что пришлось исправлять вручную

- Агент предлагал Room, Hilt, `kotlinx.serialization` и общий `AppResult` — отклонено как overengineering для MVP; решения зафиксированы в 3.3.
- В `FileCarSnapshotStore.write()` был неверный тип возврата, из-за чего падала компиляция; исправлено.
- Потоки SAF закрывались сразу после запуска корутины, то есть до записи; жизненный цикл перенесён в ViewModel.
- В тесте `BuildDashboardUseCaseTest` ожидалась самая срочная жидкость, хотя `nextFluid` — ближайшая по дате; тест и смысл подписи согласованы.
- Проверены русские тексты ошибок и сообщений, отсутствие `Uri`/Android-типов в domain, отсутствие сетевых вызовов.

### 8.4. Проверка результата

- `.\gradlew.bat :app:assembleDebug` — успешно, APK собран.
- `.\gradlew.bat :app:testDebugUnitTest` — 60 тестов, 0 падений.
- Тесты не зависят от текущей даты: используется `TestFixtures.today = 2026-12-11`.
- Диаграммы и таблицы сверены с фактическими именами классов и пакетов.
- Изменения не коммитились: рабочее дерево остаётся для проверки преподавателем.

---

## 9. Ограничения и дальнейшие шаги

1. **Масштаб хранения.** JSON-снимок рассчитан на одного пользователя и сотни записей. При росте истории нужен Room или инкрементальное хранилище; контракт `CarRepository` это позволяет.
2. **Синхронизация.** Серверная часть и LWW остаются проектом из ЛР №2. Следующий шаг — реализовать `/sync/pull` и `/sync/push`, очередь изменений и разрешение конфликтов.
3. **Справочник интервалов.** Для FR-04 нужен каталог 300+ моделей и экран ручного редактирования интервалов.
4. **PDF и виджет.** FR-07 и FR-12 — Should/Could; кнопка PDF пока демонстрационная.
5. **UI-тесты.** Для Compose-экранов нужны instrumented-тесты на эмуляторе; в текущем окружении устройства нет.
6. **Конкурентный доступ.** Один процесс-писатель; для многопроцессной работы потребуется блокировка файла или БД.

---

## Приложение. Быстрая проверка

```powershell
# Сборка debug-APK
.\gradlew.bat :app:assembleDebug

# Все JVM-тесты
.\gradlew.bat :app:testDebugUnitTest

# Один тест
.\gradlew.bat :app:testDebugUnitTest --tests "com.example.autocalendar.domain.AddReplacementUseCaseTest"

# Установка (adb не на PATH)
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
```

Структура тестов:

```text
app/src/test/java/com/example/autocalendar/
├── FluidCalculationTest.kt
├── ExampleUnitTest.kt
├── testsupport/TestSupport.kt
├── domain/
│   ├── AddCarUseCaseTest.kt
│   ├── AddReplacementUseCaseTest.kt
│   ├── BuildCalendarUseCaseTest.kt
│   ├── BuildDashboardUseCaseTest.kt
│   ├── BuildExpensesReportUseCaseTest.kt
│   ├── IntervalStrategyTest.kt
│   └── SelectDueRemindersUseCaseTest.kt
├── data/
│   ├── BackupCodecTest.kt
│   └── CsvHistoryFormatterTest.kt
└── integration/
    ├── BackupRestoreIntegrationTest.kt
    ├── CsvExportIntegrationTest.kt
    ├── ReminderWorkflowIntegrationTest.kt
    └── ReplacementPersistenceIntegrationTest.kt
```
