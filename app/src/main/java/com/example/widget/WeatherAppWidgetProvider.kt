package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.WeatherDatabase
import com.example.data.model.WeatherCodeMapper
import com.example.data.model.WeatherResponseDto
import com.example.data.remote.NetworkClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WeatherAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, WeatherAppWidgetProvider::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            for (widgetId in allWidgetIds) {
                updateAppWidget(context, appWidgetManager, widgetId)
            }
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_weather)

            // Intent to open app
            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_container, pendingIntent)

            // Read last cached weather from database
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = WeatherDatabase.getDatabase(context)
                    val cached = db.weatherDao().getCachedWeatherByKey("current_active")
                    if (cached != null) {
                        val adapter = NetworkClient.getMoshi().adapter(WeatherResponseDto::class.java)
                        val dto = adapter.fromJson(cached.weatherJson)
                        val current = dto?.current
                        val daily = dto?.daily

                        val temp = current?.temperature2m?.let { "%.0f°".format(it) } ?: "--°"
                        val code = current?.weatherCode ?: 0
                        val info = WeatherCodeMapper.getWeatherDetails(code, current?.isDay != 0)
                        val maxT = daily?.temperature2mMax?.firstOrNull()?.let { "%.0f°".format(it) } ?: "--°"
                        val minT = daily?.temperature2mMin?.firstOrNull()?.let { "%.0f°".format(it) } ?: "--°"
                        val humidity = current?.relativeHumidity2m?.let { "%.0f%%".format(it) } ?: "--%"
                        val wind = current?.windSpeed10m?.let { "%.0f km/h".format(it) } ?: "--"

                        views.setTextViewText(R.id.widget_city_name, cached.locationName)
                        views.setTextViewText(R.id.widget_temperature, temp)
                        views.setTextViewText(R.id.widget_condition_icon, info.emoji)
                        views.setTextViewText(R.id.widget_condition_text, info.title)
                        views.setTextViewText(R.id.widget_hi_lo, "H: $maxT  L: $minT")
                        views.setTextViewText(R.id.widget_humidity_wind, "💧 $humidity  💨 $wind")
                    } else {
                        views.setTextViewText(R.id.widget_city_name, "Weather Forecast")
                        views.setTextViewText(R.id.widget_temperature, "--°")
                        views.setTextViewText(R.id.widget_condition_text, "Tap to open")
                    }
                } catch (e: Exception) {
                    views.setTextViewText(R.id.widget_city_name, "Weather")
                }
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
