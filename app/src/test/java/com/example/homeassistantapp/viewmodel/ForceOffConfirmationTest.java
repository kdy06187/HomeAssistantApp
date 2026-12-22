package com.example.homeassistantapp.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.homeassistantapp.dto.ControlRequest;
import com.example.homeassistantapp.network.ApiError;
import com.google.gson.Gson;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

public class ForceOffConfirmationTest {
    private final Gson gson = new Gson();

    private static ApiError error(int httpCode, String code) {
        return ApiError.parse(httpCode, "{\"error\":{\"code\":\"" + code + "\",\"message\":\"m\"}}");
    }

    private static ControlOutcome pcAgentUnavailable() {
        return ControlOutcome.of(409, error(409, "PC_AGENT_UNAVAILABLE"));
    }

    @Test
    public void ask_acceptsPcAgentUnavailableForNormalOff() {
        ForceOffConfirmation confirmation = new ForceOffConfirmation();
        ControlOutcome outcome = ControlOutcome.of(409, error(409, "PC_AGENT_UNAVAILABLE"));

        assertTrue(confirmation.ask(outcome, new ControlRequest("PC_1", "OFF"), "작업 컴퓨터"));
        assertNotNull(confirmation.waiting());
        assertEquals("PC_1", confirmation.waiting().deviceId);
        assertEquals("작업 컴퓨터", confirmation.waiting().deviceName);
    }

    @Test
    public void ask_rejectsOtherConflictsAndErrors() {
        ForceOffConfirmation confirmation = new ForceOffConfirmation();
        ControlRequest off = new ControlRequest("PC_1", "OFF");

        assertFalse(confirmation.ask(ControlOutcome.of(409, error(409, "COMMAND_BLOCKED")), off, "작업 컴퓨터"));
        assertNull(confirmation.waiting());

        assertFalse(confirmation.ask(ControlOutcome.of(409, error(409, "UNKNOWN_CODE")), off, "작업 컴퓨터"));
        assertNull(confirmation.waiting());

        assertFalse(confirmation.ask(ControlOutcome.of(409, ApiError.parse(409, "")), off, "작업 컴퓨터"));
        assertNull(confirmation.waiting());

        assertFalse(confirmation.ask(ControlOutcome.of(502, error(502, "DEVICE_UNREACHABLE")), off, "작업 컴퓨터"));
        assertNull(confirmation.waiting());
    }

    @Test
    public void ask_rejectsOnCommandAndAlreadyForcedRequest() {
        ForceOffConfirmation confirmation = new ForceOffConfirmation();
        ControlOutcome outcome = pcAgentUnavailable();

        assertFalse(confirmation.ask(outcome, new ControlRequest("PC_1", "ON"), "작업 컴퓨터"));
        assertNull(confirmation.waiting());

        assertFalse(confirmation.ask(outcome, ControlRequest.forceOff("PC_1"), "작업 컴퓨터"));
        assertNull(confirmation.waiting());
    }

    @Test
    public void cancel_clearsWaitingAndPreventsSending() {
        ForceOffConfirmation confirmation = new ForceOffConfirmation();
        List<ControlRequest> sent = new ArrayList<>();

        assertTrue(confirmation.ask(pcAgentUnavailable(), new ControlRequest("PC_1", "OFF"), "작업 컴퓨터"));
        assertTrue(sent.isEmpty());

        confirmation.cancel();
        assertNull(confirmation.waiting());

        confirmation.confirm("PC_1", sent::add);
        assertTrue(sent.isEmpty());
    }

    @Test
    public void confirmWithoutAsk_doesNotSend() {
        ForceOffConfirmation confirmation = new ForceOffConfirmation();
        List<ControlRequest> sent = new ArrayList<>();

        confirmation.confirm("PC_1", sent::add);
        assertTrue(sent.isEmpty());
    }

    @Test
    public void confirm_sendsForceOffRequestOnce() {
        ForceOffConfirmation confirmation = new ForceOffConfirmation();
        List<ControlRequest> sent = new ArrayList<>();

        assertTrue(confirmation.ask(pcAgentUnavailable(), new ControlRequest("PC_1", "OFF"), "작업 컴퓨터"));
        confirmation.confirm("PC_1", sent::add);
        confirmation.confirm("PC_1", sent::add);

        assertEquals(1, sent.size());
        assertEquals("{\"deviceId\":\"PC_1\",\"command\":\"OFF\",\"force\":true}", gson.toJson(sent.get(0)));
        assertNull(confirmation.waiting());
    }

    @Test
    public void confirmWithOtherDeviceId_doesNotSendAndKeepsWaiting() {
        ForceOffConfirmation confirmation = new ForceOffConfirmation();
        List<ControlRequest> sent = new ArrayList<>();

        assertTrue(confirmation.ask(pcAgentUnavailable(), new ControlRequest("PC_1", "OFF"), "작업 컴퓨터"));
        confirmation.confirm("PC_2", sent::add);

        assertTrue(sent.isEmpty());
        assertNotNull(confirmation.waiting());
        assertEquals("PC_1", confirmation.waiting().deviceId);
    }

    @Test
    public void ask_ignoresOtherDeviceWhileWaiting_andAllowsAfterCancel() {
        ForceOffConfirmation confirmation = new ForceOffConfirmation();

        assertTrue(confirmation.ask(pcAgentUnavailable(), new ControlRequest("PC_1", "OFF"), "작업 컴퓨터"));
        assertFalse(confirmation.ask(pcAgentUnavailable(), new ControlRequest("PC_2", "OFF"), "노트북"));
        assertNotNull(confirmation.waiting());
        assertEquals("PC_1", confirmation.waiting().deviceId);

        confirmation.cancel();
        assertNull(confirmation.waiting());

        assertTrue(confirmation.ask(pcAgentUnavailable(), new ControlRequest("PC_2", "OFF"), "노트북"));
        assertNotNull(confirmation.waiting());
        assertEquals("PC_2", confirmation.waiting().deviceId);
    }

    @Test
    public void retryAfterForcedFailure_omitsForceAndAsksAgainOn409() {
        ForceOffConfirmation confirmation = new ForceOffConfirmation();
        List<ControlRequest> sent = new ArrayList<>();

        assertTrue(confirmation.ask(pcAgentUnavailable(), new ControlRequest("PC_1", "OFF"), "작업 컴퓨터"));
        confirmation.confirm("PC_1", sent::add);

        ControlRequest forced = sent.get(0);
        ControlFailure failure = new ControlFailure(forced.deviceId, "작업 컴퓨터", forced.command, "실패");
        ControlRequest retry = new ControlRequest(failure.deviceId, failure.command);

        String retryJson = gson.toJson(retry);
        assertEquals("{\"deviceId\":\"PC_1\",\"command\":\"OFF\"}", retryJson);
        assertFalse(retryJson.contains("force"));

        assertTrue(confirmation.ask(pcAgentUnavailable(), retry, "작업 컴퓨터"));
        assertNotNull(confirmation.waiting());
        assertEquals("PC_1", confirmation.waiting().deviceId);
    }

    @Test
    public void promptMessage_usesParticlesFallbackAndWarnsDataLoss() {
        String withFinalConsonant = new ForceOffPrompt("PC_1", "노트북").message();
        String withoutFinalConsonant = new ForceOffPrompt("PC_1", "작업 컴퓨터").message();
        String withNullName = new ForceOffPrompt("PC_1", null).message();
        String withEmptyName = new ForceOffPrompt("PC_1", "").message();

        assertEquals("‘노트북’이 종료 신호를 받지 못해서 전원을 그대로 뒀어요. 강제로 끄면 저장하지 않은 작업을 잃을 수 있어요.",
                withFinalConsonant);
        assertEquals("‘작업 컴퓨터’가 종료 신호를 받지 못해서 전원을 그대로 뒀어요. 강제로 끄면 저장하지 않은 작업을 잃을 수 있어요.",
                withoutFinalConsonant);
        assertEquals("PC가 종료 신호를 받지 못해서 전원을 그대로 뒀어요. 강제로 끄면 저장하지 않은 작업을 잃을 수 있어요.",
                withNullName);
        assertEquals("PC가 종료 신호를 받지 못해서 전원을 그대로 뒀어요. 강제로 끄면 저장하지 않은 작업을 잃을 수 있어요.",
                withEmptyName);
        assertTrue(withFinalConsonant.contains("저장하지 않은 작업을 잃을 수"));
    }

    @Test
    public void onlyForceOffConfirmation_callsControlRequestForceOff() throws IOException {
        // 확인 절차를 거치지 않고 강제 요청을 만드는 경로가 생기지 않도록 막는다.
        String path = "src/main/java";
        File root = new File(path).exists() ? new File(path) : new File("app/" + path);
        List<String> callers = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root.toPath())) {
            for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".java"))::iterator) {
                String src = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
                if (src.contains("ControlRequest.forceOff(")) callers.add(p.getFileName().toString());
            }
        }
        assertEquals(Collections.singletonList("ForceOffConfirmation.java"), callers);
    }
}
