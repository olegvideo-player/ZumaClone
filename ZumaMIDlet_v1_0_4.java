import javax.microedition.midlet.*;
import javax.microedition.lcdui.*;
import javax.microedition.lcdui.game.*;
import javax.microedition.media.*;
import javax.microedition.media.control.*;
import javax.microedition.rms.*;
import java.util.Vector;
import java.util.Random;

public class ZumaMIDlet extends MIDlet {
    private ZumaCanvas canvas;

    public void startApp() {
        if (canvas == null) {
            canvas = new ZumaCanvas(this);
            Display.getDisplay(this).setCurrent(canvas);
            canvas.start();
        }
    }

    public void pauseApp() {
        if (canvas != null) canvas.stopMusic();
    }

    public void destroyApp(boolean unconditional) {
        if (canvas != null) {
            canvas.saveData();
            canvas.stopMusic();
            canvas.stop();
        }
        notifyDestroyed();
    }
}

class ZumaCanvas extends GameCanvas implements Runnable {
    private ZumaMIDlet midlet;
    private boolean running = false;
    private int width, height, cx, cy;

    // Состояния экрана
    private static final int STATE_MENU = 0;
    private static final int STATE_PLAY = 1;
    private static final int STATE_PAUSE = 2;
    private static final int STATE_GAMEOVER = 3;
    private static final int STATE_WIN = 4;
    private static final int STATE_OPTIONS = 5;
    private static final int STATE_SUPPORT = 6;
    private static final int STATE_LOC = 7;
    private static final int STATE_WORLDS = 8;
    private static final int STATE_NAME = 9;
    private int state = STATE_MENU;

    // Настройки
    private static final int LANG_COUNT = 7;
    private int lang = 0;
    private int themeMode = 0;
    private int speedMode = 1;
    private int menuIndex = 0;
    private int optIndex = 0;
    private int locIndex = 0;
    private String curWorldName = "Мир 1";
    private String draftWorldName = "Мир 1";
    private int worldListIdx = 0;
    private int nameTarget = 0;
    private String nameBuf = "";
    private int kbR = 0, kbC = 0;
    private final String[] KB = {"1234567890","АБВГДЕЖЗИК","ЛМНОПРСТУФ","ХЦЧШЩЫЬЭЮЯ","ABCDEFGHIJ","KLMNOPQRST","UVWXYZ._-!"};
    private int pauseIndex = 0;
    private boolean soundOn = true;
    private boolean touchOn = true;
    private int bestScore = 0;
    private boolean hasSavedGame = false;
    private int savedNoticeTimer = 0;

    // Музыкальный движок
    private Player bgmPlayer = null;
    private int currentMusicType = -1;

    // Локализация (0=RU, 1=EN, 2=KZ, 3=UA, 4=BY, 5=ZH, 6=AR)
    private final String[][] TXT = {
        { // 0: Русский
            "ИГРАТЬ",
            "НАСТРОЙКИ",
            "ВЫХОД",
            "РЕКОРД: ",
            "ЯЗЫК: РУССКИЙ",
            "ЗВУК: ВКЛ",
            "ЗВУК: ВЫКЛ",
            "СКОРОСТЬ: МЕДЛЕННО",
            "СКОРОСТЬ: СРЕДНЕЕ",
            "НАЗАД",
            "УР.",
            "СЧЕТ: ",
            "ВВЕРХ:Шар ВНИЗ:Меню",
            "ПАУЗА",
            "ПРОДОЛЖИТЬ",
            "УРОВЕНЬ ПРОЙДЕН!",
            "Жми 5 для след.",
            "ИГРА ОКОНЧЕНА",
            "Жми 5 в меню",
            "СЕНСОР: ВКЛ",
            "СЕНСОР: ВЫКЛ",
            "Тап:Огонь Лягушка:Шар",
            "ТЕМА: ТЁМНАЯ",
            "ТЕМА: СВЕТЛАЯ",
            "ТЕМА: СИСТЕМНАЯ",
            "СКОРОСТЬ: ЭКСТРИМ",
            "СКОРОСТЬ: БЫСТРО",
            "СОХРАНИТЬ ИГРУ",
            "В ГЛАВНОЕ МЕНЮ",
            "ИГРА СОХРАНЕНА!",
            "ПОМОЩЬ И ПОДДЕРЖКА",
            "Эл.почта поддержки:",
            "Соберите 3+ шара в ряд"
        },
        { // 1: English
            "PLAY GAME",
            "OPTIONS",
            "EXIT",
            "BEST: ",
            "LANG: ENGLISH",
            "SOUND: ON",
            "SOUND: OFF",
            "SPEED: SLOW",
            "SPEED: MEDIUM",
            "BACK",
            "LVL",
            "SCORE: ",
            "UP:Swap DOWN:Menu",
            "PAUSED",
            "RESUME",
            "LEVEL CLEAR!",
            "Press 5 for Next",
            "GAME OVER",
            "Press 5 for Menu",
            "TOUCH: ON",
            "TOUCH: OFF",
            "Tap:Shoot Frog:Swap",
            "THEME: DARK",
            "THEME: LIGHT",
            "THEME: SYSTEM",
            "SPEED: EXTREME",
            "SPEED: FAST",
            "SAVE GAME",
            "MAIN MENU",
            "GAME SAVED!",
            "HELP & SUPPORT",
            "Support Email:",
            "Match 3+ balls of same color"
        },
        { // 2: Қазақша
            "ОЙЫНДЫ БАСТАУ",
            "БАПТАУЛАР",
            "ШЫҒУ",
            "РЕКОРД: ",
            "ТІЛ: ҚАЗАҚША",
            "ДЫБЫС: ҚОСУЛЫ",
            "ДЫБЫС: ӨШІРУЛІ",
            "ЖЫЛДАМДЫҚ: БАЯУ",
            "ЖЫЛДАМДЫҚ: ОРТАША",
            "АРТҚА",
            "ДЕҢ.",
            "ҰПАЙ: ",
            "ЖОҒАРЫ:Шар ТӨМЕН:Мәзір",
            "ҮЗІЛІС",
            "ЖАЛҒАСТЫРУ",
            "ДЕҢГЕЙ ӨТІЛДІ!",
            "Келесі үшін 5 бас",
            "ОЙЫН АЯҚТАЛДЫ",
            "Мәзір үшін 5 бас",
            "СЕНСОР: ҚОСУЛЫ",
            "СЕНСОР: ӨШІРУЛІ",
            "Түрту:Ату Бақа:Шар",
            "ТАҚЫРЫП: ҚАРАҢҒЫ",
            "ТАҚЫРЫП: ЖАРЫҚ",
            "ТАҚЫРЫП: ЖҮЙЕЛІК",
            "ЖЫЛДАМДЫҚ: ЭКСТРИМ",
            "ЖЫЛДАМДЫҚ: ЖЫЛДАМ",
            "ОЙЫНДЫ САҚТАУ",
            "БАСТЫ МӘЗІР",
            "ОЙЫН САҚТАЛДЫ!",
            "КӨМЕК ЖӘНЕ ҚОЛДАУ",
            "Қолдау поштасы:",
            "Бір түсті 3+ шар жинаңыз"
        },
        { // 3: Українська
            "ГРАТИ",
            "НАЛАШТУВАННЯ",
            "ВИХІД",
            "РЕКОРД: ",
            "МОВА: УКРАЇНСЬКА",
            "ЗВУК: УВІМК",
            "ЗВУК: ВИМК",
            "ШВИДКІСТЬ: ПОВІЛЬНО",
            "ШВИДКІСТЬ: СЕРЕДНЯ",
            "НАЗАД",
            "РІВ.",
            "РАХУНОК: ",
            "ВГОРУ:Куля ВНИЗ:Меню",
            "ПАУЗА",
            "ПРОДОВЖИТИ",
            "РІВЕНЬ ПРОЙДЕНО!",
            "Тисни 5 для далі",
            "ГРУ ЗАКІНЧЕНО",
            "Тисни 5 в меню",
            "СЕНСОР: УВІМК",
            "СЕНСОР: ВИМК",
            "Тап:Вогонь Жаба:Куля",
            "ТЕМА: ТЕМНА",
            "ТЕМА: СВІТЛА",
            "ТЕМА: СИСТЕМНА",
            "ШВИДКІСТЬ: ЕКСТРИМ",
            "ШВИДКІСТЬ: ШВИДКО",
            "ЗБЕРЕГТИ ГРУ",
            "ГОЛОВНЕ МЕНЮ",
            "ГРУ ЗБЕРЕЖЕНО!",
            "ДОПОМОГА І ПІДТРИМКА",
            "Ел.пошта підтримки:",
            "Зберіть 3+ кулі в ряд"
        },
        { // 4: Беларуская
            "ГУЛЯЦЬ",
            "НАЛАДЫ",
            "ВЫХАД",
            "РЭКОРД: ",
            "МОВА: БЕЛАРУСКАЯ",
            "ГУК: УКЛ",
            "ГУК: ВЫКЛ",
            "ХУТКАСЦЬ: ПАВОЛЬНА",
            "ХУТКАСЦЬ: СЯРЭДНЯЯ",
            "НАЗАД",
            "УЗР.",
            "ЛІК: ",
            "УВЕРХ:Шар УНІЗ:Меню",
            "ПАЎЗА",
            "ПРАЦЯГНУЦЬ",
            "УЗРОВЕНЬ ПРОЙДЗЕНЫ!",
            "Цісні 5 для далей",
            "ГУЛЬНЯ СКОНЧАНА",
            "Цісні 5 у меню",
            "СЕНСАР: УКЛ",
            "СЕНСАР: ВЫКЛ",
            "Тап:Агонь Жаба:Шар",
            "ТЭМА: ЦЁМНАЯ",
            "ТЭМА: СВЕТЛАЯ",
            "ТЭМА: СІСТЭМНАЯ",
            "ХУТКАСЦЬ: ЭКСТРЫМ",
            "ХУТКАСЦЬ: ХУТКА",
            "ЗАХАВАЦЬ ГУЛЬНЮ",
            "ГАЛОЎНАЕ МЕНЮ",
            "ГУЛЬНЯ ЗАХАВАНА!",
            "ДАПАМОГА І ПАДТРЫМКА",
            "Эл.пошта падтрымкі:",
            "Збярыце 3+ шары ў рад"
        },
        { // 5: 中文
            "开始游戏",
            "设置",
            "退出",
            "最高分: ",
            "语言: 中文",
            "声音: 开",
            "声音: 关",
            "速度: 慢速",
            "速度: 中速",
            "返回",
            "关",
            "得分: ",
            "上:换球 下:菜单",
            "暂停",
            "继续游戏",
            "过关!",
            "按5进入下一关",
            "游戏结束",
            "按5返回菜单",
            "触控: 开",
            "触控: 关",
            "点击:射击 青蛙:换球",
            "主题: 深色",
            "主题: 浅色",
            "主题: 跟随系统",
            "速度: 极限",
            "速度: 快速",
            "保存游戏",
            "主菜单",
            "游戏已保存!",
            "帮助与支持",
            "支持邮箱:",
            "消除3个或更多同色球"
        },
        { // 6: العربية
            "ابدأ اللعب",
            "الإعدادات",
            "خروج",
            "أفضل نتيجة: ",
            "اللغة: العربية",
            "الصوت: تشغيل",
            "الصوت: إيقاف",
            "السرعة: بطيء",
            "السرعة: متوسط",
            "رجوع",
            "مستوى",
            "النقاط: ",
            "أعلى:تبديل أسفل:قائمة",
            "إيقاف مؤقت",
            "استمرار",
            "اكتمل المستوى!",
            "اضغط 5 للتالي",
            "انتهت اللعبة",
            "اضغط 5 للقائمة",
            "اللمس: تشغيل",
            "اللمس: إيقاف",
            "لمس:إطلاق ضفدع:تبديل",
            "المظهر: داكن",
            "المظهر: فاتح",
            "المظهر: النظام",
            "السرعة: خارق",
            "السرعة: سريع",
            "حفظ اللعبة",
            "القائمة الرئيسية",
            "تم حفظ اللعبة!",
            "المساعدة والدعم",
            "بريد الدعم:",
            "طابق 3 كرات من نفس اللون"
        }
    };

    private final String[][] MAP_NAMES = {
        {"СПИРАЛЬ", "ПЕТЛЯ", "ЦВЕТОК", "ЛАБИРИНТ"},
        {"SPIRAL", "LOOP", "CLOVER", "MAZE"},
        {"СПИРАЛЬ", "ШЕҢБЕР", "ГҮЛ", "ЛАБИРИНТ"},
        {"СПІРАЛЬ", "ПЕТЛЯ", "КВІТКА", "ЛАБІРИНТ"},
        {"СПІРАЛЬ", "ПЯТЛЯ", "КВЕТКА", "ЛАБІРЫНТ"},
        {"螺旋", "神庙环", "四叶草", "迷宫"},
        {"حلزوني", "حلقة", "زهرة", "متاهة"}
    };

    // Путь уровня
    private static final int MAX_PATH = 3000;
    private int[] pathX = new int[MAX_PATH];
    private int[] pathY = new int[MAX_PATH];
    private int pathLength = 0;

    // Реалистичная палитра шаров
    private static final int BALL_R = 8;
    private static final int BALL_DIAM = BALL_R * 2;
    private final int[][] BALL_PALETTE = {
        {0xD92626, 0x6E0B0B, 0xFF6B6B, 0xFFA8A8},
        {0x28A745, 0x0E4F1C, 0x69DB7C, 0xB2F2BB},
        {0x1864AB, 0x082B4D, 0x4DABF7, 0xA5D8FF},
        {0xE69D00, 0x734900, 0xFFE066, 0xFFF3BF},
        {0x862E9C, 0x3F114D, 0xDA77F2, 0xF3D9FA}
    };
    private int activeColorsCount = 4;
    private Random rand = new Random();

    // Пушка (лягушка)
    private int angle = 0;
    private int currentColorIdx;
    private int nextColorIdx;
    private int shootCooldown = 0;
private int recoil = 0;
private int keyCooldown = 0;
// Состояние уровня и частицы
private Vector chain = new Vector();
private Vector bullets = new Vector();
private Vector popups = new Vector();
private Vector sparks = new Vector();
private int headPos = 150;
private int score = 0;
private int level = 1;
private int tickCounter = 0;
private int slowTimer = 0;
private int reverseTimer = 0;
public ZumaCanvas(ZumaMIDlet midlet) {
super(true);
this.midlet = midlet;
setFullScreenMode(true);
updateScreenMetrics(getWidth(), getHeight());
loadData();
generatePathForLevel(1);
playMusic(0);
}
private void updateScreenMetrics(int w, int h) {
if (w <= 0 || h <= 0) return;
width = w;
height = h;
cx = width / 2;
cy = height / 2;
}
protected void sizeChanged(int w, int h) {
updateScreenMetrics(w, h);
generatePathForLevel(level);
}
private boolean isLightTheme() {
if (themeMode == 1) return true;
if (themeMode == 2) {
try {
int sysBg = Display.getDisplay(midlet).getColor(Display.COLOR_BACKGROUND);
int r = (sysBg >> 16) & 0xFF;
int g = (sysBg >> 8) & 0xFF;
int b = sysBg & 0xFF;
return (r + g + b) > 380;
} catch (Exception e) {
return false;
}
}
return false;
}
public void saveData() {
try {
RecordStore rs = RecordStore.openRecordStore("ZumaSave", true);
byte[] data = new byte[9];
data[0] = (byte) lang;
data[1] = (byte) (soundOn ? 1 : 0);
data[2] = (byte) (touchOn ? 1 : 0);
data[3] = (byte) speedMode;
data[4] = (byte) ((bestScore >> 24) & 0xFF);
data[5] = (byte) ((bestScore >> 16) & 0xFF);
data[6] = (byte) ((bestScore >> 8) & 0xFF);
data[7] = (byte) (bestScore & 0xFF);
data[8] = (byte) themeMode;
while (rs.getNumRecords() < 1) {
rs.addRecord(data, 0, data.length);
}
rs.setRecord(1, data, 0, data.length);
rs.closeRecordStore();
} catch (Exception e) {}
}
    private void archiveOldWorld() {
        try {
            RecordStore rs = RecordStore.openRecordStore("ZumaSave", false);
            if (rs.getNumRecords() >= 2) {
                byte[] sb = rs.getRecord(2);
                if (sb != null && sb.length >= 12 && sb[11] == 1) {
                    byte[] nb = curWorldName.getBytes("UTF-8");
                    if (nb.length > 50) { byte[] c = new byte[50]; System.arraycopy(nb, 0, c, 0, 50); nb = c; }
                    byte[] pack = new byte[1 + nb.length + sb.length];
                    pack[0] = (byte) nb.length;
                    System.arraycopy(nb, 0, pack, 1, nb.length);
                    System.arraycopy(sb, 0, pack, 1 + nb.length, sb.length);
                    RecordStore wp = RecordStore.openRecordStore("ZumaWorlds", true);
                    wp.addRecord(pack, 0, pack.length);
                    wp.closeRecordStore();
                }
            }
            rs.closeRecordStore();
        } catch (Exception e) {}
    }
    private int getPackCount() {
        try { RecordStore wp = RecordStore.openRecordStore("ZumaWorlds", true); int c = wp.getNumRecords(); wp.closeRecordStore(); return c; } catch (Exception e) { return 0; }
    }
    private String getPackItemTitle(int idx) {
        try {
            RecordStore wp = RecordStore.openRecordStore("ZumaWorlds", false);
            if (idx >= 0 && idx < wp.getNumRecords()) {
                byte[] p = wp.getRecord(idx + 1); wp.closeRecordStore();
                int nl = p[0] & 0xFF;
                String nm = (nl > 0) ? new String(p, 1, nl, "UTF-8") : ("Мир " + (idx + 1));
                int off = 1 + nl;
                int lv = p[off] & 0xFF;
                int sc = ((p[off+1]&0xFF)<<24)|((p[off+2]&0xFF)<<16)|((p[off+3]&0xFF)<<8)|(p[off+4]&0xFF);
                return nm + " [Ур." + lv + " | " + sc + "]";
            }
            wp.closeRecordStore();
        } catch (Exception e) {}
        return "Мир " + (idx + 1);
    }
    private void playFromPack(int idx) {
        try {
            RecordStore wp = RecordStore.openRecordStore("ZumaWorlds", true);
            if (idx >= 0 && idx < wp.getNumRecords()) {
                byte[] p = wp.getRecord(idx + 1);
                int nl = p[0] & 0xFF;
                String chosenName = (nl > 0) ? new String(p, 1, nl, "UTF-8") : "Мир";
                byte[] chosenSb = new byte[p.length - 1 - nl];
                System.arraycopy(p, 1 + nl, chosenSb, 0, chosenSb.length);
                RecordStore rs = RecordStore.openRecordStore("ZumaSave", true);
                byte[] curSb = (rs.getNumRecords() >= 2) ? rs.getRecord(2) : null;
                if (curSb != null && curSb.length >= 12 && curSb[11] == 1) {
                    byte[] cnb = curWorldName.getBytes("UTF-8");
                    if (cnb.length > 50) { byte[] c = new byte[50]; System.arraycopy(cnb, 0, c, 0, 50); cnb = c; }
                    byte[] repl = new byte[1 + cnb.length + curSb.length];
                    repl[0] = (byte) cnb.length;
                    System.arraycopy(cnb, 0, repl, 1, cnb.length);
                    System.arraycopy(curSb, 0, repl, 1 + cnb.length, curSb.length);
                    wp.setRecord(idx + 1, repl, 0, repl.length);
                } else {
                    Vector keep = new Vector();
                    for (int i = 1; i <= wp.getNumRecords(); i++) if (i != idx + 1) keep.addElement(wp.getRecord(i));
                    wp.closeRecordStore();
                    RecordStore.deleteRecordStore("ZumaWorlds");
                    RecordStore wpN = RecordStore.openRecordStore("ZumaWorlds", true);
                    for (int i = 0; i < keep.size(); i++) { byte[] b = (byte[]) keep.elementAt(i); wpN.addRecord(b, 0, b.length); }
                    wpN.closeRecordStore();
                    wp = null;
                }
                while (rs.getNumRecords() < 2) rs.addRecord(new byte[1], 0, 1);
                rs.setRecord(2, chosenSb, 0, chosenSb.length);
                rs.closeRecordStore();
                curWorldName = chosenName;
                hasSavedGame = loadGameSession();
            }
            if (wp != null) wp.closeRecordStore();
        } catch (Exception e) {}
    }
    private void renamePackItem(int idx, String newNm) {
        try {
            RecordStore wp = RecordStore.openRecordStore("ZumaWorlds", false);
            if (idx >= 0 && idx < wp.getNumRecords()) {
                byte[] p = wp.getRecord(idx + 1);
                int oldNl = p[0] & 0xFF;
                int tail = p.length - 1 - oldNl;
                byte[] nb = newNm.getBytes("UTF-8");
                if (nb.length > 50) { byte[] c = new byte[50]; System.arraycopy(nb, 0, c, 0, 50); nb = c; }
                byte[] upd = new byte[1 + nb.length + tail];
                upd[0] = (byte) nb.length;
                System.arraycopy(nb, 0, upd, 1, nb.length);
                System.arraycopy(p, 1 + oldNl, upd, 1 + nb.length, tail);
                wp.setRecord(idx + 1, upd, 0, upd.length);
            }
            wp.closeRecordStore();
        } catch (Exception e) {}
    }
    private void deletePackItem(int idx) {
        try {
            RecordStore wp = RecordStore.openRecordStore("ZumaWorlds", false);
            Vector keep = new Vector();
            for (int i = 1; i <= wp.getNumRecords(); i++) if (i != idx + 1) keep.addElement(wp.getRecord(i));
            wp.closeRecordStore();
            RecordStore.deleteRecordStore("ZumaWorlds");
            RecordStore wpN = RecordStore.openRecordStore("ZumaWorlds", true);
            for (int i = 0; i < keep.size(); i++) { byte[] b = (byte[]) keep.elementAt(i); wpN.addRecord(b, 0, b.length); }
            wpN.closeRecordStore();
        } catch (Exception e) {}
    }
    private void saveGameSession() {
try {
saveData();
RecordStore rs = RecordStore.openRecordStore("ZumaSave", true);
int count = chain.size();
byte[] stateBytes = new byte[12 + count * 2];
stateBytes[0] = (byte) level;
stateBytes[1] = (byte) ((score >> 24) & 0xFF);
stateBytes[2] = (byte) ((score >> 16) & 0xFF);
stateBytes[3] = (byte) ((score >> 8) & 0xFF);
stateBytes[4] = (byte) (score & 0xFF);
stateBytes[5] = (byte) ((headPos >> 8) & 0xFF);
stateBytes[6] = (byte) (headPos & 0xFF);
stateBytes[7] = (byte) currentColorIdx;
stateBytes[8] = (byte) nextColorIdx;
stateBytes[9] = (byte) ((count >> 8) & 0xFF);
stateBytes[10] = (byte) (count & 0xFF);
stateBytes[11] = 1;
for (int i = 0; i < count; i++) {
int[] item = (int[]) chain.elementAt(i);
stateBytes[12 + i * 2] = (byte) item[0];
stateBytes[12 + i * 2 + 1] = (byte) item[1];
}
while (rs.getNumRecords() < 2) {
rs.addRecord(stateBytes, 0, stateBytes.length);
}
rs.setRecord(2, stateBytes, 0, stateBytes.length);
rs.closeRecordStore();
hasSavedGame = true;
savedNoticeTimer = 45;
playSfx(76, 80);
} catch (Exception e) {}
}
private boolean loadGameSession() {
try {
RecordStore rs = RecordStore.openRecordStore("ZumaSave", false);
if (rs.getNumRecords() >= 2) {
byte[] sb = rs.getRecord(2);
if (sb != null && sb.length >= 12 && sb[11] == 1) {
level = sb[0] & 0xFF;
score = ((sb[1] & 0xFF) << 24) | ((sb[2] & 0xFF) << 16) |
((sb[3] & 0xFF) << 8) | (sb[4] & 0xFF);
headPos = ((sb[5] & 0xFF) << 8) | (sb[6] & 0xFF);
currentColorIdx = (sb[7] & 0xFF) % 5;
nextColorIdx = (sb[8] & 0xFF) % 5;
int count = ((sb[9] & 0xFF) << 8) | (sb[10] & 0xFF);
activeColorsCount = (level >= 3) ? 5 : 4;
generatePathForLevel(level);
chain.removeAllElements();
bullets.removeAllElements();
popups.removeAllElements();
sparks.removeAllElements();
for (int i = 0; i < count && (12 + i * 2 + 1) < sb.length; i++) {
int cIdx = (sb[12 + i * 2] & 0xFF) % 5;
int bonus = sb[12 + i * 2 + 1] & 0xFF;
chain.addElement(new int[]{cIdx, bonus});
}
rs.closeRecordStore();
return chain.size() > 0;
}
}
rs.closeRecordStore();
} catch (Exception e) {}
return false;
}
private void loadData() {
try {
RecordStore rs = RecordStore.openRecordStore("ZumaSave", false);
if (rs.getNumRecords() > 0) {
byte[] data = rs.getRecord(1);
if (data != null && data.length >= 8) {
lang = (data[0] & 0xFF) % LANG_COUNT;
soundOn = (data[1] == 1);
touchOn = (data[2] == 1);
speedMode = (data[3] & 0xFF) % 4;
bestScore = ((data[4] & 0xFF) << 24) | ((data[5] & 0xFF) << 16) |
((data[6] & 0xFF) << 8) | (data[7] & 0xFF);
if (data.length >= 9) themeMode = (data[8] & 0xFF) % 3;
}
if (rs.getNumRecords() >= 2) {
byte[] sb = rs.getRecord(2);
if (sb != null && sb.length >= 12 && sb[11] == 1) {
hasSavedGame = true;
}
}
}
rs.closeRecordStore();
} catch (Exception e) {}
}
public synchronized void playMusic(int type) {
if (!soundOn) {
stopMusic();
return;
}
if (bgmPlayer != null && currentMusicType == type) {
try {
if (bgmPlayer.getState() != Player.STARTED) bgmPlayer.start();
return;
} catch (Exception e) {}
}
stopMusic();
currentMusicType = type;
try {
byte d16 = 4, d8 = 8, d4 = 16, d2 = 32;
byte rest = ToneControl.SILENCE;
byte D4 = 62, E4 = 64, F4 = 65, G4 = 67, A4 = 69, Bb4 = 70, C5 = 72, D5 = 74, E5 = 76, F5 = 77;
byte[] sequence;
if (type == 0) {
sequence = new byte[]{
ToneControl.VERSION, 1,
ToneControl.TEMPO, 36,
ToneControl.SET_VOLUME, 70,
ToneControl.BLOCK_START, 0,
D4, d8, F4, d8, A4, d4, G4, d8, F4, d8, D4, d4,
D4, d8, F4, d8, G4, d8, A4, d8, C5, d4, A4, d4,
D5, d8, C5, d8, A4, d8, G4, d8, A4, d4, F4, d4,
G4, d8, F4, d8, D4, d8, F4, d8, D4, d2,
ToneControl.BLOCK_END, 0,
ToneControl.PLAY_BLOCK, 0
};
} else {
sequence = new byte[]{
ToneControl.VERSION, 1,
ToneControl.TEMPO, 44,
ToneControl.SET_VOLUME, 75,
ToneControl.BLOCK_START, 0,
D4, d16, D4, d16, F4, d8, A4, d8, G4, d8, F4, d8, E4, d8,
D4, d16, D4, d16, G4, d8, Bb4, d8, A4, d8, G4, d8, F4, d8,
A4, d16, A4, d16, C5, d8, D5, d8, C5, d8, Bb4, d8, A4, d8,
G4, d8, A4, d8, F4, d8, G4, d8, D4, d4, rest, d8,
F5, d8, E5, d8, D5, d8, C5, d8, D5, d8, A4, d8, Bb4, d8, G4, d8,
A4, d8, F4, d8, G4, d8, E4, d8, D4, d4, rest, d8,
ToneControl.BLOCK_END, 0,
ToneControl.PLAY_BLOCK, 0
};
}
bgmPlayer = Manager.createPlayer(Manager.TONE_DEVICE_LOCATOR);
bgmPlayer.realize();
ToneControl tc = (ToneControl) bgmPlayer.getControl("ToneControl");
tc.setSequence(sequence);
bgmPlayer.setLoopCount(-1);
bgmPlayer.start();
} catch (Exception e) {}
}
public synchronized void stopMusic() {
currentMusicType = -1;
try {
if (bgmPlayer != null) {
bgmPlayer.stop();
bgmPlayer.close();
bgmPlayer = null;
}
} catch (Exception e) {}
}
private void playSfx(final int note, final int duration) {
if (!soundOn) return;
new Thread(new Runnable() {
public void run() {
try {
Manager.playTone(note, duration, 100);
Thread.sleep(duration + 15);
if (soundOn && bgmPlayer != null && bgmPlayer.getState() != Player.STARTED) {
bgmPlayer.start();
}
} catch (Exception e) {}
}
}).start();
}
private void startNewGame(int startLevel) {
updateScreenMetrics(getWidth(), getHeight());
level = startLevel;
if (level == 1) score = 0;
activeColorsCount = (level >= 3) ? 5 : 4;
slowTimer = 0;
reverseTimer = 0;
generatePathForLevel(level);
chain.removeAllElements();
bullets.removeAllElements();
popups.removeAllElements();
sparks.removeAllElements();
int ballCount = 16 + (level * 4);
headPos = BALL_DIAM * 8;
for (int i = 0; i < ballCount; i++) {
int colIdx = rand.nextInt(activeColorsCount);
int bonus = (rand.nextInt(100) < 14) ? (1 + rand.nextInt(3)) : 0;
chain.addElement(new int[]{colIdx, bonus});
}
currentColorIdx = rand.nextInt(activeColorsCount);
nextColorIdx = rand.nextInt(activeColorsCount);
state = STATE_PLAY;
playMusic(1);
}
private void generatePathForLevel(int lvl) {
pathLength = 0;
int mapType = (lvl - 1) % 4;
int prevX = -999, prevY = -999;
int safeW = width - 20;
int safeH = height - 44;
if (mapType == 0) {
double theta = 0;
double maxRx = safeW / 2.0 - BALL_R;
double maxRy = safeH / 2.0 - BALL_R;
double minR = 40;
while (pathLength < MAX_PATH) {
double shrink = 1.0 - (theta / 18.0);
double rx = maxRx * shrink;
double ry = maxRy * shrink;
if (rx <= minR || ry <= minR) break;
int x = cx + (int) (Math.cos(theta) * rx);
int y = cy + (int) (Math.sin(theta) * ry);
if (x != prevX || y != prevY) {
pathX[pathLength] = x;
pathY[pathLength] = y;
pathLength++;
prevX = x;
prevY = y;
}
theta += 0.01;
}
} else if (mapType == 1) {
double maxRx = safeW / 2.0 - BALL_R;
double maxRy = safeH / 2.0 - BALL_R;
for (double t = 0; t < Math.PI * 3.3 && pathLength < MAX_PATH; t += 0.008) {
double scale = 1.0 - (t / (Math.PI * 5.2));
if (maxRx * scale < 40 || maxRy * scale < 40) break;
int x = cx + (int) (Math.cos(t) * maxRx * scale);
int y = cy + (int) (Math.sin(t) * maxRy * scale);
if (x != prevX || y != prevY) {
pathX[pathLength] = x;
pathY[pathLength] = y;
pathLength++;
prevX = x;
prevY = y;
}
}
} else if (mapType == 2) {
double baseRx = safeW / 2.0 - BALL_R - 8;
double baseRy = safeH / 2.0 - BALL_R - 8;
for (double t = 0; t < Math.PI * 3.5 && pathLength < MAX_PATH; t += 0.008) {
double shrink = 1.0 - (t / (Math.PI * 5.5));
double wave = Math.sin(t * 4) * 10 * shrink;
double rx = (baseRx * shrink) + wave;
double ry = (baseRy * shrink) + wave;
if (rx < 40 || ry < 40) break;
int x = cx + (int) (Math.cos(t) * rx);
int y = cy + (int) (Math.sin(t) * ry);
if (x != prevX || y != prevY) {
pathX[pathLength] = x;
pathY[pathLength] = y;
pathLength++;
prevX = x;
prevY = y;
}
}
} else {
int pad = 16;
int topY = 26;
int botY = height - 24;
int step = Math.min(width, height) / 9;
int[][] pts = {
{pad, topY},
{width - pad, topY},
{width - pad, botY},
{pad, botY},
{pad, topY + step},
{width - pad - step, topY + step},
{width - pad - step, botY - step},
{pad + step, botY - step},
{pad + step, topY + step * 2},
{width - pad - step * 2, topY + step * 2}
};
for (int i = 0; i < pts.length - 1; i++) {
addLineSegment(pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1]);
}
}
}
private void addLineSegment(int x1, int y1, int x2, int y2) {
int dx = x2 - x1;
int dy = y2 - y1;
int steps = Math.max(Math.abs(dx), Math.abs(dy));
for (int s = 0; s <= steps && pathLength < MAX_PATH; s++) {
int x = x1 + (dx * s) / steps;
int y = y1 + (dy * s) / steps;
if (pathLength == 0 || x != pathX[pathLength - 1] || y != pathY[pathLength - 1]) {
pathX[pathLength] = x;
pathY[pathLength] = y;
pathLength++;
}
}
}
private void fireBullet() {
if (shootCooldown > 0) return;
double rad = Math.toRadians(angle);
int vx = (int) (Math.cos(rad) * 11);
int vy = (int) (Math.sin(rad) * 11);
int startX = cx + (int) (Math.cos(rad) * 20);
int startY = cy + (int) (Math.sin(rad) * 20);
bullets.addElement(new int[]{startX, startY, vx, vy, currentColorIdx});
currentColorIdx = nextColorIdx;
nextColorIdx = rand.nextInt(activeColorsCount);
shootCooldown = 8;
recoil = 5;
playSfx(58, 35);
}
private void swapBalls() {
int tmp = currentColorIdx;
currentColorIdx = nextColorIdx;
nextColorIdx = tmp;
playSfx(79, 30);
}
private void spawnSparks(int x, int y, int colorIdx) {
int mainColor = BALL_PALETTE[colorIdx][2];
for (int i = 0; i < 7; i++) {
int vx = rand.nextInt(9) - 4;
int vy = rand.nextInt(9) - 4;
if (vx == 0 && vy == 0) vx = 2;
sparks.addElement(new int[]{x, y, vx, vy, mainColor, 13});
}
}
private int getMenuStartY() {
if (height < 260) return hasSavedGame ? 82 : 96;
return hasSavedGame ? 122 : 140;
}
private int getMenuStepY() {
if (height < 260) return hasSavedGame ? 24 : 28;
return hasSavedGame ? 29 : 34;
}
// Координаты для 7 пунктов в Настройках
private int getOptStartY() {
return (height < 260) ? 35 : 46;
}
private int getOptStepY() {
return (height < 260) ? 23 : 28;
}
protected void pointerPressed(int x, int y) {
if (state == STATE_PLAY && y <= 24 && x >= width - 62) {
pauseIndex = 0;
savedNoticeTimer = 0;
state = STATE_PAUSE;
stopMusic();
playSfx(70, 35);
return;
}
if (!touchOn) return;
if (state == STATE_MENU) {
int count = hasSavedGame ? 5 : 4;
int startY = getMenuStartY();
int stepY = getMenuStepY();
for (int i = 0; i < count; i++) {
int itemY = startY + (i * stepY);
if (y >= itemY - 4 && y <= itemY + 21 && x >= 20 && x <= width - 20) {
menuIndex = i;
handleMenuAction(i);
return;
}
}
return;
}
if (state == STATE_OPTIONS) {
int startY = getOptStartY();
int stepY = getOptStepY();
for (int i = 0; i < 7; i++) {
int itemY = startY + (i * stepY);
if (y >= itemY - 3 && y <= itemY + 20 && x >= 14 && x <= width - 14) {
optIndex = i;
handleOptionAction(i, 1);
return;
}
}
return;
}
if (state == STATE_LOC) {
            boolean land = (height < 260);
            int locY = land ? 34 : 50;
            if (y >= locY - 4 && y <= locY + 34) {
                locIndex = (x < cx) ? ((locIndex + 3) % 4) : ((locIndex + 1) % 4);
                playSfx(68, 25); return;
            }
            int nameY = land ? 72 : 94;
            if (y >= nameY - 4 && y <= nameY + 30) {
                nameTarget = 0; nameBuf = draftWorldName; kbR = 1; kbC = 0;
                state = STATE_NAME; playSfx(72, 30); return;
            }
            int playY = height - (land ? 62 : 82);
            if (y >= playY - 4 && y <= playY + 28) {
                if (hasSavedGame) archiveOldWorld();
                curWorldName = draftWorldName.trim().length() > 0 ? draftWorldName.trim() : "Мир";
                startNewGame(locIndex + 1);
                saveGameSession();
                state = STATE_PLAY; playMusic(1); return;
            }
            int backY = height - (land ? 32 : 46);
            if (y >= backY - 4) { state = STATE_MENU; playSfx(64, 40); return; }
            return;
        }
        if (state == STATE_WORLDS) {
            boolean land = (height < 260);
            int cnt = getPackCount();
            int listTop = land ? 32 : 44;
            for (int i = 0; i < Math.min(cnt, 5); i++) {
                int iy = listTop + i * 22;
                if (y >= iy && y <= iy + 20) { worldListIdx = i; playSfx(68, 25); return; }
            }
            int actY = height - (land ? 62 : 78);
            if (cnt > 0 && y >= actY - 4 && y <= actY + 26) {
                int w3 = (width - 32) / 3;
                if (x < 16 + w3) { playFromPack(worldListIdx); state = STATE_PLAY; playMusic(1); }
                else if (x < 16 + w3 * 2) {
                    String full = getPackItemTitle(worldListIdx);
                    int bp = full.indexOf(" [");
                    nameBuf = (bp > 0) ? full.substring(0, bp) : full;
                    nameTarget = 1; kbR = 1; kbC = 0; state = STATE_NAME; playSfx(72, 30);
                } else {
                    deletePackItem(worldListIdx);
                    if (worldListIdx >= getPackCount() && worldListIdx > 0) worldListIdx--;
                    playSfx(60, 40);
                }
                return;
            }
            int backY = height - (land ? 32 : 46);
            if (y >= backY - 4) { state = STATE_MENU; playSfx(64, 40); return; }
            return;
        }
        if (state == STATE_NAME) {
            int by = height - 26;
            if (y >= by - 4) {
                int w3 = width / 3;
                if (x < w3) { if (nameBuf.length() < 14) nameBuf += " "; }
                else if (x < w3 * 2) { if (nameBuf.length() > 0) nameBuf = nameBuf.substring(0, nameBuf.length() - 1); }
                else {
                    String cl = nameBuf.trim().length() > 0 ? nameBuf.trim() : "Мир";
                    if (nameTarget == 0) { draftWorldName = cl; state = STATE_LOC; }
                    else { renamePackItem(worldListIdx, cl); state = STATE_WORLDS; }
                }
                playSfx(70, 25); return;
            }
            int kbTop = 62;
            int rowH = Math.max(18, (height - 94) / KB.length);
            int r = (y - kbTop) / rowH;
            if (r >= 0 && r < KB.length) {
                String rs = KB[r];
                int cw = (width - 16) / rs.length();
                int c = (x - 8) / Math.max(1, cw);
                if (c >= 0 && c < rs.length()) {
                    kbR = r; kbC = c;
                    if (nameBuf.length() < 14) nameBuf += rs.charAt(c);
                    playSfx(74, 20);
                }
            }
            return;
        }
        if (state == STATE_SUPPORT) {
// Любой тап по экрану поддержки возвращает в настройки
state = STATE_OPTIONS;
playSfx(65, 40);
return;
}
if (state == STATE_PAUSE) {
int boxY = cy - 62;
for (int i = 0; i < 4; i++) {
int itemY = boxY + 24 + (i * 25);
if (y >= itemY - 3 && y <= itemY + 20 && x >= 24 && x <= width - 24) {
pauseIndex = i;
handlePauseAction(i);
return;
}
}
return;
}
if (state == STATE_GAMEOVER || state == STATE_WIN) {
if (state == STATE_WIN) {
startNewGame(level + 1);
} else {
state = STATE_MENU;
playMusic(0);
}
return;
}
if (state == STATE_PLAY) {
int dx = x - cx;
int dy = y - cy;
if (dx * dx + dy * dy <= 28 * 28) {
swapBalls();
return;
}
angle = calcAngle(dx, dy);
fireBullet();
}
}
protected void pointerDragged(int x, int y) {
if (!touchOn || state != STATE_PLAY) return;
int dx = x - cx;
int dy = y - cy;
if (dx * dx + dy * dy > 28 * 28) {
angle = calcAngle(dx, dy);
}
}
private int calcAngle(int dx, int dy) {
if (dx == 0 && dy == 0) return angle;
double rad = 0;
if (dx > 0 && dy >= 0) rad = atanApprox((double) dy / dx);
else if (dx <= 0 && dy > 0) rad = Math.PI / 2 + atanApprox((double) (-dx) / dy);
else if (dx < 0 && dy <= 0) rad = Math.PI + atanApprox((double) (-dy) / (-dx));
else rad = 3 * Math.PI / 2 + atanApprox((double) dx / (-dy));
return ((int) Math.toDegrees(rad) + 360) % 360;
}
private double atanApprox(double z) {
if (z > 1.0) return Math.PI / 2 - atanApprox(1.0 / z);
return z / (1.0 + 0.28 * z * z);
}
private void handleMenuAction(int idx) {
        int nextNum = getPackCount() + (hasSavedGame ? 2 : 1);
        if (hasSavedGame) {
            if (idx == 0) { if (loadGameSession()) { state = STATE_PLAY; playMusic(1); } }
            else if (idx == 1) { locIndex = 0; draftWorldName = "Мир " + nextNum; state = STATE_LOC; playSfx(72, 40); }
            else if (idx == 2) { worldListIdx = 0; state = STATE_WORLDS; playSfx(72, 40); }
            else if (idx == 3) { optIndex = 0; state = STATE_OPTIONS; playSfx(72, 40); }
            else if (idx == 4) { midlet.destroyApp(true); }
        } else {
            if (idx == 0) { locIndex = 0; draftWorldName = "Мир " + nextNum; state = STATE_LOC; playSfx(72, 40); }
            else if (idx == 1) { worldListIdx = 0; state = STATE_WORLDS; playSfx(72, 40); }
            else if (idx == 2) { optIndex = 0; state = STATE_OPTIONS; playSfx(72, 40); }
            else if (idx == 3) { midlet.destroyApp(true); }
        }
    }
    private void handlePauseAction(int idx) {
        if (idx == 0) { state = STATE_PLAY; playMusic(1); }
        else if (idx == 1) { saveGameSession(); }
        else if (idx == 2) { startNewGame(level); state = STATE_PLAY; playMusic(1); }
        else if (idx == 3) { menuIndex = 0; state = STATE_MENU; playMusic(0); }
    }
    private void handleOptionAction(int idx, int dir) {
if (idx == 0) {
lang = (lang + dir + LANG_COUNT) % LANG_COUNT;
playSfx(74, 40);
} else if (idx == 1) {
themeMode = (themeMode + dir + 3) % 3;
playSfx(74, 40);
} else if (idx == 2) {
soundOn = !soundOn;
if (soundOn) playMusic(0); else stopMusic();
} else if (idx == 3) {
touchOn = !touchOn;
playSfx(74, 40);
} else if (idx == 4) {
speedMode = (speedMode + dir + 4) % 4;
playSfx(74, 40);
} else if (idx == 5) {
// Открытие экрана "Помощь и поддержка"
state = STATE_SUPPORT;
playSfx(72, 40);
} else if (idx == 6) {
saveData();
state = STATE_MENU;
playSfx(65, 40);
}
}
public void start() {
running = true;
new Thread(this).start();
}
public void stop() {
running = false;
}
public void run() {
Graphics g = getGraphics();
while (running) {
long start = System.currentTimeMillis();
if (getWidth() != width || getHeight() != height) {
updateScreenMetrics(getWidth(), getHeight());
generatePathForLevel(level);
}
tickCounter++;
if (keyCooldown > 0) keyCooldown--;
if (shootCooldown > 0) shootCooldown--;
if (recoil > 0) recoil--;
if (slowTimer > 0) slowTimer--;
if (reverseTimer > 0) reverseTimer--;
if (savedNoticeTimer > 0) savedNoticeTimer--;
input();
if (state == STATE_PLAY) {
update();
}
render(g);
flushGraphics();
long elapsed = System.currentTimeMillis() - start;
if (elapsed < 33) {
try { Thread.sleep(33 - elapsed); } catch (Exception e) {}
}
}
}
private void input() {
int keys = getKeyStates();
if (state == STATE_MENU) {
int count = hasSavedGame ? 5 : 4;
if (keyCooldown == 0) {
if ((keys & UP_PRESSED) != 0) {
menuIndex = (menuIndex - 1 + count) % count;
playSfx(69, 35);
keyCooldown = 6;
} else if ((keys & DOWN_PRESSED) != 0) {
menuIndex = (menuIndex + 1) % count;
playSfx(69, 35);
keyCooldown = 6;
} else if ((keys & FIRE_PRESSED) != 0) {
keyCooldown = 8;
handleMenuAction(menuIndex);
}
}
return;
}
if (state == STATE_OPTIONS) {
if (keyCooldown == 0) {
if ((keys & UP_PRESSED) != 0) {
optIndex = (optIndex - 1 + 7) % 7;
playSfx(69, 35);
keyCooldown = 6;
} else if ((keys & DOWN_PRESSED) != 0) {
optIndex = (optIndex + 1) % 7;
playSfx(69, 35);
keyCooldown = 6;
} else if ((keys & LEFT_PRESSED) != 0) {
keyCooldown = 8;
handleOptionAction(optIndex, -1);
} else if ((keys & FIRE_PRESSED) != 0 || (keys & RIGHT_PRESSED) != 0) {
keyCooldown = 8;
handleOptionAction(optIndex, 1);
}
}
return;
}
if (state == STATE_SUPPORT) {
if (keyCooldown == 0 && ((keys & FIRE_PRESSED) != 0 || (keys & DOWN_PRESSED) != 0 || (keys & LEFT_PRESSED) != 0)) {
keyCooldown = 8;
state = STATE_OPTIONS;
playSfx(65, 40);
}
return;
}
if (state == STATE_PAUSE) {
if (keyCooldown == 0) {
if ((keys & UP_PRESSED) != 0) {
pauseIndex = (pauseIndex - 1 + 4) % 4;
playSfx(69, 35);
keyCooldown = 6;
} else if ((keys & DOWN_PRESSED) != 0) {
pauseIndex = (pauseIndex + 1) % 4;
playSfx(69, 35);
keyCooldown = 6;
} else if ((keys & FIRE_PRESSED) != 0 || (keys & LEFT_PRESSED) != 0 || (keys & RIGHT_PRESSED) != 0) {
keyCooldown = 8;
handlePauseAction(pauseIndex);
}
}
return;
}
if (state == STATE_GAMEOVER || state == STATE_WIN) {
if (keyCooldown == 0 && (keys & FIRE_PRESSED) != 0) {
keyCooldown = 8;
if (state == STATE_WIN) {
startNewGame(level + 1);
} else {
state = STATE_MENU;
playMusic(0);
}
}
return;
}
if ((keys & LEFT_PRESSED) != 0) angle = (angle - 7 + 360) % 360;
if ((keys & RIGHT_PRESSED) != 0) angle = (angle + 7) % 360;
if (keyCooldown == 0 && ((keys & UP_PRESSED) != 0 || (keys & GAME_A_PRESSED) != 0 || (keys & GAME_B_PRESSED) != 0)) {
swapBalls();
keyCooldown = 7;
}
if (keyCooldown == 0 && (keys & DOWN_PRESSED) != 0) {
pauseIndex = 0;
savedNoticeTimer = 0;
state = STATE_PAUSE;
stopMusic();
keyCooldown = 8;
return;
}
if ((keys & FIRE_PRESSED) != 0) {
fireBullet();
}
}
private void update() {
if (chain.size() == 0) {
if (score > bestScore) {
bestScore = score;
saveData();
}
state = STATE_WIN;
playSfx(81, 150);
return;
}
if (reverseTimer > 0) {
headPos -= 2;
if (headPos < BALL_DIAM * 3) headPos = BALL_DIAM * 3;
} else if (slowTimer > 0) {
if (tickCounter % 3 == 0) headPos += 1;
} else {
int step = 1;
if (speedMode == 0) {
step = (tickCounter % 2 == 0) ? 1 : 0;
} else if (speedMode == 1) {
step = (level >= 5 && tickCounter % 3 == 0) ? 2 : 1;
} else if (speedMode == 2) {
step = (tickCounter % 2 == 0) ? 3 : 2;
} else {
step = (tickCounter % 2 == 0) ? 2 : 1;
}
headPos += step;
}
if (headPos >= pathLength - 1) {
if (score > bestScore) {
bestScore = score;
saveData();
}
state = STATE_GAMEOVER;
stopMusic();
playSfx(45, 220);
return;
}
for (int i = popups.size() - 1; i >= 0; i--) {
int[] p = (int[]) popups.elementAt(i);
p[1] -= 1;
p[2]--;
if (p[2] <= 0) popups.removeElementAt(i);
}
for (int i = sparks.size() - 1; i >= 0; i--) {
int[] s = (int[]) sparks.elementAt(i);
s[0] += s[2];
s[1] += s[3];
s[5]--;
if (s[5] <= 0) sparks.removeElementAt(i);
}
for (int i = bullets.size() - 1; i >= 0; i--) {
int[] b = (int[]) bullets.elementAt(i);
b[0] += b[2];
b[1] += b[3];
if (b[0] < 0 || b[0] > width || b[1] < 0 || b[1] > height) {
bullets.removeElementAt(i);
continue;
}
boolean hit = false;
for (int j = 0; j < chain.size(); j++) {
int posIdx = headPos - (j * BALL_DIAM);
if (posIdx < 0 || posIdx >= pathLength) continue;
int dx = b[0] - pathX[posIdx];
int dy = b[1] - pathY[posIdx];
if (dx * dx + dy * dy <= BALL_DIAM * BALL_DIAM) {
chain.insertElementAt(new int[]{b[4], 0}, j);
headPos += BALL_DIAM;
bullets.removeElementAt(i);
playSfx(65, 25);
checkMatches(j, 1);
hit = true;
break;
}
}
if (hit) break;
}
}
private void checkMatches(int index, int combo) {
if (index < 0 || index >= chain.size()) return;
int targetColorIdx = ((int[]) chain.elementAt(index))[0];
int left = index;
while (left > 0 && ((int[]) chain.elementAt(left - 1))[0] == targetColorIdx) {
left--;
}
int right = index;
while (right < chain.size() - 1 && ((int[]) chain.elementAt(right + 1))[0] == targetColorIdx) {
right++;
}
int count = right - left + 1;
if (count >= 3) {
int posIdx = headPos - (index * BALL_DIAM);
int px = (posIdx >= 0 && posIdx < pathLength) ? pathX[posIdx] : cx;
int py = (posIdx >= 0 && posIdx < pathLength) ? pathY[posIdx] : cy;
boolean hasBomb = false;
for (int k = left; k <= right; k++) {
int[] item = (int[]) chain.elementAt(k);
int bIdx = headPos - (k * BALL_DIAM);
if (bIdx >= 0 && bIdx < pathLength) {
spawnSparks(pathX[bIdx], pathY[bIdx], item[0]);
}
if (item[1] == 1) hasBomb = true;
if (item[1] == 2) reverseTimer = 35;
if (item[1] == 3) slowTimer = 150;
}
if (hasBomb) {
left = Math.max(0, left - 2);
right = Math.min(chain.size() - 1, right + 2);
count = right - left + 1;
}
for (int k = 0; k < count; k++) {
chain.removeElementAt(left);
}
int pts = count * 10 * combo;
score += pts;
if (score > bestScore) bestScore = score;
popups.addElement(new int[]{px, py, 22, pts, combo});
playSfx(74 + (combo * 4), 70);
headPos -= count * BALL_DIAM;
if (headPos < BALL_DIAM * 3) headPos = BALL_DIAM * 3;
if (left > 0 && left < chain.size()) {
checkMatches(left, combo + 1);
}
}
}
private void drawAimLine(Graphics g, double cos, double sin) {
int maxDist = Math.max(width, height);
int hitDist = maxDist;
boolean hitBall = false;
int aimColor = BALL_PALETTE[currentColorIdx][2];
for (int dist = 26; dist < maxDist; dist += 5) {
int tx = cx + (int) (cos * dist);
int ty = cy + (int) (sin * dist);
if (tx < 8 || tx > width - 8 || ty < 22 || ty > height - 20) {
hitDist = dist;
break;
}
for (int j = 0; j < chain.size(); j++) {
int posIdx = headPos - (j * BALL_DIAM);
if (posIdx < 0 || posIdx >= pathLength) continue;
int dx = tx - pathX[posIdx];
int dy = ty - pathY[posIdx];
if (dx * dx + dy * dy <= (BALL_DIAM - 2) * (BALL_DIAM - 2)) {
hitDist = dist;
hitBall = true;
break;
}
}
if (hitBall) break;
}
int endX = cx + (int) (cos * hitDist);
int endY = cy + (int) (sin * hitDist);
g.setColor(aimColor);
g.drawLine(cx + (int) (cos * 24), cy + (int) (sin * 24), endX, endY);
int animShift = (tickCounter * 2) % 14;
for (int dist = 28 + animShift; dist < hitDist - 4; dist += 14) {
int ax = cx + (int) (cos * dist);
int ay = cy + (int) (sin * dist);
g.setColor(0xFFFFFF);
g.fillRect(ax - 1, ay - 1, 3, 3);
g.setColor(aimColor);
g.fillRect(ax, ay, 2, 2);
}
if (hitBall) {
int pulse = (tickCounter / 3) % 3;
int r = 6 + pulse;
g.setColor(0xFFFFFF);
g.drawArc(endX - r - 1, endY - r - 1, (r + 1) * 2, (r + 1) * 2, 0, 360);
g.setColor(aimColor);
g.drawArc(endX - r, endY - r, r * 2, r * 2, 0, 360);
g.drawLine(endX - 4, endY, endX + 4, endY);
g.drawLine(endX, endY - 4, endX, endY + 4);
}
}
private void drawFrog(Graphics g) {
double rad = Math.toRadians(angle);
double cos = Math.cos(rad);
double sin = Math.sin(rad);
double perpX = -sin;
double perpY = cos;
drawAimLine(g, cos, sin);
int fx = cx - (int) (cos * recoil);
int fy = cy - (int) (sin * recoil);
g.setColor(0x1E6B3B);
int[][] legOffsets = {
{-12, -17}, {-12, 17},
{9, -18},   {9, 18}
};
for (int i = 0; i < legOffsets.length; i++) {
int lx = fx + (int) (cos * legOffsets[i][0] + perpX * legOffsets[i][1]);
int ly = fy + (int) (sin * legOffsets[i][0] + perpY * legOffsets[i][1]);
g.fillArc(lx - 6, ly - 6, 12, 12, 0, 360);
g.setColor(0xD4AF37);
g.drawArc(lx - 6, ly - 6, 12, 12, 0, 360);
g.setColor(0x1E6B3B);
}
int mouthX = fx + (int) (cos * 16);
int mouthY = fy + (int) (sin * 16);
g.setColor(0x164A28);
g.fillArc(mouthX - 10, mouthY - 10, 20, 20, 0, 360);
g.setColor(0xD4AF37);
g.drawArc(mouthX - 10, mouthY - 10, 20, 20, 0, 360);
g.setColor(0x2E8B57);
g.fillArc(fx - 20, fy - 20, 40, 40, 0, 360);
g.setColor(0x3CB371);
g.fillArc(fx - 16, fy - 16, 32, 32, 0, 360);
g.setColor(0xD4AF37);
g.drawArc(fx - 20, fy - 20, 40, 40, 0, 360);
int ballX = fx + (int) (cos * 18);
int ballY = fy + (int) (sin * 18);
drawBall(g, ballX, ballY, currentColorIdx, 0);
for (int side = -1; side <= 1; side += 2) {
int ex = fx + (int) (cos * 9 + perpX * (11 * side));
int ey = fy + (int) (sin * 9 + perpY * (11 * side));
g.setColor(0xD4AF37);
g.fillArc(ex - 6, ey - 6, 12, 12, 0, 360);
g.setColor(0xFFFFFF);
g.fillArc(ex - 5, ey - 5, 10, 10, 0, 360);
int px = ex + (int) (cos * 2);
int py = ey + (int) (sin * 2);
g.setColor(0x000000);
g.fillArc(px - 2, py - 2, 5, 5, 0, 360);
}
int backX = fx - (int) (cos * 6);
int backY = fy - (int) (sin * 6);
g.setColor(0x8B6914);
g.fillArc(backX - 8, backY - 8, 16, 16, 0, 360);
g.setColor(0xFFD700);
g.drawArc(backX - 8, backY - 8, 16, 16, 0, 360);
g.setColor(BALL_PALETTE[nextColorIdx][2]);
g.fillArc(backX - 5, backY - 5, 10, 10, 0, 360);
g.setColor(0xFFFFFF);
g.fillRect(backX - 2, backY - 2, 2, 2);
}
private void render(Graphics g) {
if (state == STATE_MENU) {
renderMenu(g);
return;
}
if (state == STATE_OPTIONS) {
renderOptions(g);
return;
}
if (state == STATE_SUPPORT) {
renderSupport(g); }
        if (state == STATE_LOC) { renderLocSelect(g); return; }
        if (state == STATE_WORLDS) { renderWorlds(g); return; }
        if (state == STATE_NAME) { renderNameBox(g);
return;
}
boolean light = isLightTheme();
g.setColor(light ? 0xF3E9D2 : 0x1B262C);
g.fillRect(0, 0, width, height);
g.setColor(light ? 0xC6A969 : 0x324B4E);
g.drawRect(2, 2, width - 5, height - 5);
g.setColor(light ? 0xC2B08E : 0x0A1015);
for (int i = 0; i < pathLength; i += 2) {
g.fillArc(pathX[i] - 6, pathY[i] - 6, 12, 12, 0, 360);
}
g.setColor(light ? 0xD5C4A1 : 0x121C24);
for (int i = 0; i < pathLength; i += 2) {
g.fillArc(pathX[i] - 4, pathY[i] - 4, 8, 8, 0, 360);
}
if (pathLength > 0) {
int lx = pathX[pathLength - 1];
int ly = pathY[pathLength - 1];
boolean danger = (pathLength - headPos < 160);
if (danger && (tickCounter / 4) % 2 == 0) {
g.setColor(0xFF3B30);
g.drawArc(lx - 14, ly - 14, 28, 28, 0, 360);
}
g.setColor(light ? 0xB8860B : 0xD4AF37);
g.fillArc(lx - 11, ly - 11, 22, 22, 0, 360);
g.setColor(0x8B0000);
g.fillArc(lx - 6, ly - 4, 4, 4, 0, 360);
g.fillArc(lx + 2, ly - 4, 4, 4, 0, 360);
}
for (int i = 0; i < chain.size(); i++) {
int posIdx = headPos - (i * BALL_DIAM);
if (posIdx < 0 || posIdx >= pathLength) continue;
int[] item = (int[]) chain.elementAt(i);
drawBall(g, pathX[posIdx], pathY[posIdx], item[0], item[1]);
}
for (int i = 0; i < bullets.size(); i++) {
int[] b = (int[]) bullets.elementAt(i);
drawBall(g, b[0], b[1], b[4], 0);
}
for (int i = 0; i < sparks.size(); i++) {
int[] s = (int[]) sparks.elementAt(i);
g.setColor(s[4]);
g.fillRect(s[0] - 1, s[1] - 1, 3, 3);
}
drawFrog(g);
for (int i = 0; i < popups.size(); i++) {
int[] p = (int[]) popups.elementAt(i);
g.setColor(light ? 0x996515 : 0xFFD700);
String txt = (p[4] > 1) ? ("+" + p[3] + " x" + p[4]) : ("+" + p[3]);
g.drawString(txt, p[0], p[1], Graphics.TOP | Graphics.HCENTER);
}
g.setColor(light ? 0xDFD0B8 : 0x0F171E);
g.fillRect(0, 0, width, 21);
g.setColor(light ? 0x5C3A21 : 0xFFD700);
g.drawString(TXT[lang][10] + level, 5, 3, Graphics.TOP | Graphics.LEFT);
g.setColor(light ? 0x1E6B3B : 0x4CD964);
g.drawString(MAP_NAMES[lang][(level - 1) % 4], cx - 14, 3, Graphics.TOP | Graphics.HCENTER);
g.setColor(light ? 0x5C3A21 : 0xFFD700);
g.drawString("" + score, width - 52, 3, Graphics.TOP | Graphics.RIGHT);
g.setColor(0x2E8B57);
g.fillRect(width - 48, 2, 45, 17);
g.setColor(light ? 0x5C3A21 : 0xFFD700);
g.drawRect(width - 48, 2, 45, 17);
g.setColor(0xFFFFFF);
g.drawString("MENU", width - 25, 3, Graphics.TOP | Graphics.HCENTER);
g.setColor(light ? 0xDFD0B8 : 0x0F171E);
g.fillRect(0, height - 18, width, 18);
g.setColor(light ? 0x4A3B2C : 0x8899A6);
String hint = touchOn ? TXT[lang][21] : TXT[lang][12];
g.drawString(hint, cx, height - 16, Graphics.TOP | Graphics.HCENTER);
if (state == STATE_PAUSE) {
int boxW = width - 36;
int boxH = 132;
int boxX = 18;
int boxY = cy - 62;
g.setColor(light ? 0xF8F1E5 : 0x0F171E);
g.fillRect(boxX, boxY, boxW, boxH);
g.setColor(light ? 0x8B6914 : 0xD4AF37);
g.drawRect(boxX, boxY, boxW, boxH);
g.setColor(light ? 0x2B1D0E : 0xFFD700);
g.drawString(TXT[lang][13], cx, boxY + 5, Graphics.TOP | Graphics.HCENTER);
String[] pOpts = {
TXT[lang][14],
(savedNoticeTimer > 0) ? TXT[lang][29] : TXT[lang][27],
soundOn ? TXT[lang][5] : TXT[lang][6],
TXT[lang][28]
};
for (int i = 0; i < pOpts.length; i++) {
int itemY = boxY + 24 + (i * 25);
if (i == pauseIndex) {
g.setColor(0x2E8B57);
g.fillRect(boxX + 10, itemY - 2, boxW - 20, 21);
g.setColor(light ? 0x5C3A21 : 0xFFD700);
g.drawRect(boxX + 10, itemY - 2, boxW - 20, 21);
g.setColor(0xFFFFFF);
} else {
g.setColor(light ? 0xDFD0B8 : 0x1E3B2B);
g.fillRect(boxX + 14, itemY - 2, boxW - 28, 21);
g.setColor(light ? 0x3E2723 : 0xA3C1AD);
}
g.drawString(pOpts[i], cx, itemY + 1, Graphics.TOP | Graphics.HCENTER);
}
return;
}
if (state == STATE_GAMEOVER || state == STATE_WIN) {
g.setColor(light ? 0xF8F1E5 : 0x0F171E);
g.fillRect(18, cy - 34, width - 36, 68);
g.setColor(light ? 0x8B6914 : 0xD4AF37);
g.drawRect(18, cy - 34, width - 36, 68);
g.setColor(light ? 0x2B1D0E : 0xFFFFFF);
String title = (state == STATE_WIN) ? TXT[lang][15] : TXT[lang][17];
String sub = (state == STATE_WIN) ? TXT[lang][16] : TXT[lang][18];
g.drawString(title, cx, cy - 20, Graphics.TOP | Graphics.HCENTER);
g.setColor(light ? 0x996515 : 0xFFD700);
g.drawString(sub, cx, cy + 4, Graphics.TOP | Graphics.HCENTER);
}
}
private void drawBackgroundFrame(Graphics g) {
boolean light = isLightTheme();
g.setColor(light ? 0xEFE4CE : 0x14281D);
g.fillRect(0, 0, width, height);
g.setColor(light ? 0x996515 : 0xD4AF37);
g.drawRect(5, 5, width - 11, height - 11);
g.drawRect(8, 8, width - 17, height - 17);
}
private void renderMenu(Graphics g) {
drawBackgroundFrame(g);
boolean light = isLightTheme();
boolean landscape = (height < 260);
int logoCy = landscape ? 44 : 62;
int diskR = landscape ? 28 : 42;
g.setColor(light ? 0xD4AF37 : 0x8B6914);
g.fillArc(cx - diskR, logoCy - diskR, diskR * 2, diskR * 2, 0, 360);
g.setColor(light ? 0x7A5210 : 0xD4AF37);
g.drawArc(cx - diskR, logoCy - diskR, diskR * 2, diskR * 2, 0, 360);
for (int i = 0; i < 8; i++) {
double a = (tickCounter * 0.03) + (i * Math.PI / 4);
int bx = cx + (int) (Math.cos(a) * (diskR + 6));
int by = logoCy + (int) (Math.sin(a) * (diskR + 6));
drawBall(g, bx, by, i % BALL_PALETTE.length, 0);
}
g.setColor(0x000000);
g.drawString("ZUMA", cx + 2, logoCy - 12, Graphics.TOP | Graphics.HCENTER);
g.setColor(light ? 0xFFF8DC : 0xFFD700);
g.drawString("ZUMA", cx, logoCy - 14, Graphics.TOP | Graphics.HCENTER);
g.setColor(light ? 0x14532D : 0x4CD964);
g.drawString("DELUXE", cx, logoCy + 4, Graphics.TOP | Graphics.HCENTER);
String packLabel = (lang == 1) ? "WORLD PACK" : "ПАКЕТ МИРОВ";
        String[] items = hasSavedGame
            ? new String[]{TXT[lang][14], TXT[lang][0], packLabel, TXT[lang][1], TXT[lang][2]}
            : new String[]{TXT[lang][0], packLabel, TXT[lang][1], TXT[lang][2]};
        int startY = getMenuStartY();
int stepY = getMenuStepY();
for (int i = 0; i < items.length; i++) {
int y = startY + (i * stepY);
if (i == menuIndex) {
g.setColor(0x2E8B57);
g.fillRect(28, y - 3, width - 56, 21);
g.setColor(light ? 0x5C3A21 : 0xFFD700);
g.drawRect(28, y - 3, width - 56, 21);
g.setColor(0xFFFFFF);
} else {
g.setColor(light ? 0xDFD0B8 : 0x1E3B2B);
g.fillRect(34, y - 3, width - 68, 21);
g.setColor(light ? 0x3E2723 : 0xA3C1AD);
}
g.drawString(items[i], cx, y + 1, Graphics.TOP | Graphics.HCENTER);
}
g.setColor(light ? 0x7A5210 : 0xFFD700);
g.drawString(TXT[lang][3] + bestScore, cx, height - 24, Graphics.TOP | Graphics.HCENTER);
}
private void renderOptions(Graphics g) {
drawBackgroundFrame(g);
boolean light = isLightTheme();
boolean landscape = (height < 260);
g.setColor(light ? 0x7A5210 : 0xFFD700);
g.drawString(TXT[lang][1], cx, landscape ? 10 : 16, Graphics.TOP | Graphics.HCENTER);
g.drawLine(30, landscape ? 27 : 34, width - 30, landscape ? 27 : 34);
String themeTxt = TXT[lang][22 + themeMode];
String speedTxt;
if (speedMode == 0) speedTxt = TXT[lang][7];
else if (speedMode == 1) speedTxt = TXT[lang][8];
else if (speedMode == 2) speedTxt = TXT[lang][25];
else speedTxt = TXT[lang][26];
String[] opts = {
TXT[lang][4],
themeTxt,
soundOn ? TXT[lang][5] : TXT[lang][6],
touchOn ? TXT[lang][19] : TXT[lang][20],
speedTxt,
TXT[lang][30], // Помощь и поддержка
TXT[lang][9]   // Назад
};
int startY = getOptStartY();
int stepY = getOptStepY();
for (int i = 0; i < opts.length; i++) {
int y = startY + (i * stepY);
if (i == optIndex) {
g.setColor(0x2E8B57);
g.fillRect(18, y - 3, width - 36, 20);
g.setColor(light ? 0x5C3A21 : 0xFFD700);
g.drawRect(18, y - 3, width - 36, 20);
g.setColor(0xFFFFFF);
} else {
g.setColor(light ? 0xDFD0B8 : 0x1E3B2B);
g.fillRect(24, y - 3, width - 48, 20);
g.setColor(light ? 0x3E2723 : 0xA3C1AD);
}
g.drawString(opts[i], cx, y, Graphics.TOP | Graphics.HCENTER);
}
}
// Экран "Помощь и поддержка" с почтой 807stro47kasup272portminicraft1@mail.ru
private String getLocTitle(int idx) {
        String[] ru = {"1. Спираль", "2. Петля", "3. Цветок", "4. Лабиринт"};
        String[] en = {"1. Spiral", "2. Loop", "3. Flower", "4. Maze"};
        return (lang == 1 || lang >= 5) ? en[idx % 4] : ru[idx % 4];
    }
    private void renderLocSelect(Graphics g) {
        drawBackgroundFrame(g); boolean light = isLightTheme(); boolean land = (height < 260);
        g.setColor(light ? 0x5C3A21 : 0xFFD700);
        g.drawString(lang == 1 ? "LOCATION (1-4)" : "ЛОКАЦИЯ (1-4)", cx, land ? 14 : 20, Graphics.TOP | Graphics.HCENTER);
        int locY = land ? 34 : 50;
        g.setColor(light ? 0xDFC9A6 : 0x22364A); g.fillRect(16, locY, width - 32, 32);
        g.setColor(0xFFD700); g.drawRect(16, locY, width - 32, 32);
        g.setColor(0x2E8B57); g.fillRect(18, locY + 2, 26, 28); g.fillRect(width - 44, locY + 2, 26, 28);
        g.setColor(0xFFFFFF); g.drawString("<", 31, locY + 8, Graphics.TOP | Graphics.HCENTER); g.drawString(">", width - 31, locY + 8, Graphics.TOP | Graphics.HCENTER);
        g.setColor(light ? 0x2B1D0E : 0xFFFFFF); g.drawString(getLocTitle(locIndex), cx, locY + 8, Graphics.TOP | Graphics.HCENTER);
        int nameY = land ? 72 : 94;
        g.setColor(light ? 0xFFF8DC : 0x1A2938); g.fillRect(16, nameY, width - 32, 28);
        g.setColor(0x5DADE2); g.drawRect(16, nameY, width - 32, 28);
        g.setColor(light ? 0x5C3A21 : 0xFFD700);
        g.drawString((lang == 1 ? "World: " : "Мир: ") + draftWorldName + " [✎]", cx, nameY + 6, Graphics.TOP | Graphics.HCENTER);
        int playY = height - (land ? 62 : 82);
        g.setColor(0x2E8B57); g.fillRect(24, playY, width - 48, 25);
        g.setColor(0xFFD700); g.drawRect(24, playY, width - 48, 25);
        g.setColor(0xFFFFFF); g.drawString(TXT[lang][0], cx, playY + 5, Graphics.TOP | Graphics.HCENTER);
        int backY = height - (land ? 32 : 46);
        g.setColor(0x8B2635); g.fillRect(24, backY, width - 48, 23);
        g.setColor(0xFFD700); g.drawRect(24, backY, width - 48, 23);
        g.setColor(0xFFFFFF); g.drawString(TXT[lang][9], cx, backY + 4, Graphics.TOP | Graphics.HCENTER);
    }
    private void renderWorlds(Graphics g) {
        drawBackgroundFrame(g); boolean light = isLightTheme(); boolean land = (height < 260);
        g.setColor(light ? 0x5C3A21 : 0xFFD700);
        g.drawString(lang == 1 ? "WORLD PACK" : "ПАКЕТ МИРОВ", cx, land ? 14 : 20, Graphics.TOP | Graphics.HCENTER);
        int cnt = getPackCount(); int listTop = land ? 32 : 44;
        if (cnt == 0) {
            g.setColor(light ? 0x5C3A21 : 0xABB2B9);
            g.drawString(lang == 1 ? "Empty" : "Архив пуст", cx, height / 2 - 12, Graphics.TOP | Graphics.HCENTER);
        } else {
            for (int i = 0; i < Math.min(cnt, 5); i++) {
                int y = listTop + i * 22; boolean sel = (i == worldListIdx);
                g.setColor(sel ? 0x2874A6 : (light ? 0xDFC9A6 : 0x22364A)); g.fillRect(16, y, width - 32, 20);
                g.setColor(sel ? 0xFFD700 : 0x5DADE2); g.drawRect(16, y, width - 32, 20);
                g.setColor(sel ? 0xFFFFFF : (light ? 0x2B1D0E : 0xEAECEE));
                String t = getPackItemTitle(i);
                if (t.length() > 26) t = t.substring(0, 25);
                g.drawString(t, cx, y + 3, Graphics.TOP | Graphics.HCENTER);
            }
            int actY = height - (land ? 62 : 78); int w3 = (width - 32) / 3;
            g.setColor(0x2E8B57); g.fillRect(16, actY, w3 - 2, 24);
            g.setColor(0x2874A6); g.fillRect(16 + w3, actY, w3 - 2, 24);
            g.setColor(0xC0392B); g.fillRect(16 + w3 * 2, actY, w3 - 2, 24);
            g.setColor(0xFFFFFF);
            g.drawString(lang == 1 ? "Play" : "Играть", 16 + w3 / 2, actY + 4, Graphics.TOP | Graphics.HCENTER);
            g.drawString(lang == 1 ? "Name" : "Имя", 16 + w3 + w3 / 2, actY + 4, Graphics.TOP | Graphics.HCENTER);
            g.drawString(lang == 1 ? "Del" : "Удал.", 16 + w3 * 2 + w3 / 2, actY + 4, Graphics.TOP | Graphics.HCENTER);
        }
        int backY = height - (land ? 32 : 46);
        g.setColor(0x8B2635); g.fillRect(24, backY, width - 48, 23);
        g.setColor(0xFFD700); g.drawRect(24, backY, width - 48, 23);
        g.setColor(0xFFFFFF); g.drawString(TXT[lang][9], cx, backY + 4, Graphics.TOP | Graphics.HCENTER);
    }
    private void renderNameBox(Graphics g) {
        drawBackgroundFrame(g); boolean light = isLightTheme();
        g.setColor(light ? 0x5C3A21 : 0xFFD700);
        g.drawString(lang == 1 ? "WORLD NAME" : "НАЗВАНИЕ МИРА", cx, 14, Graphics.TOP | Graphics.HCENTER);
        g.setColor(light ? 0xFFF8DC : 0x1A2938); g.fillRect(16, 32, width - 32, 24);
        g.setColor(0xFFD700); g.drawRect(16, 32, width - 32, 24);
        g.setColor(light ? 0x2B1D0E : 0xFFFFFF);
        g.drawString(nameBuf + "_", cx, 36, Graphics.TOP | Graphics.HCENTER);
        int kbTop = 62; int rowH = Math.max(18, (height - 94) / KB.length);
        for (int r = 0; r < KB.length; r++) {
            String rs = KB[r]; int cw = (width - 16) / rs.length();
            for (int c = 0; c < rs.length(); c++) {
                int kx = 8 + c * cw; int ky = kbTop + r * rowH;
                g.setColor(light ? 0xDFC9A6 : 0x22364A); g.fillRect(kx, ky, cw - 1, rowH - 2);
                g.setColor(0x5DADE2); g.drawRect(kx, ky, cw - 1, rowH - 2);
                g.setColor(light ? 0x2B1D0E : 0xEAECEE);
                g.drawString("" + rs.charAt(c), kx + cw / 2, ky + 2, Graphics.TOP | Graphics.HCENTER);
            }
        }
        int by = height - 26; int w3 = width / 3;
        g.setColor(0x2874A6); g.fillRect(8, by, w3 - 6, 20);
        g.setColor(0xC0392B); g.fillRect(w3 + 3, by, w3 - 6, 20);
        g.setColor(0x2E8B57); g.fillRect(w3 * 2, by, w3 - 8, 20);
        g.setColor(0xFFFFFF);
        g.drawString("Space", 8 + (w3 - 6) / 2, by + 3, Graphics.TOP | Graphics.HCENTER);
        g.drawString("Del", w3 + 3 + (w3 - 6) / 2, by + 3, Graphics.TOP | Graphics.HCENTER);
        g.drawString("OK", w3 * 2 + (w3 - 8) / 2, by + 3, Graphics.TOP | Graphics.HCENTER);
    }
    private void renderSupport(Graphics g) {
drawBackgroundFrame(g);
boolean light = isLightTheme();
boolean landscape = (height < 260);
g.setColor(light ? 0x7A5210 : 0xFFD700);
g.drawString(TXT[lang][30], cx, landscape ? 14 : 22, Graphics.TOP | Graphics.HCENTER);
g.drawLine(26, landscape ? 32 : 42, width - 26, landscape ? 32 : 42);
// Краткая подсказка по игре
g.setColor(light ? 0x2B1D0E : 0xFFFFFF);
g.drawString("ZumaClone v1.0.4", cx, landscape ? 40 : 54, Graphics.TOP | Graphics.HCENTER);
g.setColor(light ? 0x1E6B3B : 0x4CD964);
g.drawString(TXT[lang][32], cx, landscape ? 58 : 76, Graphics.TOP | Graphics.HCENTER);
// Плашка с почтой поддержки
int boxY = landscape ? 80 : 106;
int boxH = landscape ? 56 : 64;
g.setColor(light ? 0xDFD0B8 : 0x1E3B2B);
g.fillRect(16, boxY, width - 32, boxH);
g.setColor(light ? 0x996515 : 0xD4AF37);
g.drawRect(16, boxY, width - 32, boxH);
g.setColor(light ? 0x5C3A21 : 0xFFD700);
g.drawString(TXT[lang][31], cx, boxY + 5, Graphics.TOP | Graphics.HCENTER);
// Почта разбита на 2 строки, чтобы идеально читаться на экране 240x320
Font smallFont = Font.getFont(Font.FACE_SYSTEM, Font.STYLE_BOLD, Font.SIZE_SMALL);
Font prevFont = g.getFont();
g.setFont(smallFont);
g.setColor(light ? 0x000000 : 0xFFFFFF);
g.drawString("807stro47kasup272", cx, boxY + 24, Graphics.TOP | Graphics.HCENTER);
g.drawString("portminicraft1@mail.ru", cx, boxY + 40, Graphics.TOP | Graphics.HCENTER);
g.setFont(prevFont);
// Кнопка "Назад"
int btnY = height - (landscape ? 42 : 52);
g.setColor(0x2E8B57);
g.fillRect(36, btnY, width - 72, 22);
g.setColor(light ? 0x5C3A21 : 0xFFD700);
g.drawRect(36, btnY, width - 72, 22);
g.setColor(0xFFFFFF);
g.drawString(TXT[lang][9], cx, btnY + 3, Graphics.TOP | Graphics.HCENTER);
}
private void drawBall(Graphics g, int x, int y, int colorIdx, int bonus) {
int[] pal = BALL_PALETTE[colorIdx % BALL_PALETTE.length];
g.setColor(pal[1]);
g.fillArc(x - BALL_R, y - BALL_R, BALL_DIAM, BALL_DIAM, 0, 360);
g.setColor(pal[0]);
g.fillArc(x - BALL_R, y - BALL_R, BALL_DIAM - 1, BALL_DIAM - 1, 0, 360);
g.setColor(pal[2]);
g.fillArc(x - BALL_R + 1, y - BALL_R + 1, BALL_DIAM - 5, BALL_DIAM - 5, 0, 360);
if (bonus > 0) {
g.setColor(0xFFD700);
g.drawArc(x - BALL_R, y - BALL_R, BALL_DIAM - 1, BALL_DIAM - 1, 0, 360);
g.setColor(0xFFFFFF);
String mark = (bonus == 1) ? "B" : (bonus == 2 ? "<" : "S");
g.drawString(mark, x, y - 6, Graphics.TOP | Graphics.HCENTER);
} else {
g.setColor(pal[3]);
g.drawArc(x - 4, y - 4, 8, 8, 25, 130);
g.setColor(0xFFFFFF);
g.fillRect(x - 4, y - 4, 3, 2);
g.fillRect(x - 4, y - 2, 2, 1);
}
}
}