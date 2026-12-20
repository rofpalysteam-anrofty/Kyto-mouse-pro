// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.view.View;

/** One tab of the main screen. build() makes its views (called again after a change), refresh() only updates what is live. */
abstract class Page {
    final MainActivity a;
    final Ui ui;
    final Skin s;
    final Store store;
    final Backend backend;

    Page(MainActivity a) {
        this.a = a;
        this.ui = a.ui;
        this.s = a.ui.s;
        this.store = a.store;
        this.backend = a.backend;
    }

    abstract View build();

    void refresh() {
    }

    static int indexOf(String[] arr, String v) {
        for (int i = 0; i < arr.length; i++) if (arr[i].equals(v)) return i;
        return -1;
    }
}
