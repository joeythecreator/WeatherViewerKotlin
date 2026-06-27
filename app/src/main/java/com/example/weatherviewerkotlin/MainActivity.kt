package com.example.weatherviewerkotlin

import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder

class MainActivity : AppCompatActivity() {

    private val weatherList = mutableListOf<Weather>()
    private lateinit var weatherAdapter: WeatherArrayAdapter
    private lateinit var weatherListView: ListView
    private val channel = Channel<String>(Channel.CONFLATED) // For user requests

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val toolbar: Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)

        weatherListView = findViewById(R.id.weatherListView)
        weatherAdapter = WeatherArrayAdapter(this, weatherList)
        weatherListView.adapter = weatherAdapter

        val locationEditText: EditText = findViewById(R.id.locationEditText)
        val fab: FloatingActionButton = findViewById(R.id.fab)
        fab.setOnClickListener {
            val city = locationEditText.text.toString()
            if (city.isNotBlank()) {
                dismissKeyboard(locationEditText)
                channel.trySend(city)
            } else {
                Snackbar.make(findViewById(R.id.coordinatorLayout),
                    R.string.invalid_url, Snackbar.LENGTH_LONG).show()
            }
        }

        // Launch coroutine to process Flow of requests from Channel
        CoroutineScope(Dispatchers.Main).launch {
            channel.consumeAsFlow()
                .debounce(300) // avoid multiple rapid clicks
                .distinctUntilChanged()
                .collect { city ->
                    fetchWeather(city)
                }
        }
    }

    private fun dismissKeyboard(view: EditText) {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(view.windowToken, 0)
    }

    private suspend fun fetchWeather(city: String) {
        val url = createURL(city) ?: run {
            Snackbar.make(findViewById(R.id.coordinatorLayout),
                R.string.invalid_url, Snackbar.LENGTH_LONG).show()
            return
        }

        withContext(Dispatchers.IO) {
            try {
                val json = URL(url.toString()).readText()
                val forecast = JSONObject(json)
                val weatherItems = convertJSONtoArrayList(forecast)

                withContext(Dispatchers.Main) {
                    weatherList.clear()
                    weatherList.addAll(weatherItems)
                    weatherAdapter.notifyDataSetChanged()
                    weatherListView.smoothScrollToPosition(0)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Snackbar.make(findViewById(R.id.coordinatorLayout),
                        R.string.connect_error, Snackbar.LENGTH_LONG).show()
                    weatherList.clear()
                    weatherAdapter.notifyDataSetChanged()
                }
            }
        }
    }

    private fun createURL(city: String): URL? {
        return try {
            val apiKey = getString(R.string.api_key)
            val baseUrl = getString(R.string.web_service_url)
            val encodedCity = URLEncoder.encode(city, "UTF-8")
            URL("$baseUrl$encodedCity&units=imperial&cnt=16&APPID=$apiKey")
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun convertJSONtoArrayList(forecast: JSONObject): List<Weather> {
        val list = mutableListOf<Weather>()
        val array = forecast.getJSONArray("list")
        for (i in 0 until array.length()) {
            val day = array.getJSONObject(i)
            val temps = day.getJSONObject("temp")
            val weather = day.getJSONArray("weather").getJSONObject(0)
            list.add(
                Weather(
                    day.getLong("dt"),
                    temps.getDouble("min"),
                    temps.getDouble("max"),
                    day.getDouble("humidity"),
                    weather.getString("description"),
                    weather.getString("icon")
                )
            )
        }
        return list
    }
}