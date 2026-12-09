package tw.local.callassist

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.telecom.TelecomManager
import android.view.accessibility.AccessibilityManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

class MainActivity : ComponentActivity() {
    private var enabled by mutableStateOf(false)
    private var lastAction by mutableStateOf("")
    override fun onResume() {
        super.onResume()
        val manager = getSystemService(AccessibilityManager::class.java)
        enabled = manager.getEnabledAccessibilityServiceList(-1).any {
            ComponentName.unflattenFromString(it.id) == ComponentName(this, LineService::class.java)
        }
        val prefs = getSharedPreferences("status", MODE_PRIVATE)
        lastAction = prefs.getString("message", null)?.let {
            DateFormat.getDateTimeInstance().format(Date(prefs.getLong("time", 0))) + "　" + it
        } ?: "尚無錄製操作紀錄"
    }

    private fun open(action: String) {
        try { startActivity(Intent(action)) }
        catch (_: android.content.ActivityNotFoundException) {
            Toast.makeText(this, "請依畫面上的路徑開啟設定", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF385971))) {
                Scaffold { inset ->
                    Column(Modifier.padding(inset).verticalScroll(rememberScrollState())
                        .padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("通話錄音助手", style = MaterialTheme.typography.headlineMedium)
                        Text("一般電話", style = MaterialTheme.typography.titleLarge)
                        Text("三星電話 → ⋮ → 設定 → 錄製通話。若有「自動錄製通話」，開啟後選「所有通話」，來電與去電都交由三星錄製。")
                        OutlinedButton(onClick = { open(TelecomManager.ACTION_SHOW_CALL_SETTINGS) }) { Text("開啟電話設定") }
                        val prefs = remember { getSharedPreferences("status", MODE_PRIVATE) }
                        var samsungNative by remember { mutableStateOf(prefs.getBoolean("samsungNative", false)) }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Switch(checked = samsungNative, onCheckedChange = {
                                samsungNative = it
                                prefs.edit().putBoolean("samsungNative", it).apply()
                            })
                            Text("我已在三星啟用自動錄音，只需助手操作 LINE")
                        }
                        Text("LINE 語音", style = MaterialTheme.typography.titleLarge)
                        Text("使用 LINE 26.16.0 以上版本，到主頁 → 設定 → LINE Labs，開啟「通話錄製」。雙方帳號須在相同的支援地區，一對一語音最長錄一小時。")
                        Text("自動按下錄音", style = MaterialTheme.typography.titleLarge)
                        Text("在協助工具的「已安裝的應用程式」啟用本助手。接通後，助手會辨識三星或 LINE 通話畫面，代按可辨識的錄音鍵。")
                        Text("助手只檢查這兩種通話介面的控制項。錄音由原應用程式保存。LINE 會播報給雙方，並依網路設定將錄音送至 Keep 筆記。")
                        Button(onClick = { open(Settings.ACTION_ACCESSIBILITY_SETTINGS) }) {
                            Text(if (enabled) "自動操作已開啟 · 管理設定" else "啟用自動操作")
                        }
                        HorizontalDivider()
                        Text("最近一次操作", style = MaterialTheme.typography.titleMedium)
                        Text(lastAction)
                        Text("首次測試請讓雙方各說一句，掛斷後回聽。三星錄音在電話設定的「錄製的通話」，LINE 錄音在聊天室選單的「通話錄製」。")
                    }
                }
            }
        }
    }
}
