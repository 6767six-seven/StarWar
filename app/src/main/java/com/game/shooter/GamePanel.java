package com.game.shooter;  // ⚠️ 改成你的包名

import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.Rect;
import android.graphics.RectF;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Build;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.app.AlertDialog;
import android.widget.EditText;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

public class GamePanel extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    private SurfaceHolder holder;
    private Thread gameThread;
    private boolean isRunning = false;

    private enum AppState { MENU, PLAYING, PAUSED, DYING, GAME_OVER }
    private AppState appState = AppState.MENU;

    private enum GameMode { CLASSIC, TIMED, SCORE, FREE }
    private GameMode currentMode = GameMode.CLASSIC;
    private GameMode selectedMode = GameMode.CLASSIC;
    private boolean modeSelectionVisible = false;
    private int timeLimit = 60;
    private int targetScore = 1000;
    private boolean gameWin = false;
    private boolean isTimeout = false;
    private long startTime = 0;
    private long finalTime = 0;
    private Rect modeBgRect = new Rect();
    private Rect modeClassicRect = new Rect();
    private Rect modeTimedRect = new Rect();
    private Rect modeScoreRect = new Rect();
    private Rect modeFreeRect = new Rect();
    private Rect modeStartBtnRect = new Rect();
    private Rect modeCloseBtnRect = new Rect();

    private Rect playerRect;
    private Path playerPath = new Path();
    private float playerX, playerY;
    private int playerWidth = 80, playerHeight = 110;
    private float playerSpeed = 384f;
    private boolean playerVisible = true;
    private float playerCollisionRadius = 30f;
    private boolean bossReminderShown = false;

    private long lastUpdateTime = 0;
    private float deltaTime = 0.016f;
    private float gameSpeed = 1.0f;

    private float shootTimer = 0f;
    private float spawnTimer = 0f;
    private float meteorTimer = 0f;
    private float powerUpTimer = 0f;
    private float shieldTimer = 0f;
    private float doubleScoreTimer = 0f;
    private float speedUpTimer = 0f;

    private int fireRateLevel = 1;
    private boolean hasShield = false;
    private boolean doubleScoreActive = false;
    private boolean speedUpActive = false;
    private boolean isInvincible = false;
    private boolean isFullRow = false;
    private boolean isSuperFast = false;

    private boolean showMenu = false;
    private Rect menuIconRect = new Rect();
    private Rect menuPanelRect = new Rect();
    private Rect invincibleBtnRect = new Rect();
    private Rect fullRowBtnRect = new Rect();
    private Rect setScoreBtnRect = new Rect();
    private Rect superFastBtnRect = new Rect();
    private Rect speedBtnRect = new Rect();
    private Rect unlockAchieveBtnRect = new Rect();
    private Rect clearAllEnemiesBtnRect = new Rect();
    private Rect minimizeBtnRect = new Rect();
    private Rect customSpeedBtnRect = new Rect();

    private boolean isDraggingIcon = false;
    private float dragIconOffsetX, dragIconOffsetY;
    private boolean isDraggingPanel = false;
    private float dragPanelOffsetX, dragPanelOffsetY;
    private boolean isIconClicked = false;
    private float iconDownX, iconDownY;

    private Boss currentBoss = null;
    private boolean bossActive = false;
    private long lastBossTime = 0;
    private long pauseAccumulatedTime = 0;
    private long pauseStartTime = 0;
    private final int BOSS_INTERVAL_SECONDS = 120;

    // ========== Boss动画 ==========
    private float bossAppearTimer = 0f;
    private boolean bossAppearing = false;
    private float bossAppearScale = 0f;
    private boolean bossAppearFlash = false;

    private Explosion playerExplosion = null;

    private boolean joystickActive = false;
    private PointF joystickCenter = new PointF();
    private PointF joystickTouch = new PointF();
    private float joystickMaxRadius = 120;
    private float dx = 0, dy = 0;

    private ArrayList<Enemy> enemies;
    private ArrayList<Bullet> bullets;
    private ArrayList<Bullet> bossBullets;
    private ArrayList<Bullet> enemyBullets;
    private ArrayList<Explosion> explosions;
    private ArrayList<Star> stars;
    private ArrayList<Meteor> meteors;
    private ArrayList<PowerUp> powerUps;

    private int score = 0;
    private int highScore = 0;
    private float enemySpeedBase = 288f;
    private float spawnIntervalBase = 1.17f;
    private int difficultyLevel = 1;

    private int totalKillsAllTime = 0;
    private int totalBossKillsAllTime = 0;
    private int totalPickupsAllTime = 0;
    private long totalPlayTimeAllTime = 0;
    private int totalGamesAllTime = 0;
    private long sessionStartTime = 0;
    private SharedPreferences statsPrefs;
    private static final String STATS_PREF = "StatsPrefs";
    private static final String KEY_TOTAL_KILLS = "total_kills";
    private static final String KEY_TOTAL_BOSS_KILLS = "total_boss_kills";
    private static final String KEY_TOTAL_PICKUPS = "total_pickups";
    private static final String KEY_TOTAL_PLAY_TIME = "total_play_time";
    private static final String KEY_TOTAL_GAMES = "total_games";

    private int sessionKills = 0;
    private int sessionBossKills = 0;
    private int sessionPickups = 0;

    private Paint playerPaint, enemyPaint, bulletPaint, textPaint, redLinePaint, explosionPaint, whitePaint;
    private Paint joystickBgPaint, joystickStickPaint, trailPaint;
    private Paint cockpitPaint, cockpitHighlight, canopyPaint;
    private Paint wingLightGreen, wingLightRed, afterburnerPaint, intakePaint;
    private Paint enemyCockpitPaint, enemyMissilePaint, enemyAfterburnerPaint;
    private Paint playerFlamePaint, enemyCockpitHighlightPaint, enemyFlamePaint;
    private Paint meteorParticlePaint, meteorTrailPaint;
    private Paint powerUpPaint;
    private Paint menuBgPaint, menuBtnPaint, menuTextPaint;
    private Paint bossPaint, bossHealthPaint, bossHealthBgPaint, bossBulletPaint;
    private Paint bossDetailPaint1, bossDetailPaint2, bossGlowPaint;

    private Rect titleBounds = new Rect();
    private Rect startBtnBounds = new Rect();
    private Rect statsBtnBounds = new Rect();
    private Rect exitBtnBounds = new Rect();
    private Rect achievementBtnBounds = new Rect();

    private Rect aboutWindowBounds = new Rect();
    private Rect aboutTitleBarBounds = new Rect();
    private Rect aboutCloseBtnBounds = new Rect();
    private boolean aboutWindowVisible = false;
    private boolean isDraggingAbout = false;
    private float dragAboutOffsetX, dragAboutOffsetY;
    private String aboutLine1 = "星际大战 v4.0";
    private String aboutLine2 = "代码由 deepseek 编写";

    private Rect statsWindowBounds = new Rect();
    private boolean statsWindowVisible = false;
    private Rect statsCloseBtnBounds = new Rect();

    private Rect achievementWindowBounds = new Rect();
    private Rect achievementTitleBarBounds = new Rect();
    private Rect achievementCloseBtnBounds = new Rect();
    private boolean achievementWindowVisible = false;
    private boolean isDraggingAchievement = false;
    private float dragAchievementOffsetX, dragAchievementOffsetY;

    private Rect pauseBtnBounds = new Rect();
    private Rect resumeBtnBounds = new Rect();
    private Rect menuBtnBounds = new Rect();
    private Rect quitBtnBounds = new Rect();
    private Rect restartBtnBounds = new Rect();
    private Rect menuEndBtnBounds = new Rect();
    private Rect achievementPauseBtnBounds = new Rect();

    private boolean particleEffectsEnabled = true;
    private boolean cheatMenuEnabled = true;
    private boolean settingsWindowVisible = false;
    private Rect settingsBgRect = new Rect();
    private Rect settingsParticleRect = new Rect();
    private Rect settingsCheatRect = new Rect();
    private Rect settingsClearRect = new Rect();
    private Rect settingsAboutRect = new Rect();
    private Rect settingsHitboxRect = new Rect();
    private Rect settingsCloseRect = new Rect();
    private Rect settingsBtnRect = new Rect();

    private int screenWidth, screenHeight;
    private Random random = new Random();
    private android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());

    private final int RED_LINE_MARGIN = 60;
    private final float METEOR_INTERVAL = 3.0f;
    private final float POWERUP_INTERVAL = 5.0f;
    private Rect summonBossBtnRect = new Rect();
    private Rect getPowerUpBtnRect = new Rect();

    private SoundPool soundPool;
    private int soundShoot = -1, soundExplode = -1, soundPlayerExplode = -1;
    private int soundPickup = -1, soundGameOver = -1;
    private boolean soundLoaded = false;
    private MediaPlayer bgMusic;

    private SharedPreferences prefs;
    private static final String PREF_NAME = "ShooterGamePrefs";
    private static final String KEY_HIGH_SCORE = "high_score";

    private enum Achievement {
        KILL_100("击杀100敌机", 100, false),
        KILL_500("击杀500敌机", 500, false),
        KILL_1000("击杀1000敌机", 1000, false),
        KILL_2000("击杀2000敌机", 2000, false),
        KILL_3000("击杀3000敌机", 3000, false),
        BOSS_KILL_1("首次击杀Boss", 1, false),
        BOSS_KILL_5("击杀5个Boss", 5, false),
        BOSS_KILL_10("击杀10个Boss", 10, false),
        BOSS_KILL_20("击杀20个Boss", 20, false),
        SCORE_1000("达到1000分", 1000, false),
        SCORE_5000("达到5000分", 5000, false),
        SCORE_10000("达到10000分", 10000, false),
        SCORE_20000("达到20000分", 20000, false),
        SCORE_30000("达到30000分", 30000, false),
        COLLECT_50("收集50个道具", 50, false),
        COLLECT_100("收集100个道具", 100, false),
        COLLECT_200("收集200个道具", 200, false),
        COLLECT_500("收集500个道具", 500, false),
        COLLECT_1000("收集1000个道具", 1000, false),
        ALL_POWERUPS("收集所有类型道具", 5, false),
        TIMED_SURVIVE_60("计时模式存活60秒", 60, false),
        TIMED_SURVIVE_120("计时模式存活120秒", 120, false),
        SCORE_MODE_ACHIEVE("计分模式达成目标", 1, false),
        FREE_MODE_KILL_50("自由模式击杀50敌机", 50, false);
        String name; int target; boolean unlocked;
        Achievement(String name, int target, boolean unlocked) { this.name = name; this.target = target; this.unlocked = unlocked; }
    }
    private SharedPreferences achievePrefs;
    private static final String ACHIEVE_PREF = "AchievementPrefs";

    private ArrayList<AchievementToast> achievementToasts = new ArrayList<>();
    private ArrayList<AchievementToast> highScoreToasts = new ArrayList<>();
    private Paint toastBgPaint, toastTextPaint;

    private int bossRewardTimer = 0;
    private String bossRewardMessage = "";
    private int bossHpBase = 300;

    // ========== 窗口淡入淡出 ==========
    private float settingsAlpha = 0f, targetSettingsAlpha = 0f;
    private float modeAlpha = 0f, targetModeAlpha = 0f;
    private float statsAlpha = 0f, targetStatsAlpha = 0f;
    private float achieveAlpha = 0f, targetAchieveAlpha = 0f;
    private float aboutAlpha = 0f, targetAboutAlpha = 0f;
    private final float FADE_SPEED = 0.5f;

    // ========== 窗口内容可见性（文字控制） ==========
    private boolean settingsContentVisible = false;
    private boolean modeContentVisible = false;
    private boolean statsContentVisible = false;
    private boolean achieveContentVisible = false;
    private boolean aboutContentVisible = false;

    // ========== 暂停覆盖层淡入淡出 ==========
    private float pauseAlpha = 0f;
    private float targetPauseAlpha = 0f;
    private boolean isPausing = false;

    // ========== 按钮缩放 ==========
    private java.util.HashMap<String, Float> btnScaleMap = new java.util.HashMap<>();
    private final float BTN_PRESS_SCALE = 0.90f;

    // ========== 清除效果（瞬间清除，3秒内不生成敌人） ==========
    private boolean isClearing = false;
    private long clearStartTime = 0;
    private final int CLEAR_DURATION = 3000;

    // ========== 道具收集追踪 ==========
    private boolean[] powerupTypesCollected = new boolean[5];
    private int powerupTypesCount = 0;

    // ========== 碰撞箱显示 ==========
    private boolean showHitboxes = false;

    // ========== 对话框暂停 ==========
    private boolean isDialogPaused = false;

    // ========== 构造函数 ==========
    public GamePanel(Context context) {
        super(context);
        holder = getHolder();
        holder.addCallback(this);
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        highScore = prefs.getInt(KEY_HIGH_SCORE, 0);
        achievePrefs = context.getSharedPreferences(ACHIEVE_PREF, Context.MODE_PRIVATE);
        loadAchievementStatus();
        statsPrefs = context.getSharedPreferences(STATS_PREF, Context.MODE_PRIVATE);
        totalKillsAllTime = statsPrefs.getInt(KEY_TOTAL_KILLS, 0);
        totalBossKillsAllTime = statsPrefs.getInt(KEY_TOTAL_BOSS_KILLS, 0);
        totalPickupsAllTime = statsPrefs.getInt(KEY_TOTAL_PICKUPS, 0);
        totalPlayTimeAllTime = statsPrefs.getLong(KEY_TOTAL_PLAY_TIME, 0);
        totalGamesAllTime = statsPrefs.getInt(KEY_TOTAL_GAMES, 0);
        playerRect = new Rect(0, 0, playerWidth, playerHeight);
        enemies = new ArrayList<>();
        bullets = new ArrayList<>();
        bossBullets = new ArrayList<>();
        enemyBullets = new ArrayList<>();
        explosions = new ArrayList<>();
        stars = new ArrayList<>();
        meteors = new ArrayList<>();
        powerUps = new ArrayList<>();

        // 初始化画笔（完整）
        playerPaint = new Paint(); playerPaint.setColor(Color.argb(255,30,144,255)); playerPaint.setStyle(Paint.Style.FILL);
        enemyPaint = new Paint(); enemyPaint.setColor(Color.argb(255,200,0,0)); enemyPaint.setStyle(Paint.Style.FILL);
        bulletPaint = new Paint(); bulletPaint.setColor(Color.YELLOW); bulletPaint.setStyle(Paint.Style.FILL);
        trailPaint = new Paint(); trailPaint.setStyle(Paint.Style.FILL);
        textPaint = new Paint(); textPaint.setColor(Color.WHITE); textPaint.setTextSize(50); textPaint.setTextAlign(Paint.Align.CENTER);
        redLinePaint = new Paint(); redLinePaint.setColor(Color.RED); redLinePaint.setStrokeWidth(5);
        whitePaint = new Paint(); whitePaint.setColor(Color.WHITE); whitePaint.setStyle(Paint.Style.FILL);
        explosionPaint = new Paint(); explosionPaint.setStyle(Paint.Style.FILL);
        cockpitPaint = new Paint(); cockpitPaint.setColor(Color.argb(200,60,180,255)); cockpitPaint.setStyle(Paint.Style.FILL);
        cockpitHighlight = new Paint(); cockpitHighlight.setColor(Color.argb(180,200,240,255)); cockpitHighlight.setStyle(Paint.Style.FILL);
        canopyPaint = new Paint(); canopyPaint.setColor(Color.argb(180,150,200,255)); canopyPaint.setStyle(Paint.Style.STROKE); canopyPaint.setStrokeWidth(2);
        wingLightGreen = new Paint(); wingLightGreen.setColor(Color.GREEN); wingLightGreen.setStyle(Paint.Style.FILL);
        wingLightRed = new Paint(); wingLightRed.setColor(Color.RED); wingLightRed.setStyle(Paint.Style.FILL);
        afterburnerPaint = new Paint(); afterburnerPaint.setColor(Color.argb(200,255,200,50)); afterburnerPaint.setStyle(Paint.Style.FILL);
        intakePaint = new Paint(); intakePaint.setColor(Color.argb(180,50,50,80)); intakePaint.setStyle(Paint.Style.FILL);
        enemyCockpitPaint = new Paint(); enemyCockpitPaint.setColor(Color.argb(200,200,60,60)); enemyCockpitPaint.setStyle(Paint.Style.FILL);
        enemyMissilePaint = new Paint(); enemyMissilePaint.setColor(Color.argb(200,100,100,100)); enemyMissilePaint.setStyle(Paint.Style.FILL);
        enemyAfterburnerPaint = new Paint(); enemyAfterburnerPaint.setColor(Color.argb(150,255,150,50)); enemyAfterburnerPaint.setStyle(Paint.Style.FILL);
        playerFlamePaint = new Paint(); playerFlamePaint.setStyle(Paint.Style.FILL);
        enemyCockpitHighlightPaint = new Paint(); enemyCockpitHighlightPaint.setColor(Color.argb(180,255,150,150)); enemyCockpitHighlightPaint.setStyle(Paint.Style.FILL);
        enemyFlamePaint = new Paint(); enemyFlamePaint.setColor(Color.argb(150,255,100,0)); enemyFlamePaint.setStyle(Paint.Style.FILL);
        meteorParticlePaint = new Paint(); meteorParticlePaint.setStyle(Paint.Style.FILL);
        meteorTrailPaint = new Paint(); meteorTrailPaint.setColor(Color.argb(180,200,220,255)); meteorTrailPaint.setStyle(Paint.Style.STROKE);
        meteorTrailPaint.setStrokeCap(Paint.Cap.ROUND); meteorTrailPaint.setStrokeJoin(Paint.Join.ROUND);
        joystickBgPaint = new Paint(); joystickBgPaint.setColor(Color.argb(100,255,255,255)); joystickBgPaint.setStyle(Paint.Style.FILL); joystickBgPaint.setAntiAlias(true);
        joystickStickPaint = new Paint(); joystickStickPaint.setColor(Color.argb(200,100,200,255)); joystickStickPaint.setStyle(Paint.Style.FILL); joystickStickPaint.setAntiAlias(true);
        powerUpPaint = new Paint(); powerUpPaint.setStyle(Paint.Style.FILL);
        menuBgPaint = new Paint(); menuBgPaint.setColor(Color.argb(220,40,40,60)); menuBgPaint.setStyle(Paint.Style.FILL);
        menuBtnPaint = new Paint(); menuBtnPaint.setColor(Color.argb(200,100,200,255)); menuBtnPaint.setStyle(Paint.Style.FILL);
        menuTextPaint = new Paint(); menuTextPaint.setColor(Color.WHITE); menuTextPaint.setTextSize(26); menuTextPaint.setTextAlign(Paint.Align.CENTER);
        bossPaint = new Paint(); bossPaint.setColor(Color.argb(255,200,50,200)); bossPaint.setStyle(Paint.Style.FILL);
        bossDetailPaint1 = new Paint(); bossDetailPaint1.setColor(Color.argb(255,255,100,0)); bossDetailPaint1.setStyle(Paint.Style.FILL);
        bossDetailPaint2 = new Paint(); bossDetailPaint2.setColor(Color.argb(255,0,200,255)); bossDetailPaint2.setStyle(Paint.Style.FILL);
        bossGlowPaint = new Paint(); bossGlowPaint.setColor(Color.argb(80,255,200,100)); bossGlowPaint.setStyle(Paint.Style.FILL);
        bossHealthPaint = new Paint(); bossHealthPaint.setColor(Color.GREEN); bossHealthPaint.setStyle(Paint.Style.FILL);
        bossHealthBgPaint = new Paint(); bossHealthBgPaint.setColor(Color.argb(200,80,80,80)); bossHealthBgPaint.setStyle(Paint.Style.FILL);
        bossBulletPaint = new Paint(); bossBulletPaint.setColor(Color.MAGENTA); bossBulletPaint.setStyle(Paint.Style.FILL);
        toastBgPaint = new Paint(); toastBgPaint.setColor(Color.argb(220,30,30,40)); toastBgPaint.setStyle(Paint.Style.FILL); toastBgPaint.setAntiAlias(true);
        toastTextPaint = new Paint(); toastTextPaint.setColor(Color.WHITE); toastTextPaint.setTextSize(24); toastTextPaint.setTextAlign(Paint.Align.LEFT); toastTextPaint.setAntiAlias(true);
        initSound();
    }

    private void loadAchievementStatus() { for (Achievement a : Achievement.values()) a.unlocked = achievePrefs.getBoolean(a.name(), false); }
    private void saveStats() {
        if (sessionStartTime != 0) { totalPlayTimeAllTime += (System.currentTimeMillis() - sessionStartTime) / 1000; sessionStartTime = 0; }
        totalKillsAllTime += sessionKills; totalBossKillsAllTime += sessionBossKills; totalPickupsAllTime += sessionPickups;
        SharedPreferences.Editor editor = statsPrefs.edit();
        editor.putInt(KEY_TOTAL_KILLS, totalKillsAllTime); editor.putInt(KEY_TOTAL_BOSS_KILLS, totalBossKillsAllTime);
        editor.putInt(KEY_TOTAL_PICKUPS, totalPickupsAllTime); editor.putLong(KEY_TOTAL_PLAY_TIME, totalPlayTimeAllTime); editor.commit();
    }
    private void unlockAllAchievements() {
        try {
            final int totalLife = 120; final ArrayList<String> toUnlock = new ArrayList<>();
            SharedPreferences.Editor editor = achievePrefs.edit();
            for (Achievement a : Achievement.values()) { if (!a.unlocked) { a.unlocked = true; toUnlock.add(a.name); } editor.putBoolean(a.name(), a.unlocked); }
            editor.commit();
            mainHandler.post(new Runnable() { @Override public void run() { for (String name : toUnlock) achievementToasts.add(new AchievementToast("🏆 成就解锁：" + name, totalLife)); Toast.makeText(getContext(), "所有成就已解锁！", Toast.LENGTH_SHORT).show(); } });
        } catch (Exception e) { e.printStackTrace(); }
    }
    private void checkAchievement(Achievement achievement, int currentValue) {
        if (!achievement.unlocked && currentValue >= achievement.target) { achievement.unlocked = true; achievePrefs.edit().putBoolean(achievement.name(), true).commit(); achievementToasts.add(new AchievementToast("🏆 成就解锁：" + achievement.name, 120)); }
    }
    private void showGameSpeedDialog() {
        pauseGameForDialog();
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("设置游戏速度");
        final EditText input = new EditText(getContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setText(String.valueOf(gameSpeed));
        builder.setMessage("当前速度: " + gameSpeed + "\n范围: 0.001 ~ 50");
        builder.setView(input);
        builder.setPositiveButton("确定", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                try {
                    float val = Float.parseFloat(input.getText().toString());
                    if (val < 0.001f) val = 0.001f;
                    if (val > 50f) val = 50f;
                    gameSpeed = val;
                    Toast.makeText(getContext(), "游戏速度已设置为 " + gameSpeed, Toast.LENGTH_SHORT).show();
                } catch (NumberFormatException e) {
                    Toast.makeText(getContext(), "请输入有效数字", Toast.LENGTH_SHORT).show();
                }
                resumeGameAfterDialog();
            }
        });
        builder.setNegativeButton("取消", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                resumeGameAfterDialog();
            }
        });
        builder.setOnCancelListener(new DialogInterface.OnCancelListener() {
            @Override
            public void onCancel(DialogInterface dialog) {
                resumeGameAfterDialog();
            }
        });
        builder.show();
    }
    private void initSound() {
        try {
            if (soundPool != null) { soundPool.release(); soundPool = null; }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) soundPool = new SoundPool.Builder().setMaxStreams(10).build();
            else soundPool = new SoundPool(10, android.media.AudioManager.STREAM_MUSIC, 0);
            int resIdShoot = getResources().getIdentifier("shoot", "raw", getContext().getPackageName());
            int resIdExplode = getResources().getIdentifier("explode", "raw", getContext().getPackageName());
            int resIdPlayerExplode = getResources().getIdentifier("player_explode", "raw", getContext().getPackageName());
            int resIdPickup = getResources().getIdentifier("pickup", "raw", getContext().getPackageName());
            int resIdGameOver = getResources().getIdentifier("gameover", "raw", getContext().getPackageName());
            if (resIdShoot != 0) soundShoot = soundPool.load(getContext(), resIdShoot, 1);
            if (resIdExplode != 0) soundExplode = soundPool.load(getContext(), resIdExplode, 1);
            if (resIdPlayerExplode != 0) soundPlayerExplode = soundPool.load(getContext(), resIdPlayerExplode, 1); else soundPlayerExplode = soundExplode;
            if (resIdPickup != 0) soundPickup = soundPool.load(getContext(), resIdPickup, 1);
            if (resIdGameOver != 0) soundGameOver = soundPool.load(getContext(), resIdGameOver, 1);
            soundLoaded = (soundShoot != -1 || soundExplode != -1 || soundPlayerExplode != -1 || soundPickup != -1 || soundGameOver != -1);
        } catch (Exception e) { soundLoaded = false; soundPool = null; }
    }
    private void playSound(int soundId) { if (soundPool == null) initSound(); if (soundPool != null && soundLoaded && soundId != -1) soundPool.play(soundId,1,1,0,0,1); }

    private void initUIRects() {
        int titleWidth = 400, titleHeight = 120; int titleX = (screenWidth - titleWidth) / 2, titleY = screenHeight / 4;
        titleBounds.set(titleX, titleY, titleX + titleWidth, titleY + titleHeight);
        int btnW = 250, btnH = 80; int startX = (screenWidth - btnW) / 2, startY = screenHeight / 2 + 50;
        startBtnBounds.set(startX, startY, startX + btnW, startY + btnH);
        int statsX = (screenWidth - btnW) / 2, statsY = startY + btnH + 40;
        statsBtnBounds.set(statsX, statsY, statsX + btnW, statsY + btnH);
        int achieveX = (screenWidth - btnW) / 2, achieveY = statsY + btnH + 40;
        achievementBtnBounds.set(achieveX, achieveY, achieveX + btnW, achieveY + btnH);
        int exitX = (screenWidth - btnW) / 2, exitY = achieveY + btnH + 40;
        exitBtnBounds.set(exitX, exitY, exitX + btnW, exitY + btnH);
        int winW = 360, winH = 200; int winX = (screenWidth - winW) / 2, winY = (screenHeight - winH) / 2;
        aboutWindowBounds.set(winX, winY, winX + winW, winY + winH);
        int pauseSize = 60; pauseBtnBounds.set(20,20,20+pauseSize,20+pauseSize);
        int pBtnW = 200, pBtnH = 70; int pStartX = (screenWidth - pBtnW) / 2, pStartY = screenHeight / 2 + 30;
        resumeBtnBounds.set(pStartX, pStartY, pStartX + pBtnW, pStartY + pBtnH);
        achievementPauseBtnBounds.set(pStartX, pStartY + pBtnH + 20, pStartX + pBtnW, pStartY + pBtnH * 2 + 20);
        menuBtnBounds.set(pStartX, pStartY + pBtnH * 2 + 40, pStartX + pBtnW, pStartY + pBtnH * 3 + 40);
        quitBtnBounds.set(pStartX, pStartY + pBtnH * 3 + 60, pStartX + pBtnW, pStartY + pBtnH * 4 + 60);
        int eBtnW = 200, eBtnH = 70; int eStartX = (screenWidth - eBtnW) / 2, eStartY = screenHeight / 2 + 50;
        restartBtnBounds.set(eStartX, eStartY, eStartX + eBtnW, eStartY + eBtnH);
        menuEndBtnBounds.set(eStartX, eStartY + eBtnH + 20, eStartX + eBtnW, eStartY + eBtnH * 2 + 20);
        int iconSize = 60, margin = 30; menuIconRect.set(screenWidth - iconSize - margin, screenHeight - iconSize - margin, screenWidth - margin, screenHeight - margin);
        int panelW = 200, panelH = 550;
        int panelX = menuIconRect.left - panelW + iconSize; int panelY = menuIconRect.top - panelH + iconSize;
        menuPanelRect.set(panelX, panelY, panelX + panelW, panelY + panelH);
        int btnX = menuPanelRect.left + 20; int btnY = menuPanelRect.top + 30; int btnW2 = menuPanelRect.width() - 40; int btnH2 = 40; int gap = 8;
        invincibleBtnRect.set(btnX, btnY, btnX + btnW2, btnY + btnH2);
        int btnY2 = btnY + btnH2 + gap; fullRowBtnRect.set(btnX, btnY2, btnX + btnW2, btnY2 + btnH2);
        int btnY3 = btnY2 + btnH2 + gap; setScoreBtnRect.set(btnX, btnY3, btnX + btnW2, btnY3 + btnH2);
        int btnY4 = btnY3 + btnH2 + gap; superFastBtnRect.set(btnX, btnY4, btnX + btnW2, btnY4 + btnH2);
        int btnY5 = btnY4 + btnH2 + gap; speedBtnRect.set(btnX, btnY5, btnX + btnW2, btnY5 + btnH2);
        int btnY6 = btnY5 + btnH2 + gap; unlockAchieveBtnRect.set(btnX, btnY6, btnX + btnW2, btnY6 + btnH2);
        int btnY7 = btnY6 + btnH2 + gap; clearAllEnemiesBtnRect.set(btnX, btnY7, btnX + btnW2, btnY7 + btnH2);
        int btnY8 = btnY7 + btnH2 + gap; summonBossBtnRect.set(btnX, btnY8, btnX + btnW2, btnY8 + btnH2);
        int btnY9 = btnY8 + btnH2 + gap; getPowerUpBtnRect.set(btnX, btnY9, btnX + btnW2, btnY9 + btnH2);
        int btnY10 = btnY9 + btnH2 + gap; customSpeedBtnRect.set(btnX, btnY10, btnX + btnW2, btnY10 + btnH2);
        int minSize = 40; int minX = menuPanelRect.right - minSize - 10; int minY = menuPanelRect.bottom - minSize - 10;
        minimizeBtnRect.set(minX, minY, minX + minSize, minY + minSize);
        int btnSize = 80; int btnMargin = 20; settingsBtnRect.set(btnMargin, btnMargin, btnMargin + btnSize, btnMargin + btnSize);
        settingsHitboxRect = new Rect();
    }

    @Override public void surfaceCreated(SurfaceHolder holder) {
        screenWidth = getWidth(); screenHeight = getHeight();
        joystickMaxRadius = Math.min(screenWidth, screenHeight) * 0.12f; if (joystickMaxRadius < 60) joystickMaxRadius = 60;
        initSound();
        try { int resIdBgMusic = getResources().getIdentifier("bg_music", "raw", getContext().getPackageName()); if (resIdBgMusic != 0) { bgMusic = MediaPlayer.create(getContext(), resIdBgMusic); if (bgMusic != null) { bgMusic.setLooping(true); bgMusic.setVolume(0.5f,0.5f); bgMusic.start(); } } } catch (Exception e) { bgMusic = null; }
        stars.clear(); for (int i = 0; i < 80; i++) { float size = 1 + random.nextFloat() * 3.5f; float speed = 0.5f + random.nextFloat() * 2.5f; stars.add(new Star(random.nextInt(screenWidth), random.nextInt(screenHeight), size, speed, 150 + random.nextInt(105))); }
        meteors.clear(); powerUps.clear(); initUIRects(); resetGameState(); isRunning = true; gameThread = new Thread(this); gameThread.start();
    }

    private void resetGameState() {
        appState = AppState.MENU; playerVisible = true; playerX = screenWidth / 2f; playerY = screenHeight - 150; updatePlayerRect();
        enemies.clear(); bullets.clear(); bossBullets.clear(); enemyBullets.clear(); explosions.clear(); powerUps.clear();
        currentBoss = null; bossActive = false; lastBossTime = System.currentTimeMillis(); pauseAccumulatedTime = 0; pauseStartTime = 0;
        bossAppearing = false; bossAppearTimer = 0f; bossAppearScale = 0f; bossAppearFlash = false;
        score = 0; shootTimer = 0f; spawnTimer = 0f; meteorTimer = 0f; powerUpTimer = 0f; shieldTimer = 0f; doubleScoreTimer = 0f; speedUpTimer = 0f;
        joystickActive = false; dx = 0; dy = 0; playerExplosion = null;
        aboutWindowVisible = false; achievementWindowVisible = false; statsWindowVisible = false; modeSelectionVisible = false; settingsWindowVisible = false;
        currentMode = GameMode.CLASSIC; selectedMode = GameMode.CLASSIC; gameWin = false; isTimeout = false; startTime = 0; finalTime = 0;
        fireRateLevel = 1; hasShield = false; doubleScoreActive = false; speedUpActive = false; difficultyLevel = 1; enemySpeedBase = 288f; spawnIntervalBase = 1.17f;
        showMenu = false; isInvincible = false; isFullRow = false; isSuperFast = false; isDraggingIcon = false; isDraggingPanel = false; isIconClicked = false;
        sessionKills = 0; sessionBossKills = 0; sessionPickups = 0; achievementToasts.clear(); highScoreToasts.clear();
        bossRewardTimer = 0; bossRewardMessage = ""; bossHpBase = 300; gameSpeed = 1.0f; bossReminderShown = false; lastUpdateTime = System.currentTimeMillis();
        settingsAlpha = targetSettingsAlpha = 0f;
        modeAlpha = targetModeAlpha = 0f;
        statsAlpha = targetStatsAlpha = 0f;
        achieveAlpha = targetAchieveAlpha = 0f;
        aboutAlpha = targetAboutAlpha = 0f;
        pauseAlpha = targetPauseAlpha = 0f;
        isPausing = false;
        settingsContentVisible = false;
        modeContentVisible = false;
        statsContentVisible = false;
        achieveContentVisible = false;
        aboutContentVisible = false;
        btnScaleMap.clear();
        isClearing = false;
        powerupTypesCollected = new boolean[5];
        powerupTypesCount = 0;
        showHitboxes = false;
        isDialogPaused = false;
    }

    @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {}
    @Override public void surfaceDestroyed(SurfaceHolder holder) { isRunning = false; try { if (gameThread != null) gameThread.join(); } catch (InterruptedException e) {} if (soundPool != null) { soundPool.release(); soundPool = null; } if (bgMusic != null) { bgMusic.release(); bgMusic = null; } saveStats(); }
    @Override public void run() { while (isRunning) { Canvas canvas = holder.lockCanvas(); if (canvas != null) { update(); drawGame(canvas); holder.unlockCanvasAndPost(canvas); } try { Thread.sleep(16); } catch (InterruptedException e) {} } }

    private void updateToastAnimations() {
        for (int i = achievementToasts.size() - 1; i >= 0; i--) {
            AchievementToast toast = achievementToasts.get(i); toast.life--;
            int total = toast.totalLife; int elapsed = total - toast.life; float progress = (float) elapsed / total;
            float enterRatio = 0.25f, stayRatio = 0.50f, exitRatio = 0.25f;
            if (progress <= enterRatio) { float t = progress / enterRatio; float c = 1f - (float)Math.pow(1 - t, 3) * (float)Math.cos(t * Math.PI * 2); toast.offsetX = -(1f - c) * screenWidth; }
            else if (progress <= enterRatio + stayRatio) { toast.offsetX = 0f; }
            else { float t = (progress - enterRatio - stayRatio) / exitRatio; float c = 1f - (float)Math.pow(1 - t, 3) * (float)Math.cos(t * Math.PI * 2); toast.offsetX = -c * screenWidth; }
            if (toast.life <= 0) achievementToasts.remove(i);
        }
        for (int i = highScoreToasts.size() - 1; i >= 0; i--) {
            AchievementToast toast = highScoreToasts.get(i); toast.life--;
            int total = toast.totalLife; int elapsed = total - toast.life; float progress = (float) elapsed / total;
            float enterRatio = 0.25f, stayRatio = 0.50f, exitRatio = 0.25f;
            if (progress <= enterRatio) { float t = progress / enterRatio; float c = 1f - (float)Math.pow(1 - t, 3) * (float)Math.cos(t * Math.PI * 2); toast.offsetX = -(1f - c) * screenWidth; }
            else if (progress <= enterRatio + stayRatio) { toast.offsetX = 0f; }
            else { float t = (progress - enterRatio - stayRatio) / exitRatio; float c = 1f - (float)Math.pow(1 - t, 3) * (float)Math.cos(t * Math.PI * 2); toast.offsetX = -c * screenWidth; }
            if (toast.life <= 0) highScoreToasts.remove(i);
        }
    }

    private void updateWindowAlpha() {
        // 窗口透明度
        settingsAlpha += (targetSettingsAlpha - settingsAlpha) * FADE_SPEED;
        if (Math.abs(settingsAlpha - targetSettingsAlpha) < 0.005f) settingsAlpha = targetSettingsAlpha;
        modeAlpha += (targetModeAlpha - modeAlpha) * FADE_SPEED;
        if (Math.abs(modeAlpha - targetModeAlpha) < 0.005f) modeAlpha = targetModeAlpha;
        statsAlpha += (targetStatsAlpha - statsAlpha) * FADE_SPEED;
        if (Math.abs(statsAlpha - targetStatsAlpha) < 0.005f) statsAlpha = targetStatsAlpha;
        achieveAlpha += (targetAchieveAlpha - achieveAlpha) * FADE_SPEED;
        if (Math.abs(achieveAlpha - targetAchieveAlpha) < 0.005f) achieveAlpha = targetAchieveAlpha;
        aboutAlpha += (targetAboutAlpha - aboutAlpha) * FADE_SPEED;
        if (Math.abs(aboutAlpha - targetAboutAlpha) < 0.005f) aboutAlpha = targetAboutAlpha;
        pauseAlpha += (targetPauseAlpha - pauseAlpha) * FADE_SPEED;
        if (Math.abs(pauseAlpha - targetPauseAlpha) < 0.005f) pauseAlpha = targetPauseAlpha;

        // ---- 控制内容可见性 ----
        // 直接根据 target 值控制
        settingsContentVisible = (targetSettingsAlpha == 1f);
        modeContentVisible = (targetModeAlpha == 1f);
        statsContentVisible = (targetStatsAlpha == 1f);
        achieveContentVisible = (targetAchieveAlpha == 1f);
        aboutContentVisible = (targetAboutAlpha == 1f);
        isPausing = (targetPauseAlpha == 1f);
    }

    // ========== 对话框暂停/恢复 ==========
    private void pauseGameForDialog() {
        if (appState == AppState.PLAYING) {
            appState = AppState.PAUSED;
            targetPauseAlpha = 1f;
            isPausing = true;
            isDialogPaused = true;
            pauseStartTime = System.currentTimeMillis();
        }
    }

    private void resumeGameAfterDialog() {
        if (isDialogPaused) {
            isDialogPaused = false;
            targetPauseAlpha = 0f;
            mainHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (appState == AppState.PAUSED && !isDialogPaused) {
                        appState = AppState.PLAYING;
                        isPausing = false;
                        pauseStartTime = 0;
                    }
                }
            }, 200);
        }
    }

    private void startClearEffect() {
        if (isClearing) return;
        // 瞬间清除所有敌人和子弹
        enemies.clear();
        enemyBullets.clear();
        // 标记清除状态，3秒内不生成敌人
        isClearing = true;
        clearStartTime = System.currentTimeMillis();
    }

    private void updateClearEffect() {
        if (!isClearing) return;
        long now = System.currentTimeMillis();
        if (now - clearStartTime >= CLEAR_DURATION) {
            isClearing = false;
        }
    }

    private void update() {
        long currentTime = System.currentTimeMillis();
        if (lastUpdateTime == 0) lastUpdateTime = currentTime;
        deltaTime = (currentTime - lastUpdateTime) / 1000.0f; if (deltaTime > 0.05f) deltaTime = 0.05f;
        lastUpdateTime = currentTime;
        float speedDelta = deltaTime * gameSpeed;

        updateWindowAlpha();
        updateClearEffect();

        if (appState == AppState.PAUSED) {
            if (pauseStartTime == 0) {
                pauseStartTime = System.currentTimeMillis();
                if (!isDialogPaused) {
                    targetPauseAlpha = 1f;
                    isPausing = true;
                }
            }
            updateToastAnimations(); if (bossRewardTimer > 0) bossRewardTimer--;
            if (bgMusic != null && bgMusic.isPlaying()) bgMusic.pause();
            return;
        } else { if (pauseStartTime != 0) { pauseAccumulatedTime += System.currentTimeMillis() - pauseStartTime; pauseStartTime = 0; } }

        for (Star star : stars) {
            star.alpha += (random.nextFloat() - 0.5f) * 6 * speedDelta * 30;
            if (star.alpha < 80) star.alpha = 80; if (star.alpha > 255) star.alpha = 255;
            star.y += star.speed * speedDelta * 60;
            if (star.y > screenHeight) { star.y = 0; star.x = random.nextInt(screenWidth); star.size = 1 + random.nextFloat() * 3.5f; star.speed = 0.5f + random.nextFloat() * 2.5f; }
        }

        meteorTimer += speedDelta;
        if (meteorTimer >= METEOR_INTERVAL) {
            meteorTimer = 0;
            if (random.nextFloat() < 0.3f) {
                boolean fromLeft = random.nextBoolean();
                float startX = fromLeft ? -50 : screenWidth + 50;
                float startY = random.nextFloat() * screenHeight * 0.5f;
                float endX = fromLeft ? screenWidth + 50 : -50;
                float endY = screenHeight * 0.5f + random.nextFloat() * screenHeight * 0.5f;
                float ctrlX = (startX + endX) / 2f;
                float ctrlY = Math.min(startY, endY) - 100 - random.nextFloat() * 200;
                int totalLife = 80 + random.nextInt(40);
                meteors.add(new Meteor(startX, startY, ctrlX, ctrlY, endX, endY, totalLife));
            }
        }
        for (int i = meteors.size() - 1; i >= 0; i--) { meteors.get(i).update(); if (meteors.get(i).isDead()) meteors.remove(i); }

        if (!bossActive && appState == AppState.PLAYING && currentMode != GameMode.TIMED && currentMode != GameMode.SCORE) {
            long now = System.currentTimeMillis();
            long effectiveElapsed = (now - lastBossTime - pauseAccumulatedTime);
            long remaining = BOSS_INTERVAL_SECONDS * 1000L - effectiveElapsed;
            if (remaining <= 10000 && remaining > 0 && !bossReminderShown) { bossReminderShown = true; achievementToasts.add(new AchievementToast("⚠️ Boss即将出现！", 120)); }
            if (effectiveElapsed >= BOSS_INTERVAL_SECONDS * 1000L) { spawnBoss(); lastBossTime = now; pauseAccumulatedTime = 0; bossReminderShown = false; }
        }

        if (appState == AppState.PLAYING) {
            updatePlaying(speedDelta);
            // Boss更新（包含出现动画）
            if (bossActive || bossAppearing) {
                updateBoss(speedDelta);
            }
            if (currentMode == GameMode.TIMED && startTime != 0) {
                long elapsed = (System.currentTimeMillis() - startTime) / 1000;
                if (elapsed >= timeLimit) {
                    isTimeout = true; appState = AppState.GAME_OVER;
                    if (score > highScore) { highScore = score; prefs.edit().putInt(KEY_HIGH_SCORE, highScore).commit(); }
                    checkAchievement(Achievement.TIMED_SURVIVE_60, (int)elapsed); checkAchievement(Achievement.TIMED_SURVIVE_120, (int)elapsed);
                    final int finalScore = score; mainHandler.post(new Runnable() { @Override public void run() { Toast.makeText(getContext(), "时间到！得分：" + finalScore, Toast.LENGTH_SHORT).show(); } });
                }
            }
            if (currentMode == GameMode.SCORE && startTime != 0) {
                if (score >= targetScore) {
                    gameWin = true; appState = AppState.GAME_OVER; finalTime = (System.currentTimeMillis() - startTime) / 1000;
                    checkAchievement(Achievement.SCORE_MODE_ACHIEVE, 1);
                    final long used = finalTime; mainHandler.post(new Runnable() { @Override public void run() { Toast.makeText(getContext(), "目标达成！用时：" + used + "秒", Toast.LENGTH_SHORT).show(); } });
                }
            }
        } else if (appState == AppState.DYING) { updateDying(speedDelta); } else if (appState == AppState.GAME_OVER) { updateGameOver(speedDelta); }

        updateToastAnimations();
        if (bossRewardTimer > 0) bossRewardTimer--;
        if (bgMusic != null) { if (appState == AppState.PAUSED && bgMusic.isPlaying()) bgMusic.pause(); else if (appState == AppState.PLAYING && !bgMusic.isPlaying()) bgMusic.start(); }
    }

    private void spawnBoss() {
    if (bossActive) return;
    int type = random.nextInt(5);
    // Boss 目标位置（屏幕中央偏上）
    float targetX = screenWidth / 2f;
    float targetY = 150 + random.nextInt(100); // 在屏幕上方1/4区域随机
    
    // 创建 Boss 时位置在屏幕外上方
    float startX = targetX;
    float startY = -150;
    
    currentBoss = new Boss(startX, startY, type, screenWidth, screenHeight);
    // 存储目标位置供动画使用
    currentBoss.targetX = targetX;
    currentBoss.targetY = targetY;
    
    int hp = Math.min(bossHpBase, 500);
    currentBoss.hp = hp;
    currentBoss.maxHp = hp;
    bossHpBase += 50;
    bossActive = true;
    // 启动出现动画
    bossAppearing = true;
    bossAppearTimer = 0f;
    bossAppearScale = 0.1f;
    bossAppearFlash = true;
}

    private void updateBoss(float delta) {
    // 更新Boss出现动画
    if (bossAppearing) {
        bossAppearTimer += delta;
        bossAppearScale = Math.min(1.0f, bossAppearTimer / 1.0f);
        // 使用缓动函数 easeOutBack
        float overshoot = 1.7f;
        float c1 = overshoot;
        float c3 = c1 + 1;
        float progress = 1 - (float)Math.pow(1 - bossAppearScale, 3);
        float eased = 1 + c3 * (float)Math.pow(progress - 1, 3) + c1 * (float)Math.pow(progress - 1, 2);
        bossAppearScale = Math.min(eased, 1.0f);
        // 闪烁效果
        bossAppearFlash = (bossAppearTimer % 0.15f) < 0.075f;
        
        // ---- 位置插值：从屏幕外移动到目标位置 ----
        if (currentBoss != null) {
            float progressY = Math.min(1.0f, bossAppearTimer / 0.8f);
            // 缓动函数 easeOutQuad
            float easedY = 1 - (1 - progressY) * (1 - progressY);
            float startY = -150;
            float endY = currentBoss.targetY;
            currentBoss.y = startY + (endY - startY) * easedY;
            // X轴位置也平滑移动
            currentBoss.x = currentBoss.targetX;
        }
        
        if (bossAppearTimer >= 1.0f) {
            bossAppearing = false;
            bossAppearScale = 1.0f;
            bossAppearFlash = false;
            if (currentBoss != null) {
                currentBoss.y = currentBoss.targetY;
            }
        }
        // 出现动画期间不进行攻击
        return;
    }
    
    if (currentBoss == null) {
        if (bossActive) {
            bossActive = false;
            lastBossTime = System.currentTimeMillis();
            pauseAccumulatedTime = 0;
            bossBullets.clear();
        }
        return;
    }
    currentBoss.update(delta);
    if (!currentBoss.isAlive) {
        // Boss奖励：激活所有道具效果
        fireRateLevel = 3;
        hasShield = true;
        shieldTimer = 30f;
        doubleScoreActive = true;
        doubleScoreTimer = 30f;
        speedUpActive = true;
        speedUpTimer = 15f;
        playerSpeed = 600f;
        
        // Boss击败爆炸效果（增强版）
        for (int i = 0; i < 8; i++) {
            float angle = (float)(i * Math.PI / 4);
            float offsetX = (float)Math.cos(angle) * 30;
            float offsetY = (float)Math.sin(angle) * 30;
            explosions.add(new Explosion(
                currentBoss.x + offsetX + random.nextFloat() * 20 - 10,
                currentBoss.y + offsetY + random.nextFloat() * 20 - 10,
                80 + random.nextFloat() * 60,
                Color.argb(255, 255, 200 + random.nextInt(55), 50 + random.nextInt(100))
            ));
        }
        // 中心大爆炸
        explosions.add(new Explosion(currentBoss.x, currentBoss.y, 200, Color.argb(255, 255, 200, 50)));
        
        enemies.clear();
        enemyBullets.clear();
        // 已删除：bossRewardMessage = "Boss奖励！所有道具已激活！";
        // 已删除：bossRewardTimer = 180;
        achievementToasts.add(new AchievementToast("🎉 Boss奖励已激活！", 120));
        score += 200;
        sessionBossKills++;
        checkAchievement(Achievement.BOSS_KILL_1, sessionBossKills);
        checkAchievement(Achievement.BOSS_KILL_5, sessionBossKills);
        checkAchievement(Achievement.BOSS_KILL_10, sessionBossKills);
        checkAchievement(Achievement.BOSS_KILL_20, sessionBossKills);
        bossActive = false;
        currentBoss = null;
        lastBossTime = System.currentTimeMillis();
        pauseAccumulatedTime = 0;
        bossBullets.clear();
        playSound(soundExplode);
        return;
    }
    // Boss子弹碰撞
    for (int i = bossBullets.size() - 1; i >= 0; i--) {
        Bullet b = bossBullets.get(i);
        b.move(delta);
        float dx = playerX - b.x;
        float dy = playerY - b.y;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        if (dist < playerCollisionRadius + 10) {
            if (hasShield || isInvincible) {
                bossBullets.remove(i);
                if (!isInvincible) {
                    hasShield = false;
                    shieldTimer = 0f;
                }
                continue;
            } else {
                playerExplosion = new Explosion(playerX, playerY, 180, Color.argb(255, 0, 200, 255));
                explosions.add(playerExplosion);
                playerVisible = false;
                isTimeout = false;
                appState = AppState.DYING;
                playSound(soundPlayerExplode);
                return;
            }
        }
        if (b.y > screenHeight + 50 || b.y < -50 || b.x < -50 || b.x > screenWidth + 50) {
            bossBullets.remove(i);
        }
    }
    for (int i = bullets.size() - 1; i >= 0; i--) {
        Bullet b = bullets.get(i);
        if (b.rect.intersect(currentBoss.getRect())) {
            currentBoss.hp--;
            bullets.remove(i);
            if (currentBoss.hp <= 0) {
                currentBoss.isAlive = false;
            }
        }
    }
}

    private void updatePlaying(float delta) {
        if (joystickActive) { playerX += dx * playerSpeed * delta; playerY += dy * playerSpeed * delta; }
        float halfW = playerWidth / 2f, halfH = playerHeight / 2f;
        if (playerX < 5) playerX = 5; if (playerX > screenWidth - 5) playerX = screenWidth - 5;
        if (currentMode == GameMode.FREE) { if (playerY > screenHeight - halfH) playerY = screenHeight - halfH; }
        else { if (playerY > screenHeight - halfH - RED_LINE_MARGIN) playerY = screenHeight - halfH - RED_LINE_MARGIN; }
        if (playerY < halfH) playerY = halfH; updatePlayerRect();

        if (hasShield) { shieldTimer -= delta; if (shieldTimer <= 0) { hasShield = false; shieldTimer = 0f; } }
        if (doubleScoreActive) { doubleScoreTimer -= delta; if (doubleScoreTimer <= 0) { doubleScoreActive = false; doubleScoreTimer = 0f; } }
        if (speedUpActive) { speedUpTimer -= delta; if (speedUpTimer <= 0) { speedUpActive = false; playerSpeed = 384f; } }

        float shootInterval = isSuperFast ? 0.033f : (fireRateLevel == 1 ? 0.167f : (fireRateLevel == 2 ? 0.1f : 0.067f));
        shootTimer += delta;
        if (shootTimer >= shootInterval) {
            shootTimer = 0;
            if (isFullRow) {
                int bulletCount = 32; float spacing = (float) screenWidth / (bulletCount - 1);
                for (int i = 0; i < bulletCount; i++) { float bx = i * spacing; bullets.add(new Bullet(bx, playerRect.top - 10)); }
            } else {
                if (fireRateLevel == 1) bullets.add(new Bullet(playerX, playerRect.top - 10));
                else if (fireRateLevel == 2) { bullets.add(new Bullet(playerX - 10, playerRect.top - 10)); bullets.add(new Bullet(playerX + 10, playerRect.top - 10)); }
                else { bullets.add(new Bullet(playerX - 20, playerRect.top - 10)); bullets.add(new Bullet(playerX, playerRect.top - 10)); bullets.add(new Bullet(playerX + 20, playerRect.top - 10)); }
            }
            playSound(soundShoot);
        }

        for (int i = bullets.size() - 1; i >= 0; i--) { Bullet b = bullets.get(i); b.y -= 960 * delta; b.rect.offset(0, (int)(-960 * delta)); b.updateTrail(); if (b.y < 0) bullets.remove(i); }

        for (int i = enemies.size() - 1; i >= 0; i--) {
            Enemy e = enemies.get(i); e.y += e.speed * delta;
            float dx = playerX - e.x, dy = playerY - e.y; float dist = (float)Math.sqrt(dx*dx + dy*dy);
            if (dist < playerCollisionRadius + e.collisionRadius) {
                if (hasShield || isInvincible) { explosions.add(new Explosion(e.x, e.y, e.size, Color.CYAN)); enemies.remove(i); if (!isInvincible) { hasShield = false; shieldTimer = 0f; } continue; }
                else { playerExplosion = new Explosion(playerX, playerY, 180, Color.argb(255,0,200,255)); explosions.add(playerExplosion); playerVisible = false; isTimeout = false; appState = AppState.DYING; playSound(soundPlayerExplode); return; }
            }
            if (currentMode != GameMode.FREE) {
                if (e.y + e.size / 2 >= screenHeight - RED_LINE_MARGIN) {
                    if (hasShield || isInvincible) { explosions.add(new Explosion(e.x, e.y, e.size, Color.CYAN)); enemies.remove(i); if (!isInvincible) { hasShield = false; shieldTimer = 0f; } continue; }
                    else { playerExplosion = new Explosion(playerX, playerY, 180, Color.argb(255,0,200,255)); explosions.add(playerExplosion); playerVisible = false; isTimeout = false; appState = AppState.DYING; playSound(soundPlayerExplode); return; }
                }
            }
            if (e.y - e.size / 2 > screenHeight) enemies.remove(i);
        }

        for (int i = bullets.size() - 1; i >= 0; i--) {
            Bullet b = bullets.get(i); boolean used = false;
            for (int j = enemies.size() - 1; j >= 0; j--) {
                Enemy e = enemies.get(j);
                if (b.rect.intersect(e.getRect())) {
                    e.hp--;
                    if (e.hp <= 0) {
                        explosions.add(new Explosion(e.x, e.y, e.size, Color.YELLOW));
                        sessionKills++;
                        checkAchievement(Achievement.KILL_100, sessionKills); checkAchievement(Achievement.KILL_500, sessionKills);
                        checkAchievement(Achievement.KILL_1000, sessionKills); checkAchievement(Achievement.KILL_2000, sessionKills);
                        checkAchievement(Achievement.KILL_3000, sessionKills);
                        if (currentMode == GameMode.FREE) checkAchievement(Achievement.FREE_MODE_KILL_50, sessionKills);
                        if (random.nextFloat() < 0.2f) { int type = random.nextInt(5); powerUps.add(new PowerUp(e.x, e.y, type)); }
                        int addScore = (e.size < 40) ? 1 : (e.size < 60 ? 2 : 3);
                        if (doubleScoreActive) addScore *= 2; score += addScore;
                        checkAchievement(Achievement.SCORE_1000, score); checkAchievement(Achievement.SCORE_5000, score);
                        checkAchievement(Achievement.SCORE_10000, score); checkAchievement(Achievement.SCORE_20000, score);
                        checkAchievement(Achievement.SCORE_30000, score);
                        if (score > highScore) { highScore = score; prefs.edit().putInt(KEY_HIGH_SCORE, highScore).commit(); highScoreToasts.add(new AchievementToast("🏆 新纪录！" + highScore + "分", 120)); }
                        playSound(soundExplode); enemies.remove(j);
                    }
                    bullets.remove(i); used = true; break;
                }
            }
            if (used) continue;
        }

        for (int i = enemies.size() - 1; i >= 0; i--) {
            Enemy e = enemies.get(i);
            if (e.isShooter) {
                e.shootTimer -= delta;
                if (e.shootTimer <= 0) {
                    e.shootTimer = 1.0f + random.nextFloat() * 1.0f;
                    float dx = playerX - e.x, dy = playerY - e.y; float dist = (float)Math.sqrt(dx*dx + dy*dy);
                    if (dist > 0) { float speed = 2f + difficultyLevel * 1f; float vx = dx / dist * speed; float vy = dy / dist * speed; Bullet eb = new Bullet(e.x, e.y + e.size/2, vx, vy); eb.isEnemy = true; enemyBullets.add(eb); }
                }
            }
        }

        for (int i = enemyBullets.size() - 1; i >= 0; i--) {
            Bullet b = enemyBullets.get(i); b.move(delta); b.updateTrail();
            if (b.y > screenHeight + 50 || b.y < -50 || b.x < -50 || b.x > screenWidth + 50) { enemyBullets.remove(i); continue; }
            float dx = playerX - b.x, dy = playerY - b.y; float dist = (float)Math.sqrt(dx*dx + dy*dy);
            if (dist < playerCollisionRadius + 8) {
                if (hasShield || isInvincible) { enemyBullets.remove(i); if (!isInvincible) { hasShield = false; shieldTimer = 0f; } continue; }
                else { playerExplosion = new Explosion(playerX, playerY, 180, Color.argb(255,0,200,255)); explosions.add(playerExplosion); playerVisible = false; isTimeout = false; appState = AppState.DYING; playSound(soundPlayerExplode); return; }
            }
        }

        // 敌人生成（清除动画期间不生成，Boss出现动画期间也不生成）
        if (!bossActive && !isClearing && !bossAppearing) {
            spawnTimer += delta;
            float spawnInterval = Math.max(0.5f, spawnIntervalBase - difficultyLevel * 0.05f);
            if (spawnTimer >= spawnInterval) {
                spawnTimer = 0;
                int type = random.nextInt(10); int size, hp;
                float spd = enemySpeedBase + difficultyLevel * 24f; if (spd > 480f) spd = 480f;
                if (type < 6) { size = 35 + random.nextInt(10); hp = 1; spd *= 1.2f; }
                else if (type < 9) { size = 50 + random.nextInt(15); hp = 2; spd *= 1.0f; }
                else { size = 70 + random.nextInt(20); hp = 3; spd *= 0.7f; }
                int x = size/2 + random.nextInt(Math.max(1, screenWidth - size));
                Enemy e = new Enemy(x, -size, size, hp, spd);
                if (random.nextFloat() < 0.2f + difficultyLevel * 0.02f) { e.isShooter = true; e.shootTimer = 1.0f + random.nextFloat() * 1.0f; }
                e.maxHp = hp; enemies.add(e);
            }
        }

        powerUpTimer += delta;
        if (powerUpTimer >= POWERUP_INTERVAL) {
            powerUpTimer = 0;
            if (random.nextFloat() < 0.3f) { int type = random.nextInt(5); float x = random.nextFloat() * (screenWidth - 40) + 20; powerUps.add(new PowerUp(x, -30, type)); }
        }

        // ========== 道具拾取（含类型追踪和成就检查） ==========
        for (int i = powerUps.size() - 1; i >= 0; i--) {
            PowerUp p = powerUps.get(i);
            p.y += 144 * delta;
            p.rect.set((int) p.x - 20, (int) p.y - 20, (int) p.x + 20, (int) p.y + 20);
            if (p.y > screenHeight) {
                powerUps.remove(i);
                continue;
            }
            if (Rect.intersects(playerRect, p.getRect())) {
                // ---- 道具效果 ----
                if (p.type == 0) {
                    fireRateLevel = Math.min(3, fireRateLevel + 1);
                } else if (p.type == 1) {
                    if (hasShield) {
                        shieldTimer += 5f;
                    } else {
                        hasShield = true;
                        shieldTimer = 5f;
                    }
                    if (shieldTimer > 20f) shieldTimer = 20f;
                } else if (p.type == 2) {
                    if (doubleScoreActive) {
                        doubleScoreTimer += 5f;
                    } else {
                        doubleScoreActive = true;
                        doubleScoreTimer = 5f;
                    }
                    if (doubleScoreTimer > 20f) doubleScoreTimer = 20f;
                } else if (p.type == 3) {
                    if (speedUpActive) {
                        speedUpTimer += 5f;
                    } else {
                        speedUpActive = true;
                        speedUpTimer = 5f;
                        playerSpeed = 600f;
                    }
                    if (speedUpTimer > 15f) speedUpTimer = 15f;
                } else if (p.type == 4) {
                    startClearEffect();
                    score += 50;
                    achievementToasts.add(new AchievementToast("💥 全屏清除！", 120));
                }

                // ---- 追踪道具类型收集（用于"收集所有类型道具"成就） ----
                if (!powerupTypesCollected[p.type]) {
                    powerupTypesCollected[p.type] = true;
                    powerupTypesCount++;
                    if (powerupTypesCount >= 5) {
                        checkAchievement(Achievement.ALL_POWERUPS, 1);
                    }
                }

                // ---- 道具收集数量成就 ----
                sessionPickups++;
                checkAchievement(Achievement.COLLECT_50, sessionPickups);
                checkAchievement(Achievement.COLLECT_100, sessionPickups);
                checkAchievement(Achievement.COLLECT_200, sessionPickups);
                checkAchievement(Achievement.COLLECT_500, sessionPickups);
                checkAchievement(Achievement.COLLECT_1000, sessionPickups);

                playSound(soundPickup);
                powerUps.remove(i);
            }
        }
        // ========== 道具拾取结束 ==========

        for (int i = explosions.size() - 1; i >= 0; i--) {
            explosions.get(i).update();
            if (explosions.get(i).isDead()) explosions.remove(i);
        }

        int newLevel = score / 50 + 1;
        if (newLevel > 10) newLevel = 10;
        if (newLevel != difficultyLevel) {
            difficultyLevel = newLevel;
            enemySpeedBase = 288f + (difficultyLevel - 1) * 24f;
            spawnIntervalBase = 1.17f - (difficultyLevel - 1) * 0.05f;
            if (spawnIntervalBase < 0.5f) spawnIntervalBase = 0.5f;
        }
    }

    private void updateDying(float delta) {
        for (int i = bullets.size() - 1; i >= 0; i--) { Bullet b = bullets.get(i); b.y -= 960 * delta; b.rect.offset(0, (int)(-960 * delta)); b.updateTrail(); if (b.y < 0) bullets.remove(i); }
        for (int i = bossBullets.size() - 1; i >= 0; i--) { Bullet b = bossBullets.get(i); b.move(delta); if (b.y > screenHeight + 50 || b.y < -50 || b.x < -50 || b.x > screenWidth + 50) bossBullets.remove(i); }
        for (int i = enemyBullets.size() - 1; i >= 0; i--) { Bullet b = enemyBullets.get(i); b.move(delta); if (b.y > screenHeight + 50 || b.y < -50 || b.x < -50 || b.x > screenWidth + 50) enemyBullets.remove(i); }
        for (int i = enemies.size() - 1; i >= 0; i--) { Enemy e = enemies.get(i); e.y += e.speed * delta; if (e.y - e.size / 2 > screenHeight) enemies.remove(i); }
        for (int i = explosions.size() - 1; i >= 0; i--) { explosions.get(i).update(); if (explosions.get(i).isDead()) explosions.remove(i); }
        for (int i = powerUps.size() - 1; i >= 0; i--) { PowerUp p = powerUps.get(i); p.y += 144 * delta; p.rect.set((int)p.x - 20, (int)p.y - 20, (int)p.x + 20, (int)p.y + 20); if (p.y > screenHeight) powerUps.remove(i); }
        if (playerExplosion != null && playerExplosion.isDead()) { if (score > highScore) { highScore = score; prefs.edit().putInt(KEY_HIGH_SCORE, highScore).commit(); } appState = AppState.GAME_OVER; playSound(soundGameOver); }
    }

    private void updateGameOver(float delta) {
        for (int i = bullets.size() - 1; i >= 0; i--) { Bullet b = bullets.get(i); b.y -= 960 * delta; b.rect.offset(0, (int)(-960 * delta)); b.updateTrail(); if (b.y < 0) bullets.remove(i); }
        for (int i = bossBullets.size() - 1; i >= 0; i--) { Bullet b = bossBullets.get(i); b.move(delta); if (b.y > screenHeight + 50 || b.y < -50 || b.x < -50 || b.x > screenWidth + 50) bossBullets.remove(i); }
        for (int i = enemyBullets.size() - 1; i >= 0; i--) { Bullet b = enemyBullets.get(i); b.move(delta); if (b.y > screenHeight + 50 || b.y < -50 || b.x < -50 || b.x > screenWidth + 50) enemyBullets.remove(i); }
        for (int i = enemies.size() - 1; i >= 0; i--) { Enemy e = enemies.get(i); e.y += e.speed * delta; if (e.y - e.size / 2 > screenHeight) enemies.remove(i); }
        for (int i = explosions.size() - 1; i >= 0; i--) { explosions.get(i).update(); if (explosions.get(i).isDead()) explosions.remove(i); }
        for (int i = powerUps.size() - 1; i >= 0; i--) { PowerUp p = powerUps.get(i); p.y += 144 * delta; p.rect.set((int)p.x - 20, (int)p.y - 20, (int)p.x + 20, (int)p.y + 20); if (p.y > screenHeight) powerUps.remove(i); }
    }
    // ========== 第一段结束 ==========
   // ========== 第二段开始 ==========
private void drawGame(Canvas canvas) {
    drawBackground(canvas);
    switch (appState) {
        case MENU: drawMenu(canvas); break;
        case PLAYING: drawGameElements(canvas); drawPauseButton(canvas); drawPowerUps(canvas); drawStatusIcons(canvas); break;
        case PAUSED: drawGameElements(canvas); if (isPausing || pauseAlpha > 0.01f) drawPauseOverlay(canvas); drawStatusIcons(canvas); break;
        case DYING: drawGameElements(canvas); break;
        case GAME_OVER: drawGameElements(canvas); drawGameOverButtons(canvas); break;
    }
    if (appState != AppState.MENU) drawHighScore(canvas);
    if ((currentMode == GameMode.CLASSIC || currentMode == GameMode.FREE) && bossActive && currentBoss != null && currentBoss.isAlive) {
        drawBoss(canvas); drawBossHealth(canvas);
    }
    // 即使Boss在出现动画中也绘制（由 drawBoss 内部处理）
    if (bossAppearing && currentBoss != null) {
        drawBoss(canvas);
    }
    if (appState == AppState.PLAYING || appState == AppState.PAUSED) {
        if (cheatMenuEnabled) {
            drawMenuIcon(canvas);
            if (showMenu) drawMenuPanel(canvas);
        }
    }
    // 绘制窗口（透明度>0.01才绘制）
    if (settingsWindowVisible || settingsAlpha > 0.01f) drawSettingsWindow(canvas);
    if (modeSelectionVisible || modeAlpha > 0.01f) drawModeSelection(canvas);
    if (statsWindowVisible || statsAlpha > 0.01f) drawStatsWindow(canvas);
    if (achievementWindowVisible || achieveAlpha > 0.01f) drawAchievementWindow(canvas);
    if (aboutWindowVisible || aboutAlpha > 0.01f) drawAboutWindow(canvas);
    drawAchievementToasts(canvas);
    drawHighScoreToasts(canvas);
    // 已删除：绘制Boss奖励消息的代码
    // if (bossRewardTimer > 0 && !bossRewardMessage.isEmpty()) {
    //     Paint rewardPaint = new Paint();
    //     rewardPaint.setColor(Color.argb(200,255,215,0));
    //     rewardPaint.setTextSize(50);
    //     rewardPaint.setTextAlign(Paint.Align.CENTER);
    //     rewardPaint.setStyle(Paint.Style.FILL);
    //     rewardPaint.setAntiAlias(true);
    //     canvas.drawText(bossRewardMessage, screenWidth / 2, screenHeight / 2 - 50, rewardPaint);
    // }
}

private void drawBackground(Canvas canvas) {
    canvas.drawColor(Color.BLACK);
    for (Star star : stars) {
        whitePaint.setAlpha((int) star.alpha);
        canvas.drawCircle(star.x, star.y, star.size, whitePaint);
    }
    whitePaint.setAlpha(255);
    if (particleEffectsEnabled) {
        for (Meteor m : meteors) {
            m.drawTrail(canvas, meteorTrailPaint);
            m.drawParticles(canvas, meteorParticlePaint);
        }
    }
}

private void drawHighScore(Canvas canvas) {
    textPaint.setTextSize(35);
    textPaint.setColor(Color.argb(200,200,200,200));
    textPaint.setTextAlign(Paint.Align.CENTER);
    String displayText;
    if (currentMode == GameMode.TIMED) {
        long elapsed = (startTime == 0) ? 0 : (System.currentTimeMillis() - startTime) / 1000;
        int remain = Math.max(0, timeLimit - (int)elapsed);
        displayText = "剩余时间: " + remain + "秒";
    } else if (currentMode == GameMode.SCORE) {
        if (appState == AppState.GAME_OVER && gameWin) displayText = "用时: " + finalTime + "秒";
        else { int remainScore = Math.max(0, targetScore - score); displayText = "剩余目标: " + remainScore + "分"; }
    } else displayText = "最高分: " + highScore;
    canvas.drawText(displayText, screenWidth / 2, 130, textPaint);
}

// ---- 辅助绘制带缩放按钮 ----
private void drawScaledButton(Canvas canvas, Rect rect, String key, int color, String text) {
    float scale = btnScaleMap.getOrDefault(key, 1.0f);
    canvas.save();
    canvas.scale(scale, scale, rect.centerX(), rect.centerY());
    Paint btnPaint = new Paint();
    btnPaint.setColor(color);
    btnPaint.setStyle(Paint.Style.FILL);
    btnPaint.setAntiAlias(true);
    canvas.drawRoundRect(new RectF(rect), 20, 20, btnPaint);
    textPaint.setTextSize(50);
    textPaint.setColor(Color.WHITE);
    textPaint.setTextAlign(Paint.Align.CENTER);
    canvas.drawText(text, rect.centerX(), rect.centerY() + 18, textPaint);
    canvas.restore();
}

private void drawMenu(Canvas canvas) {
    textPaint.setTextSize(120);
    textPaint.setColor(Color.argb(255,255,200,50));
    textPaint.setTextAlign(Paint.Align.CENTER);
    canvas.drawText("星际大战", screenWidth / 2, titleBounds.centerY() + 40, textPaint);

    drawScaledButton(canvas, startBtnBounds, "startBtn", Color.argb(200,60,180,255), "开始");
    drawScaledButton(canvas, statsBtnBounds, "statsBtn", Color.argb(200,255,180,50), "统计");
    drawScaledButton(canvas, achievementBtnBounds, "achieveBtn", Color.argb(200,100,200,100), "成就");
    drawScaledButton(canvas, exitBtnBounds, "exitBtn", Color.argb(200,80,80,80), "退出");

    Paint setBtnPaint = new Paint();
    setBtnPaint.setColor(Color.argb(180,255,255,255));
    setBtnPaint.setStyle(Paint.Style.FILL);
    canvas.drawCircle(settingsBtnRect.centerX(), settingsBtnRect.centerY(), settingsBtnRect.width()/2, setBtnPaint);
    textPaint.setTextSize(40);
    textPaint.setColor(Color.BLACK);
    textPaint.setTextAlign(Paint.Align.CENTER);
    canvas.drawText("⚙", settingsBtnRect.centerX(), settingsBtnRect.centerY() + 14, textPaint);
}

private void drawGameElements(Canvas canvas) {
    if (currentMode != GameMode.FREE) {
        canvas.drawLine(0, screenHeight - RED_LINE_MARGIN, screenWidth, screenHeight - RED_LINE_MARGIN, redLinePaint);
    }
    if (playerVisible && (appState == AppState.PLAYING || appState == AppState.PAUSED || appState == AppState.DYING)) {
        drawPlayer(canvas);
    }
    for (Bullet b : bullets) {
        if (particleEffectsEnabled) b.drawTrail(canvas, trailPaint);
        bulletPaint.setColor(Color.YELLOW);
        bulletPaint.setAlpha(255);
        canvas.drawCircle(b.x, b.y, 10, bulletPaint);
        bulletPaint.setColor(Color.WHITE);
        canvas.drawCircle(b.x, b.y, 5, bulletPaint);
    }
    for (Bullet b : enemyBullets) {
        if (particleEffectsEnabled) b.drawTrail(canvas, trailPaint);
        bulletPaint.setColor(Color.RED);
        bulletPaint.setAlpha(255);
        canvas.drawCircle(b.x, b.y, 12, bulletPaint);
        bulletPaint.setColor(Color.WHITE);
        canvas.drawCircle(b.x, b.y, 5, bulletPaint);
    }
    for (Enemy e : enemies) drawEnemy(canvas, e);
    if (particleEffectsEnabled) {
        for (Explosion exp : explosions) exp.draw(canvas, explosionPaint);
    }
    if ((appState == AppState.PLAYING || appState == AppState.PAUSED) && joystickActive) {
        canvas.drawCircle(joystickCenter.x, joystickCenter.y, joystickMaxRadius, joystickBgPaint);
        float stickX = joystickCenter.x + dx * joystickMaxRadius;
        float stickY = joystickCenter.y + dy * joystickMaxRadius;
        canvas.drawCircle(stickX, stickY, joystickMaxRadius * 0.4f, joystickStickPaint);
    }
    if (appState != AppState.MENU) {
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(50);
        textPaint.setColor(Color.WHITE);
        canvas.drawText("得分: " + score, screenWidth / 2, 70, textPaint);
    }
}

private void drawPauseButton(Canvas canvas) {
    Paint pausePaint = new Paint();
    pausePaint.setColor(Color.argb(180,200,200,200));
    pausePaint.setStyle(Paint.Style.FILL);
    canvas.drawCircle(pauseBtnBounds.centerX(), pauseBtnBounds.centerY(), pauseBtnBounds.width()/2, pausePaint);
    float cx = pauseBtnBounds.centerX(), cy = pauseBtnBounds.centerY();
    float barW = 6, barH = 20, gap = 8;
    canvas.drawRect(cx - gap - barW, cy - barH/2, cx - gap, cy + barH/2, whitePaint);
    canvas.drawRect(cx + gap, cy - barH/2, cx + gap + barW, cy + barH/2, whitePaint);
}

private void drawPauseOverlay(Canvas canvas) {
    if (!isPausing && pauseAlpha < 0.01f) return;
    int alpha = (int)(pauseAlpha * 255);
    
    // 半透明黑色背景（参与淡入淡出）
    Paint overlay = new Paint();
    overlay.setColor(Color.argb((int)(150 * pauseAlpha), 0, 0, 0));
    canvas.drawRect(0, 0, screenWidth, screenHeight, overlay);

    // ---- "暂停"标题（由 isPausing 控制，点击继续/主菜单时瞬间消失） ----
    if (isPausing) {
        textPaint.setAlpha(255);
        textPaint.setTextSize(100);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("暂停", screenWidth / 2, screenHeight / 2 - 180, textPaint);
    }

    // ---- 按钮（背景参与淡入淡出，文字由 isPausing 控制） ----
    Paint btnPaint = new Paint();
    btnPaint.setStyle(Paint.Style.FILL);
    btnPaint.setAntiAlias(true);

    // 继续按钮（蓝色背景参与淡入淡出）
    btnPaint.setColor(0xFF3C8CFF);
    btnPaint.setAlpha(alpha);
    canvas.drawRoundRect(new RectF(resumeBtnBounds), 20, 20, btnPaint);
    if (isPausing) {
        textPaint.setAlpha(255);
        textPaint.setTextSize(50);
        textPaint.setColor(Color.WHITE);
        canvas.drawText("继续", resumeBtnBounds.centerX(), resumeBtnBounds.centerY() + 18, textPaint);
    }

    // 成就按钮（绿色背景参与淡入淡出）
    btnPaint.setColor(0xFF64C864);
    btnPaint.setAlpha(alpha);
    canvas.drawRoundRect(new RectF(achievementPauseBtnBounds), 20, 20, btnPaint);
    if (isPausing) {
        textPaint.setAlpha(255);
        canvas.drawText("成就", achievementPauseBtnBounds.centerX(), achievementPauseBtnBounds.centerY() + 18, textPaint);
    }

    // 主菜单按钮（橙色背景参与淡入淡出）
    btnPaint.setColor(0xFFC87C3C);
    btnPaint.setAlpha(alpha);
    canvas.drawRoundRect(new RectF(menuBtnBounds), 20, 20, btnPaint);
    if (isPausing) {
        textPaint.setAlpha(255);
        canvas.drawText("主菜单", menuBtnBounds.centerX(), menuBtnBounds.centerY() + 18, textPaint);
    }

    // 退出按钮（红色背景参与淡入淡出）
    btnPaint.setColor(0xFFC85050);
    btnPaint.setAlpha(alpha);
    canvas.drawRoundRect(new RectF(quitBtnBounds), 20, 20, btnPaint);
    if (isPausing) {
        textPaint.setAlpha(255);
        canvas.drawText("退出", quitBtnBounds.centerX(), quitBtnBounds.centerY() + 18, textPaint);
    }

    // 设置图标（参与淡入淡出）
    Paint setBtnPaint = new Paint();
    setBtnPaint.setColor(Color.argb((int)(180 * pauseAlpha), 255, 255, 255));
    setBtnPaint.setStyle(Paint.Style.FILL);
    canvas.drawCircle(settingsBtnRect.centerX(), settingsBtnRect.centerY(), settingsBtnRect.width()/2, setBtnPaint);
    textPaint.setAlpha(255);
    textPaint.setTextSize(40);
    textPaint.setColor(Color.BLACK);
    textPaint.setTextAlign(Paint.Align.CENTER);
    canvas.drawText("⚙", settingsBtnRect.centerX(), settingsBtnRect.centerY() + 14, textPaint);
}

private void drawGameOverButtons(Canvas canvas) {
    Paint overlay = new Paint();
    overlay.setColor(Color.argb(180,0,0,0));
    canvas.drawRect(0,0,screenWidth,screenHeight,overlay);
    Paint titlePaint = new Paint();
    titlePaint.setColor(Color.RED);
    titlePaint.setTextAlign(Paint.Align.CENTER);
    titlePaint.setStyle(Paint.Style.FILL);
    titlePaint.setAntiAlias(true);
    Paint subPaint = new Paint();
    subPaint.setColor(Color.WHITE);
    subPaint.setTextAlign(Paint.Align.CENTER);
    subPaint.setStyle(Paint.Style.FILL);
    subPaint.setAntiAlias(true);
    String mainText = "", subText = "";
    if (currentMode == GameMode.TIMED && isTimeout) {
        mainText = "时间到！";
        subText = "得分：" + score;
    } else if (currentMode == GameMode.SCORE) {
        if (gameWin) {
            mainText = "目标达成！";
            subText = "用时：" + finalTime + "秒";
        } else {
            mainText = "游戏结束";
            subText = "未达成目标";
        }
    } else {
        mainText = "游戏结束";
        subText = "";
    }
    titlePaint.setTextSize(80);
    canvas.drawText(mainText, screenWidth / 2, screenHeight / 2 - 120, titlePaint);
    if (!subText.isEmpty()) {
        subPaint.setTextSize(50);
        canvas.drawText(subText, screenWidth / 2, screenHeight / 2 - 40, subPaint);
    }
    drawScaledButton(canvas, restartBtnBounds, "restartBtn", Color.argb(200,60,180,255), "重新开始");
    drawScaledButton(canvas, menuEndBtnBounds, "menuEndBtn", Color.argb(200,180,120,60), "主菜单");
}
// ========== 第二段结束 ==========
// ========== 第三段开始 ==========
private void drawAboutWindow(Canvas canvas) {
    if (!aboutWindowVisible && aboutAlpha < 0.01f) return;
    int alpha = (int)(aboutAlpha * 255);
    aboutWindowBounds.set(0,0,screenWidth,screenHeight);
    Paint winPaint = new Paint();
    winPaint.setColor(Color.argb((int)(alpha * 0.94f),30,30,50));
    winPaint.setStyle(Paint.Style.FILL);
    canvas.drawRect(aboutWindowBounds, winPaint);
    Rect titleBar = new Rect(0,0,screenWidth,60);
    Paint titleBarPaint = new Paint();
    titleBarPaint.setColor(Color.argb((int)(alpha * 0.86f),70,70,90));
    titleBarPaint.setStyle(Paint.Style.FILL);
    canvas.drawRect(titleBar, titleBarPaint);

    if (aboutContentVisible) {
        textPaint.setAlpha(255);
        textPaint.setTextSize(32);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("关于", screenWidth / 2, 42, textPaint);
    }

    // 关闭按钮（红色背景参与淡入淡出，文字由 aboutContentVisible 控制）
    int btnW = 200, btnH = 60;
    int btnX = (screenWidth - btnW) / 2;
    int btnY = screenHeight - btnH - 30;
    aboutCloseBtnBounds.set(btnX, btnY, btnX + btnW, btnY + btnH);

    Paint btnPaint = new Paint();
    btnPaint.setColor(0xFFC85050);
    btnPaint.setAlpha(alpha);
    btnPaint.setStyle(Paint.Style.FILL);
    canvas.drawRoundRect(new RectF(aboutCloseBtnBounds), 20, 20, btnPaint);

    if (aboutContentVisible) {
        textPaint.setAlpha(255);
        textPaint.setTextSize(28);
        textPaint.setColor(Color.WHITE);
        canvas.drawText("关闭", aboutCloseBtnBounds.centerX(), aboutCloseBtnBounds.centerY() + 10, textPaint);

        textPaint.setAlpha(255);
        textPaint.setTextSize(30);
        textPaint.setColor(Color.argb(255, 220, 220, 255));
        textPaint.setTextAlign(Paint.Align.CENTER);
        int contentY = screenHeight / 2 - 40;
        canvas.drawText(aboutLine1, screenWidth / 2, contentY, textPaint);
        canvas.drawText(aboutLine2, screenWidth / 2, contentY + 50, textPaint);
    }
}

private void drawStatsWindow(Canvas canvas) {
    if (!statsWindowVisible && statsAlpha < 0.01f) return;
    int alpha = (int)(statsAlpha * 255);
    
    // 背景（参与淡入淡出）
    statsWindowBounds.set(0, 0, screenWidth, screenHeight);
    Paint winPaint = new Paint();
    winPaint.setColor(Color.argb((int)(alpha * 0.94f), 30, 30, 50));
    winPaint.setStyle(Paint.Style.FILL);
    canvas.drawRect(statsWindowBounds, winPaint);

    Rect titleBar = new Rect(0, 0, screenWidth, 60);
    Paint titleBarPaint = new Paint();
    titleBarPaint.setColor(Color.argb((int)(alpha * 0.86f), 70, 70, 90));
    titleBarPaint.setStyle(Paint.Style.FILL);
    canvas.drawRect(titleBar, titleBarPaint);

    // ---- 标题（由 statsContentVisible 控制） ----
    if (statsContentVisible) {
        textPaint.setAlpha(255);
        textPaint.setTextSize(32);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("统计", screenWidth / 2, 42, textPaint);
    }

    // ---- 关闭按钮（红色背景参与淡入淡出，文字由 statsContentVisible 控制） ----
    int btnW = 200, btnH = 60;
    int btnX = (screenWidth - btnW) / 2;
    int btnY = screenHeight - btnH - 30;
    statsCloseBtnBounds.set(btnX, btnY, btnX + btnW, btnY + btnH);

    Paint btnPaint = new Paint();
    btnPaint.setColor(0xFFC85050);
    btnPaint.setAlpha(alpha);
    btnPaint.setStyle(Paint.Style.FILL);
    canvas.drawRoundRect(new RectF(statsCloseBtnBounds), 20, 20, btnPaint);

    if (statsContentVisible) {
        textPaint.setAlpha(255);
        textPaint.setTextSize(28);
        textPaint.setColor(Color.WHITE);
        canvas.drawText("关闭", statsCloseBtnBounds.centerX(), statsCloseBtnBounds.centerY() + 10, textPaint);
    }

    // ---- 统计内容（参与淡入淡出） ----
    textPaint.setAlpha(alpha);
    textPaint.setTextSize(30);
    textPaint.setColor(Color.argb((int)(255 * statsAlpha), 220, 220, 255));
    textPaint.setTextAlign(Paint.Align.LEFT);
    int startY = 120, lineHeight = 50, leftX = screenWidth / 2 - 200;
    canvas.drawText("总击杀: " + totalKillsAllTime, leftX, startY, textPaint); startY += lineHeight;
    canvas.drawText("总Boss击杀: " + totalBossKillsAllTime, leftX, startY, textPaint); startY += lineHeight;
    canvas.drawText("总道具收集: " + totalPickupsAllTime, leftX, startY, textPaint); startY += lineHeight;
    canvas.drawText("总游戏时间: " + (totalPlayTimeAllTime / 3600) + "时 " + ((totalPlayTimeAllTime % 3600) / 60) + "分 " + (totalPlayTimeAllTime % 60) + "秒", leftX, startY, textPaint); startY += lineHeight;
    canvas.drawText("总游戏次数: " + totalGamesAllTime, leftX, startY, textPaint);
    
    textPaint.setAlpha(255);
}

private void drawAchievementWindow(Canvas canvas) {
    if (!achievementWindowVisible && achieveAlpha < 0.01f) return;
    int alpha = (int)(achieveAlpha * 255);
    
    // 背景（参与淡入淡出）
    achievementWindowBounds.set(0, 0, screenWidth, screenHeight);
    Paint winPaint = new Paint();
    winPaint.setColor(Color.argb((int)(alpha * 0.94f), 30, 30, 50));
    winPaint.setStyle(Paint.Style.FILL);
    canvas.drawRect(achievementWindowBounds, winPaint);

    Rect titleBar = new Rect(0, 0, screenWidth, 60);
    Paint titleBarPaint = new Paint();
    titleBarPaint.setColor(Color.argb((int)(alpha * 0.86f), 70, 70, 90));
    titleBarPaint.setStyle(Paint.Style.FILL);
    canvas.drawRect(titleBar, titleBarPaint);

    // ---- 标题（由 achieveContentVisible 控制） ----
    if (achieveContentVisible) {
        textPaint.setAlpha(255);
        textPaint.setTextSize(32);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("🏆 成就", screenWidth / 2, 42, textPaint);
    }

    // ---- 关闭按钮（红色背景参与淡入淡出，文字由 achieveContentVisible 控制） ----
    int btnW = 200, btnH = 60;
    int btnX = (screenWidth - btnW) / 2;
    int btnY = screenHeight - btnH - 30;
    achievementCloseBtnBounds.set(btnX, btnY, btnX + btnW, btnY + btnH);

    Paint btnPaint = new Paint();
    btnPaint.setColor(0xFFC85050);
    btnPaint.setAlpha(alpha);
    btnPaint.setStyle(Paint.Style.FILL);
    canvas.drawRoundRect(new RectF(achievementCloseBtnBounds), 20, 20, btnPaint);

    if (achieveContentVisible) {
        textPaint.setAlpha(255);
        textPaint.setTextSize(28);
        textPaint.setColor(Color.WHITE);
        canvas.drawText("关闭", achievementCloseBtnBounds.centerX(), achievementCloseBtnBounds.centerY() + 10, textPaint);
    }

    // ---- 成就列表（参与淡入淡出） ----
    textPaint.setAlpha(alpha);
    textPaint.setTextSize(24);
    textPaint.setColor(Color.argb((int)(255 * achieveAlpha), 220, 220, 255));
    textPaint.setTextAlign(Paint.Align.LEFT);
    int startY = 100, lineHeight = 34, leftX = 40, maxWidth = screenWidth - 80;

    for (Achievement a : Achievement.values()) {
        String status = a.unlocked ? "✔️" : "🔒";
        int current = 0;
        switch (a) {
            case KILL_100: case KILL_500: case KILL_1000: case KILL_2000: case KILL_3000: current = sessionKills; break;
            case BOSS_KILL_1: case BOSS_KILL_5: case BOSS_KILL_10: case BOSS_KILL_20: current = sessionBossKills; break;
            case SCORE_1000: case SCORE_5000: case SCORE_10000: case SCORE_20000: case SCORE_30000: current = score; break;
            case COLLECT_50: case COLLECT_100: case COLLECT_200: case COLLECT_500: case COLLECT_1000: current = sessionPickups; break;
            case ALL_POWERUPS: current = powerupTypesCount; break;
            case TIMED_SURVIVE_60: case TIMED_SURVIVE_120: long elapsed = (startTime == 0) ? 0 : (System.currentTimeMillis() - startTime) / 1000; current = (int)elapsed; break;
            case SCORE_MODE_ACHIEVE: current = gameWin ? 1 : 0; break;
            case FREE_MODE_KILL_50: current = sessionKills; break;
        }
        String progress = a.unlocked ? "已完成" : (current + "/" + a.target);
        String display = status + " " + a.name + " (" + progress + ")";
        if (textPaint.measureText(display) > maxWidth) {
            int len = display.length();
            while (len > 0 && textPaint.measureText(display.substring(0, len) + "...") > maxWidth) len--;
            display = display.substring(0, len) + "...";
        }
        canvas.drawText(display, leftX, startY, textPaint);
        startY += lineHeight;
        if (startY > screenHeight - 120) break;
    }
    
    textPaint.setAlpha(255);
}

private void drawModeButtonBackground(Canvas canvas, Rect rect, boolean selected, int alpha) {
    Paint paint = new Paint();
    paint.setStyle(Paint.Style.FILL);
    paint.setAntiAlias(true);
    if (selected) {
        paint.setColor(0xFF64C8FF);
    } else {
        paint.setColor(0xFF505078);
    }
    paint.setAlpha(alpha);
    canvas.drawRoundRect(new RectF(rect), 20, 20, paint);
    
    if (selected) {
        Paint border = new Paint();
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(3);
        border.setColor(Color.WHITE);
        border.setAlpha(alpha);
        canvas.drawRoundRect(new RectF(rect), 20, 20, border);
    }
}

private void drawModeSelection(Canvas canvas) {
    if (!modeSelectionVisible && modeAlpha < 0.01f) return;
    int alpha = (int)(modeAlpha * 255);
    modeBgRect.set(0,0,screenWidth,screenHeight);
    Paint bgPaint = new Paint();
    bgPaint.setColor(Color.argb((int)(alpha * 0.94f),20,20,40));
    bgPaint.setStyle(Paint.Style.FILL);
    canvas.drawRect(modeBgRect, bgPaint);

    // ---- 标题（由 modeContentVisible 控制，打开瞬间显示，关闭瞬间消失） ----
    if (modeContentVisible) {
        textPaint.setAlpha(255);
        textPaint.setTextSize(48);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("选择模式", screenWidth / 2, 120, textPaint);
    }

    // ---- 模式按钮（背景参与淡入淡出，与背景蒙层同步） ----
    int btnW = 300, btnH = 80, centerX = screenWidth / 2, startY = 180, gap = 20;
    modeClassicRect.set(centerX - btnW/2, startY, centerX + btnW/2, startY + btnH);
    modeTimedRect.set(centerX - btnW/2, startY + btnH + gap, centerX + btnW/2, startY + btnH*2 + gap);
    modeScoreRect.set(centerX - btnW/2, startY + (btnH+gap)*2, centerX + btnW/2, startY + (btnH+gap)*2 + btnH);
    modeFreeRect.set(centerX - btnW/2, startY + (btnH+gap)*3, centerX + btnW/2, startY + (btnH+gap)*3 + btnH);

    // 只绘制背景（透明度与 modeAlpha 同步）
    drawModeButtonBackground(canvas, modeClassicRect, selectedMode == GameMode.CLASSIC, alpha);
    drawModeButtonBackground(canvas, modeTimedRect, selectedMode == GameMode.TIMED, alpha);
    drawModeButtonBackground(canvas, modeScoreRect, selectedMode == GameMode.SCORE, alpha);
    drawModeButtonBackground(canvas, modeFreeRect, selectedMode == GameMode.FREE, alpha);

    // ---- 模式按钮文字（由 modeContentVisible 控制） ----
    if (modeContentVisible) {
        textPaint.setAlpha(255);
        textPaint.setTextSize(30);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("经典模式", modeClassicRect.centerX(), modeClassicRect.centerY() + 10, textPaint);
        canvas.drawText("计时模式", modeTimedRect.centerX(), modeTimedRect.centerY() + 10, textPaint);
        canvas.drawText("计分模式", modeScoreRect.centerX(), modeScoreRect.centerY() + 10, textPaint);
        canvas.drawText("自由模式", modeFreeRect.centerX(), modeFreeRect.centerY() + 10, textPaint);
    }

    // ---- 开始和关闭按钮（背景参与淡入淡出，文字由 modeContentVisible 控制） ----
    int btnW2 = 180, btnH2 = 60, bottomY = screenHeight - 100, gap2 = 40, centerX2 = screenWidth / 2;
    modeStartBtnRect.set(centerX2 - btnW2 - gap2/2, bottomY, centerX2 - gap2/2, bottomY + btnH2);
    modeCloseBtnRect.set(centerX2 + gap2/2, bottomY, centerX2 + gap2/2 + btnW2, bottomY + btnH2);

    Paint btnPaint = new Paint();
    btnPaint.setStyle(Paint.Style.FILL);
    btnPaint.setAntiAlias(true);

    // 开始按钮（绿色背景参与淡入淡出）
    btnPaint.setColor(0xFF3CC83C);
    btnPaint.setAlpha(alpha);
    canvas.drawRoundRect(new RectF(modeStartBtnRect), 15, 15, btnPaint);
    if (modeContentVisible) {
        textPaint.setAlpha(255);
        textPaint.setTextSize(28);
        textPaint.setColor(Color.WHITE);
        canvas.drawText("开始", modeStartBtnRect.centerX(), modeStartBtnRect.centerY() + 10, textPaint);
    }

    // 关闭按钮（红色背景参与淡入淡出）
    btnPaint.setColor(0xFFC85050);
    btnPaint.setAlpha(alpha);
    canvas.drawRoundRect(new RectF(modeCloseBtnRect), 15, 15, btnPaint);
    if (modeContentVisible) {
        textPaint.setAlpha(255);
        canvas.drawText("关闭", modeCloseBtnRect.centerX(), modeCloseBtnRect.centerY() + 10, textPaint);
    }
}

private void drawSettingsWindow(Canvas canvas) {
    if (!settingsWindowVisible && settingsAlpha < 0.01f) return;
    int alpha = (int)(settingsAlpha * 255);
    
    // 背景蒙层（参与淡入淡出）
    Paint bgPaint = new Paint();
    bgPaint.setColor(Color.argb((int)(alpha * 0.94f), 20, 20, 40));
    bgPaint.setStyle(Paint.Style.FILL);
    canvas.drawRect(0, 0, screenWidth, screenHeight, bgPaint);

    // 标题栏（参与淡入淡出）
    Paint titleBarPaint = new Paint();
    titleBarPaint.setColor(Color.argb((int)(alpha * 0.86f), 70, 70, 90));
    titleBarPaint.setStyle(Paint.Style.FILL);
    canvas.drawRect(0, 0, screenWidth, 60, titleBarPaint);

    // ---- "设置"标题（由 settingsContentVisible 控制） ----
    if (settingsContentVisible) {
        textPaint.setAlpha(255);
        textPaint.setTextSize(48);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("设置", screenWidth / 2, 45, textPaint);
    }

    // ---- 所有按钮背景参与淡入淡出，文字由 settingsContentVisible 控制 ----
    int btnW = 350, btnH = 70, centerX = screenWidth / 2, startY = 200, gap = 25;
    settingsParticleRect.set(centerX - btnW/2, startY, centerX + btnW/2, startY + btnH);
    settingsCheatRect.set(centerX - btnW/2, startY + btnH + gap, centerX + btnW/2, startY + btnH*2 + gap);
    settingsClearRect.set(centerX - btnW/2, startY + (btnH+gap)*2, centerX + btnW/2, startY + (btnH+gap)*2 + btnH);
    settingsAboutRect.set(centerX - btnW/2, startY + (btnH+gap)*3, centerX + btnW/2, startY + (btnH+gap)*3 + btnH);
    
    // 碰撞箱显示选项（在"关于"按钮下方）
    Rect hitboxRect = new Rect(centerX - btnW/2, startY + (btnH+gap)*4, centerX + btnW/2, startY + (btnH+gap)*4 + btnH);
    settingsHitboxRect = hitboxRect;

    Paint btnPaint = new Paint();
    btnPaint.setStyle(Paint.Style.FILL);
    btnPaint.setAntiAlias(true);

    // 粒子特效按钮 - 使用 particleEffectsEnabled
    btnPaint.setColor(particleEffectsEnabled ? 0xFF00FF00 : 0xFFFF0000);
    btnPaint.setAlpha(alpha);
    canvas.drawRoundRect(new RectF(settingsParticleRect), 20, 20, btnPaint);
    if (settingsContentVisible) {
        textPaint.setAlpha(255);
        textPaint.setTextSize(28);
        textPaint.setColor(Color.WHITE);
        canvas.drawText("粒子特效: " + (particleEffectsEnabled ? "开" : "关"),
                settingsParticleRect.centerX(), settingsParticleRect.centerY() + 10, textPaint);
    }

    // 作弊菜单按钮 - 修复：使用 cheatMenuEnabled 独立控制
    btnPaint.setColor(cheatMenuEnabled ? 0xFF00FF00 : 0xFFFF0000);
    btnPaint.setAlpha(alpha);
    canvas.drawRoundRect(new RectF(settingsCheatRect), 20, 20, btnPaint);
    if (settingsContentVisible) {
        textPaint.setAlpha(255);
        canvas.drawText("作弊菜单: " + (cheatMenuEnabled ? "开" : "关"),
                settingsCheatRect.centerX(), settingsCheatRect.centerY() + 10, textPaint);
    }

    // 清除数据按钮
    btnPaint.setColor(0xFFFF4444);
    btnPaint.setAlpha(alpha);
    canvas.drawRoundRect(new RectF(settingsClearRect), 20, 20, btnPaint);
    if (settingsContentVisible) {
        textPaint.setAlpha(255);
        canvas.drawText("清除所有数据", settingsClearRect.centerX(), settingsClearRect.centerY() + 10, textPaint);
    }

    // 关于按钮
    btnPaint.setColor(0xFF66CCFF);
    btnPaint.setAlpha(alpha);
    canvas.drawRoundRect(new RectF(settingsAboutRect), 20, 20, btnPaint);
    if (settingsContentVisible) {
        textPaint.setAlpha(255);
        canvas.drawText("关于", settingsAboutRect.centerX(), settingsAboutRect.centerY() + 10, textPaint);
    }

    // ---- 碰撞箱显示按钮 ----
    btnPaint.setColor(showHitboxes ? 0xFF00FF00 : 0xFFFF0000);
    btnPaint.setAlpha(alpha);
    canvas.drawRoundRect(new RectF(hitboxRect), 20, 20, btnPaint);
    if (settingsContentVisible) {
        textPaint.setAlpha(255);
        canvas.drawText("碰撞箱显示: " + (showHitboxes ? "开" : "关"),
                hitboxRect.centerX(), hitboxRect.centerY() + 10, textPaint);
    }

    // ---- 关闭按钮（红色背景参与淡入淡出，文字由 settingsContentVisible 控制） ----
    int btnW2 = 180, btnH2 = 60, bottomY = screenHeight - 100, centerX2 = screenWidth / 2;
    settingsCloseRect.set(centerX2 - btnW2/2, bottomY, centerX2 + btnW2/2, bottomY + btnH2);
    btnPaint.setColor(0xFFC85050);
    btnPaint.setAlpha(alpha);
    canvas.drawRoundRect(new RectF(settingsCloseRect), 20, 20, btnPaint);
    if (settingsContentVisible) {
        textPaint.setAlpha(255);
        textPaint.setTextSize(28);
        textPaint.setColor(Color.WHITE);
        canvas.drawText("关闭", settingsCloseRect.centerX(), settingsCloseRect.centerY() + 10, textPaint);
    }
}
// ========== 第三段结束 ==========
    // ========== 第四段开始 ==========
    private void drawPowerUps(Canvas canvas) {
        for (PowerUp p : powerUps) {
            int color; String icon;
            if (p.type == 0) { color = Color.rgb(255,200,50); icon = "⚡"; }
            else if (p.type == 1) { color = Color.rgb(50,200,255); icon = "🛡"; }
            else if (p.type == 2) { color = Color.rgb(255,100,255); icon = "⭐"; }
            else if (p.type == 3) { color = Color.rgb(0,255,255); icon = "🚀"; }
            else { color = Color.rgb(255,255,0); icon = "💥"; }
            powerUpPaint.setColor(color);
            canvas.drawCircle(p.x, p.y, 16, powerUpPaint);
            textPaint.setTextSize(24);
            textPaint.setColor(Color.WHITE);
            textPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(icon, p.x, p.y + 8, textPaint);
        }
    }

    private void drawStatusIcons(Canvas canvas) {
        int leftX = 20, topY = 180, iconSize = 30, spacing = 4;
        Paint iconBg = new Paint();
        iconBg.setColor(Color.argb(150,173,216,230));
        iconBg.setStyle(Paint.Style.FILL);
        iconBg.setAntiAlias(true);
        int fireIcons = Math.min(fireRateLevel, 3);
        int shieldIcons = (int)Math.min(shieldTimer / 5f + 1, 3);
        int doubleIcons = (int)Math.min(doubleScoreTimer / 5f + 1, 3);
        int speedIcons = (int)Math.min(speedUpTimer / 5f + 1, 3);
        int rowCount = 0;
        if (fireIcons > 1) rowCount++;
        if (hasShield && shieldIcons > 0) rowCount++;
        if (doubleScoreActive && doubleIcons > 0) rowCount++;
        if (speedUpActive && speedIcons > 0) rowCount++;
        if (rowCount == 0) return;
        int bgWidth = 20 + Math.max(iconSize * 3 + spacing * 2, 60);
        int bgHeight = rowCount * (iconSize + spacing) + spacing + 30;
        canvas.drawRoundRect(new RectF(leftX - 10, topY - 10, leftX + bgWidth, topY + bgHeight), 10, 10, iconBg);
        Paint titlePaint = new Paint();
        titlePaint.setColor(Color.WHITE);
        titlePaint.setTextSize(18);
        titlePaint.setTextAlign(Paint.Align.CENTER);
        titlePaint.setAntiAlias(true);
        canvas.drawText("道具栏", leftX + bgWidth / 2, topY + 10, titlePaint);
        int currentY = topY + 30;
        Paint tempPaint = new Paint();
        tempPaint.setTextSize(24);
        tempPaint.setTextAlign(Paint.Align.CENTER);
        tempPaint.setAntiAlias(true);
        if (fireIcons > 1) {
            tempPaint.setColor(Color.YELLOW);
            int startX = leftX + (bgWidth - fireIcons * (iconSize + spacing) + spacing) / 2;
            for (int i = 0; i < fireIcons; i++) {
                float x = startX + i * (iconSize + spacing) + iconSize/2;
                Paint.FontMetrics fm = tempPaint.getFontMetrics();
                float baseline = currentY + iconSize/2 - (fm.ascent + fm.descent) / 2;
                canvas.drawText("⚡", x, baseline, tempPaint);
            }
            currentY += iconSize + spacing;
        }
        if (hasShield && shieldIcons > 0) {
            tempPaint.setColor(Color.CYAN);
            int startX = leftX + (bgWidth - shieldIcons * (iconSize + spacing) + spacing) / 2;
            for (int i = 0; i < shieldIcons; i++) {
                float x = startX + i * (iconSize + spacing) + iconSize/2;
                Paint.FontMetrics fm = tempPaint.getFontMetrics();
                float baseline = currentY + iconSize/2 - (fm.ascent + fm.descent) / 2;
                canvas.drawText("🛡", x, baseline, tempPaint);
            }
            currentY += iconSize + spacing;
        }
        if (doubleScoreActive && doubleIcons > 0) {
            tempPaint.setColor(Color.MAGENTA);
            int startX = leftX + (bgWidth - doubleIcons * (iconSize + spacing) + spacing) / 2;
            for (int i = 0; i < doubleIcons; i++) {
                float x = startX + i * (iconSize + spacing) + iconSize/2;
                Paint.FontMetrics fm = tempPaint.getFontMetrics();
                float baseline = currentY + iconSize/2 - (fm.ascent + fm.descent) / 2;
                canvas.drawText("⭐", x, baseline, tempPaint);
            }
            currentY += iconSize + spacing;
        }
        if (speedUpActive && speedIcons > 0) {
            tempPaint.setColor(Color.argb(255,0,255,255));
            int startX = leftX + (bgWidth - speedIcons * (iconSize + spacing) + spacing) / 2;
            for (int i = 0; i < speedIcons; i++) {
                float x = startX + i * (iconSize + spacing) + iconSize/2;
                Paint.FontMetrics fm = tempPaint.getFontMetrics();
                float baseline = currentY + iconSize/2 - (fm.ascent + fm.descent) / 2;
                canvas.drawText("🚀", x, baseline, tempPaint);
            }
            currentY += iconSize + spacing;
        }
    }

    private void drawMenuIcon(Canvas canvas) {
        Paint iconPaint = new Paint();
        iconPaint.setColor(Color.argb(200,60,60,80));
        iconPaint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(menuIconRect.centerX(), menuIconRect.centerY(), menuIconRect.width()/2, iconPaint);
        textPaint.setTextSize(40);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("⚙", menuIconRect.centerX(), menuIconRect.centerY() + 14, textPaint);
    }

    private void drawMenuPanel(Canvas canvas) {
        canvas.drawRoundRect(new RectF(menuPanelRect), 10, 10, menuBgPaint);
        Paint borderPaint = new Paint();
        borderPaint.setColor(Color.argb(200,150,150,180));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(2);
        canvas.drawRoundRect(new RectF(menuPanelRect), 10, 10, borderPaint);
        menuBtnPaint.setColor(isInvincible ? 0xCC00FF00 : 0xCCFF0000);
        canvas.drawRoundRect(new RectF(invincibleBtnRect), 10, 10, menuBtnPaint);
        menuTextPaint.setColor(Color.WHITE);
        canvas.drawText("无敌: " + (isInvincible ? "开" : "关"), invincibleBtnRect.centerX(), invincibleBtnRect.centerY() + 10, menuTextPaint);
        menuBtnPaint.setColor(isFullRow ? 0xCC00FF00 : 0xCCFF0000);
        canvas.drawRoundRect(new RectF(fullRowBtnRect), 10, 10, menuBtnPaint);
        canvas.drawText("整行: " + (isFullRow ? "开" : "关"), fullRowBtnRect.centerX(), fullRowBtnRect.centerY() + 10, menuTextPaint);
        menuBtnPaint.setColor(0xCCFF8800);
        canvas.drawRoundRect(new RectF(setScoreBtnRect), 10, 10, menuBtnPaint);
        canvas.drawText("设置最高分", setScoreBtnRect.centerX(), setScoreBtnRect.centerY() + 10, menuTextPaint);
        menuBtnPaint.setColor(isSuperFast ? 0xCC00FF00 : 0xCCFF0000);
        canvas.drawRoundRect(new RectF(superFastBtnRect), 10, 10, menuBtnPaint);
        canvas.drawText("超快射速: " + (isSuperFast ? "开" : "关"), superFastBtnRect.centerX(), superFastBtnRect.centerY() + 10, menuTextPaint);
        menuBtnPaint.setColor(0xCC66CCFF);
        canvas.drawRoundRect(new RectF(speedBtnRect), 10, 10, menuBtnPaint);
        canvas.drawText("速度: " + gameSpeed, speedBtnRect.centerX(), speedBtnRect.centerY() + 10, menuTextPaint);
        menuBtnPaint.setColor(0xCCFFD700);
        canvas.drawRoundRect(new RectF(unlockAchieveBtnRect), 10, 10, menuBtnPaint);
        canvas.drawText("解锁全成就", unlockAchieveBtnRect.centerX(), unlockAchieveBtnRect.centerY() + 10, menuTextPaint);
        menuBtnPaint.setColor(0xCCFF4444);
        canvas.drawRoundRect(new RectF(clearAllEnemiesBtnRect), 10, 10, menuBtnPaint);
        canvas.drawText("击败所有敌人", clearAllEnemiesBtnRect.centerX(), clearAllEnemiesBtnRect.centerY() + 10, menuTextPaint);
        menuBtnPaint.setColor(0xCCAA66FF);
        canvas.drawRoundRect(new RectF(summonBossBtnRect), 10, 10, menuBtnPaint);
        canvas.drawText("召唤Boss", summonBossBtnRect.centerX(), summonBossBtnRect.centerY() + 10, menuTextPaint);
        menuBtnPaint.setColor(0xCC66FFCC);
        canvas.drawRoundRect(new RectF(getPowerUpBtnRect), 10, 10, menuBtnPaint);
        canvas.drawText("获得道具", getPowerUpBtnRect.centerX(), getPowerUpBtnRect.centerY() + 10, menuTextPaint);
        menuBtnPaint.setColor(0xCCFF8800);
        canvas.drawRoundRect(new RectF(customSpeedBtnRect), 10, 10, menuBtnPaint);
        canvas.drawText("自定义移速", customSpeedBtnRect.centerX(), customSpeedBtnRect.centerY() + 10, menuTextPaint);
        Paint minPaint = new Paint();
        minPaint.setColor(Color.argb(200,200,200,200));
        minPaint.setStyle(Paint.Style.FILL);
        canvas.drawRoundRect(new RectF(minimizeBtnRect), 10, 10, minPaint);
        textPaint.setTextSize(30);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("━", minimizeBtnRect.centerX(), minimizeBtnRect.centerY() + 8, textPaint);
    }

    private void drawAchievementToasts(Canvas canvas) {
        if (achievementToasts.isEmpty()) return;
        int toastWidth = 380, toastHeight = 80, margin = 20, right = screenWidth - margin, top = margin + 60;
        Paint textPaint = new Paint();
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setAntiAlias(true);
        for (AchievementToast toast : achievementToasts) {
            int offset = (int)toast.offsetX;
            int left = right - toastWidth - offset;
            int right2 = right - offset;
            Rect rect = new Rect(left, top, right2, top + toastHeight);
            canvas.drawRoundRect(new RectF(rect), 10, 10, toastBgPaint);
            Paint border = new Paint();
            border.setColor(Color.argb(200,200,200,100));
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(2);
            canvas.drawRoundRect(new RectF(rect), 10, 10, border);
            String title = toast.title;
            textPaint.setTextSize(24);
            float textWidth = textPaint.measureText(title);
            if (textWidth > toastWidth - 40) {
                textPaint.setTextSize(22);
                int split = title.indexOf("：");
                if (split == -1) split = title.indexOf(":");
                if (split == -1) split = 8;
                if (split > 0 && split < title.length()) {
                    String line1 = title.substring(0, split + 1);
                    String line2 = title.substring(split + 1);
                    canvas.drawText(line1, rect.centerX(), rect.centerY() - 10, textPaint);
                    canvas.drawText(line2, rect.centerX(), rect.centerY() + 22, textPaint);
                } else {
                    int half = title.length() / 2;
                    canvas.drawText(title.substring(0, half), rect.centerX(), rect.centerY() - 10, textPaint);
                    canvas.drawText(title.substring(half), rect.centerX(), rect.centerY() + 22, textPaint);
                }
            } else {
                textPaint.setTextSize(24);
                canvas.drawText(title, rect.centerX(), rect.centerY() + 8, textPaint);
            }
            top += toastHeight + 10;
        }
    }

    private void drawHighScoreToasts(Canvas canvas) {
        if (highScoreToasts.isEmpty()) return;
        int toastWidth = 380, toastHeight = 80, margin = 20, right = screenWidth - margin, top = margin + 60;
        Paint textPaint = new Paint();
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setAntiAlias(true);
        for (AchievementToast toast : highScoreToasts) {
            int offset = (int)toast.offsetX;
            int left = right - toastWidth - offset;
            int right2 = right - offset;
            Rect rect = new Rect(left, top, right2, top + toastHeight);
            canvas.drawRoundRect(new RectF(rect), 10, 10, toastBgPaint);
            Paint border = new Paint();
            border.setColor(Color.argb(200,255,215,0));
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(2);
            canvas.drawRoundRect(new RectF(rect), 10, 10, border);
            textPaint.setTextSize(24);
            canvas.drawText(toast.title, rect.centerX(), rect.centerY() + 8, textPaint);
            top += toastHeight + 10;
        }
    }

    // ========== 绘制玩家（含碰撞箱） ==========
    private void drawPlayer(Canvas canvas) {
        float cx = playerX, cy = playerY;
        float w = playerWidth / 2f, h = playerHeight / 2f;
        float pulse = 0.8f + 0.2f * (float)Math.sin(System.currentTimeMillis() * 0.003f);
        playerPath.reset();
        playerPath.moveTo(cx, cy - h);
        playerPath.quadTo(cx + w * 0.35f, cy - h * 0.8f, cx + w * 0.6f, cy - h * 0.6f);
        playerPath.lineTo(cx + w * 1.2f, cy - h * 0.15f);
        playerPath.lineTo(cx + w * 1.1f, cy + h * 0.1f);
        playerPath.lineTo(cx + w * 0.7f, cy + h * 0.2f);
        playerPath.lineTo(cx + w * 0.4f, cy + h * 0.55f);
        playerPath.quadTo(cx + w * 0.2f, cy + h * 0.7f, cx, cy + h * 0.75f);
        playerPath.quadTo(cx - w * 0.2f, cy + h * 0.7f, cx - w * 0.4f, cy + h * 0.55f);
        playerPath.lineTo(cx - w * 0.7f, cy + h * 0.2f);
        playerPath.lineTo(cx - w * 1.1f, cy + h * 0.1f);
        playerPath.lineTo(cx - w * 1.2f, cy - h * 0.15f);
        playerPath.lineTo(cx - w * 0.6f, cy - h * 0.6f);
        playerPath.quadTo(cx - w * 0.35f, cy - h * 0.8f, cx, cy - h);
        playerPath.close();
        canvas.drawPath(playerPath, playerPaint);
        Path canard = new Path();
        canard.moveTo(cx + w * 0.25f, cy - h * 0.7f);
        canard.quadTo(cx + w * 0.55f, cy - h * 0.8f, cx + w * 0.4f, cy - h * 0.5f);
        canard.close();
        canvas.drawPath(canard, playerPaint);
        canard.reset();
        canard.moveTo(cx - w * 0.25f, cy - h * 0.7f);
        canard.quadTo(cx - w * 0.55f, cy - h * 0.8f, cx - w * 0.4f, cy - h * 0.5f);
        canard.close();
        canvas.drawPath(canard, playerPaint);
        Path tail = new Path();
        tail.moveTo(cx + w * 0.2f, cy - h * 0.1f);
        tail.quadTo(cx + w * 0.5f, cy - h * 0.55f, cx + w * 0.35f, cy - h * 0.8f);
        tail.quadTo(cx + w * 0.08f, cy - h * 0.4f, cx + w * 0.15f, cy - h * 0.05f);
        tail.close();
        canvas.drawPath(tail, playerPaint);
        tail.reset();
        tail.moveTo(cx - w * 0.2f, cy - h * 0.1f);
        tail.quadTo(cx - w * 0.5f, cy - h * 0.55f, cx - w * 0.35f, cy - h * 0.8f);
        tail.quadTo(cx - w * 0.08f, cy - h * 0.4f, cx - w * 0.15f, cy - h * 0.05f);
        tail.close();
        canvas.drawPath(tail, playerPaint);
        canvas.drawRect(cx + w * 0.5f, cy - h * 0.1f, cx + w * 0.7f, cy + h * 0.1f, intakePaint);
        canvas.drawRect(cx - w * 0.7f, cy - h * 0.1f, cx - w * 0.5f, cy + h * 0.1f, intakePaint);
        canvas.drawCircle(cx, cy - h * 0.32f, w * 0.22f, cockpitPaint);
        canvas.drawCircle(cx + 2, cy - h * 0.37f, w * 0.1f, cockpitHighlight);
        canvas.drawArc(new RectF(cx - w * 0.22f, cy - h * 0.42f, cx + w * 0.22f, cy - h * 0.22f), 0, 180, false, canopyPaint);
        whitePaint.setAlpha(60);
        canvas.drawLine(cx - w * 0.15f, cy - h * 0.25f, cx - w * 0.05f, cy + h * 0.2f, whitePaint);
        whitePaint.setAlpha(255);
        float flameLen = w * 0.7f * (0.7f + 0.5f * (float)Math.sin(System.currentTimeMillis() * 0.005f));
        playerFlamePaint.setColor(Color.argb(180,255,100,0));
        canvas.drawCircle(cx, cy + h * 0.7f + flameLen * 0.3f, w * 0.35f * pulse, playerFlamePaint);
        playerFlamePaint.setColor(Color.argb(200,255,200,50));
        canvas.drawCircle(cx, cy + h * 0.75f + flameLen * 0.2f, w * 0.2f * pulse, playerFlamePaint);
        playerFlamePaint.setColor(Color.argb(150,255,255,220));
        canvas.drawCircle(cx, cy + h * 0.8f + flameLen * 0.1f, w * 0.1f * pulse, playerFlamePaint);
        canvas.drawCircle(cx - w * 1.15f, cy - h * 0.05f, 4, wingLightGreen);
        canvas.drawCircle(cx + w * 1.15f, cy - h * 0.05f, 4, wingLightGreen);
        canvas.drawCircle(cx - w * 0.7f, cy + h * 0.2f, 3, wingLightRed);
        canvas.drawCircle(cx + w * 0.7f, cy + h * 0.2f, 3, wingLightRed);

        // ---- 如果开启碰撞箱显示，绘制碰撞箱 ----
        if (showHitboxes) {
            Paint hitboxPaint = new Paint();
            hitboxPaint.setStyle(Paint.Style.STROKE);
            hitboxPaint.setStrokeWidth(2);
            hitboxPaint.setColor(Color.argb(200, 0, 255, 0));
            hitboxPaint.setAntiAlias(true);
            canvas.drawCircle(playerX, playerY, playerCollisionRadius, hitboxPaint);
            hitboxPaint.setStyle(Paint.Style.FILL);
            hitboxPaint.setColor(Color.RED);
            canvas.drawCircle(playerX, playerY, 3, hitboxPaint);
        }
    }

    // ========== 绘制敌机（含碰撞箱） ==========
    private void drawEnemy(Canvas canvas, Enemy e) {
        float cx = e.x, cy = e.y, h = e.size / 2f;
        Path path = new Path();
        path.moveTo(cx, cy + h);
        path.quadTo(cx + h * 0.6f, cy + h * 0.3f, cx + h * 0.9f, cy);
        path.quadTo(cx + h * 0.85f, cy - h * 0.3f, cx + h * 0.6f, cy - h * 0.15f);
        path.lineTo(cx + h * 0.7f, cy - h * 0.65f);
        path.quadTo(cx + h * 0.3f, cy - h * 0.5f, cx, cy - h * 0.6f);
        path.quadTo(cx - h * 0.3f, cy - h * 0.5f, cx - h * 0.7f, cy - h * 0.65f);
        path.lineTo(cx - h * 0.6f, cy - h * 0.15f);
        path.quadTo(cx - h * 0.85f, cy - h * 0.3f, cx - h * 0.9f, cy);
        path.quadTo(cx - h * 0.6f, cy + h * 0.3f, cx, cy + h);
        path.close();
        canvas.drawPath(path, enemyPaint);
        Path vtail = new Path();
        vtail.moveTo(cx + h * 0.2f, cy - h * 0.2f);
        vtail.quadTo(cx + h * 0.6f, cy - h * 0.6f, cx + h * 0.3f, cy - h * 0.7f);
        vtail.quadTo(cx + h * 0.1f, cy - h * 0.45f, cx + h * 0.15f, cy - h * 0.15f);
        vtail.close();
        canvas.drawPath(vtail, enemyPaint);
        vtail.reset();
        vtail.moveTo(cx - h * 0.2f, cy - h * 0.2f);
        vtail.quadTo(cx - h * 0.6f, cy - h * 0.6f, cx - h * 0.3f, cy - h * 0.7f);
        vtail.quadTo(cx - h * 0.1f, cy - h * 0.45f, cx - h * 0.15f, cy - h * 0.15f);
        vtail.close();
        canvas.drawPath(vtail, enemyPaint);
        canvas.drawRect(cx + h * 0.6f, cy - h * 0.05f, cx + h * 0.8f, cy + h * 0.15f, intakePaint);
        canvas.drawRect(cx - h * 0.8f, cy - h * 0.05f, cx - h * 0.6f, cy + h * 0.15f, intakePaint);
        canvas.drawCircle(cx, cy - h * 0.3f, h * 0.2f, enemyCockpitPaint);
        canvas.drawCircle(cx, cy - h * 0.35f, h * 0.08f, enemyCockpitHighlightPaint);
        canvas.drawCircle(cx - h * 0.85f, cy - h * 0.05f, 4, wingLightRed);
        canvas.drawCircle(cx + h * 0.85f, cy - h * 0.05f, 4, wingLightRed);
        canvas.drawRect(cx - h * 0.9f, cy - h * 0.15f, cx - h * 0.7f, cy - h * 0.05f, enemyMissilePaint);
        canvas.drawRect(cx + h * 0.7f, cy - h * 0.15f, cx + h * 0.9f, cy - h * 0.05f, enemyMissilePaint);
        canvas.drawCircle(cx - h * 0.8f, cy - h * 0.1f, 3, enemyMissilePaint);
        canvas.drawCircle(cx + h * 0.8f, cy - h * 0.1f, 3, enemyMissilePaint);
        canvas.drawCircle(cx, cy + h * 0.8f, h * 0.15f, enemyAfterburnerPaint);
        canvas.drawCircle(cx, cy + h * 0.85f, h * 0.08f, enemyFlamePaint);
        if (e.maxHp > 1) {
            int barWidth = (int)(e.size * 1.2f), barHeight = 8, barX = (int)(cx - barWidth / 2), barY = (int)(cy - e.size / 2 - 14);
            Paint bg = new Paint();
            bg.setColor(Color.argb(150,80,80,80));
            canvas.drawRect(barX, barY, barX + barWidth, barY + barHeight, bg);
            Paint hpPaint = new Paint();
            float ratio = (float)e.hp / e.maxHp;
            hpPaint.setColor(ratio > 0.5f ? Color.GREEN : (ratio > 0.25f ? Color.YELLOW : Color.RED));
            canvas.drawRect(barX, barY, barX + (int)(barWidth * ratio), barY + barHeight, hpPaint);
        }

        // ---- 如果开启碰撞箱显示，绘制碰撞箱 ----
        if (showHitboxes) {
            Paint hitboxPaint = new Paint();
            hitboxPaint.setStyle(Paint.Style.STROKE);
            hitboxPaint.setStrokeWidth(2);
            hitboxPaint.setColor(Color.argb(200, 255, 0, 0));
            hitboxPaint.setAntiAlias(true);
            canvas.drawCircle(e.x, e.y, e.collisionRadius, hitboxPaint);
            hitboxPaint.setStyle(Paint.Style.FILL);
            hitboxPaint.setColor(Color.YELLOW);
            canvas.drawCircle(e.x, e.y, 2, hitboxPaint);
        }
    }

    // ========== 绘制Boss（含出现动画） ==========
    private void drawBoss(Canvas canvas) {
    if (currentBoss == null || !currentBoss.isAlive) {
        // 如果Boss正在出现动画但尚未完全出现，也绘制
        if (!bossAppearing) return;
    }
    
    float cx = currentBoss != null ? currentBoss.x : screenWidth / 2f;
    float cy = currentBoss != null ? currentBoss.y : -100;
    
    // 应用出现动画缩放和闪烁
    float scale = bossAppearing ? bossAppearScale : 1.0f;
    float alpha = bossAppearing ? (bossAppearFlash ? 0.6f : 1.0f) : 1.0f;
    
    canvas.save();
    canvas.scale(scale, scale, cx, cy);
    
    // 设置透明度
    if (bossAppearing) {
        bossPaint.setAlpha((int)(255 * alpha));
        bossDetailPaint1.setAlpha((int)(255 * alpha));
        bossDetailPaint2.setAlpha((int)(255 * alpha));
        bossGlowPaint.setAlpha((int)(80 * alpha));
        bossBulletPaint.setAlpha((int)(255 * alpha));
    }
    
    float angle = (float)(System.currentTimeMillis() * 0.0005f);
    float pulse = 1.0f + 0.1f * (float)Math.sin(System.currentTimeMillis() * 0.001f);
    
    // Boss出现时的光晕效果（更亮）
    if (bossAppearing) {
        Paint glow = new Paint();
        glow.setColor(Color.argb((int)(150 * alpha), 255, 200, 100));
        glow.setStyle(Paint.Style.FILL);
        canvas.drawCircle(cx, cy, 100 * pulse * 1.5f, glow);
    } else {
        Paint glow = new Paint();
        glow.setColor(Color.argb(60, 255, 200, 100));
        glow.setStyle(Paint.Style.FILL);
        canvas.drawCircle(cx, cy, 100 * pulse, glow);
    }
    
    canvas.drawCircle(cx, cy, 60, bossPaint);
    canvas.drawCircle(cx, cy, 30, bossDetailPaint1);
    
    canvas.save();
    canvas.rotate(angle, cx, cy);
    for (int i = 0; i < 6; i++) {
        float a = (float)(i * Math.PI / 3);
        float r = 75;
        float px = cx + r * (float)Math.cos(a);
        float py = cy + r * (float)Math.sin(a);
        canvas.drawCircle(px, py, 10, bossDetailPaint2);
    }
    canvas.rotate(-angle * 1.5f, cx, cy);
    for (int i = 0; i < 6; i++) {
        float a = (float)(i * Math.PI / 3 + 0.3f);
        float r = 90;
        float px = cx + r * (float)Math.cos(a);
        float py = cy + r * (float)Math.sin(a);
        canvas.drawCircle(px, py, 6, bossGlowPaint);
    }
    canvas.restore();
    
    if (currentBoss != null) {
        if (currentBoss.type == 0) {
            canvas.save();
            canvas.rotate(angle * 2, cx, cy);
            canvas.drawRect(cx - 60, cy - 5, cx + 60, cy + 5, bossDetailPaint1);
            canvas.drawRect(cx - 75, cy - 15, cx - 65, cy + 15, bossDetailPaint2);
            canvas.drawRect(cx + 65, cy - 15, cx + 75, cy + 15, bossDetailPaint2);
            canvas.restore();
        } else if (currentBoss.type == 1) {
            canvas.save();
            canvas.rotate(angle * 1.5f, cx, cy);
            canvas.drawLine(cx - 70, cy, cx + 70, cy, bossDetailPaint2);
            canvas.drawLine(cx, cy - 70, cx, cy + 70, bossDetailPaint2);
            canvas.drawCircle(cx + 70, cy, 8, bossBulletPaint);
            canvas.drawCircle(cx - 70, cy, 8, bossBulletPaint);
            canvas.drawCircle(cx, cy + 70, 8, bossBulletPaint);
            canvas.drawCircle(cx, cy - 70, 8, bossBulletPaint);
            canvas.restore();
        } else if (currentBoss.type == 2) {
            Path tri = new Path();
            tri.moveTo(cx, cy - 70);
            tri.lineTo(cx + 60, cy + 50);
            tri.lineTo(cx - 60, cy + 50);
            tri.close();
            canvas.drawPath(tri, bossDetailPaint1);
            tri.reset();
            tri.moveTo(cx, cy - 40);
            tri.lineTo(cx + 30, cy + 25);
            tri.lineTo(cx - 30, cy + 25);
            tri.close();
            canvas.drawPath(tri, bossDetailPaint2);
        } else if (currentBoss.type == 3) {
            Path dia = new Path();
            dia.moveTo(cx, cy - 60);
            dia.lineTo(cx + 60, cy);
            dia.lineTo(cx, cy + 60);
            dia.lineTo(cx - 60, cy);
            dia.close();
            canvas.drawPath(dia, bossPaint);
            canvas.drawCircle(cx, cy, 20, bossDetailPaint1);
        } else if (currentBoss.type == 4) {
            Path hex = new Path();
            for (int i = 0; i < 6; i++) {
                float a = (float)(i * Math.PI / 3 - Math.PI / 6);
                float r = 65;
                float px = cx + r * (float)Math.cos(a);
                float py = cy + r * (float)Math.sin(a);
                if (i == 0) hex.moveTo(px, py);
                else hex.lineTo(px, py);
            }
            hex.close();
            canvas.drawPath(hex, bossPaint);
            canvas.drawCircle(cx, cy, 25, bossDetailPaint2);
        }
    }
    
    float flameSize = 30 + 15 * (float)Math.sin(System.currentTimeMillis() * 0.005f);
    bossDetailPaint2.setColor(Color.argb((int)(200 * alpha), 255, 100, 0));
    canvas.drawRect(cx - 20, cy + 55, cx + 20, cy + 55 + flameSize, bossDetailPaint2);
    bossDetailPaint2.setColor(Color.argb((int)(150 * alpha), 255, 200, 50));
    canvas.drawRect(cx - 12, cy + 55 + flameSize * 0.4f, cx + 12, cy + 55 + flameSize * 0.8f, bossDetailPaint2);
    
    if (currentBoss != null) {
        for (Bullet b : bossBullets) {
            canvas.drawCircle(b.x, b.y, 10, bossBulletPaint);
        }
    }
    
    // 恢复画笔透明度
    bossPaint.setAlpha(255);
    bossDetailPaint1.setAlpha(255);
    bossDetailPaint2.setAlpha(255);
    bossGlowPaint.setAlpha(80);
    bossBulletPaint.setAlpha(255);
    
    canvas.restore();

    // ---- 如果开启碰撞箱显示，绘制碰撞箱 ----
    if (showHitboxes && currentBoss != null) {
        Paint hitboxPaint = new Paint();
        hitboxPaint.setStyle(Paint.Style.STROKE);
        hitboxPaint.setStrokeWidth(3);
        hitboxPaint.setColor(Color.argb(200, 255, 200, 0));
        hitboxPaint.setAntiAlias(true);
        canvas.drawCircle(currentBoss.x, currentBoss.y, 50, hitboxPaint);
        hitboxPaint.setStyle(Paint.Style.FILL);
        hitboxPaint.setColor(Color.RED);
        canvas.drawCircle(currentBoss.x, currentBoss.y, 4, hitboxPaint);
    }
}

    private void drawBossHealth(Canvas canvas) {
        if (currentBoss == null || !currentBoss.isAlive) return;
        int barWidth = 400, barHeight = 20, left = (screenWidth - barWidth) / 2, top = 220;
        canvas.drawRect(left, top, left + barWidth, top + barHeight, bossHealthBgPaint);
        float ratio = (float) currentBoss.hp / currentBoss.maxHp;
        int fillWidth = (int)(barWidth * ratio);
        bossHealthPaint.setColor(ratio > 0.5f ? Color.GREEN : (ratio > 0.25f ? Color.YELLOW : Color.RED));
        canvas.drawRect(left, top, left + fillWidth, top + barHeight, bossHealthPaint);
        Paint borderPaint = new Paint();
        borderPaint.setColor(Color.WHITE);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(2);
        canvas.drawRect(left, top, left + barWidth, top + barHeight, borderPaint);
        textPaint.setTextSize(25);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("Boss HP: " + currentBoss.hp + "/" + currentBoss.maxHp, screenWidth / 2, top - 10, textPaint);
    }

    private void updatePlayerRect() {
        int halfW = playerWidth / 2, halfH = playerHeight / 2;
        playerRect.set((int)(playerX - halfW), (int)(playerY - halfH),
                (int)(playerX + halfW), (int)(playerY + halfH));
    }

    // ========== 对话框 ==========
    private void showSpeedDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("自定义移动速度");
        final EditText input = new EditText(getContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setText(String.valueOf(playerSpeed));
        builder.setMessage("当前速度: " + playerSpeed + "\n默认: 384\n范围: 50 ~ 2000");
        builder.setView(input);
        builder.setPositiveButton("确定", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                try {
                    float val = Float.parseFloat(input.getText().toString());
                    if (val < 50) val = 50;
                    if (val > 2000) val = 2000;
                    playerSpeed = val;
                    Toast.makeText(getContext(), "移动速度已设置为 " + playerSpeed, Toast.LENGTH_SHORT).show();
                } catch (NumberFormatException e) {
                    Toast.makeText(getContext(), "请输入有效数字", Toast.LENGTH_SHORT).show();
                }
                resumeGameAfterDialog();
            }
        });
        builder.setNegativeButton("取消", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                resumeGameAfterDialog();
            }
        });
        builder.setOnCancelListener(new DialogInterface.OnCancelListener() {
            @Override
            public void onCancel(DialogInterface dialog) {
                resumeGameAfterDialog();
            }
        });
        builder.show();
    }

    private void showCustomSpeedDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("自定义移动速度");
        final EditText input = new EditText(getContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setText(String.valueOf(playerSpeed));
        builder.setMessage("当前速度: " + playerSpeed + "\n默认: 384\n范围: 50 ~ 2000");
        builder.setView(input);
        builder.setPositiveButton("确定", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                try {
                    float val = Float.parseFloat(input.getText().toString());
                    if (val < 50) val = 50;
                    if (val > 2000) val = 2000;
                    playerSpeed = val;
                    Toast.makeText(getContext(), "移动速度已设置为 " + playerSpeed, Toast.LENGTH_SHORT).show();
                } catch (NumberFormatException e) {
                    Toast.makeText(getContext(), "请输入有效数字", Toast.LENGTH_SHORT).show();
                }
                resumeGameAfterDialog();
            }
        });
        builder.setNegativeButton("取消", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                resumeGameAfterDialog();
            }
        });
        builder.setOnCancelListener(new DialogInterface.OnCancelListener() {
            @Override
            public void onCancel(DialogInterface dialog) {
                resumeGameAfterDialog();
            }
        });
        builder.show();
    }

    private void showSetScoreDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("设置最高分");
        final EditText input = new EditText(getContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(String.valueOf(highScore));
        builder.setView(input);
        builder.setPositiveButton("确定", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                try {
                    int newScore = Integer.parseInt(input.getText().toString());
                    if (newScore < 0) newScore = 0;
                    highScore = newScore;
                    prefs.edit().putInt(KEY_HIGH_SCORE, highScore).commit();
                    Toast.makeText(getContext(), "最高分已设置为 " + highScore, Toast.LENGTH_SHORT).show();
                } catch (NumberFormatException e) {
                    Toast.makeText(getContext(), "请输入有效数字", Toast.LENGTH_SHORT).show();
                }
                resumeGameAfterDialog();
            }
        });
        builder.setNegativeButton("取消", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                resumeGameAfterDialog();
            }
        });
        builder.setOnCancelListener(new DialogInterface.OnCancelListener() {
            @Override
            public void onCancel(DialogInterface dialog) {
                resumeGameAfterDialog();
            }
        });
        builder.show();
    }

    private void showTimeInputDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("设置时间（秒）");
        final EditText input = new EditText(getContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(String.valueOf(timeLimit));
        builder.setView(input);
        builder.setPositiveButton("确定", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface dialog, int which) {
                try { int val = Integer.parseInt(input.getText().toString()); if (val < 5) val = 5; if (val > 600) val = 600; timeLimit = val; Toast.makeText(getContext(), "时间设置为 " + timeLimit + " 秒", Toast.LENGTH_SHORT).show(); }
                catch (NumberFormatException e) { Toast.makeText(getContext(), "请输入有效数字", Toast.LENGTH_SHORT).show(); }
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    private void showScoreInputDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("设置目标分数");
        final EditText input = new EditText(getContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(String.valueOf(targetScore));
        builder.setView(input);
        builder.setPositiveButton("确定", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface dialog, int which) {
                try { int val = Integer.parseInt(input.getText().toString()); if (val < 10) val = 10; if (val > 999999) val = 999999; targetScore = val; Toast.makeText(getContext(), "目标分数设置为 " + targetScore, Toast.LENGTH_SHORT).show(); }
                catch (NumberFormatException e) { Toast.makeText(getContext(), "请输入有效数字", Toast.LENGTH_SHORT).show(); }
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    private void summonBossDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("召唤Boss");
        builder.setMessage("请输入Boss类型 (0-4):\n0: 旋转型  1: 十字型  2: 三角型  3: 菱形  4: 六边形");
        final EditText input = new EditText(getContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("0~4");
        builder.setView(input);
        builder.setPositiveButton("召唤", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                try {
                    int type = Integer.parseInt(input.getText().toString());
                    if (type < 0 || type > 4) type = 0;
                    if (bossActive) {
                        Toast.makeText(getContext(), "已有Boss存在", Toast.LENGTH_SHORT).show();
                        resumeGameAfterDialog();
                        return;
                    }
                    float x = screenWidth / 2f, y = -100;
                    currentBoss = new Boss(x, y, type, screenWidth, screenHeight);
                    int hp = Math.min(bossHpBase, 500);
                    currentBoss.hp = hp;
                    currentBoss.maxHp = hp;
                    bossActive = true;
                    String[] names = {"旋转型", "十字型", "三角型", "菱形", "六边形"};
                    Toast.makeText(getContext(), "Boss " + names[type] + " 已召唤！", Toast.LENGTH_SHORT).show();
                } catch (NumberFormatException e) {
                    Toast.makeText(getContext(), "请输入有效数字", Toast.LENGTH_SHORT).show();
                }
                resumeGameAfterDialog();
            }
        });
        builder.setNegativeButton("取消", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                resumeGameAfterDialog();
            }
        });
        builder.setOnCancelListener(new DialogInterface.OnCancelListener() {
            @Override
            public void onCancel(DialogInterface dialog) {
                resumeGameAfterDialog();
            }
        });
        builder.show();
    }

    private void getPowerUpDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("获得指定道具");
        builder.setMessage("请输入道具类型 (0-4):\n0: 火力  1: 护盾  2: 双倍积分  3: 加速  4: 全屏清除");
        final EditText input = new EditText(getContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("0~4");
        builder.setView(input);
        builder.setPositiveButton("获得", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                try {
                    int type = Integer.parseInt(input.getText().toString());
                    if (type < 0 || type > 4) type = 0;
                    if (type == 0) fireRateLevel = Math.min(3, fireRateLevel + 1);
                    else if (type == 1) { hasShield = true; shieldTimer = 5f; }
                    else if (type == 2) { doubleScoreActive = true; doubleScoreTimer = 5f; }
                    else if (type == 3) { speedUpActive = true; speedUpTimer = 5f; playerSpeed = 600f; }
                    else if (type == 4) {
                        startClearEffect();
                        score += 50;
                        achievementToasts.add(new AchievementToast("💥 全屏清除！", 120));
                    }
                    sessionPickups++;
                    checkAchievement(Achievement.COLLECT_50, sessionPickups);
                    checkAchievement(Achievement.COLLECT_100, sessionPickups);
                    checkAchievement(Achievement.COLLECT_200, sessionPickups);
                    checkAchievement(Achievement.COLLECT_500, sessionPickups);
                    checkAchievement(Achievement.COLLECT_1000, sessionPickups);
                    if (!powerupTypesCollected[type]) {
                        powerupTypesCollected[type] = true;
                        powerupTypesCount++;
                        if (powerupTypesCount >= 5) {
                            checkAchievement(Achievement.ALL_POWERUPS, 1);
                        }
                    }
                    playSound(soundPickup);
                    String[] names = {"火力", "护盾", "双倍积分", "加速", "全屏清除"};
                    Toast.makeText(getContext(), "获得道具: " + names[type], Toast.LENGTH_SHORT).show();
                } catch (NumberFormatException e) {
                    Toast.makeText(getContext(), "请输入有效数字", Toast.LENGTH_SHORT).show();
                }
                resumeGameAfterDialog();
            }
        });
        builder.setNegativeButton("取消", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                resumeGameAfterDialog();
            }
        });
        builder.setOnCancelListener(new DialogInterface.OnCancelListener() {
            @Override
            public void onCancel(DialogInterface dialog) {
                resumeGameAfterDialog();
            }
        });
        builder.show();
    }

    // ========== 触摸事件 ==========
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX(), y = event.getY();
        int action = event.getActionMasked();

        // 模式选择窗口
        if (modeSelectionVisible) {
            if (action == MotionEvent.ACTION_DOWN) {
                if (modeClassicRect.contains((int)x, (int)y)) {
                    btnScaleMap.put("modeClassicBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("modeClassicBtn");
                            selectedMode = GameMode.CLASSIC;
                        }
                    }, 150);
                    return true;
                }
                if (modeTimedRect.contains((int)x, (int)y)) {
                    btnScaleMap.put("modeTimedBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("modeTimedBtn");
                            selectedMode = GameMode.TIMED;
                            showTimeInputDialog();
                        }
                    }, 150);
                    return true;
                }
                if (modeScoreRect.contains((int)x, (int)y)) {
                    btnScaleMap.put("modeScoreBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("modeScoreBtn");
                            selectedMode = GameMode.SCORE;
                            showScoreInputDialog();
                        }
                    }, 150);
                    return true;
                }
                if (modeFreeRect.contains((int)x, (int)y)) {
                    btnScaleMap.put("modeFreeBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("modeFreeBtn");
                            selectedMode = GameMode.FREE;
                        }
                    }, 150);
                    return true;
                }
                if (modeStartBtnRect.contains((int)x, (int)y)) {
                    btnScaleMap.put("modeStartBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("modeStartBtn");
                            targetModeAlpha = 0f;
                            mainHandler.postDelayed(new Runnable() {
                                @Override public void run() {
                                    modeSelectionVisible = false;
                                    startGameWithMode(selectedMode);
                                }
                            }, 200);
                        }
                    }, 150);
                    return true;
                }
                if (modeCloseBtnRect.contains((int)x, (int)y)) {
                    btnScaleMap.put("modeCloseBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("modeCloseBtn");
                            targetModeAlpha = 0f;
                            modeSelectionVisible = false;
                        }
                    }, 150);
                    return true;
                }
            }
            return true;
        }
        // 设置窗口
        if (settingsWindowVisible) {
            if (action == MotionEvent.ACTION_DOWN) {
                if (settingsParticleRect.contains((int)x, (int)y)) {
                    btnScaleMap.put("settingsParticleBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("settingsParticleBtn");
                            particleEffectsEnabled = !particleEffectsEnabled;
                        }
                    }, 150);
                    return true;
                }
                if (settingsCheatRect.contains((int)x, (int)y)) {
                    btnScaleMap.put("settingsCheatBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("settingsCheatBtn");
                            cheatMenuEnabled = !cheatMenuEnabled;
                        }
                    }, 150);
                    return true;
                }
                if (settingsClearRect.contains((int)x, (int)y)) {
                    btnScaleMap.put("settingsClearBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("settingsClearBtn");
                            new AlertDialog.Builder(getContext())
                                .setTitle("清除所有数据")
                                .setMessage("确定要清除所有游戏数据吗？（包括最高分和成就）")
                                .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface dialog, int which) {
                                        prefs.edit().clear().commit();
                                        achievePrefs.edit().clear().commit();
                                        highScore = 0;
                                        loadAchievementStatus();
                                        Toast.makeText(getContext(), "数据已清除", Toast.LENGTH_SHORT).show();
                                    }
                                })
                                .setNegativeButton("取消", null)
                                .show();
                        }
                    }, 150);
                    return true;
                }
                if (settingsAboutRect.contains((int)x, (int)y)) {
                    btnScaleMap.put("settingsAboutBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("settingsAboutBtn");
                            targetSettingsAlpha = 0f;
                            settingsWindowVisible = false;
                            aboutWindowVisible = true;
                            targetAboutAlpha = 1f;
                        }
                    }, 150);
                    return true;
                }
                if (settingsHitboxRect.contains((int)x, (int)y)) {
                    btnScaleMap.put("settingsHitboxBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("settingsHitboxBtn");
                            showHitboxes = !showHitboxes;
                        }
                    }, 150);
                    return true;
                }
                if (settingsCloseRect.contains((int)x, (int)y)) {
                    btnScaleMap.put("settingsCloseBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("settingsCloseBtn");
                            targetSettingsAlpha = 0f;
                            settingsWindowVisible = false;
                        }
                    }, 150);
                    return true;
                }
            }
            return true;
        }
        // 关于窗口
        if (aboutWindowVisible) {
            switch (action) {
                case MotionEvent.ACTION_DOWN:
                    if (aboutCloseBtnBounds.contains((int)x, (int)y)) {
                        btnScaleMap.put("aboutCloseBtn", BTN_PRESS_SCALE);
                        mainHandler.postDelayed(new Runnable() {
                            @Override public void run() {
                                btnScaleMap.remove("aboutCloseBtn");
                                targetAboutAlpha = 0f;
                                aboutWindowVisible = false;
                            }
                        }, 150);
                        return true;
                    }
                    if (aboutTitleBarBounds.contains((int)x, (int)y)) {
                        isDraggingAbout = true;
                        dragAboutOffsetX = x - aboutWindowBounds.left;
                        dragAboutOffsetY = y - aboutWindowBounds.top;
                        return true;
                    }
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (isDraggingAbout) {
                        int newLeft = (int)(x - dragAboutOffsetX);
                        int newTop = (int)(y - dragAboutOffsetY);
                        int newRight = newLeft + aboutWindowBounds.width();
                        int newBottom = newTop + aboutWindowBounds.height();
                        if (newLeft < 0) newLeft = 0;
                        if (newTop < 0) newTop = 0;
                        if (newRight > screenWidth) newRight = screenWidth;
                        if (newBottom > screenHeight) newBottom = screenHeight;
                        aboutWindowBounds.set(newLeft, newTop, newRight, newBottom);
                        aboutTitleBarBounds.set(newLeft, newTop, newRight, newTop + 40);
                        int closeSize = 30;
                        aboutCloseBtnBounds.set(newRight - closeSize - 8, newTop + 5, newRight - 8, newTop + 5 + closeSize);
                        return true;
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    isDraggingAbout = false;
                    break;
            }
            return true;
        }
        // 统计窗口
        if (statsWindowVisible) {
            if (action == MotionEvent.ACTION_DOWN && statsCloseBtnBounds.contains((int)x, (int)y)) {
                btnScaleMap.put("statsCloseBtn", BTN_PRESS_SCALE);
                mainHandler.postDelayed(new Runnable() {
                    @Override public void run() {
                        btnScaleMap.remove("statsCloseBtn");
                        targetStatsAlpha = 0f;
                        statsWindowVisible = false;
                    }
                }, 150);
                return true;
            }
            return true;
        }
        // 成就窗口
        if (achievementWindowVisible) {
            if (action == MotionEvent.ACTION_DOWN && achievementCloseBtnBounds.contains((int)x, (int)y)) {
                btnScaleMap.put("achieveCloseBtn", BTN_PRESS_SCALE);
                mainHandler.postDelayed(new Runnable() {
                    @Override public void run() {
                        btnScaleMap.remove("achieveCloseBtn");
                        targetAchieveAlpha = 0f;
                        achievementWindowVisible = false;
                    }
                }, 150);
                return true;
            }
            return true;
        }

        // ========== 主菜单 ==========
        if (appState == AppState.MENU) {
            if (action == MotionEvent.ACTION_DOWN) {
                if (settingsBtnRect.contains((int)x, (int)y)) {
                    btnScaleMap.put("settingsBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("settingsBtn");
                            settingsWindowVisible = true;
                            targetSettingsAlpha = 1f;
                        }
                    }, 150);
                    return true;
                }
                if (startBtnBounds.contains((int)x, (int)y)) {
                    btnScaleMap.put("startBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("startBtn");
                            modeSelectionVisible = true;
                            targetModeAlpha = 1f;
                            selectedMode = GameMode.CLASSIC;
                        }
                    }, 150);
                    return true;
                }
                if (statsBtnBounds.contains((int)x, (int)y)) {
                    btnScaleMap.put("statsBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("statsBtn");
                            statsWindowVisible = true;
                            targetStatsAlpha = 1f;
                        }
                    }, 150);
                    return true;
                }
                if (achievementBtnBounds.contains((int)x, (int)y)) {
                    btnScaleMap.put("achieveBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("achieveBtn");
                            achievementWindowVisible = true;
                            targetAchieveAlpha = 1f;
                        }
                    }, 150);
                    return true;
                }
                if (exitBtnBounds.contains((int)x, (int)y)) {
                    btnScaleMap.put("exitBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("exitBtn");
                            saveStats();
                            System.exit(0);
                        }
                    }, 150);
                    return true;
                }
            }
            return true;
        }

        // 暂停
        if (appState == AppState.PAUSED) {
            if (action == MotionEvent.ACTION_DOWN) {
                if (settingsBtnRect.contains((int)x, (int)y)) {
                    btnScaleMap.put("settingsBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("settingsBtn");
                            settingsWindowVisible = true;
                            targetSettingsAlpha = 1f;
                        }
                    }, 150);
                    return true;
                }
                if (resumeBtnBounds.contains((int)x, (int)y)) {
                    btnScaleMap.put("resumeBtn", BTN_PRESS_SCALE);
                    targetPauseAlpha = 0f;
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("resumeBtn");
                            appState = AppState.PLAYING;
                            isPausing = false;
                            pauseStartTime = 0;
                        }
                    }, 200);
                    return true;
                }
                if (achievementPauseBtnBounds.contains((int)x, (int)y)) {
                    btnScaleMap.put("achievePauseBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("achievePauseBtn");
                            achievementWindowVisible = true;
                            targetAchieveAlpha = 1f;
                        }
                    }, 150);
                    return true;
                }
                if (menuBtnBounds.contains((int)x, (int)y)) {
                    btnScaleMap.put("menuBtn", BTN_PRESS_SCALE);
                    targetPauseAlpha = 0f;
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("menuBtn");
                            appState = AppState.MENU;
                            isPausing = false;
                            pauseStartTime = 0;
                            goToMenu();
                        }
                    }, 200);
                    return true;
                }
                if (quitBtnBounds.contains((int)x, (int)y)) {
                    btnScaleMap.put("quitBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("quitBtn");
                            saveStats();
                            System.exit(0);
                        }
                    }, 150);
                    return true;
                }
            }
            return true;
        }

        // 游戏结束
        if (appState == AppState.GAME_OVER) {
            if (action == MotionEvent.ACTION_DOWN) {
                if (restartBtnBounds.contains((int)x, (int)y)) {
                    btnScaleMap.put("restartBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("restartBtn");
                            startGameWithMode(currentMode);
                        }
                    }, 150);
                    return true;
                }
                if (menuEndBtnBounds.contains((int)x, (int)y)) {
                    btnScaleMap.put("menuEndBtn", BTN_PRESS_SCALE);
                    mainHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            btnScaleMap.remove("menuEndBtn");
                            goToMenu();
                        }
                    }, 150);
                    return true;
                }
            }
            return true;
        }

        // 游戏进行中
        if (appState == AppState.PLAYING) {
            // 作弊菜单
            if (cheatMenuEnabled && showMenu) {
                if (action == MotionEvent.ACTION_DOWN) {
                    if (invincibleBtnRect.contains((int)x, (int)y)) {
                        btnScaleMap.put("invincibleBtn", BTN_PRESS_SCALE);
                        mainHandler.postDelayed(new Runnable() {
                            @Override public void run() {
                                btnScaleMap.remove("invincibleBtn");
                                isInvincible = !isInvincible;
                            }
                        }, 150);
                        return true;
                    }
                    if (fullRowBtnRect.contains((int)x, (int)y)) {
                        btnScaleMap.put("fullRowBtn", BTN_PRESS_SCALE);
                        mainHandler.postDelayed(new Runnable() {
                            @Override public void run() {
                                btnScaleMap.remove("fullRowBtn");
                                isFullRow = !isFullRow;
                            }
                        }, 150);
                        return true;
                    }
                    if (setScoreBtnRect.contains((int)x, (int)y)) {
                        btnScaleMap.put("setScoreBtn", BTN_PRESS_SCALE);
                        mainHandler.postDelayed(new Runnable() {
                            @Override public void run() {
                                btnScaleMap.remove("setScoreBtn");
                                pauseGameForDialog();
                                showSetScoreDialog();
                            }
                        }, 150);
                        return true;
                    }
                    if (superFastBtnRect.contains((int)x, (int)y)) {
                        btnScaleMap.put("superFastBtn", BTN_PRESS_SCALE);
                        mainHandler.postDelayed(new Runnable() {
                            @Override public void run() {
                                btnScaleMap.remove("superFastBtn");
                                isSuperFast = !isSuperFast;
                            }
                        }, 150);
                        return true;
                    }
                    if (speedBtnRect.contains((int)x, (int)y)) {
                        btnScaleMap.put("speedBtn", BTN_PRESS_SCALE);
                        mainHandler.postDelayed(new Runnable() {
                            @Override public void run() {
                                btnScaleMap.remove("speedBtn");
                                pauseGameForDialog();
                                showGameSpeedDialog();
                            }
                        }, 150);
                        return true;
                    }
                    if (unlockAchieveBtnRect.contains((int)x, (int)y)) {
                        btnScaleMap.put("unlockAchieveBtn", BTN_PRESS_SCALE);
                        mainHandler.postDelayed(new Runnable() {
                            @Override public void run() {
                                btnScaleMap.remove("unlockAchieveBtn");
                                unlockAllAchievements();
                            }
                        }, 150);
                        return true;
                    }
                    if (clearAllEnemiesBtnRect.contains((int)x, (int)y)) {
                        btnScaleMap.put("clearEnemiesBtn", BTN_PRESS_SCALE);
                        mainHandler.postDelayed(new Runnable() {
                            @Override public void run() {
                                btnScaleMap.remove("clearEnemiesBtn");
                                startClearEffect();
                                mainHandler.post(new Runnable() {
                                    @Override public void run() {
                                        Toast.makeText(getContext(), "已清除所有敌人！3秒内不再生成", Toast.LENGTH_SHORT).show();
                                    }
                                });
                            }
                        }, 150);
                        return true;
                    }
                    if (summonBossBtnRect.contains((int)x, (int)y)) {
                        btnScaleMap.put("summonBossBtn", BTN_PRESS_SCALE);
                        mainHandler.postDelayed(new Runnable() {
                            @Override public void run() {
                                btnScaleMap.remove("summonBossBtn");
                                pauseGameForDialog();
                                summonBossDialog();
                            }
                        }, 150);
                        return true;
                    }
                    if (getPowerUpBtnRect.contains((int)x, (int)y)) {
                        btnScaleMap.put("getPowerUpBtn", BTN_PRESS_SCALE);
                        mainHandler.postDelayed(new Runnable() {
                            @Override public void run() {
                                btnScaleMap.remove("getPowerUpBtn");
                                pauseGameForDialog();
                                getPowerUpDialog();
                            }
                        }, 150);
                        return true;
                    }
                    if (customSpeedBtnRect.contains((int)x, (int)y)) {
                        btnScaleMap.put("customSpeedBtn", BTN_PRESS_SCALE);
                        mainHandler.postDelayed(new Runnable() {
                            @Override public void run() {
                                btnScaleMap.remove("customSpeedBtn");
                                pauseGameForDialog();
                                showCustomSpeedDialog();
                            }
                        }, 150);
                        return true;
                    }
                    if (minimizeBtnRect.contains((int)x, (int)y)) {
                        btnScaleMap.put("minimizeBtn", BTN_PRESS_SCALE);
                        mainHandler.postDelayed(new Runnable() {
                            @Override public void run() {
                                btnScaleMap.remove("minimizeBtn");
                                showMenu = false;
                            }
                        }, 150);
                        return true;
                    }
                    if (menuPanelRect.contains((int)x, (int)y) &&
                        !invincibleBtnRect.contains((int)x, (int)y) &&
                        !fullRowBtnRect.contains((int)x, (int)y) &&
                        !setScoreBtnRect.contains((int)x, (int)y) &&
                        !superFastBtnRect.contains((int)x, (int)y) &&
                        !speedBtnRect.contains((int)x, (int)y) &&
                        !unlockAchieveBtnRect.contains((int)x, (int)y) &&
                        !clearAllEnemiesBtnRect.contains((int)x, (int)y) &&
                        !summonBossBtnRect.contains((int)x, (int)y) &&
                        !getPowerUpBtnRect.contains((int)x, (int)y) &&
                        !customSpeedBtnRect.contains((int)x, (int)y) &&
                        !minimizeBtnRect.contains((int)x, (int)y)) {
                        isDraggingPanel = true;
                        dragPanelOffsetX = x - menuPanelRect.left;
                        dragPanelOffsetY = y - menuPanelRect.top;
                        return true;
                    }
                    if (menuPanelRect.contains((int)x, (int)y)) return true;
                }
                if (isDraggingPanel && action == MotionEvent.ACTION_MOVE) {
                    int newLeft = (int)(x - dragPanelOffsetX);
                    int newTop = (int)(y - dragPanelOffsetY);
                    int newRight = newLeft + menuPanelRect.width();
                    int newBottom = newTop + menuPanelRect.height();
                    if (newLeft < 0) newLeft = 0;
                    if (newTop < 0) newTop = 0;
                    if (newRight > screenWidth) newRight = screenWidth;
                    if (newBottom > screenHeight) newBottom = screenHeight;
                    menuPanelRect.set(newLeft, newTop, newRight, newBottom);
                    int btnX = menuPanelRect.left + 20;
                    int btnY = menuPanelRect.top + 30;
                    int btnW2 = menuPanelRect.width() - 40;
                    int btnH2 = 40;
                    int gap = 8;
                    invincibleBtnRect.set(btnX, btnY, btnX + btnW2, btnY + btnH2);
                    int btnY2 = btnY + btnH2 + gap;
                    fullRowBtnRect.set(btnX, btnY2, btnX + btnW2, btnY2 + btnH2);
                    int btnY3 = btnY2 + btnH2 + gap;
                    setScoreBtnRect.set(btnX, btnY3, btnX + btnW2, btnY3 + btnH2);
                    int btnY4 = btnY3 + btnH2 + gap;
                    superFastBtnRect.set(btnX, btnY4, btnX + btnW2, btnY4 + btnH2);
                    int btnY5 = btnY4 + btnH2 + gap;
                    speedBtnRect.set(btnX, btnY5, btnX + btnW2, btnY5 + btnH2);
                    int btnY6 = btnY5 + btnH2 + gap;
                    unlockAchieveBtnRect.set(btnX, btnY6, btnX + btnW2, btnY6 + btnH2);
                    int btnY7 = btnY6 + btnH2 + gap;
                    clearAllEnemiesBtnRect.set(btnX, btnY7, btnX + btnW2, btnY7 + btnH2);
                    int btnY8 = btnY7 + btnH2 + gap;
                    summonBossBtnRect.set(btnX, btnY8, btnX + btnW2, btnY8 + btnH2);
                    int btnY9 = btnY8 + btnH2 + gap;
                    getPowerUpBtnRect.set(btnX, btnY9, btnX + btnW2, btnY9 + btnH2);
                    int btnY10 = btnY9 + btnH2 + gap;
                    customSpeedBtnRect.set(btnX, btnY10, btnX + btnW2, btnY10 + btnH2);
                    int minSize = 40;
                    int minX = menuPanelRect.right - minSize - 10;
                    int minY = menuPanelRect.bottom - minSize - 10;
                    minimizeBtnRect.set(minX, minY, minX + minSize, minY + minSize);
                    return true;
                }
                if ((action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) && isDraggingPanel) {
                    isDraggingPanel = false;
                    return true;
                }
            }

            // 齿轮图标拖拽
            if (cheatMenuEnabled) {
                if (action == MotionEvent.ACTION_DOWN && menuIconRect.contains((int)x, (int)y)) {
                    isIconClicked = true;
                    iconDownX = x;
                    iconDownY = y;
                    return true;
                }
                if (action == MotionEvent.ACTION_MOVE && isIconClicked) {
                    float dx = x - iconDownX, dy = y - iconDownY;
                    if (Math.sqrt(dx*dx + dy*dy) > 10) {
                        isDraggingIcon = true;
                        isIconClicked = false;
                        dragIconOffsetX = x - menuIconRect.left;
                        dragIconOffsetY = y - menuIconRect.top;
                    }
                    return true;
                }
                if (action == MotionEvent.ACTION_MOVE && isDraggingIcon) {
                    int newLeft = (int)(x - dragIconOffsetX);
                    int newTop = (int)(y - dragIconOffsetY);
                    int newRight = newLeft + menuIconRect.width();
                    int newBottom = newTop + menuIconRect.height();
                    if (newLeft < 0) newLeft = 0;
                    if (newTop < 0) newTop = 0;
                    if (newRight > screenWidth) newRight = screenWidth;
                    if (newBottom > screenHeight) newBottom = screenHeight;
                    menuIconRect.set(newLeft, newTop, newRight, newBottom);
                    return true;
                }
                if ((action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)) {
                    if (isIconClicked) {
                        showMenu = !showMenu;
                        if (showMenu) {
                            int panelW = 200, panelH = 550;
                            int panelX = menuIconRect.left - panelW + menuIconRect.width();
                            int panelY = menuIconRect.top - panelH + menuIconRect.height();
                            menuPanelRect.set(panelX, panelY, panelX + panelW, panelY + panelH);
                            int btnX = menuPanelRect.left + 20;
                            int btnY = menuPanelRect.top + 30;
                            int btnW2 = menuPanelRect.width() - 40;
                            int btnH2 = 40;
                            int gap = 8;
                            invincibleBtnRect.set(btnX, btnY, btnX + btnW2, btnY + btnH2);
                            int btnY2 = btnY + btnH2 + gap;
                            fullRowBtnRect.set(btnX, btnY2, btnX + btnW2, btnY2 + btnH2);
                            int btnY3 = btnY2 + btnH2 + gap;
                            setScoreBtnRect.set(btnX, btnY3, btnX + btnW2, btnY3 + btnH2);
                            int btnY4 = btnY3 + btnH2 + gap;
                            superFastBtnRect.set(btnX, btnY4, btnX + btnW2, btnY4 + btnH2);
                            int btnY5 = btnY4 + btnH2 + gap;
                            speedBtnRect.set(btnX, btnY5, btnX + btnW2, btnY5 + btnH2);
                            int btnY6 = btnY5 + btnH2 + gap;
                            unlockAchieveBtnRect.set(btnX, btnY6, btnX + btnW2, btnY6 + btnH2);
                            int btnY7 = btnY6 + btnH2 + gap;
                            clearAllEnemiesBtnRect.set(btnX, btnY7, btnX + btnW2, btnY7 + btnH2);
                            int btnY8 = btnY7 + btnH2 + gap;
                            summonBossBtnRect.set(btnX, btnY8, btnX + btnW2, btnY8 + btnH2);
                            int btnY9 = btnY8 + btnH2 + gap;
                            getPowerUpBtnRect.set(btnX, btnY9, btnX + btnW2, btnY9 + btnH2);
                            int btnY10 = btnY9 + btnH2 + gap;
                            customSpeedBtnRect.set(btnX, btnY10, btnX + btnW2, btnY10 + btnH2);
                            int minSize = 40;
                            int minX = menuPanelRect.right - minSize - 10;
                            int minY = menuPanelRect.bottom - minSize - 10;
                            minimizeBtnRect.set(minX, minY, minX + minSize, minY + minSize);
                        }
                        isIconClicked = false;
                        return true;
                    }
                    if (isDraggingIcon) {
                        isDraggingIcon = false;
                        return true;
                    }
                }
            }

            // 摇杆和暂停
            if (!showMenu || !menuPanelRect.contains((int)x, (int)y)) {
                if (action == MotionEvent.ACTION_DOWN) {
                    if (pauseBtnBounds.contains((int)x, (int)y)) {
                        btnScaleMap.put("pauseBtn", BTN_PRESS_SCALE);
                        targetPauseAlpha = 1f;
                        isPausing = true;
                        appState = AppState.PAUSED;
                        mainHandler.postDelayed(new Runnable() {
                            @Override public void run() {
                                btnScaleMap.remove("pauseBtn");
                            }
                        }, 150);
                        return true;
                    }
                    joystickCenter.set(x, y);
                    joystickTouch.set(x, y);
                    joystickActive = true;
                    dx = dy = 0;
                    return true;
                } else if (action == MotionEvent.ACTION_MOVE) {
                    if (!joystickActive) return true;
                    joystickTouch.set(x, y);
                    float deltaX = x - joystickCenter.x;
                    float deltaY = y - joystickCenter.y;
                    float distance = (float) Math.sqrt(deltaX * deltaX + deltaY * deltaY);
                    if (distance > joystickMaxRadius) {
                        deltaX = deltaX / distance * joystickMaxRadius;
                        deltaY = deltaY / distance * joystickMaxRadius;
                        distance = joystickMaxRadius;
                    }
                    if (distance > 1) {
                        dx = deltaX / joystickMaxRadius;
                        dy = deltaY / joystickMaxRadius;
                    } else {
                        dx = dy = 0;
                    }
                    return true;
                } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    joystickActive = false;
                    dx = dy = 0;
                    return true;
                }
            }
            return true;
        }
        return true;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (appState == AppState.PLAYING) { appState = AppState.PAUSED; return true; }
            if (appState == AppState.PAUSED || appState == AppState.DYING || appState == AppState.GAME_OVER) { goToMenu(); return true; }
            if (appState == AppState.MENU) { saveStats(); System.exit(0); return true; }
            return super.onKeyDown(keyCode, event);
        }
        return super.onKeyDown(keyCode, event);
    }

    private void startGameWithMode(GameMode mode) {
        currentMode = mode;
        startGame();
        if (mode == GameMode.TIMED || mode == GameMode.SCORE) startTime = System.currentTimeMillis();
    }

    private void startGame() {
        saveStats();
        appState = AppState.PLAYING;
        playerVisible = true;
        playerX = screenWidth / 2f;
        playerY = screenHeight - 150;
        updatePlayerRect();
        enemies.clear();
        bullets.clear();
        bossBullets.clear();
        enemyBullets.clear();
        explosions.clear();
        powerUps.clear();
        currentBoss = null;
        bossActive = false;
        lastBossTime = System.currentTimeMillis();
        pauseAccumulatedTime = 0;
        pauseStartTime = 0;
        bossAppearing = false;
        bossAppearTimer = 0f;
        bossAppearScale = 0f;
        bossAppearFlash = false;
        score = 0;
        shootTimer = 0f;
        spawnTimer = 0f;
        meteorTimer = 0f;
        powerUpTimer = 0f;
        shieldTimer = 0f;
        doubleScoreTimer = 0f;
        speedUpTimer = 0f;
        joystickActive = false;
        dx = 0;
        dy = 0;
        playerExplosion = null;
        fireRateLevel = 1;
        hasShield = false;
        doubleScoreActive = false;
        speedUpActive = false;
        difficultyLevel = 1;
        enemySpeedBase = 288f;
        spawnIntervalBase = 1.17f;
        showMenu = false;
        isInvincible = false;
        isFullRow = false;
        isSuperFast = false;
        sessionKills = 0;
        sessionBossKills = 0;
        sessionPickups = 0;
        achievementToasts.clear();
        highScoreToasts.clear();
        bossRewardTimer = 0;
        bossRewardMessage = "";
        bossHpBase = 300;
        gameWin = false;
        isTimeout = false;
        gameSpeed = 1.0f;
        settingsWindowVisible = false;
        bossReminderShown = false;
        sessionStartTime = System.currentTimeMillis();
        totalGamesAllTime++;
        statsPrefs.edit().putInt(KEY_TOTAL_GAMES, totalGamesAllTime).commit();
        lastUpdateTime = System.currentTimeMillis();
        settingsAlpha = targetSettingsAlpha = 0f;
        modeAlpha = targetModeAlpha = 0f;
        statsAlpha = targetStatsAlpha = 0f;
        achieveAlpha = targetAchieveAlpha = 0f;
        aboutAlpha = targetAboutAlpha = 0f;
        pauseAlpha = targetPauseAlpha = 0f;
        isPausing = false;
        settingsContentVisible = false;
        modeContentVisible = false;
        statsContentVisible = false;
        achieveContentVisible = false;
        aboutContentVisible = false;
        btnScaleMap.clear();
        isClearing = false;
        powerupTypesCollected = new boolean[5];
        powerupTypesCount = 0;
        showHitboxes = false;
        isDialogPaused = false;
    }

    private void goToMenu() {
        try {
            saveStats();
            if (score > highScore) {
                highScore = score;
                prefs.edit().putInt(KEY_HIGH_SCORE, highScore).commit();
            }
            appState = AppState.MENU;
            aboutWindowVisible = false;
            achievementWindowVisible = false;
            statsWindowVisible = false;
            modeSelectionVisible = false;
            settingsWindowVisible = false;
            enemies.clear();
            bullets.clear();
            bossBullets.clear();
            enemyBullets.clear();
            explosions.clear();
            powerUps.clear();
            playerExplosion = null;
            playerVisible = true;
            playerX = screenWidth / 2f;
            playerY = screenHeight - 150;
            updatePlayerRect();
            score = 0;
            shootTimer = 0f;
            spawnTimer = 0f;
            joystickActive = false;
            dx = 0;
            dy = 0;
            showMenu = false;
            isInvincible = false;
            isFullRow = false;
            isSuperFast = false;
            currentBoss = null;
            bossActive = false;
            lastBossTime = System.currentTimeMillis();
            pauseAccumulatedTime = 0;
            pauseStartTime = 0;
            bossAppearing = false;
            bossAppearTimer = 0f;
            bossAppearScale = 0f;
            bossAppearFlash = false;
            achievementToasts.clear();
            highScoreToasts.clear();
            bossRewardTimer = 0;
            bossRewardMessage = "";
            bossHpBase = 300;
            gameWin = false;
            isTimeout = false;
            startTime = 0;
            finalTime = 0;
            currentMode = GameMode.CLASSIC;
            selectedMode = GameMode.CLASSIC;
            gameSpeed = 1.0f;
            lastUpdateTime = System.currentTimeMillis();
            settingsAlpha = targetSettingsAlpha = 0f;
            modeAlpha = targetModeAlpha = 0f;
            statsAlpha = targetStatsAlpha = 0f;
            achieveAlpha = targetAchieveAlpha = 0f;
            aboutAlpha = targetAboutAlpha = 0f;
            pauseAlpha = targetPauseAlpha = 0f;
            isPausing = false;
            settingsContentVisible = false;
            modeContentVisible = false;
            statsContentVisible = false;
            achieveContentVisible = false;
            aboutContentVisible = false;
            btnScaleMap.clear();
            isClearing = false;
            powerupTypesCollected = new boolean[5];
            powerupTypesCount = 0;
            showHitboxes = false;
            isDialogPaused = false;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ==================== 内部类 ====================
    private static class AchievementToast {
        String title;
        int life;
        float offsetX;
        int totalLife;
        AchievementToast(String title, int totalLife) {
            this.title = title;
            this.totalLife = totalLife;
            this.life = totalLife;
            this.offsetX = 0f;
        }
    }

    private class Boss {
    float x, y;
    float targetX, targetY;  // 新增：目标位置
    int type, hp, maxHp;
    boolean isAlive = true;
    float attackTimer = 0f;
    int attackPattern = 0;
    float speed = 2f;
    int screenWidth, screenHeight;
    Random rand = new Random();
    int moveDirection = 1;

    Boss(float x, float y, int type, int sw, int sh) {
        this.x = x;
        this.y = y;
        this.targetX = x;
        this.targetY = y;
        this.type = type;
        this.screenWidth = sw;
        this.screenHeight = sh;
        moveDirection = rand.nextBoolean() ? 1 : -1;
        attackPattern = rand.nextInt(6);
    }

    Rect getRect() {
        return new Rect((int)x - 50, (int)y - 50, (int)x + 50, (int)y + 50);
    }

    void update(float delta) {
        if (!isAlive) return;
        x += speed * moveDirection * 0.5f * delta * 60;
        if (x < 100 || x > screenWidth - 100) moveDirection *= -1;
        y = 150 + (float)Math.sin(System.currentTimeMillis() * 0.001f) * 30;
        attackTimer += delta;
        if (attackTimer >= 1.0f) {
            attackTimer = 0;
            switch (attackPattern % 6) {
                case 0: performSpiralAttack(); break;
                case 1: performCrossAttack(); break;
                case 2: performSummonAttack(); break;
                case 3: performSpreadAttack(); break;
                case 4: performHomingAttack(); break;
                case 5: performCircleAttack(); break;
            }
            if (rand.nextInt(100) < 15) attackPattern = rand.nextInt(6);
        }
        if (attackTimer % 3.0f < delta && rand.nextFloat() < 0.5f) summonMinions(3);
    }

    void performSpiralAttack() {
        int numBullets = 12;
        for (int i = 0; i < numBullets; i++) {
            float angle = (float)(i * 2 * Math.PI / numBullets + System.currentTimeMillis() * 0.001f);
            float speed = 5f;
            float vx = (float)Math.cos(angle) * speed;
            float vy = (float)Math.sin(angle) * speed;
            bossBullets.add(new Bullet(x, y, vx, vy));
        }
    }

    void performCrossAttack() {
        float angle1 = (float)(Math.PI / 4 + Math.sin(System.currentTimeMillis() * 0.001f) * 0.3);
        float angle2 = -angle1;
        float speed = 6f;
        for (int i = -2; i <= 2; i++) {
            float offset = i * 0.1f;
            float a1 = angle1 + offset, a2 = angle2 + offset;
            bossBullets.add(new Bullet(x, y, (float)Math.cos(a1) * speed, (float)Math.sin(a1) * speed));
            bossBullets.add(new Bullet(x, y, (float)Math.cos(a2) * speed, (float)Math.sin(a2) * speed));
        }
    }

    void performSummonAttack() {
        summonMinions(5);
    }

    void performSpreadAttack() {
        int bulletCount = 8;
        float angleStep = (float)(Math.PI / 4);
        float startAngle = -angleStep / 2;
        for (int i = 0; i < bulletCount; i++) {
            float angle = startAngle + i * angleStep / (bulletCount - 1);
            float speed = 4f + rand.nextFloat() * 2f;
            float vx = (float)Math.sin(angle) * speed;
            float vy = (float)Math.cos(angle) * speed;
            bossBullets.add(new Bullet(x, y, vx, vy));
        }
    }

    void performHomingAttack() {
        float targetX = playerX;
        float targetY = playerY;
        float dx = targetX - x;
        float dy = targetY - y;
        float dist = (float)Math.sqrt(dx * dx + dy * dy);
        if (dist < 1) dist = 1;
        float speed = 4f;
        float vx = dx / dist * speed;
        float vy = dy / dist * speed;
        bossBullets.add(new Bullet(x, y, vx, vy));
        for (int i = -1; i <= 1; i += 2) {
            float angle = (float)(i * Math.PI / 6);
            float cos = (float)Math.cos(angle);
            float sin = (float)Math.sin(angle);
            float vx2 = vx * cos - vy * sin;
            float vy2 = vx * sin + vy * cos;
            bossBullets.add(new Bullet(x, y, vx2, vy2));
        }
    }

    void performCircleAttack() {
        int numBullets = 16;
        float angleOffset = (float)(System.currentTimeMillis() * 0.001f);
        for (int i = 0; i < numBullets; i++) {
            float angle = (float)(i * 2 * Math.PI / numBullets + angleOffset);
            float speed = 3f + (float)Math.sin(angle * 3) * 1.5f;
            float vx = (float)Math.cos(angle) * speed;
            float vy = (float)Math.sin(angle) * speed;
            bossBullets.add(new Bullet(x, y, vx, vy));
        }
    }

    void summonMinions(int count) {
        for (int i = 0; i < count; i++) {
            int size = 30 + rand.nextInt(15);
            int hp = 1;
            float spd = 180f + rand.nextFloat() * 120f;
            float xPos = rand.nextFloat() * (screenWidth - size);
            Enemy e = new Enemy(xPos, y + 20, size, hp, spd);
            e.maxHp = hp;
            enemies.add(e);
        }
    }
}
    private static class Bullet {
        float x, y, vx, vy;
        Rect rect;
        int width = 8, height = 30;
        private ArrayList<TrailParticle> trailParticles = new ArrayList<>();
        private Random rand = new Random();
        boolean isEnemy = false;

        Bullet(float x, float y) {
            this(x, y, 0, -20);
        }

        Bullet(float x, float y, float vx, float vy) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            rect = new Rect((int)(x - width/2), (int)(y - height), (int)(x + width/2), (int)y);
        }

        void setSpeed(float vx, float vy) {
            this.vx = vx;
            this.vy = vy;
        }

        void move(float delta) {
            x += vx * delta * 60;
            y += vy * delta * 60;
            rect.offset((int)(vx * delta * 60), (int)(vy * delta * 60));
        }

        void updateTrail() {
            int count = 1 + rand.nextInt(2);
            for (int i = 0; i < count; i++) {
                float px = x + (rand.nextFloat() - 0.5f) * 10;
                float py = y + rand.nextFloat() * 6;
                float vx = (rand.nextFloat() - 0.5f) * 1.2f;
                float vy = 1.5f + rand.nextFloat() * 2.5f;
                float size = 4 + rand.nextFloat() * 6;
                float angle = rand.nextFloat() * 360f;
                int life = 8 + rand.nextInt(4);
                float alpha = 180 + rand.nextInt(70);
                trailParticles.add(new TrailParticle(px, py, vx, vy, size, angle, life, alpha));
            }
            Iterator<TrailParticle> it = trailParticles.iterator();
            while (it.hasNext()) {
                TrailParticle p = it.next();
                p.x += p.vx;
                p.y += p.vy;
                p.size *= 0.96f;
                p.life--;
                p.alpha *= 0.9f;
                if (p.life <= 0 || p.size < 0.5f || p.alpha < 5) it.remove();
            }
            if (trailParticles.size() > 40) trailParticles.subList(0, trailParticles.size() - 40).clear();
        }

        void drawTrail(Canvas canvas, Paint paint) {
            Path triPath = new Path();
            for (TrailParticle p : trailParticles) {
                triPath.reset();
                float half = p.size / 2f;
                float rad = (float)Math.toRadians(p.angle);
                float cos = (float)Math.cos(rad), sin = (float)Math.sin(rad);
                float[] pts = {0, -half, -half, half, half, half};
                float x1 = p.x + pts[0] * cos - pts[1] * sin;
                float y1 = p.y + pts[0] * sin + pts[1] * cos;
                float x2 = p.x + pts[2] * cos - pts[3] * sin;
                float y2 = p.y + pts[2] * sin + pts[3] * cos;
                float x3 = p.x + pts[4] * cos - pts[5] * sin;
                float y3 = p.y + pts[4] * sin + pts[5] * cos;
                triPath.moveTo(x1, y1);
                triPath.lineTo(x2, y2);
                triPath.lineTo(x3, y3);
                triPath.close();
                int color = Color.argb((int)p.alpha, isEnemy ? 255 : 255, isEnemy ? 100 : 220, isEnemy ? 100 : 50);
                paint.setColor(color);
                canvas.drawPath(triPath, paint);
            }
        }

        private static class TrailParticle {
            float x, y, vx, vy, size, angle;
            int life;
            float alpha;
            TrailParticle(float x, float y, float vx, float vy, float size, float angle, int life, float alpha) {
                this.x = x;
                this.y = y;
                this.vx = vx;
                this.vy = vy;
                this.size = size;
                this.angle = angle;
                this.life = life;
                this.alpha = alpha;
            }
        }
    }

    private static class Enemy {
        float x, y, size, speed;
        int hp, maxHp;
        Rect rect;
        float collisionRadius;
        boolean isShooter = false;
        float shootTimer = 0f;

        Enemy(float x, float y, float size, int hp, float speed) {
            this.x = x;
            this.y = y;
            this.size = size;
            this.hp = hp;
            this.maxHp = hp;
            this.speed = speed;
            this.collisionRadius = size * 0.4f;
            updateRect();
        }

        void updateRect() {
            float half = size / 2;
            rect = new Rect((int)(x - half), (int)(y - half), (int)(x + half), (int)(y + half));
        }

        Rect getRect() {
            updateRect();
            return rect;
        }
    }

    private static class Explosion {
        private ArrayList<Particle> particles;
        private boolean dead = false;

        Explosion(float cx, float cy, float size, int baseColor) {
            particles = new ArrayList<>();
            Random rand = new Random();
            int count = (int)(size / 4) + rand.nextInt(15);
            for (int i = 0; i < count; i++) {
                float angle = (float)(rand.nextDouble() * 2 * Math.PI);
                float speed = 2 + rand.nextFloat() * 5;
                float vx = (float)Math.cos(angle) * speed;
                float vy = (float)Math.sin(angle) * speed;
                float radius = 3 + rand.nextFloat() * 6;
                int color = Color.argb(255,
                        Math.min(255, Color.red(baseColor) + rand.nextInt(80)),
                        Math.min(255, Color.green(baseColor) + rand.nextInt(80)),
                        Math.min(255, Color.blue(baseColor) + rand.nextInt(80)));
                particles.add(new Particle(cx, cy, vx, vy, radius, color, 30 + rand.nextInt(20)));
            }
        }

        void update() {
            Iterator<Particle> it = particles.iterator();
            while (it.hasNext()) {
                Particle p = it.next();
                p.x += p.vx;
                p.y += p.vy;
                p.vy += 0.2;
                p.radius *= 0.97;
                p.life--;
                if (p.life <= 0 || p.radius < 0.5) it.remove();
            }
            if (particles.isEmpty()) dead = true;
        }

        boolean isDead() {
            return dead;
        }

        void draw(Canvas canvas, Paint paint) {
            for (Particle p : particles) {
                paint.setColor(p.color);
                paint.setAlpha((int)(255 * (p.life / 40f)));
                canvas.drawCircle(p.x, p.y, p.radius, paint);
            }
        }

        private static class Particle {
            float x, y, vx, vy, radius;
            int color, life;
            Particle(float x, float y, float vx, float vy, float radius, int color, int life) {
                this.x = x;
                this.y = y;
                this.vx = vx;
                this.vy = vy;
                this.radius = radius;
                this.color = color;
                this.life = life;
            }
        }
    }

    private static class Star {
        float x, y, size, speed, alpha;
        Star(float x, float y, float size, float speed, float alpha) {
            this.x = x;
            this.y = y;
            this.size = size;
            this.speed = speed;
            this.alpha = alpha;
        }
    }

    private static class Meteor {
        private float startX, startY, ctrlX, ctrlY, endX, endY;
        private int totalLife, life;
        private float progress;
        private ArrayList<Particle> particles;
        private ArrayList<PointF> trailPoints;
        private Random rand = new Random();

        Meteor(float sx, float sy, float cx, float cy, float ex, float ey, int totalLife) {
            this.startX = sx;
            this.startY = sy;
            this.ctrlX = cx;
            this.ctrlY = cy;
            this.endX = ex;
            this.endY = ey;
            this.totalLife = totalLife;
            this.life = totalLife;
            this.progress = 0f;
            particles = new ArrayList<>();
            trailPoints = new ArrayList<>();
        }

        void update() {
            life--;
            progress = 1f - (float) life / totalLife;
            if (progress > 1f) progress = 1f;
            if (progress < 0) progress = 0;

            float t = progress;
            float u = 1 - t;
            float curX = u * u * startX + 2 * u * t * ctrlX + t * t * endX;
            float curY = u * u * startY + 2 * u * t * ctrlY + t * t * endY;

            trailPoints.add(new PointF(curX, curY));
            if (trailPoints.size() > 40) trailPoints.remove(0);

            int count = 2 + rand.nextInt(3);
            for (int i = 0; i < count; i++) {
                float px = curX + (rand.nextFloat() - 0.5f) * 20;
                float py = curY + (rand.nextFloat() - 0.5f) * 12;
                float vx = (rand.nextFloat() - 0.5f) * 1.0f;
                float vy = 0.5f + rand.nextFloat() * 1.5f;
                float size = 8 + rand.nextFloat() * 10;
                float angle = rand.nextFloat() * 360f;
                int life = 20 + rand.nextInt(20);
                float alpha = 180 + rand.nextFloat() * 75;
                int color = Color.argb(255, 200 + rand.nextInt(55), 220 + rand.nextInt(35), 255);
                particles.add(new Particle(px, py, vx, vy, size, angle, life, alpha, color));
            }

            Iterator<Particle> it = particles.iterator();
            while (it.hasNext()) {
                Particle p = it.next();
                p.x += p.vx;
                p.y += p.vy;
                p.size *= 0.97f;
                p.life--;
                p.alpha *= 0.94f;
                if (p.life <= 0 || p.size < 0.5f || p.alpha < 5) it.remove();
            }
            if (particles.size() > 80) {
                particles.subList(0, particles.size() - 80).clear();
            }
        }

        boolean isDead() {
            return life <= 0 && particles.isEmpty();
        }

        void drawTrail(Canvas canvas, Paint paint) {
            if (trailPoints.size() < 2) return;
            int count = trailPoints.size();
            float startWidth = 12f, endWidth = 0.5f;
            for (int i = 0; i < count - 1; i++) {
                float t = (float) i / (count - 1);
                float width = endWidth + (startWidth - endWidth) * t;
                paint.setStrokeWidth(width);
                float alpha = 200 + 55 * t;
                paint.setAlpha((int) alpha);
                PointF p1 = trailPoints.get(i);
                PointF p2 = trailPoints.get(i + 1);
                canvas.drawLine(p1.x, p1.y, p2.x, p2.y, paint);
            }
        }

        void drawParticles(Canvas canvas, Paint paint) {
            Path triPath = new Path();
            for (Particle p : particles) {
                triPath.reset();
                float half = p.size / 2f;
                float rad = (float) Math.toRadians(p.angle);
                float cos = (float) Math.cos(rad);
                float sin = (float) Math.sin(rad);
                float[] pts = {0, -half, -half * 0.8f, half * 0.8f, half * 0.8f, half * 0.8f};
                float x1 = p.x + pts[0] * cos - pts[1] * sin;
                float y1 = p.y + pts[0] * sin + pts[1] * cos;
                float x2 = p.x + pts[2] * cos - pts[3] * sin;
                float y2 = p.y + pts[2] * sin + pts[3] * cos;
                float x3 = p.x + pts[4] * cos - pts[5] * sin;
                float y3 = p.y + pts[4] * sin + pts[5] * cos;
                triPath.moveTo(x1, y1);
                triPath.lineTo(x2, y2);
                triPath.lineTo(x3, y3);
                triPath.close();
                int color = Color.argb((int) p.alpha, Color.red(p.color), Color.green(p.color), Color.blue(p.color));
                paint.setColor(color);
                canvas.drawPath(triPath, paint);
            }
        }

        private static class Particle {
            float x, y, vx, vy, size, angle;
            int life;
            float alpha;
            int color;
            Particle(float x, float y, float vx, float vy, float size, float angle, int life, float alpha, int color) {
                this.x = x;
                this.y = y;
                this.vx = vx;
                this.vy = vy;
                this.size = size;
                this.angle = angle;
                this.life = life;
                this.alpha = alpha;
                this.color = color;
            }
        }
    }

    private static class PowerUp {
        float x, y;
        int type;
        Rect rect;

        PowerUp(float x, float y, int type) {
            this.x = x;
            this.y = y;
            this.type = type;
            rect = new Rect((int)x - 20, (int)y - 20, (int)x + 20, (int)y + 20);
        }

        Rect getRect() {
            return rect;
        }
    }
}
// ========== 第四段结束 ==========