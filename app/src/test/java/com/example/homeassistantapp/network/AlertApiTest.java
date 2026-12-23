package com.example.homeassistantapp.network;

import com.example.homeassistantapp.api.HomeAssistantApi;

import org.junit.Test;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.net.SocketFactory;

import retrofit2.Response;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class AlertApiTest {
    private static final String EMPTY_DEVICES_JSON = "{\"totalCount\":0,\"devices\":[]}";

    @Test
    public void nullToken_omitsAuthorizationHeader() throws IOException {
        AtomicBoolean hasAuthHeader = new AtomicBoolean(true);
        AtomicReference<String> authHeader = new AtomicReference<>("unset");
        ServerSocket server = startServer(200, EMPTY_DEVICES_JSON, hasAuthHeader, authHeader);
        try {
            HomeAssistantApi api = RetrofitClient.createAlertApi(
                    "127.0.0.1", portOf(server), null, null);
            Response<?> response = api.getDeviceListRaw().execute();
            try {
                assertEquals(200, response.code());
            } finally {
                closeQuietly(response);
            }
            assertFalse(hasAuthHeader.get());
            assertNull(authHeader.get());
        } finally {
            server.close();
        }
    }

    @Test
    public void nonNullToken_sendsBearerAuthorizationHeader() throws IOException {
        AtomicBoolean hasAuthHeader = new AtomicBoolean(false);
        AtomicReference<String> authHeader = new AtomicReference<>();
        ServerSocket server = startServer(200, EMPTY_DEVICES_JSON, hasAuthHeader, authHeader);
        try {
            HomeAssistantApi api = RetrofitClient.createAlertApi(
                    "127.0.0.1", portOf(server), "test-token", null);
            Response<?> response = api.getDeviceListRaw().execute();
            try {
                assertEquals(200, response.code());
            } finally {
                closeQuietly(response);
            }
            assertTrue(hasAuthHeader.get());
            assertEquals("Bearer test-token", authHeader.get());
        } finally {
            server.close();
        }
    }

    @Test
    public void customSocketFactory_isUsedForRequest() throws IOException {
        TrackingSocketFactory socketFactory = new TrackingSocketFactory();
        ServerSocket server = startServer(200, EMPTY_DEVICES_JSON, new AtomicBoolean(), new AtomicReference<>());
        try {
            HomeAssistantApi api = RetrofitClient.createAlertApi(
                    "127.0.0.1", portOf(server), "test-token", socketFactory);
            Response<?> response = api.getDeviceListRaw().execute();
            try {
                assertEquals(200, response.code());
            } finally {
                closeQuietly(response);
            }
            assertTrue(socketFactory.createdCount() > 0);
        } finally {
            server.close();
        }
    }

    @Test
    public void unauthorizedAndNetworkFailure_doNotChangeGlobalConnectionState() throws IOException {
        ServerSocket server = startServer(
                401, "{\"error\":{\"code\":\"UNAUTHORIZED\"}}", new AtomicBoolean(), new AtomicReference<>());
        try {
            HomeAssistantApi api = RetrofitClient.createAlertApi(
                    "127.0.0.1", portOf(server), "test-token", null);
            Response<?> response = api.getDeviceListRaw().execute();
            try {
                assertEquals(401, response.code());
            } finally {
                closeQuietly(response);
            }
            assertFalse(RetrofitClient.isTokenRejected());
            assertFalse(RetrofitClient.consumeTokenNotice());
            assertEquals(ConnectionState.Kind.OK, RetrofitClient.getConnectionState().getValue());
        } finally {
            server.close();
        }

        // 연결을 즉시 끊는 임시 소켓으로 통신 실패를 일으킨다.
        try (ServerSocket closingServer = new ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"))) {
            Thread acceptor = new Thread(() -> {
                while (!closingServer.isClosed()) {
                    try (Socket accepted = closingServer.accept()) {
                        accepted.close();
                    } catch (IOException ignored) {
                        break;
                    }
                }
            });
            acceptor.setDaemon(true);
            acceptor.start();

            HomeAssistantApi api = RetrofitClient.createAlertApi(
                    "127.0.0.1", String.valueOf(closingServer.getLocalPort()), "test-token", null);
            try {
                api.getDeviceListRaw().execute();
                fail("IOException expected");
            } catch (IOException expected) {
                // 예상된 통신 실패
            }
            assertFalse(RetrofitClient.isTokenRejected());
            assertFalse(RetrofitClient.consumeTokenNotice());
            assertEquals(ConnectionState.Kind.OK, RetrofitClient.getConnectionState().getValue());
        }
    }

    /** 요청 하나를 받아 Authorization 헤더를 적어 두고 정해진 답을 보내는 임시 서버. */
    private static ServerSocket startServer(
            int statusCode,
            String responseBody,
            AtomicBoolean hasAuthHeader,
            AtomicReference<String> authHeader) throws IOException {
        ServerSocket server = new ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"));
        Thread responder = new Thread(() -> {
            try (Socket socket = server.accept()) {
                BufferedReader request = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
                String auth = null;
                for (String line = request.readLine(); line != null && !line.isEmpty(); line = request.readLine()) {
                    if (line.regionMatches(true, 0, "Authorization:", 0, 14)) auth = line.substring(14).trim();
                }
                hasAuthHeader.set(auth != null);
                authHeader.set(auth);
                byte[] body = responseBody.getBytes(StandardCharsets.UTF_8);
                String head = "HTTP/1.1 " + statusCode + " Test\r\nContent-Type: application/json\r\n"
                        + "Content-Length: " + body.length + "\r\nConnection: close\r\n\r\n";
                socket.getOutputStream().write(head.getBytes(StandardCharsets.US_ASCII));
                socket.getOutputStream().write(body);
                socket.getOutputStream().flush();
            } catch (IOException ignored) {
                // 테스트가 끝나 서버를 닫은 경우
            }
        });
        responder.setDaemon(true);
        responder.start();
        return server;
    }

    private static String portOf(ServerSocket server) {
        return String.valueOf(server.getLocalPort());
    }

    private static void closeQuietly(Response<?> response) {
        if (response == null) return;
        try {
            if (response.body() instanceof Closeable) ((Closeable) response.body()).close();
        } catch (IOException ignored) {
        }
        if (response.errorBody() != null) {
            response.errorBody().close();
        }
    }

    private static final class TrackingSocketFactory extends SocketFactory {
        private final SocketFactory delegate = SocketFactory.getDefault();
        private final AtomicInteger created = new AtomicInteger();

        int createdCount() {
            return created.get();
        }

        @Override
        public Socket createSocket() throws IOException {
            created.incrementAndGet();
            return delegate.createSocket();
        }

        @Override
        public Socket createSocket(String host, int port) throws IOException {
            created.incrementAndGet();
            return delegate.createSocket(host, port);
        }

        @Override
        public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException {
            created.incrementAndGet();
            return delegate.createSocket(host, port, localHost, localPort);
        }

        @Override
        public Socket createSocket(InetAddress host, int port) throws IOException {
            created.incrementAndGet();
            return delegate.createSocket(host, port);
        }

        @Override
        public Socket createSocket(
                InetAddress address, int port, InetAddress localAddress, int localPort) throws IOException {
            created.incrementAndGet();
            return delegate.createSocket(address, port, localAddress, localPort);
        }
    }
}
