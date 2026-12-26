#!/system/bin/sh
# Nokia 8110 4G (TA-1048) post-boot bringup for LineageOS 14.1

if [ -c /dev/wcnss_wlan ]; then
    echo 1 > /dev/wcnss_wlan 2>/dev/null
    sleep 1
fi
if [ -f /system/lib/modules/pronto/pronto_wlan.ko ]; then
    insmod /system/lib/modules/pronto/pronto_wlan.ko 2>/dev/null
elif [ -f /system/lib/modules/wlan.ko ]; then
    insmod /system/lib/modules/wlan.ko 2>/dev/null
fi

start ril-daemon2
start ims_rtp_daemon
/system/bin/nokia_mouse &

# Low-RAM 512MB Runtime Tuning (aggressive ZRAM + LMK for maximum foreground responsiveness)
echo 0 > /sys/kernel/mm/ksm/run 2>/dev/null
echo 100 > /proc/sys/vm/swappiness 2>/dev/null
echo 0 > /proc/sys/vm/page-cluster 2>/dev/null
echo "4096,6144,8192,12288,16384,20480" > /sys/module/lowmemorykiller/parameters/minfree 2>/dev/null
stop tftp_server 2>/dev/null
echo interactive > /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor 2>/dev/null

# Post-boot defaults, core UI AOT speed compile, & universal VoLTE IMS APN auto-seeder
(
    while [ "$(getprop sys.boot_completed)" != "1" ]; do
        sleep 2
    done
    sleep 4

    if [ ! -f /data/misc/nokia8110_defaults_v2 ]; then
        settings put system dtmf_tone 0
        settings put global window_animation_scale 0.0
        settings put global transition_animation_scale 0.0
        settings put global animator_duration_scale 0.0
        ime enable io.github.sspanak.tt9/.ime.TraditionalT9 >/dev/null 2>&1
        settings put secure enabled_input_methods "io.github.sspanak.tt9/.ime.TraditionalT9"
        settings put secure default_input_method "io.github.sspanak.tt9/.ime.TraditionalT9"
        ime set io.github.sspanak.tt9/.ime.TraditionalT9 >/dev/null 2>&1
        # AOT-compile core UI apps to native code (huge speedup on Cortex-A7 vs interpret-only)
        for pkg in com.android.settings com.android.systemui com.android.dialer com.android.phone io.github.sspanak.tt9 com.nokia.launcher; do
            cmd package compile -m speed -f "$pkg" >/dev/null 2>&1
        done
        touch /data/misc/nokia8110_defaults_v2
    fi

    # Wait up to ~60s for SIM(s) to report MCC+MNC and auto-seed IMS APN if missing
    i=0
    while [ $i -lt 20 ]; do
        NUMS=$(getprop gsm.sim.operator.numeric | tr "," " ")
        for NUM in $NUMS; do
            case "$NUM" in
                [0-9][0-9][0-9][0-9][0-9]*)
                    EXISTING=$(content query --uri content://telephony/carriers --where "numeric='$NUM' AND type LIKE '%ims%'" 2>/dev/null)
                    if ! echo "$EXISTING" | grep -q "Row:"; then
                        MCC=${NUM:0:3}
                        MNC=${NUM:3}
                        content insert --uri content://telephony/carriers                             --bind name:s:IMS                             --bind numeric:s:"$NUM"                             --bind mcc:s:"$MCC"                             --bind mnc:s:"$MNC"                             --bind apn:s:ims                             --bind type:s:ims                             --bind protocol:s:IPV4V6                             --bind roaming_protocol:s:IPV4V6                             --bind carrier_enabled:i:1 >/dev/null 2>&1
                    fi
                    ;;
            esac
        done
        i=$((i + 1))
        sleep 3
    done
) &
