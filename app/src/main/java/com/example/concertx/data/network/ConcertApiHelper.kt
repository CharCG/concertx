package com.example.concertx.data.network

import android.content.Context
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import com.example.concertx.data.db.DatabaseHelper
import com.example.concertx.data.model.Concert
import org.json.JSONArray
import org.json.JSONObject

class ConcertApiHelper(context: Context) {

    private val requestQueue = Volley.newRequestQueue(context.applicationContext)

    companion object {
        private const val CONCERTS_URL = "https://gist.githubusercontent.com/axelkrnwn/31139c9cfee4aca4acee3a36907a8c7e/raw/f4be1d6783d4331363e92b1bc450bf77259ea07c/concertx.json"
    }

    fun fetchAndCacheConcerts(
        dbHelper: DatabaseHelper,
        onSuccess: (List<Concert>) -> Unit,
        onError: (String) -> Unit
    ) {
        val request = StringRequest(
            CONCERTS_URL,
            { response ->
                try {
                    dbHelper.insertConcertsIfNotExists(parseConcerts(response))
                    onSuccess(dbHelper.getAllConcerts())
                } catch (e: Exception) {
                    onError("Failed to parse concert data: ${e.message}")
                }
            },
            { error ->
                val cached = dbHelper.getAllConcerts()
                if (cached.isNotEmpty()) {
                    onSuccess(cached)
                } else {
                    onError(error.message ?: "Network error")
                }
            }
        )
        requestQueue.add(request)
    }

    private fun parseConcerts(jsonString: String): List<Concert> {
        val trimmed = jsonString.trim()
        val jsonArray = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            root.optJSONArray("concerts")
                ?: root.keys().asSequence().firstNotNullOfOrNull { root.optJSONArray(it) }
                ?: JSONArray()
        }

        val list = ArrayList<Concert>(jsonArray.length())
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            list.add(
                Concert(
                    concertId = obj.optInt("concertId", obj.optInt("id", obj.optInt("ConcertID", i + 1))),
                    title = obj.optString("title", obj.optString("Title", "")),
                    artist = obj.optString("artist", obj.optString("Artist", "")),
                    venue = obj.optString("venue", obj.optString("Venue", "")),
                    city = obj.optString("city", obj.optString("City", "")),
                    latitude = obj.optDouble("latitude", obj.optDouble("Latitude", 0.0)),
                    longitude = obj.optDouble("longitude", obj.optDouble("Longitude", 0.0)),
                    date = obj.optString("date", obj.optString("Date", "")),
                    price = obj.optInt("price", obj.optInt("Price", 0)),
                    image = obj.optString("image", obj.optString("Image", "")),
                    description = obj.optString("description", obj.optString("Description", "")),
                    stock = obj.optInt("stock", obj.optInt("Stock", 0))
                )
            )
        }
        return list
    }
}