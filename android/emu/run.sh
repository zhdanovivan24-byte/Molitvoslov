set -x
API=$1; mkdir -p out; export PATH=$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH
IMG="system-images;android-$API;google_apis;x86_64"
yes | sdkmanager --install "$IMG" emulator platform-tools > /dev/null
echo no | avdmanager create avd -n t -k "$IMG" -d pixel_4 --force
sed -i 's/^hw.ramSize.*//' ~/.android/avd/t.avd/config.ini; echo "hw.ramSize=4096" >> ~/.android/avd/t.avd/config.ini
nohup emulator -avd t -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect -no-snapshot > emu.log 2>&1 &
timeout 600 adb wait-for-device; for i in $(seq 100); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ] && break; sleep 5; done
adb shell settings put global window_animation_scale 0; sleep 20
adb install -r android/priem/build/outputs/apk/debug/priem-debug.apk; adb install -r app.apk; adb shell input keyevent 82
timeout 1200 node android/emu/t.js; tail -20 emu.log > out/emu.txt; true
