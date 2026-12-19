// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.core;

/** Milliseconds on any steady clock (the service uses SystemClock.uptimeMillis(), the tests a fake one). */
public interface Clock {
    long now();
}
