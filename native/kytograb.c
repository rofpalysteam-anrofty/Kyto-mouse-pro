/* Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
 *
 * Four tiny functions for /dev/input/eventN, because Java cannot do ioctl():
 *   open   - open the device (read only); returns the file number, or -errno when it fails
 *   read   - wait up to `ms` for events and read them (returns bytes, -2 = nothing yet, -1 = error / device gone)
 *   grab   - EVIOCGRAB: take the device away from Android (no cursor, no clicks, no typing in other apps) or give it back
 *   close
 * Loaded by the Shizuku service process (see server/Native.java). If it cannot be loaded the app still works, just without "grab".
 */
#include <jni.h>
#include <errno.h>
#include <fcntl.h>
#include <poll.h>
#include <unistd.h>
#include <sys/ioctl.h>

#define KYTO_EVIOCGRAB 0x40044590 /* _IOW('E', 0x90, int) */

JNIEXPORT jint JNICALL Java_org_kyto_mouse_server_Native_open(JNIEnv *env, jclass cls, jstring path) {
    const char *p = (*env)->GetStringUTFChars(env, path, NULL);
    if (p == NULL) return -1;
    int fd = open(p, O_RDONLY | O_CLOEXEC);
    int err = errno;
    (*env)->ReleaseStringUTFChars(env, path, p);
    return fd >= 0 ? fd : -(err > 0 ? err : 1);     /* a negative number is -errno: 13 = permission denied, 2 = gone */
}

JNIEXPORT jint JNICALL Java_org_kyto_mouse_server_Native_read(JNIEnv *env, jclass cls, jint fd, jbyteArray buf, jint ms) {
    jbyte tmp[384];
    struct pollfd pfd;
    pfd.fd = fd;
    pfd.events = POLLIN;
    pfd.revents = 0;
    int r = poll(&pfd, 1, ms);
    if (r == 0) return -2;
    if (r < 0) return errno == EINTR ? -2 : -1;
    if (pfd.revents & (POLLERR | POLLHUP | POLLNVAL)) return -1;
    jsize cap = (*env)->GetArrayLength(env, buf);
    int want = cap < (jsize)sizeof(tmp) ? (int)cap : (int)sizeof(tmp);
    ssize_t n = read(fd, tmp, (size_t)want);
    if (n < 0) return errno == EAGAIN || errno == EINTR ? -2 : -1;
    if (n == 0) return -1;
    (*env)->SetByteArrayRegion(env, buf, 0, (jsize)n, tmp);
    return (jint)n;
}

JNIEXPORT jint JNICALL Java_org_kyto_mouse_server_Native_grab(JNIEnv *env, jclass cls, jint fd, jboolean on) {
    return ioctl(fd, KYTO_EVIOCGRAB, on ? 1 : 0) == 0 ? 0 : -1;
}

JNIEXPORT void JNICALL Java_org_kyto_mouse_server_Native_close(JNIEnv *env, jclass cls, jint fd) {
    close(fd);
}
