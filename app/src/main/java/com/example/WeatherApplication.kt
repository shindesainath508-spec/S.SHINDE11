package com.example

import android.app.Application
import com.example.data.local.WeatherDatabase
import com.example.data.repository.WeatherRepository
import com.example.notifications.SevereWeatherNotificationHelper

class WeatherApplication : Application() {

    lateinit var database: WeatherDatabase
        private set

    lateinit var repository: WeatherRepository
        private set

    lateinit var notificationHelper: SevereWeatherNotificationHelper
        private set

    override fun onCreate() {
        super.onCreate()
        database = WeatherDatabase.getDatabase(this)
        notificationHelper = SevereWeatherNotificationHelper(this)
        repository = WeatherRepository(this, database.weatherDao(), notificationHelper)
    }
}
