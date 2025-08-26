package com.example.intellectwalkingstick.Http

import com.example.intelligentwaterheater.Utils.Common
import com.example.waterqualitydetection.Model.EquipmentData.Equipment0nline
import com.example.waterqualitydetection.Model.EquipmentData.EquipmentBean
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Headers


interface HttpAPI {
    //OneNET 历史数据
    @Headers("api-key:gxuF0rizWz6BLFRkUzSyiM9F88U=")
    @GET("1077882759/datapoints?limit=100")
    fun getEquipmentData(): Call<EquipmentBean>

    //OneNET 设备状态
    @Headers("api-key:gxuF0rizWz6BLFRkUzSyiM9F88U=")
    @GET("1077882759")
    fun getEquipmentonline(): Call<Equipment0nline>
}