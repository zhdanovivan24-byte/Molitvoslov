// Управляет приложением на эмуляторе через отладку WebView
const { execSync } = require("child_process"), fs = require("fs"); const sleep = ms => new Promise(r => setTimeout(r, ms));
const sh = c => { try { return execSync(c, { encoding: "utf8", maxBuffer: 1 << 26 }); } catch (e) { return "ERR " + (e.stdout || "") + (e.stderr || ""); } };
const say = (...a) => { console.log(...a); fs.appendFileSync("out/log.txt", a.join(" ") + "\n"); };
const shot = n => sh(`adb exec-out screencap -p > out/${n}.png`);
let ws, id = 0; const wait = {};
async function connect(){ if (ws) try { ws.close(); } catch (e) {}
  for (let i = 0; i < 40; i++) { const pid = sh("adb shell pidof kz.molitvoslov.app").trim(); 
    if (/^\d+$/.test(pid)) { sh(`adb forward tcp:9222 localabstract:webview_devtools_remote_${pid}`);
      try { const l = await (await fetch("http://127.0.0.1:9222/json")).json(); const p = l.find(x => x.type == "page"); if (p) { ws = new WebSocket(p.webSocketDebuggerUrl); await new Promise((r, j) => { ws.onopen = r; ws.onerror = j; }); ws.onmessage = m => { const d = JSON.parse(m.data); if (wait[d.id]) wait[d.id](d); }; return; } } catch (e) {} } await sleep(3000); } throw "нет связи с WebView"; }
const ev = async e => { const n = ++id; const p = new Promise(r => wait[n] = r); ws.send(JSON.stringify({ id: n, method: "Runtime.evaluate", params: { expression: e, awaitPromise: true, returnByValue: true } })); const d = await Promise.race([p, sleep(20000).then(() => ({ result: { result: { value: "НЕТ ОТВЕТА" } } }))]); return d.result.exceptionDetails ? "ИСКЛЮЧЕНИЕ " + JSON.stringify(d.result.exceptionDetails).slice(0, 400) : d.result.result.value; };
const open = async t => { sh("adb shell am force-stop kz.molitvoslov.app"); sh(`adb shell am start -W -n kz.molitvoslov.app/.MainActivity --es tab ${t}`); await sleep(4000); await connect(); };
const st = `(()=>{const v=document.getElementById("otVid"),i=document.getElementById("otImg");return JSON.stringify({видно:!v.hidden,пауза:v.paused,время:v.currentTime,длина:v.duration,размер:v.videoWidth+"x"+v.videoHeight,ошибка:v.error&&v.error.message,картинка:!i.hidden&&i.naturalWidth,надпись:document.getElementById("otNote").textContent,поделиться:!document.getElementById("otShare").hidden,сохранить:!document.getElementById("otSave").hidden,повтор:!document.getElementById("otRetry").hidden})})()`;
const until = async (f, s) => { for (let i = 0; i < s; i++) { const r = JSON.parse(await ev(st)); if (f(r)) return r; await sleep(1000); } return JSON.parse(await ev(st)); };
(async () => {
  say("ANDROID", sh("adb shell getprop ro.build.version.release").trim());
  for (const [t, n] of [["zhivaya-rozhdestvo", 1], ["zhivaya-den-angela", 2]]) {
    await open("otkrytki-" + t); if (n == 1) say("WEBVIEW", await ev("navigator.userAgent"));
    const a = await until(r => r.видно && r.время > .3, 60); say(t, "А", JSON.stringify(a)); shot("igraet-" + n + "a"); await sleep(1500); const b = JSON.parse(await ev(st)); say(t, "Б", JSON.stringify(b)); shot("igraet-" + n + "b");
    await sleep(7000); say(t, "круг", JSON.parse(await ev(st)).время);
    sh("adb logcat -c"); await ev('document.getElementById("otShare").click()'); await sleep(5000); shot("menyu-" + n);
    let x = ""; for (let i = 0; i < 6; i++) { sh("adb shell uiautomator dump /sdcard/u.xml"); x = sh("adb shell cat /sdcard/u.xml"); if (/Priemnik/.test(x)) break; sh("adb shell input swipe 540 1900 540 700 300"); await sleep(1500); }
    fs.writeFileSync(`out/menyu-${n}.xml`, x); const m = /text="Priemnik"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/.exec(x);
    say("меню: заголовок/файл", (x.match(/text="[^"]+"/g) || []).join(" ").slice(0, 600));
    if (m) { sh(`adb shell input tap ${(+m[1] + +m[3]) >> 1} ${(+m[2] + +m[4]) >> 1}`); await sleep(5000); shot("prishlo-" + n); }
    say("ПРИШЛО", sh("adb logcat -d -s PRIEM:I").trim()); sh("adb shell input keyevent BACK"); await sleep(2000);
    if (n == 1) { await ev('document.getElementById("otSave").click()'); await sleep(5000); say("после «Сохранить»", await ev('document.getElementById("otNote").textContent')); say("ГАЛЕРЕЯ", sh("adb shell content query --uri content://media/external/video/media --projection _display_name:relative_path:mime_type:_size:is_pending").trim()); shot("sohraneno"); }
  }
  if (process.env.KOROTKO) process.exit(0);
  // Без сети: сначала уже открытая, потом с пустой памятью
  sh("adb shell cmd connectivity airplane-mode enable"); sh("adb shell svc wifi disable"); sh("adb shell svc data disable"); await sleep(6000);
  say("сеть", sh("adb shell ping -c1 -W3 8.8.8.8").includes("1 received") ? "ЕСТЬ" : "нет");
  await open("otkrytki-zhivaya-rozhdestvo"); say("без сети, уже открывали", JSON.stringify(await until(r => (r.видно && r.время > .3) || r.повтор, 60)));
  sh("adb shell am force-stop kz.molitvoslov.app"); say("очистка", sh("adb shell run-as kz.molitvoslov.app rm -rf cache/otkrytki") || "ок");
  await open("otkrytki-zhivaya-rozhdestvo"); say("без сети, впервые", JSON.stringify(await until(r => r.повтор, 90))); shot("bez-seti");
  sh("adb shell cmd connectivity airplane-mode disable"); sh("adb shell svc wifi enable"); sh("adb shell svc data enable"); await sleep(20000);
  await ev('document.getElementById("otRetry").click()'); say("сеть вернулась, «Попробовать ещё раз»", JSON.stringify(await until(r => r.видно && r.время > .3, 60))); shot("snova");
  await open("otkrytki"); await sleep(3000); shot("spisok");
  await open("otkrytki-rozhdestvo-1"); await sleep(6000); say("обычная", await ev(st)); shot("obychnaya");
  say("СБОИ", sh("adb logcat -d -s AndroidRuntime:E").split("\n").filter(l => /molitvoslov/.test(l)).join("\n") || "нет"); process.exit(0);
})().catch(e => { say("СБОЙ ПРОВЕРКИ", e && e.stack || e); shot("sboy"); process.exit(0); });
