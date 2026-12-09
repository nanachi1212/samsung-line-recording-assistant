package tw.local.callassist

import org.junit.Assert.assertEquals
import org.junit.Test

class CallRulesTest {
    private val line = setOf("語音通話", "掛斷", "開始錄製")
    private val phone = setOf("00:04", "結束通話", "錄音")
    @Test fun lineVoiceEitherDirection() { assertEquals(CallRules.Decision.START, CallRules.decide(line, true)) }
    @Test fun noRecordingOutsideCall() { assertEquals(CallRules.Decision.WAIT, CallRules.decide(line, false)) }
    @Test fun skipGroupAndVideo() {
        for (label in listOf("切換鏡頭", "群組通話"))
            assertEquals(CallRules.Decision.WAIT, CallRules.decide(line + label, true))
    }
    @Test fun skipOrdinaryChat() { assertEquals(CallRules.Decision.WAIT, CallRules.decide(setOf("開始錄製"), true)) }
    @Test fun neverStopExistingRecording() {
        assertEquals(CallRules.Decision.RECORDING, CallRules.decide(line + "停止錄製", true))
        assertEquals(CallRules.Decision.RECORDING, CallRules.samsung(phone + "停止錄音"))
    }
    @Test fun samsungConnectedOnly() {
        assertEquals(CallRules.Decision.START, CallRules.samsung(phone))
        assertEquals(CallRules.Decision.WAIT, CallRules.samsung(phone - "00:04"))
        assertEquals(CallRules.Decision.WAIT, CallRules.samsung(phone - "結束通話"))
    }
    @Test fun samsungMenuOnlyDuringConnectedCall() {
        assertEquals(CallRules.Decision.OPEN_MENU, CallRules.samsung(phone - "錄音" + "更多選項"))
        assertEquals(CallRules.Decision.WAIT, CallRules.samsung(setOf("更多選項")))
        assertEquals(CallRules.Decision.WAIT, CallRules.samsung(setOf("錄製通話")))
        assertEquals(CallRules.Decision.START, CallRules.samsung(setOf("錄製通話"), true))
        assertEquals(CallRules.Decision.RECORDING, CallRules.samsung(setOf("停止錄音"), true))
    }
}
