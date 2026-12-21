// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.app.Application;

/** Runs first in the app's process: loads the language that was chosen (English until the person picks another). */
public class KytoApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        T.init(this);
    }
}
