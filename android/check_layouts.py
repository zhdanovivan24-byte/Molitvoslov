# Проверка разметок виджетов: только классы, которые Android разрешает в виджетах (RemoteViews).
# Простой View, Space, свои классы и т. п. лаунчер раскрыть не может — виджет показывает «Не удалось добавить виджет».
import glob, re, sys, xml.dom.minidom as M
OK = {"FrameLayout", "LinearLayout", "RelativeLayout", "GridLayout", "AnalogClock", "Button", "Chronometer", "ImageButton",
      "ImageView", "ProgressBar", "TextView", "ViewFlipper", "ListView", "GridView", "StackView", "AdapterViewFlipper", "ViewStub"}
root = sys.argv[1] if len(sys.argv) > 1 else "android/app/src/main/res"
used = set()
for f in glob.glob(root + "/xml/*_widget_info.xml"):
    s = open(f, encoding="utf-8").read()
    used |= set(re.findall(r'@layout/([a-z0-9_]+)', s))
for f in glob.glob(root + "/../java/**/*.java", recursive=True):
    used |= set(re.findall(r'R\.layout\.([a-z0-9_]+)', open(f, encoding="utf-8").read()))
used.discard("activity_main")
bad = []
for name in sorted(used):
    f = f"{root}/layout/{name}.xml"
    try: doc = M.parse(f)
    except Exception as e: bad.append(f"{name}: нет файла или ошибка разметки ({e})"); continue
    for el in doc.getElementsByTagName("*"):
        if el.tagName not in OK: bad.append(f"{name}: недопустимый в виджете элемент <{el.tagName}>")
        for k in ("android:layout_width", "android:layout_height"):
            if not el.getAttribute(k) and el.tagName != "merge": bad.append(f"{name}: у <{el.tagName}> нет {k}")
for f in glob.glob(root + "/xml/*_widget_info.xml"):
    for ref in re.findall(r'@(layout|drawable)/([a-z0-9_]+)', open(f, encoding="utf-8").read()):
        if not glob.glob(f"{root}/{ref[0]}*/{ref[1]}.*"): bad.append(f"{f}: нет ресурса @{ref[0]}/{ref[1]}")
# Градиент с углом не кратным 45 на Android 9 и ниже не открывается (XmlPullParserException)
for f in glob.glob(root + "/drawable*/*.xml"):
    for a in re.findall(r'android:angle="(-?\d+)"', open(f, encoding="utf-8").read()):
        if int(a) % 45: bad.append(f"{f}: угол градиента {a} не кратен 45")
print("Разметки виджетов:", ", ".join(sorted(used)))
if bad: print("\n".join(bad)); sys.exit(1)
print("ok: все элементы допустимы")
