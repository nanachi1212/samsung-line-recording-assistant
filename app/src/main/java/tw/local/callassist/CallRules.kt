package tw.local.callassist

internal object CallRules {
    val start = setOf("開始錄製", "開始錄音", "start recording")
    private val stop = setOf("停止錄製", "停止錄音", "stop recording", "錄製中", "錄製通話中", "暫停錄製", "recording in progress")
    private val end = setOf("結束通話", "通話結束", "結束電話", "掛斷", "掛斷電話", "end call", "hang up", "leave call")
    private val voice = setOf("語音通話", "line語音通話", "line 語音通話", "voice call", "line voice call",
        "切換為視訊通話", "切換至視訊通話", "開始視訊通話", "switch to video call", "start video call")
    private val videoOrGroup = setOf("視訊通話中", "群組通話", "group call", "turn off camera", "關閉攝影機",
        "切換攝影機", "切換鏡頭", "switch camera", "switch to voice call", "切換為語音通話")
    enum class Decision { WAIT, START, RECORDING, OPEN_MENU }
    val samsungMore = setOf("更多", "更多選項", "其他選項", "more", "more options")
    val samsungStart = setOf("錄音", "錄製通話", "錄製", "record", "record call", "開始錄音")
    private val duration = Regex("""(?:\d{1,2}:)?\d{1,3}:\d{2}""")
    fun samsung(labels: Set<String>, inOpenedMenu: Boolean = false): Decision {
        val connected = labels.any { it in end || it == "結束通話按鈕" } && labels.any(duration::matches)
        if (!connected && !inOpenedMenu) return Decision.WAIT
        if (labels.any { it in stop || it == "stop recording call" }) return Decision.RECORDING
        if (labels.any { it in samsungStart }) return Decision.START
        return if (connected && labels.any { it in samsungMore }) Decision.OPEN_MENU else Decision.WAIT
    }
    fun decide(labels: Set<String>, communication: Boolean): Decision {
        if (!communication || labels.none { it in end } || labels.none { it in voice } ||
            labels.any { it in videoOrGroup }) return Decision.WAIT
        if (labels.any { it in stop }) return Decision.RECORDING
        return if (labels.any { it in start }) Decision.START else Decision.WAIT
    }
}
