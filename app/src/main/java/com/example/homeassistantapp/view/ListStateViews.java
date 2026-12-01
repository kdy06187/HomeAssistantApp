package com.example.homeassistantapp.view;

import android.view.View;
import android.widget.TextView;

import androidx.fragment.app.FragmentActivity;

import com.example.homeassistantapp.R;
import com.example.homeassistantapp.dto.Device;
import com.example.homeassistantapp.network.ConnectionState;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;

import java.util.List;

/** 홈·기기 탭이 함께 쓰는 목록 자리 상태(불러오는 중·기기 없음·불러오지 못함) 표시. */
public final class ListStateViews {
    private final View loading;
    private final View empty;
    private final View failed;
    private final TextView failedBody;
    private final MaterialButton failedButton;
    private final View fab;
    private ListFailureText failure = ListFailureText.of(ConnectionState.Kind.OK);

    /** root에 view_list_loading·view_list_empty·view_list_load_failed가 include돼 있어야 한다. */
    public ListStateViews(View root, View fab, FragmentActivity activity, Runnable retry, Runnable addDevice) {
        loading = root.findViewById(R.id.listLoadingView);
        empty = root.findViewById(R.id.emptyListView);
        failed = root.findViewById(R.id.loadFailedView);
        failedBody = root.findViewById(R.id.textLoadFailedBody);
        failedButton = root.findViewById(R.id.btnLoadFailedRetry);
        this.fab = fab;
        root.findViewById(R.id.btnEmptyAddDevice).setOnClickListener(v -> addDevice.run());
        failedButton.setOnClickListener(v -> {
            if (failure.action == ListFailureText.Action.OPEN_SETTINGS) {
                BottomNavigationView nav = activity.findViewById(R.id.bottomNavigation);
                nav.setSelectedItemId(R.id.nav_settings);
            } else {
                retry.run();
            }
        });
    }

    public void render(List<Device> devices, boolean lastLoadFailed, ConnectionState.Kind connection) {
        ListScreenState state = ListScreenState.of(devices, lastLoadFailed);
        loading.setVisibility(state == ListScreenState.LOADING ? View.VISIBLE : View.GONE);
        empty.setVisibility(state == ListScreenState.EMPTY ? View.VISIBLE : View.GONE);
        failed.setVisibility(state == ListScreenState.LOAD_FAILED ? View.VISIBLE : View.GONE);
        failure = ListFailureText.of(connection);
        failedBody.setText(failure.body);
        failedButton.setText(failure.buttonLabel);
        failedButton.setIconResource(failure.action == ListFailureText.Action.OPEN_SETTINGS
                ? R.drawable.ic_settings : R.drawable.ic_refresh);
        // 빈 상태·실패 화면에는 자기 버튼이 있다.
        boolean ownButton = state == ListScreenState.EMPTY || state == ListScreenState.LOAD_FAILED;
        fab.setVisibility(ownButton ? View.GONE : View.VISIBLE);
    }
}
