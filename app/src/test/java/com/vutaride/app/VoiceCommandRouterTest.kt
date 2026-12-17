package com.vutaride.app

import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceCommandRouterTest {
    @Test fun recognizesVietnameseMapAndMusicCommands() {
        assertEquals(VoiceCommand.OPEN_MAP, VoiceCommandRouter.resolve("Mở bản đồ"))
        assertEquals(VoiceCommand.OPEN_MUSIC, VoiceCommandRouter.resolve("Mở nhạc"))
    }
    @Test fun recognizesSafetyAndDashboardCommands() {
        assertEquals(VoiceCommand.OPEN_SAFETY, VoiceCommandRouter.resolve("Mở trung tâm an toàn"))
        assertEquals(VoiceCommand.OPEN_DASHBOARD, VoiceCommandRouter.resolve("Mở bảng điều khiển"))
    }
    @Test fun recognizesEmergencyCenterCommands() {
        assertEquals(VoiceCommand.OPEN_EMERGENCY, VoiceCommandRouter.resolve("Mở trung tâm khẩn cấp"))
        assertEquals(VoiceCommand.OPEN_EMERGENCY, VoiceCommandRouter.resolve("SOS"))
    }
    @Test fun recognizesStatusAndUnknownPhrases() {
        assertEquals(VoiceCommand.READ_STATUS, VoiceCommandRouter.resolve("Đọc trạng thái"))
        assertEquals(VoiceCommand.UNKNOWN, VoiceCommandRouter.resolve("xin chào"))
        assertEquals(VoiceCommand.UNKNOWN, VoiceCommandRouter.resolve("   "))
    }
}
