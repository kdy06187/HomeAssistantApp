package com.example.homeassistantapp.alert;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.homeassistantapp.api.HomeAssistantApi;
import com.example.homeassistantapp.network.RetrofitClient;
import com.example.homeassistantapp.network.ServerDefaults;
import com.example.homeassistantapp.security.StoredSecret;
import com.example.homeassistantapp.security.TokenStore;

import java.io.IOException;
import java.net.Inet4Address;
import java.util.List;

import okhttp3.ResponseBody;
import retrofit2.Response;

/** 15분마다 백그라운드에서 한 번 확인한다. */
public class OfflineCheckWorker extends Worker {
    private static final String TAG = "OfflineCheckWorker";

    public OfflineCheckWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            checkOnce(getApplicationContext());
        } catch (RuntimeException e) {
            // 예외 메시지에는 서버 주소가 들어갈 수 있어 종류만 남긴다.
            Log.w(TAG, "확인 실패: " + e.getClass().getSimpleName());
        }
        // 실패로 끝내면 재시도가 끼어들어 확인 간격이 흐트러진다. 다음 주기에 다시 확인한다.
        return Result.success();
    }

    private void checkOnce(Context context) {
        if (!AlertStateStore.isEnabled(context) || !OfflineNotifier.canNotify(context)) return;
        StoredSecret token = TokenStore.read(context);
        if (token.state != StoredSecret.State.OK) return;
        if (AppVisibility.isVisible()) return;

        // 주소보다 먼저 읽어야 그 뒤에 주소가 바뀐 것을 알아챈다.
        int revision = AlertStateStore.revision(context);
        AlertState state = AlertStateStore.load(context);
        SharedPreferences prefs = context.getSharedPreferences(ServerDefaults.PREFS_NAME, Context.MODE_PRIVATE);
        String ip = prefs.getString(ServerDefaults.KEY_SERVER_IP, ServerDefaults.IP);
        String port = prefs.getString(ServerDefaults.KEY_SERVER_PORT, ServerDefaults.PORT);

        Network network = findHomeWifi(context, ip);
        if (network == null) return;

        long nowMs = System.currentTimeMillis();
        List<AlertAction> actions = OfflineCheck.run(
                withToken -> requestList(network, ip, port, withToken ? token.value : null),
                state, networkKey(context, network, ip, port), nowMs);
        finish(context, revision, state, actions);
    }

    private void finish(Context context, int revision, AlertState state, List<AlertAction> actions) {
        // 확인 도중 Wi-Fi가 끊기면 작업이 중단된다. 그때의 통신 실패는 서버 탓이 아니므로 버린다.
        if (isStopped()) return;
        // 알림과 저장 사이에 스위치가 꺼지면 지운 알림이 다시 남을 수 있어, 둘을 한 번에 잠근다.
        synchronized (AlertStateStore.class) {
            if (revision != AlertStateStore.revision(context)) return;
            // 응답을 기다리는 사이에 앱을 열었거나 알림을 막았을 수 있다. 저장하지 않아야 다음 확인에서 다시 알린다.
            if (AppVisibility.isVisible() || !OfflineNotifier.canNotify(context)) return;
            OfflineNotifier.apply(context, actions);
            AlertStateStore.saveIfCurrent(context, revision, state);
        }
    }

    /** 서버와 같은 내부망에 있는 Wi-Fi. 없으면 null. */
    private Network findHomeWifi(Context context, String serverIp) {
        Network assigned = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ? getNetwork() : null;
        if (assigned != null) return isHomeWifi(context, assigned, serverIp) ? assigned : null;
        // VPN을 쓰거나 Wi-Fi에 인터넷이 없으면 기본 네트워크가 Wi-Fi가 아니어서 연결된 것을 모두 본다.
        for (Network network : connectivity(context).getAllNetworks()) {
            if (isHomeWifi(context, network, serverIp)) return network;
        }
        return null;
    }

    private static boolean isHomeWifi(Context context, Network network, String serverIp) {
        NetworkCapabilities capabilities = connectivity(context).getNetworkCapabilities(network);
        LinkProperties link = connectivity(context).getLinkProperties(network);
        if (capabilities == null || link == null) return false;
        if (!capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                || !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)) return false;

        for (LinkAddress address : link.getLinkAddresses()) {
            if (address.getAddress() instanceof Inet4Address && HomeNetwork.contains(
                    address.getAddress().getHostAddress(), address.getPrefixLength(), serverIp)) return true;
        }
        return false;
    }

    /**
     * 확인을 마친 서버인지 가리는 값. 주소가 바뀌면 다시 확인하도록 주소도 넣는다.
     * 네트워크 번호는 재부팅하면 다시 쓰일 수 있어 부팅 횟수를 붙인다. 부팅 횟수를 모르면 null.
     */
    private static String networkKey(Context context, Network network, String ip, String port) {
        int bootCount = Settings.Global.getInt(context.getContentResolver(), Settings.Global.BOOT_COUNT, -1);
        return bootCount < 0 ? null : bootCount + ":" + network.getNetworkHandle() + ":" + ip + ":" + port;
    }

    private static OfflineCheck.Reply requestList(Network network, String ip, String port, String token)
            throws IOException {
        HomeAssistantApi api = RetrofitClient.createAlertApi(ip, port, token, network.getSocketFactory());
        Response<ResponseBody> response = api.getDeviceListRaw().execute();
        try (ResponseBody body = response.isSuccessful() ? response.body() : response.errorBody()) {
            return new OfflineCheck.Reply(response.code(), body != null ? body.string() : null);
        }
    }

    private static ConnectivityManager connectivity(Context context) {
        return context.getSystemService(ConnectivityManager.class);
    }
}
