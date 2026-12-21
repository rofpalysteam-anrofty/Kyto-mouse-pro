/* Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
 *
 * Four tiny functions for /dev/input/eventN, because Java cannot do ioctl():
 *   open   - open the device (read only); returns the file number, or -errno when it fails
 *   read   - wait up to `ms` for events and read them (returns bytes, -2 = nothing yet, -1 = error / device gone)
 *   grab   - EVIOCGRAB: take the device away from Android (no cursor, no clicks, no typing in other apps) or give it back
 *   close
 *   info   - ask one device what it is (bus, relative axes, keys, name), for phones where the helper may not read /proc/bus/input/devices
 * Loaded by the Shizuku service process (see server/Native.java). If it cannot be loaded the app still works, just without "grab".
 */
#include <jni.h>
#include <errno.h>
#include <fcntl.h>
#include <poll.h>
#include <stdio.h>
#include <string.h>
#include <unistd.h>
#include <sys/ioctl.h>

#define KYTO_EVIOCGRAB 0x40044590 /* _IOW('E', 0x90, int) */
/* _IOC(_IOC_READ = 2, 'E', nr, size), written out so that no kernel header is needed */
#define KYTO_IOR(nr, size) ((int)((2u << 30) | ((unsigned)(size) << 16) | ((unsigned)'E' << 8) | (unsigned)(nr)))
#define KYTO_EVIOCGID KYTO_IOR(0x02, 8)
#define KYTO_EVIOCGNAME(len) KYTO_IOR(0x06, len)
#define KYTO_EVIOCGBIT(ev, len) KYTO_IOR(0x20 + (ev), len)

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

/* "bus|rel|key|name": bus number, relative axes 0..7 and keys 0..63 as hex numbers (bit n = code n), then the device name.
 * "!errno" when the device cannot be opened. Names are cleaned so that they are plain ASCII. */
JNIEXPORT jstring JNICALL Java_org_kyto_mouse_server_Native_info(JNIEnv *env, jclass cls, jstring path) {
    const char *p = (*env)->GetStringUTFChars(env, path, NULL);
    if (p == NULL) return NULL;
    int fd = open(p, O_RDONLY | O_CLOEXEC);
    int err = errno;
    (*env)->ReleaseStringUTFChars(env, path, p);
    char out[256];
    if (fd < 0) {
        snprintf(out, sizeof(out), "!%d", err > 0 ? err : 1);
        return (*env)->NewStringUTF(env, out);
    }
    unsigned short id[4] = {0, 0, 0, 0};          /* struct input_id: bustype, vendor, product, version */
    unsigned char rel[8], key[8];
    char name[128];
    memset(rel, 0, sizeof(rel));
    memset(key, 0, sizeof(key));
    memset(name, 0, sizeof(name));
    if (ioctl(fd, KYTO_EVIOCGID, id) != 0) id[0] = 0;
    ioctl(fd, KYTO_EVIOCGBIT(2, sizeof(rel)), rel);      /* EV_REL = 2 */
    ioctl(fd, KYTO_EVIOCGBIT(1, sizeof(key)), key);      /* EV_KEY = 1 */
    if (ioctl(fd, KYTO_EVIOCGNAME(sizeof(name) - 1), name) < 0) name[0] = 0;
    close(fd);
    for (int i = 0; name[i]; i++) if ((unsigned char)name[i] < 32 || (unsigned char)name[i] > 126 || name[i] == '|') name[i] = '?';
    unsigned long long k = 0;
    for (int i = 7; i >= 0; i--) k = (k << 8) | key[i];
    snprintf(out, sizeof(out), "%x|%x|%llx|%s", (unsigned)id[0], (unsigned)rel[0], k, name);
    return (*env)->NewStringUTF(env, out);
}
