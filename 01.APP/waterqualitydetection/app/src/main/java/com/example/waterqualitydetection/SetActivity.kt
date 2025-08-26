package com.example.waterqualitydetection

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.Spinner
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bigkoo.pickerview.listener.OnTimeSelectListener
import com.chad.library.adapter.base.listener.OnItemChildClickListener
import com.example.home_app.http.base.HistoricalData.Datapoints
import com.example.home_app.http.base.HistoricalData.HistoricalJsonRootBean
import com.example.intelligentwaterheater.Utils.Common
import com.example.mqtttest.utils.*
import com.example.waterqualitydetection.Adapter.HistoricityADapper
import com.example.waterqualitydetection.animator.CustomAnimation2
import com.example.waterqualitydetection.databinding.ActivitySetBinding
import com.gyf.immersionbar.BarHide
import com.gyf.immersionbar.ImmersionBar
import okhttp3.*
import java.io.IOException
import java.util.*

class SetActivity : AppCompatActivity(), View.OnClickListener {
    private lateinit var binding: ActivitySetBinding
    private var mAnimationAdapter: HistoricityADapper? = null
    private var startData: String? = null
    private var endData: String? = null
    private var okHttp: OkHttpClient? = null
    private val list = ArrayList<Map<String, Any>>()
    private var Data: String? = "Temp"

    //通用RecyclerView组件，需在布局文件中固定id名为R.id.recycler_view
    private var mRecyclerView: RecyclerView? = null
    private var spinner1: Spinner? = null
    var map: Map<String, Any>? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySetBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initView()
    }

    private fun initView() {
        //设置共同沉浸式样式
        ImmersionBar.with(this).hideBar(BarHide.FLAG_HIDE_STATUS_BAR).init()
        binding.startText.setOnClickListener(this)    //刷新
        binding.endText.setOnClickListener(this)    //刷新
        mRecyclerView = findViewById(R.id.recycler_view)
        spinner1 = findViewById(R.id.spinner1)
        binding.backBtn.setOnClickListener {
            finish()
        }
    }

    override fun onClick(p0: View?) {
        when (p0?.id) {
            //登录
            R.id.start_text -> {
                val startTime = "1990-01-01 00:00:00"
                val endTime = "2100-01-01 12:00:00"
                val formatStr = DateUtil.Y_M_D_H_M_S
                val type = booleanArrayOf(true, true, true, true, true, true)
                val currentTime = DateUtil.convertOtherFormat(
                    DateUtil.getCurrentDateTime(),
                    DateUtil.Y_M_D,
                    DateUtil.Y_M_D_H_M_S
                )
                PickerViewUtil.selectDateTime(
                    this, { date: Date?, _: View? ->
                        startData = DateUtil.dateToString(date, "yyyy-MM-ddHH:mm:ss")
                        val sb: StringBuilder = StringBuilder(startData)
                        //Log.d("字符串：", "" + sb.toString() + " 字符长度：" + sb.length)
                        sb.insert(10, "T")
                        startData = sb.toString()
                        Log.d("字符串：", "" + startData.toString() + " 字符长度：" + startData!!.length)
                        binding.startText.text = DateUtil.date2String(date!!, formatStr)
                    }, currentTime, startTime, endTime, formatStr,
                    "选择日期时间", "取消", "确定", type
                )

            }
            R.id.end_text -> {
                val startTime = "1990-01-01 00:00:00"
                var endTime = "2100-01-01 12:00:00"
                val formatStr = DateUtil.Y_M_D_H_M_S
                val type = booleanArrayOf(true, true, true, true, true, true)
                val currentsTime = DateUtil.convertOtherFormat(
                    DateUtil.getCurrentDateTime(),
                    DateUtil.Y_M_D,
                    DateUtil.Y_M_D_H_M_S
                )
                PickerViewUtil.selectDateTime(
                    this, OnTimeSelectListener { date: Date?, _: View? ->
                        endData = DateUtil.dateToString(date, "yyyy-MM-ddHH:mm:ss")
                        val sb: StringBuilder = StringBuilder(endData)
                        //Log.d("字符串：", "" + sb.toString() + " 字符长度：" + sb.length)
                        sb.insert(10, "T")
                        endData = sb.toString()
                        Log.d("字符串：", "" + endData.toString() + " 字符长度：" + endData!!.length)
                        binding.endText.text = DateUtil.date2String(date!!, formatStr)
                        getData()
                    }, currentsTime, startTime, endTime, formatStr,
                    "选择日期时间", "取消", "确定", type
                )

            }
        }
    }

    // 连接
    private fun getData() {
        Data = binding.spinner1.selectedItem.toString()
        list.clear();
        okHttp = OkHttpClient()

        /**
         * 函数：sort
         * 时间排序方式，DESC：倒序，ASC：升序，默认为ASC
         */
        val request = Request.Builder()
            .url(
                "https://api.heclouds.com/devices/${Common.Drive2ID}/datapoints?"
                        + "end=" + endData + "&" +
                        "start=" + startData + "&" +
                        "limit=" + "80" + "&" +
                        "datastream_id=" + Data + "&" +
                        "sort=" + "DESC"
            )
            .header("api-key", Common.api_key).build()
        val call: Call = okHttp!!.newCall(request)
        call.enqueue(object : Callback {
            @Throws(IOException::class)
            override fun onResponse(call: Call, response: Response) {
                try {
                    val responseData = response.body()!!.string()
                    Log.e("MQTT", responseData)
                    val historicalJsonRootBean = Json.gson!!.fromJson(
                        responseData,
                        HistoricalJsonRootBean::class.java
                    )
                    Common.HISTORYLIST = historicalJsonRootBean.getData()!!.getCount()
                    if (Common.HISTORYLIST > 0) {
                        val datapoints: List<Datapoints>? =
                            historicalJsonRootBean.getData()!!.getDatastreams()!![0].getDatapoints()
                        println(historicalJsonRootBean.getData()!!.getCount())
                        if (datapoints != null)
                            for (i in datapoints.indices) {
                                map = HashMap<String, Any>()
                                val update: String? = DateUtil.dateToString(
                                    datapoints[i].getAt(),
                                    "yyyy-MM-dd HH:mm:ss"
                                )
                                (map as HashMap<String, Any>)["Value"] = datapoints[i].getValue()!!
                                if (update != null) {
                                    (map as HashMap<String, Any>)["Time"] = update
                                }
                                list.add(map as HashMap<String, Any>)
                            }
                        initAdapter()
                    }

                } catch (e: IOException) {
                    e.printStackTrace()
                }
            }

            override fun onFailure(call: Call, e: IOException) {}
        })

    }

    private fun initAdapter() {

        mAnimationAdapter = HistoricityADapper(list)
        //打开动画
        mAnimationAdapter?.animationEnable ?: true
        mAnimationAdapter!!.addChildClickViewIds(R.id.tweetName, R.id.tweetText)
        mAnimationAdapter!!.adapterAnimation = CustomAnimation2()
        mAnimationAdapter!!.setOnItemChildClickListener(OnItemChildClickListener { adapter, view, position ->
            var content: String? = null
            val status = adapter.getItem(position) as Status
            when (view.id) {
                R.id.tweetName -> content = "name:" + status.getUserName()
                R.id.tweetText -> content = "tweetText:" + status.getUserName()
                else -> {
                }
            }
//            if (content != null) {
//                showToast(content)
//            }
        })
        mAnimationAdapter?.adapterAnimation ?: CustomAnimation2()
        Handler(Looper.getMainLooper()).postDelayed({
            mRecyclerView?.layoutManager = LinearLayoutManager(this)
            mRecyclerView?.adapter = mAnimationAdapter
        }, 100)
    }
}