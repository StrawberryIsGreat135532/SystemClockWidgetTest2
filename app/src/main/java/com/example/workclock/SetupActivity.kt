package com.example.workclock

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class SetupActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(this, WorkAdminReceiver::class.java)
        val isOwner = dpm.isProfileOwnerApp(packageName)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 48)
        }

        val status = TextView(this).apply {
            text = if (isOwner) {
                "Active: This app is the Profile Owner."
            } else {
                "Personal side: Tap below to create the Work Profile."
            }
            textSize = 18f
        }
        layout.addView(status)

        if (!isOwner) {
            val createBtn = Button(this).apply {
                text = "Create Work Profile"
                setOnClickListener {
                    val intent = Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE).apply {
                        putExtra(
                            DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME,
                            adminComponent
                        )
                    }
                    startActivity(intent)
                }
            }
            layout.addView(createBtn)
        } else {
            val toggleBtn = Button(this).apply {
                text = "Toggle Hidden Target Apps"
                setOnClickListener {
                    val prefs = getSharedPreferences("work_clock_prefs", Context.MODE_PRIVATE)
                    val nextHidden = !prefs.getBoolean("hidden_state", false)
                    WorkClockWidgetProvider.TARGET_PACKAGES.forEach { pkg ->
                        try {
                            dpm.setApplicationHidden(adminComponent, pkg, nextHidden)
                        } catch (_: Exception) {
                        }
                    }
                    prefs.edit().putBoolean("hidden_state", nextHidden).apply()
                    status.text = if (nextHidden) "Target apps: HIDDEN" else "Target apps: VISIBLE"
                }
            }
            layout.addView(toggleBtn)
        }

        setContentView(layout)
    }
}
