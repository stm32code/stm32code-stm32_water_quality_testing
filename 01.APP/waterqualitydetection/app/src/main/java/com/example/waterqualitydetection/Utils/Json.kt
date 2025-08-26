package com.example.mqtttest.utils

import com.google.gson.Gson
import com.google.gson.GsonBuilder

/**
 * Created by dell on 2021/8/10.
 */
object Json {
    var gson: Gson? = null

    init {
        gson = GsonBuilder().setDateFormat("yyyy-MM-dd HH:mm:ss").create()
    }
}
