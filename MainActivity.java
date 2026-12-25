package com.fairouz.dose;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(FzWatchPlugin.class);
        super.onCreate(savedInstanceState);
    }
}
