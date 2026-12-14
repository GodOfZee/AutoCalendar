package com.example.autocalendar.domain.validation

/** Причины, по которым запись о замене не может быть сохранена (FR-06). */
enum class ReplacementValidationError(val message: String) {
    FLUID_NOT_FOUND("Жидкость не найдена. Выберите жидкость из списка."),
    INVALID_DATE_FORMAT("Дата должна быть в формате ДД.ММ.ГГГГ."),
    FUTURE_DATE("Дата замены не может быть в будущем."),
    DATE_BEFORE_PREVIOUS("Дата не может быть раньше предыдущей замены."),
    INVALID_MILEAGE("Пробег должен быть целым неотрицательным числом."),
    MILEAGE_BEFORE_PREVIOUS("Пробег не может быть меньше пробега предыдущей замены."),
    INVALID_COST("Стоимость должна быть целым неотрицательным числом.")
}

/** Причины, по которым автомобиль не может быть создан (FR-03). */
enum class CarValidationError(val message: String) {
    BLANK_BRAND("Укажите марку автомобиля."),
    BLANK_MODEL("Укажите модель автомобиля."),
    INVALID_YEAR("Год выпуска должен быть числом от 1950 до следующего года."),
    INVALID_MILEAGE("Пробег должен быть целым неотрицательным числом."),
    INVALID_VIN("VIN должен содержать 17 символов или быть пустым.")
}
