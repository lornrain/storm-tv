package com.hurteng.stormplane.view;

/*
 * MODIFIED FILE - StormPlane TV port (https://github.com/lornrain/storm-tv)
 * Based on StormPlane by HurTeng (https://github.com/HurTeng/StormPlane),
 * Copyright 2016 HurTeng, licensed under the Apache License, Version 2.0.
 * Changes: Android TV adaptation - world-coordinate rescale, 60fps delta-time
 * loop, remote D-pad/OK key input, hardware canvas. See NOTICE for details.
 */

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import com.hurteng.stormplane.MainActivity;
import com.hurteng.stormplane.sounds.GameSoundPool;

import java.util.HashSet;

/**
 * 所有游戏界面的基类。
 * <p>
 * TV 适配要点：
 * 1. 世界坐标固定为 DESIGN_HEIGHT 高度（16:9 屏即 1280x720 世界单位），
 * 绘制时整体 canvas.scale(designScale)，同一套精灵在 1080p / 4K 电视上等比放大，
 * 既不会因屏幕密度差异变得过小，也不会横向拉伸变形。
 * 2. 提供遥控器按键状态表 pressedKeys 与 handleKeyDown/handleKeyUp 钩子，
 * 由 MainActivity 把按键转发给当前界面。
 */
@SuppressLint("ViewConstructor")
public class BaseView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    /** 世界坐标基准高度（单位与世界像素一一对应） */
    public static final float DESIGN_HEIGHT = 720f;

    protected int currentFrame;
    protected float scalex;
    protected float scaley;
    /** 世界坐标 → 屏幕像素 的放大倍数 */
    protected float designScale = 1f;
    protected float screen_width;
    protected float screen_height;
    protected boolean threadFlag;
    protected Paint paint;
    protected Canvas canvas;
    protected Thread thread;
    protected SurfaceHolder sfh;
    protected GameSoundPool sounds;
    protected MainActivity mainActivity;
    /** 遥控器当前按住的按键集合（用于方向键连续移动） */
    protected final HashSet<Integer> pressedKeys = new HashSet<Integer>();

    /* ------------------------- 帧率与时间步长（平滑改造） ------------------------- */

    /**
     * 本帧相对原始逻辑帧（100ms 一帧，即原版 10fps）的时间比例。
     * 1f = 原速；现在主循环跑约 60fps，这个值约为 0.16，
     * 所有“每帧位移”都乘以它，游戏速度与原来完全一致，但画面变成 60fps 平滑移动。
     */
    public static float timeScale = 1f;

    /** 本帧是否正好到达原始动画节拍（约 10 次/秒），用于爆炸等精灵动画 */
    public static boolean animDue = true;

    /** 动画节拍累积器（单位：原始逻辑帧） */
    private static float frameAcc = 0f;

    /** 复用矩形，避免每帧新建对象触发 GC 造成卡顿 */
    private final RectF dstRect = new RectF();

    public BaseView(Context context, GameSoundPool sounds) {
        super(context);
        this.sounds = sounds;
        this.mainActivity = (MainActivity) context;
        sfh = this.getHolder();
        sfh.addCallback(this);
        paint = new Paint();
        // 放大绘制时使用双线性过滤，避免精灵被放大成马赛克；文字开启抗锯齿
        paint.setFilterBitmap(true);
        paint.setAntiAlias(true);
        paint.setDither(true);
        // 遥控器按键由界面自行处理
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

    /**
     * 每帧开始时调用：按真实流逝时间算出本帧的时间比例与动画节拍。
     *
     * @param elapsedMs 距离上一帧的真实毫秒数
     */
    protected static void beginFrame(long elapsedMs) {
        float ratio = elapsedMs / 100f;
        if (ratio < 0.05f) {
            ratio = 0.05f;
        } else if (ratio > 3f) {
            ratio = 3f;
        }
        timeScale = ratio;
        frameAcc += ratio;
        if (frameAcc >= 1f) {
            frameAcc -= 1f;
            animDue = true;
        } else {
            animDue = false;
        }
    }

    /** 精灵动画推进步长：只在原始节拍上返回 1，其余帧返回 0 */
    public static int animStep() {
        return animDue ? 1 : 0;
    }

    /**
     * 取画布：Android 6.0 以上优先用硬件加速画布（GPU 直接合成位图，60fps 的关键），
     * 失败时退回软件画布。
     */
    protected Canvas lockSurface() {
        if (android.os.Build.VERSION.SDK_INT >= 23) {
            try {
                Canvas c = sfh.lockHardwareCanvas();
                if (c != null) {
                    return c;
                }
            } catch (Exception e) {
                // 某些设备不支持，退回软件画布
            }
        }
        return sfh.lockCanvas();
    }

    @Override
    public void surfaceChanged(SurfaceHolder arg0, int arg1, int arg2, int arg3) {

    }

    @Override
    public void surfaceCreated(SurfaceHolder arg0) {
        recalcScreenSize();
        threadFlag = true;
    }

    /** 按屏幕实际像素计算世界坐标尺寸与缩放倍数 */
    protected void recalcScreenSize() {
        int w = this.getWidth();
        int h = this.getHeight();
        if (h <= 0) {
            h = 720;
        }
        if (w <= 0) {
            w = 1280;
        }
        designScale = h / DESIGN_HEIGHT;
        if (designScale <= 0f) {
            designScale = 1f;
        }
        screen_width = w / designScale;
        screen_height = h / designScale;
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder arg0) {
        threadFlag = false;
        pressedKeys.clear();
    }

    public void initBitmap() {
    }

    /**
     * 释放资源
     */
    public void release() {
    }

    /**
     * 绘制
     */
    public void drawSelf() {
    }

    @Override
    public void run() {

    }

    public void setThreadFlag(boolean threadFlag) {
        this.threadFlag = threadFlag;
    }

    /* ------------------------- 遥控器按键接口 ------------------------- */

    /** 按下按键，返回 true 表示已消费（不再交给系统处理） */
    public boolean handleKeyDown(int keyCode, KeyEvent event) {
        return false;
    }

    /** 抬起按键 */
    public boolean handleKeyUp(int keyCode, KeyEvent event) {
        return false;
    }

    protected boolean isPressed(int keyCode) {
        return pressedKeys.contains(keyCode);
    }

    /** 是否是遥控器确认键（OK / 确定 / 数字键盘回车） */
    protected boolean isConfirmKey(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_DPAD_CENTER
                || keyCode == KeyEvent.KEYCODE_ENTER
                || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER;
    }

    /* ------------------------- 触屏坐标换算（保留手机兼容） ------------------------- */

    protected float toWorldX(MotionEvent event) {
        return event.getX() / designScale;
    }

    protected float toWorldY(MotionEvent event) {
        return event.getY() / designScale;
    }

    /* ------------------------- 绘制辅助 ------------------------- */

    /** 开始绘制世界坐标内容：整体按 designScale 放大 */
    protected void beginWorld(Canvas c) {
        c.save();
        c.scale(designScale, designScale);
    }

    /** 结束世界坐标绘制 */
    protected void endWorld(Canvas c) {
        c.restore();
    }

    /**
     * 平铺绘制竖向滚动背景。原背景图是 320x480 竖图，TV 宽屏需要横向铺满。
     *
     * @param c  画布（已处于世界坐标）
     * @param bg 背景图
     * @param y  该背景当前的纵向偏移（世界单位）
     */
    protected void drawBackgroundTiled(Canvas c, Bitmap bg, float y) {
        if (bg == null) {
            return;
        }
        float s = screen_height / bg.getHeight();
        float bw = bg.getWidth() * s;
        float bh = bg.getHeight() * s;
        c.save();
        c.clipRect(0f, y, screen_width, y + bh);
        for (float x = 0f; x < screen_width; x += bw) {
            // 复用同一个 RectF，避免每帧新建对象
            dstRect.set(x, y, x + bw, y + bh);
            c.drawBitmap(bg, null, dstRect, paint);
        }
        c.restore();
    }
}
