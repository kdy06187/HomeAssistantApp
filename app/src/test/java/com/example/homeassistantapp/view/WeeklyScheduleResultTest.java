package com.example.homeassistantapp.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class WeeklyScheduleResultTest {

    @Test
    public void of_neverRun_returnsUnrunMessageWithoutFailure() {
        WeeklyScheduleResult result = WeeklyScheduleResult.of(null, null);
        assertEquals("아직 실행한 적 없어요", result.text);
        assertFalse(result.failed);
    }

    @Test
    public void of_succeededAndAccepted_areNotFailed() {
        WeeklyScheduleResult succeeded = WeeklyScheduleResult.of("2026-12-22", "SUCCEEDED");
        assertEquals("12월 22일 · 실행했어요", succeeded.text);
        assertFalse(succeeded.failed);

        WeeklyScheduleResult accepted = WeeklyScheduleResult.of("2026-12-22", "ACCEPTED");
        assertEquals("12월 22일 · 명령을 보냈어요. 결과는 기기 상태에서 확인해 주세요", accepted.text);
        assertFalse(accepted.failed);
    }

    @Test
    public void of_knownFailureCodes_returnSpecificMessagesAndFailed() {
        WeeklyScheduleResult pcUnavailable = WeeklyScheduleResult.of("2026-12-22", "PC_AGENT_UNAVAILABLE");
        assertEquals("12월 22일 · PC가 종료 신호를 받지 못해 끄지 않았어요", pcUnavailable.text);
        assertTrue(pcUnavailable.failed);

        WeeklyScheduleResult blocked = WeeklyScheduleResult.of("2026-12-22", "COMMAND_BLOCKED");
        assertEquals("12월 22일 · 기기가 명령을 막았어요. PC라면 이미 꺼져 있었을 수 있어요", blocked.text);
        assertTrue(blocked.failed);

        WeeklyScheduleResult unreachable = WeeklyScheduleResult.of("2026-12-22", "DEVICE_UNREACHABLE");
        assertEquals("12월 22일 · 기기가 응답하지 않아 실행하지 못했어요", unreachable.text);
        assertTrue(unreachable.failed);

        WeeklyScheduleResult cancelled = WeeklyScheduleResult.of("2026-12-22", "CANCELLED");
        assertEquals("12월 22일 · 서버가 꺼지면서 취소됐어요", cancelled.text);
        assertTrue(cancelled.failed);
    }

    @Test
    public void of_unknownResultCode_returnsGenericFailureAndFailed() {
        WeeklyScheduleResult unknown = WeeklyScheduleResult.of("2026-12-22", "SOME_NEW_ERROR");
        assertEquals("12월 22일 · 실행하지 못했어요", unknown.text);
        assertTrue(unknown.failed);
    }

    @Test
    public void of_nullResultWithDate_returnsUnknownOutcomeWithoutFailure() {
        WeeklyScheduleResult result = WeeklyScheduleResult.of("2026-12-22", null);
        assertEquals("12월 22일 · 실행했지만 결과를 알 수 없어요", result.text);
        assertFalse(result.failed);
    }

    @Test
    public void of_missingOrInvalidDate_omitsDatePrefixAndFormatsSingleDigitDate() {
        WeeklyScheduleResult withoutDate = WeeklyScheduleResult.of(null, "SUCCEEDED");
        assertEquals("실행했어요", withoutDate.text);
        assertFalse(withoutDate.failed);

        WeeklyScheduleResult badDate = WeeklyScheduleResult.of("bad-date", "DEVICE_UNREACHABLE");
        assertEquals("기기가 응답하지 않아 실행하지 못했어요", badDate.text);
        assertTrue(badDate.failed);

        WeeklyScheduleResult singleDigit = WeeklyScheduleResult.of("2026-01-05", "SUCCEEDED");
        assertEquals("1월 5일 · 실행했어요", singleDigit.text);
        assertFalse(singleDigit.failed);
    }
}
