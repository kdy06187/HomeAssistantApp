package com.example.homeassistantapp.fragment;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.example.homeassistantapp.viewmodel.DeviceViewModel;
import com.example.homeassistantapp.viewmodel.ForceOffPrompt;
import com.google.android.material.color.MaterialColors;

/** PC가 종료 신호를 받지 못했을 때 강제로 끌지 묻는다. */
public class ForceOffDialog extends DialogFragment {
    private static final String TAG = "ForceOffDialog";
    private static final String ARG_DEVICE_ID = "deviceId";
    private static final String ARG_MESSAGE = "message";

    private DeviceViewModel viewModel;

    public static void show(FragmentManager fm, ForceOffPrompt prompt) {
        // 회전하면 시스템이 창을 되살리므로, 이미 있으면 새로 띄우지 않는다.
        if (fm.isStateSaved() || fm.findFragmentByTag(TAG) != null) return;
        ForceOffDialog dialog = new ForceOffDialog();
        Bundle args = new Bundle();
        args.putString(ARG_DEVICE_ID, prompt.deviceId);
        args.putString(ARG_MESSAGE, prompt.message());
        dialog.setArguments(args);
        dialog.show(fm, TAG);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(DeviceViewModel.class);
        // 프로세스가 죽었다 살아나면 창만 남고 기다리는 확인은 없다.
        viewModel.getForceOffPrompt().observe(this, prompt -> {
            if (prompt == null) dismissAllowingStateLoss();
        });
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        String deviceId = requireArguments().getString(ARG_DEVICE_ID);
        return new AlertDialog.Builder(requireContext())
                .setTitle("강제로 끌까요?")
                .setMessage(requireArguments().getString(ARG_MESSAGE))
                .setPositiveButton("강제로 끄기", (d, which) -> viewModel.confirmForceOff(deviceId))
                .setNegativeButton("취소", (d, which) -> viewModel.cancelForceOff())
                .create();
    }

    @Override
    public void onStart() {
        super.onStart();
        // 버튼은 창이 보인 뒤(super.onStart)에야 만들어진다.
        AlertDialog dialog = (AlertDialog) requireDialog();
        Button confirm = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        confirm.setTextColor(MaterialColors.getColor(confirm, androidx.appcompat.R.attr.colorError));
    }

    /** 바깥 누름·뒤로 가기. onDismiss는 회전 때도 불리므로 거기서 취소하지 않는다. */
    @Override
    public void onCancel(@NonNull DialogInterface dialog) {
        super.onCancel(dialog);
        viewModel.cancelForceOff();
    }
}
