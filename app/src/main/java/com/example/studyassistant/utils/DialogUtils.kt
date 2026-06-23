package com.example.studyassistant.utils

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.WindowManager
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.example.studyassistant.R

object DialogUtils {
    fun showConfirmDialog(
        context: Context,
        title: String,
        message: String,
        positiveText: String,
        negativeText: String = "Không",
        destructive: Boolean = false,
        onConfirm: () -> Unit,
    ) {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_app_confirm, null)
        val titleView = view.findViewById<TextView>(R.id.tvDialogTitle)
        val messageView = view.findViewById<TextView>(R.id.tvDialogMessage)
        val negativeButton = view.findViewById<TextView>(R.id.btnDialogNegative)
        val positiveButton = view.findViewById<TextView>(R.id.btnDialogPositive)

        titleView.text = title
        messageView.text = message
        negativeButton.text = negativeText
        positiveButton.text = positiveText

        positiveButton.setTextColor(
            ContextCompat.getColor(context, if (destructive) R.color.red else R.color.blue)
        )
        positiveButton.setBackgroundResource(
            if (destructive) R.drawable.bg_dialog_action_danger else R.drawable.bg_dialog_action_primary
        )

        val dialog = AlertDialog.Builder(context)
            .setView(view)
            .create()

        negativeButton.setOnClickListener { dialog.dismiss() }
        positiveButton.setOnClickListener {
            dialog.dismiss()
            onConfirm()
        }

        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                (context.resources.displayMetrics.widthPixels * 0.86f).toInt(),
                WindowManager.LayoutParams.WRAP_CONTENT
            )
        }
    }
}
