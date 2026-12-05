package com.manw.shadowos

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Void = Color(0xFF08090C)
private val Panel = Color(0xFF151820)
private val Panel2 = Color(0xFF1C222D)
private val Crimson = Color(0xFFFF2638)
private val Muted = Color(0xFF9AA3B2)
private val Green = Color(0xFF55D6A2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ManwApp() }
    }
}

private enum class Page(val title: String) {
    HOME("الرئيسية"), CORE("SHADOW CORE"), LAB("المختبر"), CODE("CODE"), VAULT("الخزنة"), SETTINGS("الإعدادات")
}

@Composable
private fun ManwApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("manw_settings", Context.MODE_PRIVATE) }
    var pageName by rememberSaveable { mutableStateOf(Page.HOME.name) }
    var shadowMode by rememberSaveable { mutableStateOf(prefs.getBoolean("shadow_mode", true)) }
    var rootMode by rememberSaveable { mutableStateOf(prefs.getBoolean("root_mode", false)) }
    var assistantInput by rememberSaveable { mutableStateOf("") }
    var assistantReply by rememberSaveable { mutableStateOf("أنا SHADOW CORE. اكتب أمرًا أو اختر أداة من المختبر.") }
    var selectedFile by rememberSaveable { mutableStateOf("لم يتم اختيار ملف بعد") }
    var codeDraft by rememberSaveable { mutableStateOf(prefs.getString("saved_code", "// اكتب كودك هنا").orEmpty()) }
    var codeSaved by rememberSaveable { mutableStateOf(prefs.getString("saved_code", "")?.isNotBlank() == true) }
    val history = remember { mutableStateListOf<String>() }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selectedFile = uri.lastPathSegment ?: uri.toString()
            assistantReply = "تم اختيار الملف بنجاح. الوصول للملف يتم من خلال منتقي ملفات Android."
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Crimson, background = Void, surface = Panel,
        onPrimary = Color.White, onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(
            containerColor = Void,
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Color.White) {
                    listOf(Page.HOME, Page.CORE, Page.LAB, Page.CODE, Page.VAULT, Page.SETTINGS).forEach { item ->
                        NavigationBarItem(
                            selected = pageName == item.name,
                            onClick = { pageName = item.name },
                            icon = { Text(when(item) {
                                Page.HOME -> "⌂"; Page.CORE -> "◈"; Page.LAB -> "⌘"
                                Page.CODE -> "</>"; Page.VAULT -> "▣"; Page.SETTINGS -> "⚙"
                            }, fontSize = 19.sp) },
                            label = { Text(item.title, fontSize = 9.sp, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Crimson, selectedTextColor = Crimson,
                                indicatorColor = Color(0xFF34202A), unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                Header()
                when (Page.valueOf(pageName)) {
                    Page.HOME -> HomeScreen(
                        onCore = { pageName = Page.CORE.name },
                        onLab = { pageName = Page.LAB.name },
                        onVault = { pageName = Page.VAULT.name }, onCode = { pageName = Page.CODE.name }
                    )
                    Page.CORE -> CoreScreen(
                        input = assistantInput,
                        onInput = { assistantInput = it },
                        reply = assistantReply,
                        onSend = {
                            val command = assistantInput.trim()
                            if (command.isNotEmpty()) {
                                assistantReply = handleCommand(context, command)
                                history.add(0, command)
                                if (history.size > 12) history.removeAt(history.lastIndex)
                                assistantInput = ""
                            }
                        },
                        history = history,
                        onOpenVault = { pageName = Page.VAULT.name }
                    )
                    Page.LAB -> LabScreen(onNetwork = { assistantReply = networkStatus(context); pageName = Page.CORE.name },
                        onFiles = { pageName = Page.VAULT.name }, onCode = { pageName = Page.CODE.name })
                    Page.CODE -> CodeScreen(code = codeDraft, onCode = { codeDraft = it; codeSaved = false }, saved = codeSaved,
                        onSave = { prefs.edit().putString("saved_code", codeDraft).apply(); codeSaved = true },
                        onCopy = { (context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("MANW code", codeDraft)) })
                    Page.VAULT -> VaultScreen(selectedFile = selectedFile, onPick = {
                        filePicker.launch(arrayOf("*/*"))
                    })
                    Page.SETTINGS -> SettingsScreen(
                        shadowMode = shadowMode, rootMode = rootMode,
                        onShadow = {
                            shadowMode = it
                            prefs.edit().putBoolean("shadow_mode", it).apply()
                        },
                        onRoot = {
                            rootMode = it
                            prefs.edit().putBoolean("root_mode", it).apply()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF0D1016)).padding(horizontal = 20.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("🦅 MANW 👻", color = Crimson, fontSize = 24.sp, fontWeight = FontWeight.Black)
            Text("SHADOW OS  /  PERSONAL CONTROL CENTER", color = Muted, fontSize = 8.sp, letterSpacing = 1.5.sp)
        }
        Box(Modifier.size(9.dp).background(Green, CircleShape))
        Spacer(Modifier.width(7.dp))
        Text("ONLINE", color = Green, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HomeScreen(onCore: () -> Unit, onLab: () -> Unit, onVault: () -> Unit, onCode: () -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("أهلاً بك في مركز MANW", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("نظامك الشخصي للأدوات والإنتاجية والتجارب.", color = Muted, fontSize = 13.sp)
        }
        item {
            Surface(color = Panel, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().clickable(onClick = onCore)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("◈  SHADOW CORE", color = Crimson, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("ابدأ محادثة مع مركز الأوامر", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("أوامر محلية سريعة + مساحة جاهزة لربط مزود ذكاء اصطناعي.", color = Muted, fontSize = 12.sp)
                    Text("افتح المساعد  →", color = Crimson, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item { Text("مساحات العمل", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        item { FeatureCard("⌘", "NETWORK LAB", "تشخيص حالة اتصال الإنترنت والشبكة الحالية", onLab) }
        item { FeatureCard("▣", "FILE VAULT", "اختيار ملفاتك وفتحها بأمان عبر Android", onVault) }
        item { FeatureCard("</>", "CODE WORKSPACE", "اكتب الأكواد واحفظها على جهازك وانسخها بضغطة", onCode) }
        item {
            Surface(color = Color(0xFF25151B), shape = RoundedCornerShape(14.dp)) {
                Text("تنبيه أمان: التطبيق لا يتجاوز قفل Android ولا يتحكم في أجهزة أخرى دون تصريح واضح.", color = Color(0xFFFFB4BC), fontSize = 11.sp, modifier = Modifier.padding(14.dp))
            }
        }
    }
}

@Composable
private fun FeatureCard(icon: String, title: String, description: String, onClick: () -> Unit) {
    Surface(color = Panel, shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, color = Crimson, fontSize = 25.sp, modifier = Modifier.width(45.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(description, color = Muted, fontSize = 11.sp)
            }
            Text("›", color = Crimson, fontSize = 25.sp)
        }
    }
}

@Composable
private fun CoreScreen(
    input: String, onInput: (String) -> Unit, reply: String, onSend: () -> Unit,
    history: List<String>, onOpenVault: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Text("SHADOW CORE", color = Crimson, fontSize = 20.sp, fontWeight = FontWeight.Black)
        Text("مركز الأوامر المحلي", color = Muted, fontSize = 12.sp)
        Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().weight(1f)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("🦅 MANW CORE", color = Crimson, fontWeight = FontWeight.Bold)
                Text(reply, color = Color.White, fontSize = 14.sp)
                Divider(color = Panel2)
                Text("جرّب: مساعدة • الوقت • حالة الشبكة • فتح الملفات", color = Muted, fontSize = 11.sp)
                if (history.isNotEmpty()) {
                    Text("آخر الأوامر", color = Muted, fontSize = 11.sp)
                    history.take(5).forEach { Text("› $it", color = Color.LightGray, fontSize = 11.sp) }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = input, onValueChange = onInput, modifier = Modifier.weight(1f).padding(10.dp),
                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp),
                decorationBox = { inner ->
                    Box {
                        if (input.isEmpty()) Text("اكتب أمرك هنا...", color = Muted, fontSize = 13.sp)
                        inner()
                    }
                }
            )
            Button(onClick = onSend, colors = ButtonDefaults.buttonColors(containerColor = Crimson), shape = RoundedCornerShape(10.dp)) {
                Text("إرسال")
            }
        }
        Text("ملاحظة: المحادثة الذكية السحابية تحتاج إعداد مزود AI ومفتاح API بشكل آمن.", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun LabScreen(onNetwork: () -> Unit, onFiles: () -> Unit, onCode: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("SHADOW LAB", color = Crimson, fontSize = 21.sp, fontWeight = FontWeight.Black)
            Text("أدوات محلية تعمل على جهازك", color = Muted, fontSize = 12.sp)
        }
        item { FeatureCard("⌁", "فحص الاتصال", "نوع اتصال الشبكة والإنترنت المتاح", onNetwork) }
        item { FeatureCard("▣", "مستكشف الملفات", "اختر ملفًا باستخدام منتقي Android الرسمي", onFiles) }
        item { FeatureCard("</>", "CODE WORKSPACE", "محرر أكواد محلي مع حفظ ونسخ", onCode) }
        item {
            Surface(color = Panel, shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("CODE WORKSPACE", color = Crimson, fontWeight = FontWeight.Bold)
                    Text("سيتم توسيعها لتشغيل أدوات تطوير آمنة وإدارة مشاريعك. لا يتم تنفيذ أوامر النظام تلقائيًا.", color = Muted, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun CodeScreen(code: String, onCode: (String) -> Unit, saved: Boolean, onSave: () -> Unit, onCopy: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("CODE WORKSPACE", color = Crimson, fontSize = 21.sp, fontWeight = FontWeight.Black)
        Text("محرر محلي — اكتب وعدّل واحفظ على هاتفك.", color = Muted, fontSize = 12.sp)
        Surface(color = Panel, shape = RoundedCornerShape(15.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
            BasicTextField(value = code, onValueChange = onCode, modifier = Modifier.fillMaxSize().padding(14.dp),
                textStyle = androidx.compose.ui.text.TextStyle(color = Color(0xFFE7EAF0), fontSize = 13.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                decorationBox = { inner -> Box { if (code.isEmpty()) Text("// اكتب الكود هنا...", color = Muted); inner() } })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onSave, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Crimson)) { Text("حفظ على الجهاز") }
            OutlinedButton(onClick = onCopy, modifier = Modifier.weight(1f)) { Text("نسخ الكود") }
        }
        Text(if (saved) "✓ آخر نسخة محفوظة محليًا" else "توجد تعديلات غير محفوظة", color = if (saved) Green else Muted, fontSize = 11.sp)
        Text("المحرر لا يشغّل الأكواد تلقائيًا ولا ينفّذ أوامر نظام.", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun VaultScreen(selectedFile: String, onPick: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        Text("FILE VAULT", color = Crimson, fontSize = 21.sp, fontWeight = FontWeight.Black)
        Text("ملفاتك تظل تحت تحكم Android وأذوناتك.", color = Muted, fontSize = 12.sp)
        Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("الملف المحدد", color = Color.White, fontWeight = FontWeight.Bold)
                Text(selectedFile, color = Muted, fontSize = 12.sp)
                Button(onClick = onPick, colors = ButtonDefaults.buttonColors(containerColor = Crimson)) {
                    Text("اختيار ملف من الجهاز")
                }
            }
        }
        Text("يستخدم التطبيق منتقي الملفات الرسمي، ولا يطلب صلاحية شاملة للوصول إلى كل ملفات الهاتف.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun SettingsScreen(
    shadowMode: Boolean, rootMode: Boolean, onShadow: (Boolean) -> Unit, onRoot: (Boolean) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("إعدادات النظام", color = Crimson, fontSize = 21.sp, fontWeight = FontWeight.Black)
        SettingRow("SHADOW MODE", "مساحة العمل الإبداعية", shadowMode, onShadow)
        SettingRow("ROOT MODE", "واجهة أدوات متقدمة؛ لا تمنح Root فعليًا", rootMode, onRoot)
        PermissionCenter()
        Surface(color = Panel, shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("إصدار التطبيق 0.2.0", color = Color.White, fontWeight = FontWeight.Bold)
                Text("MANW SHADOW OS • Android native", color = Muted, fontSize = 11.sp)
                Text("لا تشارك مفاتيح API أو كلمات المرور داخل المحادثات أو المستودع العام.", color = Color(0xFFFFB4BC), fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Surface(color = Panel, shape = RoundedCornerShape(14.dp)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold)
                Text(subtitle, color = Muted, fontSize = 10.sp)
            }
            Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedThumbColor = Crimson, checkedTrackColor = Color(0xFF57212B)))
        }
    }
}

private fun handleCommand(context: Context, command: String): String {
    val normalized = command.lowercase(Locale.ROOT)
    return when {
        normalized in listOf("مساعدة", "help", "الأوامر", "commands") ->
            "الأوامر المتاحة الآن:\n• الوقت / time\n• التاريخ / date\n• حالة الشبكة / network\n• فتح الملفات / files"
        normalized.contains("وقت") || normalized == "time" ->
            "الوقت الآن: " + SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        normalized.contains("تاريخ") || normalized == "date" ->
            "التاريخ: " + SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(Date())
        normalized.contains("شبك") || normalized == "network" || normalized == "internet" ->
            networkStatus(context)
        normalized.contains("ملف") || normalized == "files" ->
            "افتح تبويب FILE VAULT ثم اضغط اختيار ملف من الجهاز."
        else ->
            "استلمت أمرك: «$command»\nهذا الإصدار ينفذ الأوامر المحلية الأساسية. لفهم مفتوح للطلبات والردود الذكية، يلزم ربط SHADOW CORE بمزود ذكاء اصطناعي."
    }
}

private fun networkStatus(context: Context): String {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = manager.activeNetwork
    val capabilities = network?.let { manager.getNetworkCapabilities(it) }
    if (capabilities == null) return "لا يوجد اتصال شبكة نشط حاليًا."
    val type = when {
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "بيانات الهاتف"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
        else -> "اتصال آخر"
    }
    val internet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    val validated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    return "نوع الاتصال: $type\nتوفر مسار إنترنت: ${if (internet) "نعم" else "لا"}\nتم التحقق من الإنترنت بواسطة Android: ${if (validated) "نعم" else "غير مؤكد"}"
}
