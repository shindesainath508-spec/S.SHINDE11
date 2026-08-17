package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.WeatherNavTab
import com.example.ui.WeatherViewModel
import com.example.ui.WeatherViewModelFactory
import com.example.ui.screens.AlertSettingsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LocationsScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.TrendsScreen
import com.example.ui.theme.MyApplicationTheme
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import java.util.Locale

class MainActivity : ComponentActivity() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private val viewModel: WeatherViewModel by viewModels {
        val app = application as WeatherApplication
        WeatherViewModelFactory(app.repository, app.notificationHelper)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        setContent {
            val state by viewModel.uiState.collectAsState()

            // Location permission launcher
            val locationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { permissions ->
                val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
                val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
                if (fineGranted || coarseGranted) {
                    fetchCurrentDeviceLocation()
                }
            }

            // Notification permission launcher
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { /* permission result handled */ }

            // Auto request location on first launch if not granted
            LaunchedEffect(Unit) {
                if (hasLocationPermission()) {
                    fetchCurrentDeviceLocation()
                } else {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            MyApplicationTheme(themeMode = state.settings.themeMode) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        WeatherBottomNavigationBar(
                            selectedTab = state.currentTab,
                            onTabSelected = { viewModel.selectTab(it) }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (state.currentTab) {
                            WeatherNavTab.FORECAST -> HomeScreen(
                                state = state,
                                viewModel = viewModel,
                                onRequestLocation = {
                                    if (hasLocationPermission()) {
                                        fetchCurrentDeviceLocation()
                                    } else {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                }
                            )
                            WeatherNavTab.MAP -> MapScreen(
                                state = state,
                                viewModel = viewModel
                            )
                            WeatherNavTab.TRENDS -> TrendsScreen(
                                state = state,
                                viewModel = viewModel
                            )
                            WeatherNavTab.ALERTS -> AlertSettingsScreen(
                                state = state,
                                viewModel = viewModel,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                            )
                            WeatherNavTab.LOCATIONS -> LocationsScreen(
                                state = state,
                                viewModel = viewModel,
                                onRequestLocation = {
                                    if (hasLocationPermission()) {
                                        fetchCurrentDeviceLocation()
                                    } else {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun fetchCurrentDeviceLocation() {
        if (!hasLocationPermission()) return

        try {
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener { location: Location? ->
                    if (location != null) {
                        resolveLocationNameAndFetch(location.latitude, location.longitude)
                    } else {
                        // Fallback to last known location
                        fusedLocationClient.lastLocation.addOnSuccessListener { lastLoc ->
                            if (lastLoc != null) {
                                resolveLocationNameAndFetch(lastLoc.latitude, lastLoc.longitude)
                            }
                        }
                    }
                }
        } catch (e: SecurityException) {
            // Permission check caught
        }
    }

    private fun resolveLocationNameAndFetch(lat: Double, lon: Double) {
        var cityName = "My Location"
        try {
            val geocoder = Geocoder(this, Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            if (!addresses.isNullOrEmpty()) {
                val addr = addresses[0]
                cityName = addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: "My Location"
            }
        } catch (_: Exception) {}

        viewModel.setNearMeLocation(lat, lon, cityName)
    }
}

@Composable
fun WeatherBottomNavigationBar(
    selectedTab: WeatherNavTab,
    onTabSelected: (WeatherNavTab) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        modifier = Modifier
            .navigationBarsPadding()
            .testTag("bottom_nav_bar")
    ) {
        NavigationBarItem(
            selected = selectedTab == WeatherNavTab.FORECAST,
            onClick = { onTabSelected(WeatherNavTab.FORECAST) },
            icon = { Icon(Icons.Default.WbSunny, contentDescription = "Forecast") },
            label = { Text("Forecast", fontSize = 11.sp, fontWeight = if (selectedTab == WeatherNavTab.FORECAST) FontWeight.SemiBold else FontWeight.Normal) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
            ),
            modifier = Modifier.testTag("nav_item_forecast")
        )

        NavigationBarItem(
            selected = selectedTab == WeatherNavTab.MAP,
            onClick = { onTabSelected(WeatherNavTab.MAP) },
            icon = { Icon(Icons.Default.Map, contentDescription = "Map") },
            label = { Text("Map", fontSize = 11.sp, fontWeight = if (selectedTab == WeatherNavTab.MAP) FontWeight.SemiBold else FontWeight.Normal) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
            ),
            modifier = Modifier.testTag("nav_item_map")
        )

        NavigationBarItem(
            selected = selectedTab == WeatherNavTab.TRENDS,
            onClick = { onTabSelected(WeatherNavTab.TRENDS) },
            icon = { Icon(Icons.Default.ShowChart, contentDescription = "Trends") },
            label = { Text("Trends", fontSize = 11.sp, fontWeight = if (selectedTab == WeatherNavTab.TRENDS) FontWeight.SemiBold else FontWeight.Normal) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
            ),
            modifier = Modifier.testTag("nav_item_trends")
        )

        NavigationBarItem(
            selected = selectedTab == WeatherNavTab.ALERTS,
            onClick = { onTabSelected(WeatherNavTab.ALERTS) },
            icon = { Icon(Icons.Default.NotificationsActive, contentDescription = "Alerts") },
            label = { Text("Alerts", fontSize = 11.sp, fontWeight = if (selectedTab == WeatherNavTab.ALERTS) FontWeight.SemiBold else FontWeight.Normal) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
            ),
            modifier = Modifier.testTag("nav_item_alerts")
        )

        NavigationBarItem(
            selected = selectedTab == WeatherNavTab.LOCATIONS,
            onClick = { onTabSelected(WeatherNavTab.LOCATIONS) },
            icon = { Icon(Icons.Default.LocationOn, contentDescription = "Locations") },
            label = { Text("Locations", fontSize = 11.sp, fontWeight = if (selectedTab == WeatherNavTab.LOCATIONS) FontWeight.SemiBold else FontWeight.Normal) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
            ),
            modifier = Modifier.testTag("nav_item_locations")
        )
    }
}
