package com.example.bekotvremote

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BekoRemoteApp(this) }
    }
}

@Composable
fun BekoRemoteApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("beko_remote", Context.MODE_PRIVATE) }
    var ip by remember { mutableStateOf(prefs.getString("tv_ip", "192.168.0.197") ?: "192.168.0.197") }
    var status by remember { mutableStateOf("جاهز لفحص اتصال التلفزيون على الشبكة المحلية") }
    var checking by remember { mutableStateOf(false) }
    var pairingPort by remember { mutableStateOf<Boolean?>(null) }
    var remotePort by remember { mutableStateOf<Boolean?>(null) }
    val scope = rememberCoroutineScope()

    MaterialTheme {
        Scaffold { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Beko TV Remote", style = MaterialTheme.typography.headlineMedium)
                Text("المرحلة 1 — فحص الاتصال المحلي", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = ip,
                    onValueChange = { ip = it.trim() },
                    label = { Text("عنوان IP للتلفزيون") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    enabled = !checking && ip.isNotBlank(),
                    onClick = {
                        prefs.edit().putString("tv_ip", ip).apply()
                        checking = true
                        status = "عم نفحص منافذ خدمة الريموت…"
                        scope.launch {
                            val results = withContext(Dispatchers.IO) {
                                Pair(checkPort(ip, 6467), checkPort(ip, 6466))
                            }
                            pairingPort = results.first
                            remotePort = results.second
                            status = when {
                                results.first && results.second -> "المنفذان متاحان؛ الشبكة جاهزة للانتقال إلى تنفيذ الاقتران الآمن."
                                !results.first && !results.second -> "لم نتمكن من الوصول إلى منافذ الريموت. تأكد أن التلفزيون مستيقظ وعلى نفس Wi‑Fi."
                                else -> "ظهر اتصال جزئي فقط. قد تكون الخدمة غير جاهزة أو أن الشبكة تحجب أحد المنفذين."
                            }
                            checking = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (checking) "جاري الفحص…" else "فحص اتصال التلفزيون") }

                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("نتيجة فحص الشبكة", style = MaterialTheme.typography.titleMedium)
                        PortResult("منفذ الاقتران 6467", pairingPort)
                        PortResult("منفذ التحكم 6466", remotePort)
                        HorizontalDivider()
                        Text(status, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Text("لوحة التحكم", style = MaterialTheme.typography.titleMedium)
                Text("أزرار التحكم ستتفعل بعد إضافة بروتوكول الاقتران الآمن؛ فحص المنفذ وحده لا يعني أن التطبيق أصبح مقترناً.", style = MaterialTheme.typography.bodySmall)
                RemotePadPlaceholder()
                Spacer(Modifier.weight(1f))
                Text("ملاحظة: هذه نسخة تشخيصية للمشروع وليست APK نهائياً. لا ترسل أوامر للتلفزيون حتى الآن.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun checkPort(host: String, port: Int): Boolean {
    return try {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(host, port), 1800)
            true
        }
    } catch (_: Exception) { false }
}

@Composable
private fun PortResult(label: String, available: Boolean?) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Text(when (available) { true -> "متاح"; false -> "غير متاح"; null -> "لم يُفحص" }, color = when (available) {
            true -> MaterialTheme.colorScheme.primary
            false -> MaterialTheme.colorScheme.error
            null -> MaterialTheme.colorScheme.onSurfaceVariant
        })
    }
}

@Composable
private fun RemotePadPlaceholder() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = {}, enabled = false) { Text("↑") }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = {}, enabled = false) { Text("←") }
            OutlinedButton(onClick = {}, enabled = false) { Text("OK") }
            OutlinedButton(onClick = {}, enabled = false) { Text("→") }
        }
        OutlinedButton(onClick = {}, enabled = false) { Text("↓") }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = {}, enabled = false) { Text("رجوع") }
            OutlinedButton(onClick = {}, enabled = false) { Text("الرئيسية") }
        }
    }
}
