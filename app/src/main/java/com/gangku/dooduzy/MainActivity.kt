package com.gangku.dooduzy

import android.app.AlertDialog
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private val navy = Color.parseColor("#0D2340")
    private val orange = Color.parseColor("#E0861B")
    private val black = Color.parseColor("#111111")
    private val white = Color.parseColor("#FFFFFF")
    private lateinit var statusTv: TextView
    private lateinit var radarSw: Switch
    private lateinit var kwInput: EditText
    private lateinit var roomBox: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("dooduzy_prefs", Context.MODE_PRIVATE)
        val scroll = ScrollView(this).apply { setBackgroundColor(white) }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(44, 48, 44, 64) }
        scroll.addView(root)

        val header = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(navy); setPadding(40, 40, 40, 40) }
        header.addView(TextView(this).apply { text = "두더지 · 카톡 배차 감지기"; setTextColor(white); textSize = 22f; setTypeface(null, Typeface.BOLD) })
        header.addView(TextView(this).apply { text = "강구건설기계 · 초음파 일감 포착"; setTextColor(orange); textSize = 13f; setPadding(0, 8, 0, 0) })
        root.addView(header)

        val c1 = card()
        statusTv = TextView(this).apply { textSize = 16f; setTypeface(null, Typeface.BOLD) }
        radarSw = Switch(this).apply {
            text = "초음파 일감 감지 활성화"; textSize = 15f; setTextColor(black)
            isChecked = prefs.getBoolean("radar_enabled", true); setPadding(0, 20, 0, 16)
            setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("radar_enabled", on).apply(); updateLabel(on) }
        }
        updateLabel(radarSw.isChecked)
        val b1 = Button(this).apply { text = "1단계: 카톡 알림 읽기 권한 켜기 (필수)"; setBackgroundColor(orange); setTextColor(white); setTypeface(null, Typeface.BOLD); setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } }
        val b2 = Button(this).apply { text = "2단계: 배터리 절전 제외 (꺼짐 방지)"; setBackgroundColor(navy); setTextColor(white); setOnClickListener {
            if (Build.VERSION.SDK_INT >= 23) {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                if (!pm.isIgnoringBatteryOptimizations(packageName)) startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
                else Toast.makeText(this@MainActivity, "이미 절전 제외가 완료되었습니다!", Toast.LENGTH_SHORT).show()
            }
        }}
        c1.addView(statusTv); c1.addView(radarSw); c1.addView(b1); c1.addView(Space(this).apply { minimumHeight = 14 }); c1.addView(b2)
        root.addView(Space(this).apply { minimumHeight = 24 }); root.addView(c1)

        val c2 = card()
        c2.addView(TextView(this).apply { text = "내 장비 · 지역 · 어태치 조건"; setTextColor(navy); textSize = 17f; setTypeface(null, Typeface.BOLD) })
        c2.addView(TextView(this).apply { text = "원하는 조건을 누르거나 쉼표(,)로 구분해 입력하세요."; setTextColor(black); textSize = 12f; setPadding(0, 8, 0, 14) })
        kwInput = EditText(this).apply { setText(prefs.getString("keywords", "03W, 06W, 탈부착 캐노피, 회전링크, 빗자루, 화성, 포천, 성남, 서울")); setTextColor(black); textSize = 14f; setBackgroundColor(Color.parseColor("#F4F6F9")); setPadding(24, 24, 24, 24) }
        val hScroll = HorizontalScrollView(this).apply { setPadding(0, 14, 0, 14) }
        val hRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("008", "010", "017", "02", "03W", "06W", "스키드로더", "탈부착 캐노피", "회전링크", "빗자루", "코끼리", "뿌레카", "직청").forEach { tag ->
            hRow.addView(Button(this).apply { text = "+ $tag"; textSize = 12f; setBackgroundColor(navy); setTextColor(white); setOnClickListener {
                val cur = kwInput.text.toString().trim()
                if (!cur.contains(tag)) kwInput.setText(if (cur.isEmpty()) tag else "$cur, $tag")
            }})
            hRow.addView(Space(this).apply { minimumWidth = 10 })
        }
        hScroll.addView(hRow)
        val saveBtn = Button(this).apply { text = "조건 저장 및 돈통 소리 테스트"; setBackgroundColor(orange); setTextColor(white); setTypeface(null, Typeface.BOLD); setOnClickListener {
            prefs.edit().putString("keywords", kwInput.text.toString()).apply()
            SoundAndAlertHelper.playCashRegisterSound(this@MainActivity)
            Toast.makeText(this@MainActivity, "저장 완료! (찰칵- 땡그랑!)", Toast.LENGTH_SHORT).show()
        }}
        c2.addView(kwInput); c2.addView(hScroll); c2.addView(saveBtn)
        root.addView(Space(this).apply { minimumHeight = 24 }); root.addView(c2)

        val c3 = card()
        c3.addView(TextView(this).apply { text = "카카오톡 배차방별 감지 ON/OFF"; setTextColor(navy); textSize = 17f; setTypeface(null, Typeface.BOLD) })
        c3.addView(TextView(this).apply { text = "메시지가 1번이라도 온 카톡방이 아래에 자동 등록됩니다."; setTextColor(black); textSize = 12f; setPadding(0, 8, 0, 14) })
        roomBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        c3.addView(roomBox)
        root.addView(Space(this).apply { minimumHeight = 24 }); root.addView(c3)

        setContentView(scroll)
        checkPopup(intent)
    }

    override fun onResume() {
        super.onResume()
        refreshRooms()
        if (!hasPerm()) { statusTv.text = "위 [1단계: 알림 읽기 권한]을 먼저 켜주세요!"; statusTv.setTextColor(orange) }
        else updateLabel(radarSw.isChecked)
    }

    override fun onNewIntent(intent: Intent?) { super.onNewIntent(intent); if (intent != null) checkPopup(intent) }

    private fun checkPopup(intent: Intent) {
        if (intent.getBooleanExtra("show_popup", false) && SoundAndAlertHelper.lastMatchedText.isNotEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("두더지 일감 포착! (${SoundAndAlertHelper.lastMatchedRoom})")
                .setMessage("${SoundAndAlertHelper.lastMatchedSummary}\n\n${SoundAndAlertHelper.lastMatchedText}")
                .setPositiveButton("카톡방 바로 열기 (\"손\" 들기)") { _, _ ->
                    try { SoundAndAlertHelper.lastContentIntent?.send() } catch (_: Exception) {
                        packageManager.getLaunchIntentForPackage("com.kakao.talk")?.let { startActivity(it) }
                    }
                }.setNegativeButton("닫기", null).show()
        }
    }

    private fun refreshRooms() {
        roomBox.removeAllViews()
        val prefs = getSharedPreferences("dooduzy_prefs", Context.MODE_PRIVATE)
        val rooms = prefs.getStringSet("known_rooms", emptySet()) ?: emptySet()
        val muted = prefs.getStringSet("muted_rooms", emptySet())?.toMutableSet() ?: mutableSetOf()
        if (rooms.isEmpty()) { roomBox.addView(TextView(this).apply { text = "아직 감지된 카톡방이 없습니다."; setTextColor(Color.GRAY); textSize = 13f }); return }
        rooms.forEach { r ->
            roomBox.addView(Switch(this).apply {
                text = r; textSize = 14f; setTextColor(black); isChecked = !muted.contains(r); setPadding(0, 10, 0, 10)
                setOnCheckedChangeListener { _, on -> if (on) muted.remove(r) else muted.add(r); prefs.edit().putStringSet("muted_rooms", muted).apply() }
            })
        }
    }

    private fun updateLabel(on: Boolean) {
        statusTv.text = if (on) "● 초음파 감지중 · 두더지가 일감을 물어오는중..." else "○ 감지 일시정지됨"
        statusTv.setTextColor(if (on) navy else Color.GRAY)
    }

    private fun hasPerm(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        return flat.split(":").any { ComponentName.unflattenFromString(it)?.packageName == packageName }
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(36, 36, 36, 36)
        background = GradientDrawable().apply { setColor(white); setStroke(4, navy); cornerRadius = 24f }
    }
}
