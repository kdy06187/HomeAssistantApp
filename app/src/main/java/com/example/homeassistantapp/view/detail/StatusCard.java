package com.example.homeassistantapp.view.detail;

import android.view.View;
import android.widget.CompoundButton;
import android.widget.ImageButton;
import android.widget.TextView;

import com.example.homeassistantapp.R;
import com.example.homeassistantapp.view.HomeTile;
import com.example.homeassistantapp.view.StateChip;
import com.google.android.material.materialswitch.MaterialSwitch;

/** 상태·제어 카드. 표시 값은 홈 타일과 같은 HomeTile 규칙을 쓴다(켜는 중 잠금 포함). */
public final class StatusCard {

    public interface Listener {
        void onToggle(boolean turnOn);
        void onRefresh();
    }

    private final TextView chip;
    private final MaterialSwitch toggle;
    private final ImageButton refresh;
    private final TextView hint;
    private final CompoundButton.OnCheckedChangeListener onUserToggle;

    public StatusCard(View root, Listener listener) {
        chip = root.findViewById(R.id.tvDetailState);
        toggle = root.findViewById(R.id.switchDetail);
        refresh = root.findViewById(R.id.btnDetailRefresh);
        hint = root.findViewById(R.id.tvDetailHint);
        onUserToggle = (button, isChecked) -> {
            if (button.isPressed()) listener.onToggle(isChecked);
        };
        toggle.setOnCheckedChangeListener(onUserToggle);
        refresh.setOnClickListener(v -> listener.onRefresh());
    }

    public void bind(HomeTile tile) {
        StateChip.apply(chip, tile.chipText, tile.tone);
        chip.setContentDescription(tile.chipDescription);
        // 손을 뗀 뒤에도 눌림 표시가 잠깐 남아 isPressed만으로는 부족하다. 갱신하는 동안 리스너를 뗀다.
        toggle.setOnCheckedChangeListener(null);
        toggle.setChecked(tile.switchChecked);
        toggle.setOnCheckedChangeListener(onUserToggle);
        toggle.setEnabled(tile.switchEnabled);
        toggle.setContentDescription(tile.name + " 켜기");
        refresh.setVisibility(tile.showsRefresh ? View.VISIBLE : View.GONE);
        refresh.setContentDescription(tile.name + " 상태 새로고침");
        hint.setVisibility(tile.hintText == null ? View.GONE : View.VISIBLE);
        hint.setText(tile.hintText);
    }
}
