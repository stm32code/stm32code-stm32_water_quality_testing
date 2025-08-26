package com.example.waterqualitydetection.DIYViews

import android.content.Context
import android.view.LayoutInflater
import androidx.appcompat.app.AlertDialog
import com.example.intelligentmedicinecabinet.Model.Medicine
import com.example.intelligentmedicinecabinet.Utils.OnChangeData
import com.example.waterqualitydetection.Utils.HandlerAction
import com.example.waterqualitydetection.databinding.UpdateAlertdialogViewBinding

class AlertDialogT(
    private val context: Context,
    private val medicine: Medicine,
    private val theOnChangeData: OnChangeData
) : HandlerAction {
    private var builder = AlertDialog.Builder(context)
    private lateinit var alertDialog: AlertDialog
    private lateinit var binding: UpdateAlertdialogViewBinding


    /**
     *  显示
     */
    fun showDialog() {
        binding = UpdateAlertdialogViewBinding.inflate(LayoutInflater.from(context))
        builder.setTitle("修改数据").setView(binding.root)
        alertDialog = builder.create()
        binding.medicineNameText.setText(medicine.mname)
        binding.medicineNumText.setText(medicine.mnum.toString())
        binding.submitBtn.setOnClickListener {

        }
        alertDialog.show()
    }

    /**
     *
     */
    fun dismissDialog() {
        alertDialog.dismiss()
    }
}