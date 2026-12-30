package com.voidstrap.android;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationManagerCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;

public final class MusicFragment extends Page {
    static final int ID = 0x00ff0001;
    private LinearLayout root;

    public MusicFragment() {
        super(R.layout.fragment_integrations);
    }

    @Override
    protected CharSequence title() {
        return "Music";
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle saved) {
        root = v.findViewById(R.id.integrations_sections);
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    protected void refresh() {
        if (root == null) return;
        root.removeAllViews();
        Context c = requireContext();
        boolean access = NotificationManagerCompat.getEnabledListenerPackages(c).contains(c.getPackageName());
        boolean draw = Settings.canDrawOverlays(c);
        LinearLayout music = SettingRows.section(root, "Music overlay");

        SettingRows.row(music, "Notification access", "Lets Voidstrap see and control your music player", button(access ? "Allowed" : "Allow",
                new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        SettingRows.row(music, "Display over other apps", "Lets the player float over Roblox", button(draw ? "Allowed" : "Allow",
                new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + c.getPackageName()))));

        MaterialSwitch toggle = new MaterialSwitch(c);
        toggle.setChecked(MusicListener.wanted(c) && access && draw);
        toggle.setEnabled(access && draw);
        toggle.setOnCheckedChangeListener((b, on) -> MusicListener.want(c, on));
        SettingRows.row(music, "Floating player", "Tap the note to open it, drag to move it", toggle);
    }

    private MaterialButton button(String text, Intent intent) {
        MaterialButton button = new MaterialButton(requireContext());
        button.setText(text);
        button.setOnClickListener(v -> startActivity(intent));
        return button;
    }
}
