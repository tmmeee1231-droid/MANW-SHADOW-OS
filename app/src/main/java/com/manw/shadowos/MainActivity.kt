package com.manw.shadowos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Void = Color(0xFF070707)
private val Panel = Color(0xFF151515)
private val Crimson = Color(0xFFFF2638)
private val Muted = Color(0xFF9A9A9A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ShadowHome() }
    }
}

@Composable
fun ShadowHome() {
    MaterialTheme(colorScheme = darkColorScheme(
        background = Void,
        surface = Panel,
        primary = Crimson,
        onBackground = Color.White,
        onSurface = Color.White
    )) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Void)
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text("🦅 MANW 👻", color = Crimson, fontSize = 30.sp, fontWeight = FontWeight.Black)
            Text("SHADOW OS", color = Color.White, fontSize = 13.sp, letterSpacing = 5.sp)
            Spacer(Modifier.height(8.dp))
            Text("SHADOW CORE", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("مركز التحكم الذكي — اختر مساحة العمل", color = Muted, fontSize = 14.sp)
            FeatureCard("المساعد الذكي", "أوامر طبيعية بالعربية والإنجليزية")
            FeatureCard("مختبر الأكواد", "مساحة آمنة لكتابة وتجربة الأكواد")
            FeatureCard("أدوات الصور والمستندات", "تحرير وتحسين الملفات")
            FeatureCard("إدارة أجهزتي", "إدارة مصرح بها وبموافقتك")
            Spacer(Modifier.weight(1f))
            Text("SHADOW MODE  •  ROOT MODE (صلاحيات بإذن المستخدم)", color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun FeatureCard(title: String, subtitle: String) {
    Surface(
        color = Panel,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = Crimson, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
    }
}
