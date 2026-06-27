package com.example.weatherviewerkotlin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import kotlinx.coroutines.*
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

class WeatherArrayAdapter(
    context: Context,
    private val forecast: List<Weather>
) : ArrayAdapter<Weather>(context, -1, forecast) {

    private val bitmaps = ConcurrentHashMap<String, Bitmap>()

    private data class ViewHolder(
        val imageView: ImageView,
        val dayTextView: TextView,
        val lowTextView: TextView,
        val hiTextView: TextView,
        val humidityTextView: TextView
    )

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val day = forecast[position]
        val view: View
        val holder: ViewHolder

        if (convertView == null) {
            view = LayoutInflater.from(context).inflate(R.layout.list_item, parent, false)
            holder = ViewHolder(
                view.findViewById(R.id.conditionImageView),
                view.findViewById(R.id.dayTextView),
                view.findViewById(R.id.lowTextView),
                view.findViewById(R.id.hiTextView),
                view.findViewById(R.id.humidityTextView)
            )
            view.tag = holder
        } else {
            view = convertView
            holder = view.tag as ViewHolder
        }

        holder.dayTextView.text = context.getString(R.string.day_description, day.dayOfWeek, day.description)
        holder.lowTextView.text = context.getString(R.string.low_temp, day.minTemp)
        holder.hiTextView.text = context.getString(R.string.high_temp, day.maxTemp)
        holder.humidityTextView.text = context.getString(R.string.humidity, day.humidity)

        // Load images asynchronously using Coroutines
        if (bitmaps.containsKey(day.iconURL)) {
            holder.imageView.setImageBitmap(bitmaps[day.iconURL])
        } else {
            CoroutineScope(Dispatchers.IO).launch {
                val bmp = loadBitmap(day.iconURL)
                bmp?.let {
                    bitmaps[day.iconURL] = it
                    withContext(Dispatchers.Main) {
                        holder.imageView.setImageBitmap(it)
                    }
                }
            }
        }

        return view
    }

    private fun loadBitmap(url: String): Bitmap? {
        return try {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.inputStream.use { BitmapFactory.decodeStream(it) }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}