package com.example.homeassistantapp.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.ZoneId;
import java.time.ZoneOffset;

public class DeleteNoticeTest {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    @Test
    public void confirmTellsConsequencesBeforeDeleting() {
        String msg = DeleteNotice.confirmMessage("거실 전등");
        assertTrue(msg.startsWith("‘거실 전등’ 기기를 삭제할까요?"));
        assertTrue(msg.contains("연결도 끊겨서"));
        assertTrue(msg.contains("다시 추가해야 해요"));
        assertTrue(msg.contains("90일 동안 보관돼요"));
        assertTrue(msg.contains("이 기기의 예약도 멈춰요"));
        assertTrue(msg.contains("예약도 다시 실행돼요"));
    }

    @Test
    public void confirmWithoutName() {
        assertTrue(DeleteNotice.confirmMessage(null).startsWith("이 기기를 삭제할까요?"));
    }

    @Test
    public void deletedShowsServerDate() {
        assertEquals("‘거실 전등’을 삭제했어요. 2027년 2월 15일까지 다시 추가하면 기록을 이어받아요.",
                DeleteNotice.deletedMessage("거실 전등", "2027-02-15T03:00:00Z", SEOUL));
    }

    @Test
    public void dateUsesPhoneTimeZone() {
        // UTC 23시는 서울로 다음 날이다.
        assertTrue(DeleteNotice.deletedMessage("플러그", "2027-02-15T23:00:00Z", SEOUL).contains("2027년 2월 16일까지"));
        assertTrue(DeleteNotice.deletedMessage("플러그", "2027-02-15T23:00:00Z", ZoneOffset.UTC).contains("2027년 2월 15일까지"));
    }

    @Test
    public void particleFollowsLastLetter() {
        assertTrue(DeleteNotice.deletedMessage("플러그", "2027-02-15T03:00:00Z", SEOUL).startsWith("‘플러그’를 삭제했어요."));
        assertTrue(DeleteNotice.deletedMessage("TV", "2027-02-15T03:00:00Z", SEOUL).startsWith("‘TV’을(를) 삭제했어요."));
    }

    @Test
    public void missingOrBrokenDateFallsBackTo90Days() {
        String expected = "‘거실 전등’을 삭제했어요. 90일 안에 다시 추가하면 기록을 이어받아요.";
        assertEquals(expected, DeleteNotice.deletedMessage("거실 전등", null, SEOUL));
        assertEquals(expected, DeleteNotice.deletedMessage("거실 전등", "", SEOUL));
        assertEquals(expected, DeleteNotice.deletedMessage("거실 전등", "2027-02-15", SEOUL));
    }

    @Test
    public void deletedWithoutName() {
        assertTrue(DeleteNotice.deletedMessage(null, null, SEOUL).startsWith("기기를 삭제했어요."));
    }
}
