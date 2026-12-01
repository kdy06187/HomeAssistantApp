package com.example.homeassistantapp.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class NoticeTest {
    @Test
    public void briefHasNoAction() {
        Notice n = Notice.brief("설정을 저장했어요.");
        assertFalse(n.important);
        assertNull(n.actionLabel());
        assertEquals("설정을 저장했어요.", n.message);
    }

    @Test
    public void importantStaysLongerWithConfirm() {
        Notice n = Notice.important("복구 안내");
        assertTrue(n.important);
        assertEquals("확인", n.actionLabel());
        assertTrue(Notice.IMPORTANT_DURATION_MS >= 6000);
    }
}
