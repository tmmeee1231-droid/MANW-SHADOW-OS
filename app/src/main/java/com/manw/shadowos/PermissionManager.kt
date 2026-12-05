package com.manw.shadowos

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

private data class ManwPermission(
    val title: String,
    val description: String,
    val permission: String,
    val minApi: Int = Build.VERSION_CODES.M
)

/**
 * Android keeps runtime grants independently of MANW sessions.
 * This screen checks the OS state; it never stores a fake "granted" flag
 * and never tries to prevent the user or Android from revoking access.
 */
@Composable
internal fun PermissionCenter() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val permissions = remember {
        buildList {
            add(ManwPermission("الكاميرا", "تُطلب فقط عند إضافة ميزة تصوير تستخدم الكاميرا.", Manifest.permission.CAMERA))
            add(ManwPermission("الميكروفون", "تُطلب فقط عند تشغيل ميزة تسجيل أو اتصال صوتي.", Manifest.permission.RECORD_AUDIO))
            add(ManwPermission("الموقع", "تُطلب فقط إذا أضاف MANW ميزة تحتاج موقعك.", Manifest.permission.ACCESS_FINE_LOCATION))
            if (Build.VERSION.SDK_INT >= 33) {
                add(ManwPermission("الإشعارات", "لإظهار إشعارات التطبيق على Android 13 أو أحدث.", Manifest.permission.POST_NOTIFICATIONS, 33))
            }
        }
    }
    val granted = remember { mutableStateMapOf<String, Boolean>() }
    fun refresh() {
        permissions.forEach { item ->
            granted[item.permission] = item.minApi > Build.VERSION.SDK_INT ||
                ContextCompat.checkSelfPermission(context, item.permission) == PackageManager.PERMISSION_GRANTED
        }
    }
    val refreshState = rememberUpdatedState(::refresh)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshState.value.invoke()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        refresh()
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        refresh()
    }

    Surface(color = Color(0xFF151820), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("إدارة أذونات MANW", color = Color(0xFFFF2638), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(
                "الموافقة تظل محفوظة بعد انتهاء الجلسة طالما Android لم يسحبها. لا يطلب التطبيق الإذن تلقائيًا؛ اختر الإذن عند الحاجة.",
                color = Color(0xFF9AA3B2), fontSize = 11.sp
            )
            permissions.forEach { item ->
                val isGranted = granted[item.permission] == true
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(item.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(item.description, color = Color(0xFF9AA3B2), fontSize = 10.sp)
                        Text(
                            if (isGranted) "ممنوح من Android" else "غير ممنوح",
                            color = if (isGranted) Color(0xFF55D6A2) else Color(0xFFFFB4BC),
                            fontSize = 10.sp
                        )
                    }
                    if (isGranted) {
                        OutlinedButton(onClick = {
                            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            })
                        }) { Text("الإعدادات", fontSize = 10.sp) }
                    } else {
                        Button(
                            onClick = { launcher.launch(item.permission) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF2638))
                        ) { Text("سماح", fontSize = 10.sp) }
                    }
                }
            }
            Text(
                "ملاحظة: هذه الأذونات ليست مستخدمة في وظائف الإصدار الحالية كلها؛ لا تمنح إذنًا إلا عند الحاجة. قد يعيد Android ضبط أذونات التطبيقات غير المستخدمة.",
                color = Color(0xFFFFB4BC), fontSize = 10.sp
            )
        }
    }
}
