#include <errno.h>
#include <fcntl.h>
#include <linux/input.h>
#include <linux/uinput.h>
#include <poll.h>
#include <signal.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/ioctl.h>
#include <time.h>
#include <unistd.h>

/* Nokia 8110 4G input devices:
 *   event0 (matrix_keypad): 0-9, *, #, HOME, BACK, CALL, CENTER, LEFT, RIGHT
 *   event3 (qpnp_pon):      DOWN (108), POWER (116)
 *   event4 (gpio-keys):     UP (103), POWER (116)
 *   event1 (hall_sensor0):  SLIDE CLOSED (249: 1=closed, 0=unclosed)
 *   event2 (hall_sensor1):  SLIDE OPEN   (249: 1=fully open, 0=not fully open)
 */
static const char *KEY_DEVS[] = {
    "/dev/input/event0",
    "/dev/input/event3",
    "/dev/input/event4",
};
#define NUM_KEY_DEVS 3

#define HALL_CLOSE_DEV "/dev/input/event1"
#define HALL_OPEN_DEV  "/dev/input/event2"
#define NUM_ALL_DEVS   5

/* Nokia 8110 4G scancodes */
#define SC_1      2
#define SC_2      3
#define SC_3      4
#define SC_8      9
#define SC_0      11
#define SC_UP     103
#define SC_LEFT   105
#define SC_RIGHT  106
#define SC_DOWN   108
#define SC_POWER  116
#define SC_HOME   139
#define SC_BACK   158
#define SC_SLIDE  249
#define SC_CENTER 352
#define SC_STAR   522
#define SC_POUND  523

#ifndef KEY_SLEEP
#define KEY_SLEEP  142
#endif
#ifndef KEY_WAKEUP
#define KEY_WAKEUP 143
#endif

#define LONG_PRESS_MS 450
#define TICK_MS       16

static volatile int g_running = 1;
static void on_sig(int s) { (void)s; g_running = 0; }

static uint64_t now_ms(void) {
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t)ts.tv_sec * 1000ULL + (uint64_t)ts.tv_nsec / 1000000ULL;
}

static void emit(int ufd, uint16_t type, uint16_t code, int32_t val) {
    struct input_event ev;
    memset(&ev, 0, sizeof(ev));
    ev.type = type;
    ev.code = code;
    ev.value = val;
    (void)write(ufd, &ev, sizeof(ev));
}

static void sync_ev(int ufd) {
    emit(ufd, EV_SYN, SYN_REPORT, 0);
}

static void tap_key(int ufd, uint16_t code) {
    emit(ufd, EV_KEY, code, 1);
    sync_ev(ufd);
    emit(ufd, EV_KEY, code, 0);
    sync_ev(ufd);
}

static int setup_uinput(void) {
    int ufd = open("/dev/uinput", O_WRONLY | O_NONBLOCK);
    if (ufd < 0) return -1;

    ioctl(ufd, UI_SET_EVBIT, EV_KEY);
    ioctl(ufd, UI_SET_KEYBIT, BTN_LEFT);
    ioctl(ufd, UI_SET_KEYBIT, BTN_RIGHT);
    ioctl(ufd, UI_SET_KEYBIT, KEY_SLEEP);
    ioctl(ufd, UI_SET_KEYBIT, KEY_WAKEUP);
    ioctl(ufd, UI_SET_EVBIT, EV_REL);
    ioctl(ufd, UI_SET_RELBIT, REL_X);
    ioctl(ufd, UI_SET_RELBIT, REL_Y);
    ioctl(ufd, UI_SET_RELBIT, REL_WHEEL);

    struct uinput_user_dev uidev;
    memset(&uidev, 0, sizeof(uidev));
    snprintf(uidev.name, UINPUT_MAX_NAME_SIZE, "nokia8110-mouse");
    uidev.id.bustype = BUS_VIRTUAL;
    uidev.id.vendor  = 0x18d1;
    uidev.id.product = 0x8110;
    uidev.id.version = 2;

    if (write(ufd, &uidev, sizeof(uidev)) < 0) { close(ufd); return -1; }
    if (ioctl(ufd, UI_DEV_CREATE) < 0) { close(ufd); return -1; }
    return ufd;
}

static void set_grab_keys(int fds[NUM_ALL_DEVS], int grab) {
    for (int i = 0; i < NUM_KEY_DEVS; i++) {
        if (fds[i] >= 0) ioctl(fds[i], EVIOCGRAB, grab);
    }
}

static void run_bg(const char *cmd) {
    pid_t pid = fork();
    if (pid == 0) {
        setsid();
        execl("/system/bin/sh", "sh", "-c", cmd, (char *)NULL);
        _exit(127);
    }
}

int main(void) {
    signal(SIGTERM, on_sig);
    signal(SIGINT, on_sig);
    signal(SIGCHLD, SIG_IGN);

    int fds[NUM_ALL_DEVS];
    struct pollfd pfds[NUM_ALL_DEVS];
    const char *paths[NUM_ALL_DEVS] = {
        KEY_DEVS[0], KEY_DEVS[1], KEY_DEVS[2],
        HALL_CLOSE_DEV, HALL_OPEN_DEV
    };
    for (int i = 0; i < NUM_ALL_DEVS; i++) {
        fds[i] = open(paths[i], O_RDONLY | O_NONBLOCK);
        pfds[i].fd = fds[i];
        pfds[i].events = POLLIN;
    }
    if (fds[0] < 0) {
        perror("open event0");
        return 1;
    }

    int ufd = setup_uinput();
    if (ufd < 0) {
        perror("setup_uinput");
        for (int i = 0; i < NUM_ALL_DEVS; i++) if (fds[i] >= 0) close(fds[i]);
        return 1;
    }

    int mouse_mode = 0;
    int star_down = 0, pound_down = 0;
    uint64_t star_ts = 0, pound_ts = 0;
    int star_triggered = 0, pound_triggered = 0;

    int dir_u = 0, dir_d = 0, dir_l = 0, dir_r = 0;
    int hold_ticks = 0;
    int btn_down = 0;

    while (g_running) {
        int timeout = (mouse_mode || star_down || pound_down) ? TICK_MS : 250;
        int ret = poll(pfds, NUM_ALL_DEVS, timeout);

        if (ret > 0) {
            for (int i = 0; i < NUM_ALL_DEVS; i++) {
                if (fds[i] < 0 || !(pfds[i].revents & POLLIN)) continue;
                struct input_event ev;
                while (read(fds[i], &ev, sizeof(ev)) == (ssize_t)sizeof(ev)) {
                    if (ev.type != EV_KEY) continue;
                    int code = ev.code;
                    int val  = ev.value;

                    /* Hall sensor 0 (index 3): flap closed (1) / unclosed (0) */
                    if (i == 3 && code == SC_SLIDE) {
                        if (val == 1) {
                            /* Flap closed: exit mouse mode if active, sleep screen */
                            if (mouse_mode) {
                                if (btn_down) {
                                    btn_down = 0;
                                    emit(ufd, EV_KEY, BTN_LEFT, 0);
                                    sync_ev(ufd);
                                }
                                dir_u = dir_d = dir_l = dir_r = 0;
                                mouse_mode = 0;
                                set_grab_keys(fds, 0);
                            }
                            tap_key(ufd, KEY_SLEEP);
                        } else if (val == 0) {
                            /* Flap sliding open: wake screen immediately
                             * (PhoneWindowManager answers a ringing call on KEY_WAKEUP) */
                            tap_key(ufd, KEY_WAKEUP);
                        }
                        continue;
                    }

                    /* Hall sensor 1 (index 4): flap fully open (1) */
                    if (i == 4 && code == SC_SLIDE) {
                        if (val == 1) {
                            tap_key(ufd, KEY_WAKEUP);
                        }
                        continue;
                    }


                    /* Keypad events */
                    if (!mouse_mode) {
                        if (code == SC_STAR) {
                            if (val == 1) {
                                star_down = 1;
                                star_ts = now_ms();
                                star_triggered = 0;
                            } else if (val == 0) {
                                /* Activate Mouse Mode on release so Android always receives
                                 * the STAR key-up event before EVIOCGRAB (prevents stuck '*' repeat!) */
                                if (star_down && (now_ms() - star_ts >= LONG_PRESS_MS)) {
                                    star_down = 0;
                                    star_triggered = 0;
                                    mouse_mode = 1;
                                    dir_u = dir_d = dir_l = dir_r = 0;
                                    hold_ticks = 0;
                                    usleep(30000); /* let InputReader process STAR up */
                                    set_grab_keys(fds, 1);
                                    emit(ufd, EV_REL, REL_X, 1);
                                    emit(ufd, EV_REL, REL_Y, 1);
                                    sync_ev(ufd);
                                    emit(ufd, EV_REL, REL_X, -1);
                                    emit(ufd, EV_REL, REL_Y, -1);
                                    sync_ev(ufd);
                                } else {
                                    star_down = 0;
                                    star_triggered = 0;
                                }
                            }
                        } else if (code == SC_POUND) {
                            if (val == 1) { pound_down = 1; pound_ts = now_ms(); pound_triggered = 0; }
                            else if (val == 0) { pound_down = 0; pound_triggered = 0; }
                        }
                    } else {
                        if (code == SC_UP)         { dir_u = (val != 0); if (val == 1) hold_ticks = 0; }
                        else if (code == SC_DOWN)  { dir_d = (val != 0); if (val == 1) hold_ticks = 0; }
                        else if (code == SC_LEFT)  { dir_l = (val != 0); if (val == 1) hold_ticks = 0; }
                        else if (code == SC_RIGHT) { dir_r = (val != 0); if (val == 1) hold_ticks = 0; }
                        else if (code == SC_CENTER && val != 2) {
                            btn_down = (val == 1);
                            emit(ufd, EV_KEY, BTN_LEFT, btn_down);
                            sync_ev(ufd);
                        } else if (code == SC_2 && val != 0) {
                            emit(ufd, EV_REL, REL_WHEEL, 1);
                            sync_ev(ufd);
                        } else if (code == SC_8 && val != 0) {
                            emit(ufd, EV_REL, REL_WHEEL, -1);
                            sync_ev(ufd);
                        } else if (code == SC_1 && val == 1) {
                            run_bg("service call statusbar 1");
                        } else if (code == SC_3 && val == 1) {
                            run_bg("service call statusbar 3");
                        } else if (code == SC_0 && val == 1) {
                            run_bg("service call statusbar 2");
                        } else if ((code == SC_STAR || code == SC_BACK || code == SC_HOME) && val == 1) {
                            if (btn_down) {
                                btn_down = 0;
                                emit(ufd, EV_KEY, BTN_LEFT, 0);
                                sync_ev(ufd);
                            }
                            dir_u = dir_d = dir_l = dir_r = 0;
                            mouse_mode = 0;
                            set_grab_keys(fds, 0);
                        }
                    }
                }
            }
        }

        uint64_t t = now_ms();

        if (!mouse_mode) {
            if (pound_down && !pound_triggered && (t - pound_ts >= LONG_PRESS_MS)) {
                pound_triggered = 1;
                run_bg("service call statusbar 1");
            }
        } else {
            int dx = (dir_r ? 1 : 0) - (dir_l ? 1 : 0);
            int dy = (dir_d ? 1 : 0) - (dir_u ? 1 : 0);
            if (dx != 0 || dy != 0) {
                hold_ticks++;
                int step = (hold_ticks < 8) ? 2 : (hold_ticks < 20) ? 4 : 7;
                emit(ufd, EV_REL, REL_X, dx * step);
                emit(ufd, EV_REL, REL_Y, dy * step);
                sync_ev(ufd);
            } else {
                hold_ticks = 0;
            }
        }
    }

    if (mouse_mode) set_grab_keys(fds, 0);
    ioctl(ufd, UI_DEV_DESTROY);
    close(ufd);
    for (int i = 0; i < NUM_ALL_DEVS; i++) if (fds[i] >= 0) close(fds[i]);
    return 0;
}
