/*
 * Copyright (C) 2015-2016 Willi Ye <williye97@gmail.com>
 *
 * This file is part of Kernel Adiutor.
 *
 * Kernel Adiutor is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Kernel Adiutor is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Kernel Adiutor.  If not, see <http://www.gnu.org/licenses/>.
 *
 */
package com.venny.kerneltune.services.profile;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.venny.kerneltune.utils.Log;

import com.venny.kerneltune.R;
import com.venny.kerneltune.database.tools.profiles.Profiles;
import com.venny.kerneltune.services.boot.ApplyOnBoot;
import com.venny.kerneltune.utils.AppSettings;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.kernel.cpu.CPUFreq;
import com.venny.kerneltune.utils.root.RootUtils;

import java.util.ArrayList;
import java.util.List;

import cyanogenmod.app.CMStatusBarManager;
import cyanogenmod.app.CustomTile;

/**
 * Created by willi on 21.07.16.
 */
public class Tile extends BroadcastReceiver {

    private static final String NAME = "name";
    private static final String COMMANDS = "commands";
    private static final String ACTION_TOGGLE_STATE = "com.venny.kerneltune.action.ACTION_TOGGLE_STATE";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ACTION_TOGGLE_STATE.equals(intent.getAction())) {
            String name = intent.getStringExtra(NAME);
            if (name != null) Log.i(name);
            final String[] commands = intent.getStringArrayExtra(COMMANDS);
            if (commands != null) {
                final PendingResult pendingResult = goAsync();
                new Thread(() -> {
                    RootUtils.SU su = new RootUtils.SU(true, true);
                    try {
                        List<String> adjustedCommands = new ArrayList<>();
                        for (String command : commands) {
                            CPUFreq.ApplyCpu applyCpu;
                            if (command.startsWith("#") && command.contains("%d")
                                    && (applyCpu = new CPUFreq.ApplyCpu(command.substring(1))).toString() != null) {
                                adjustedCommands.addAll(ApplyOnBoot.getApplyCpu(applyCpu, su));
                            } else {
                                adjustedCommands.add(command);
                            }
                        }

                        if (!adjustedCommands.isEmpty()) {
                            su.runCommand(String.join("\n", adjustedCommands));
                        }
                    } finally {
                        su.close();
                        pendingResult.finish();
                    }
                }).start();
            }
        }
    }

    public static void publishProfileTile(List<Profiles.ProfileItem> profiles, Context context) {
        if (!Utils.hasCMSDK()) return;
        if (profiles == null || profiles.size() < 1 || !AppSettings.isProfileTile(context)) {
            try {
                CMStatusBarManager.getInstance(context).removeTile(0);
            } catch (RuntimeException ignored) {
            }
            return;
        }

        int pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

        ArrayList<CustomTile.ExpandedListItem> expandedListItems = new ArrayList<>();
        for (int i = 0; i < profiles.size(); i++) {
            CustomTile.ExpandedListItem expandedListItem = new CustomTile.ExpandedListItem();
            expandedListItem.setExpandedListItemTitle(profiles.get(i).getName());
            expandedListItem.setExpandedListItemDrawable(R.drawable.ic_profile_system);

            List<String> commands = new ArrayList<>();
            for (Profiles.ProfileItem.CommandItem commandItem : profiles.get(i).getCommands()) {
                commands.add(commandItem.getCommand());
            }
            Intent intent = new Intent(ACTION_TOGGLE_STATE);
            intent.putExtra(NAME, profiles.get(i).getName());
            intent.putExtra(COMMANDS, commands.toArray(new String[0]));
            PendingIntent pendingIntent = PendingIntent.getBroadcast(context, i, intent, pendingIntentFlags);

            expandedListItem.setExpandedListItemOnClickIntent(pendingIntent);
            expandedListItems.add(expandedListItem);
        }

        CustomTile.ListExpandedStyle listExpandedStyle = new CustomTile.ListExpandedStyle();
        listExpandedStyle.setListItems(expandedListItems);

        CustomTile mCustomTile = new CustomTile.Builder(context)
                .setExpandedStyle(listExpandedStyle)
                .setLabel(R.string.profile)
                .setIcon(R.drawable.ic_profile_system)
                .build();
        try {
            CMStatusBarManager.getInstance(context).publishTile(0, mCustomTile);
        } catch (Exception e) {
            AppSettings.saveProfileTile(false, context);
        }
    }

}
