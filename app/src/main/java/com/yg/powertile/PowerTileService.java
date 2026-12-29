package com.yg.powertile;

import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.util.Log;

public class PowerTileService extends TileService {
    @Override
    public void onTileAdded() {
        super.onTileAdded();
        updateTile();
    }

    @Override
    public void onStartListening() {
        super.onStartListening();
        updateTile();
    }

    private void updateTile() {
        Tile tile = getQsTile();
        if (tile == null) {
            return;
        }
        tile.setLabel("电源");
        tile.setIcon(Icon.createWithResource(this, android.R.drawable.ic_lock_power_off));
        tile.setState(ShellRunner.isReady() ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.updateTile();
    }

    @Override
    public void onClick() {
        Intent next = new Intent(this,
                ShellRunner.isReady() ? PowerMenuActivity.class : MainActivity.class);
        next.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        try {
            if (Build.VERSION.SDK_INT >= 34) {
                PendingIntent pendingIntent = PendingIntent.getActivity(
                        this, 0, next,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                startActivityAndCollapse(pendingIntent);
            } else {
                startActivityAndCollapse(next);
            }
            Log.d("PowerTile", "menu opened, shizukuReady=" + ShellRunner.isReady());
        } catch (Throwable t) {
            Log.e("PowerTile", "cannot open power menu", t);
        }
    }
}
