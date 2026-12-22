#!/system/bin/sh
# Nokia 8110 4G (TA-1048) post-boot bringup for LineageOS 13.0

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

# Low-RAM 512MB Runtime Tuning
echo 0 > /sys/kernel/mm/ksm/run 2>/dev/null
echo 90 > /proc/sys/vm/swappiness 2>/dev/null
echo 0 > /proc/sys/vm/page-cluster 2>/dev/null
echo "3072,4608,6144,9216,12288,16384" > /sys/module/lowmemorykiller/parameters/minfree 2>/dev/null
stop tftp_server 2>/dev/null
echo interactive > /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor 2>/dev/null
