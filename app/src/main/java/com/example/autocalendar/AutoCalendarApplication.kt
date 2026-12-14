package com.example.autocalendar

import android.app.Application
import com.example.autocalendar.di.AppContainer

/**
 * Точка инициализации приложения.
 *
 * Создаёт DI-контейнер и планирует фоновую проверку напоминаний. Класс
 * зарегистрирован в AndroidManifest.xml (android:name).
 */
class AutoCalendarApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.scheduleReminders()
    }
}
