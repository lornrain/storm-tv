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
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;

import com.hurteng.stormplane.constant.ConstantUtil;
import com.hurteng.stormplane.myplane.R;
import com.hurteng.stormplane.sounds.GameSoundPool;

/**
 * 开始界面（TV 版）。
 * 支持遥控器：上下（左右）切换按钮焦点，OK 键确认；触屏点击仍然可用。
 */
@SuppressLint("ViewConstructor")
public class ReadyView extends BaseView {
    private float fly_x;
    private float fly_y;
    private float fly_height;
    private float text_x;
    private float text_y;
    private float button_x;
    private float button_y;
    private float button_y2;
    private float strwid;
    private float strhei;
    private boolean isBtChange;
    private boolean isBtChange2;
    private String startGame = "开始游戏";
    private String exitGame = "退出游戏";
    private String version = "HurTeng特别版 · TV遥控器版";
    private String keyHint = "遥控器：方向键 移动战机　　OK 发射导弹　　返回 暂停";
    private float version_width;
    private float version_height;

    /** TV 上 UI 整体放大倍数（原始素材按 480 宽设计，1280 宽世界里需要放大） */
    private static final float UI_SCALE = 1.8f;

    /** 焦点：0 = 开始游戏，1 = 退出游戏 */
    private int focusIndex = 0;

    private Bitmap text;
    private Bitmap button;
    private Bitmap button2;
    private Bitmap planefly;
    private Bitmap background;
    private Rect rect;

    /** 复用的绘制矩形，避免每帧新建对象 */
    private final RectF rText = new RectF();
    private final RectF rBtn1 = new RectF();
    private final RectF rBtn2 = new RectF();
    private final RectF rFly = new RectF();
    /** 飞行动画节拍累积（毫秒） */
    private long animTimer = 0;

    public ReadyView(Context context, GameSoundPool sounds) {
        super(context, sounds);
        paint.setTextSize(40);
        rect = new Rect();
        thread = new Thread(this);
    }

    @Override
    public void surfaceChanged(SurfaceHolder arg0, int arg1, int arg2, int arg3) {
        super.surfaceChanged(arg0, arg1, arg2, arg3);
    }

    @Override
    public void surfaceCreated(SurfaceHolder arg0) {
        super.surfaceCreated(arg0);
        initBitmap();
        if (thread.isAlive()) {
            thread.start();
        } else {
            thread = new Thread(this);
            thread.start();
        }
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder arg0) {
        super.surfaceDestroyed(arg0);
        release();
    }

    /* ------------------------- 遥控器 ------------------------- */

    @Override
    public boolean handleKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (event.getRepeatCount() == 0) {
                    focusIndex = (focusIndex == 0) ? 1 : 0;
                    isBtChange = (focusIndex == 0);
                    isBtChange2 = (focusIndex == 1);
                    sounds.playSound(7, 0);
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if (event.getRepeatCount() == 0) {
                    activate(focusIndex);
                }
                return true;
            default:
                // 返回键交给 Activity 做「双击退出」
                return false;
        }
    }

    private void activate(int index) {
        sounds.playSound(7, 0);
        if (index == 0) {
            isBtChange = true;
            isBtChange2 = false;
            mainActivity.getHandler().sendEmptyMessage(ConstantUtil.TO_MAIN_VIEW);
        } else {
            isBtChange = false;
            isBtChange2 = true;
            mainActivity.getHandler().sendEmptyMessage(ConstantUtil.END_GAME);
        }
    }

    /* ------------------------- 触屏（兼容手机） ------------------------- */

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN
                && event.getPointerCount() == 1) {
            float x = toWorldX(event);
            float y = toWorldY(event);
            if (inButton(x, y, button_y)) {
                activate(0);
            } else if (inButton(x, y, button_y2)) {
                activate(1);
            }
            return true;
        } else if (event.getAction() == MotionEvent.ACTION_MOVE) {
            float x = toWorldX(event);
            float y = toWorldY(event);
            isBtChange = inButton(x, y, button_y);
            isBtChange2 = inButton(x, y, button_y2);
            return true;
        } else if (event.getAction() == MotionEvent.ACTION_UP) {
            isBtChange = (focusIndex == 0);
            isBtChange2 = (focusIndex == 1);
            return true;
        }
        return false;
    }

    private boolean inButton(float x, float y, float top) {
        float bw = button.getWidth() * UI_SCALE;
        float bh = button.getHeight() * UI_SCALE;
        return x > button_x && x < button_x + bw && y > top && y < top + bh;
    }

    @Override
    public void initBitmap() {
        background = BitmapFactory.decodeResource(getResources(), R.drawable.bg_01);
        text = BitmapFactory.decodeResource(getResources(), R.drawable.text);
        planefly = BitmapFactory.decodeResource(getResources(), R.drawable.fly);
        button = BitmapFactory.decodeResource(getResources(), R.drawable.button);
        button2 = BitmapFactory.decodeResource(getResources(), R.drawable.button2);

        float tw = text.getWidth() * UI_SCALE;
        float th = text.getHeight() * UI_SCALE;
        float bw = button.getWidth() * UI_SCALE;
        float bh = button.getHeight() * UI_SCALE;

        text_x = screen_width / 2 - tw / 2;
        text_y = screen_height * 0.26f;

        fly_height = planefly.getHeight() / 3f * UI_SCALE;
        fly_x = screen_width / 2 - planefly.getWidth() * UI_SCALE / 2f;
        fly_y = text_y - fly_height - 20;

        button_x = screen_width / 2 - bw / 2;
        button_y = screen_height * 0.56f;
        button_y2 = button_y + bh + 30;

        paint.setTextSize(40 * UI_SCALE);
        paint.getTextBounds(startGame, 0, startGame.length(), rect);
        strwid = rect.width();
        strhei = rect.height();
        paint.getTextBounds(version, 0, version.length(), rect);
        version_width = rect.width();
        version_height = rect.height();

        isBtChange = (focusIndex == 0);
        isBtChange2 = (focusIndex == 1);

        // 预置矩形
        rText.set(text_x, text_y, text_x + tw, text_y + th);
        rBtn1.set(button_x, button_y, button_x + bw, button_y + bh);
        rBtn2.set(button_x, button_y2, button_x + bw, button_y2 + bh);
    }

    @Override
    public void release() {
        if (!text.isRecycled()) {
            text.recycle();
        }
        if (!button.isRecycled()) {
            button.recycle();
        }
        if (!button2.isRecycled()) {
            button2.recycle();
        }
        if (!planefly.isRecycled()) {
            planefly.recycle();
        }
        if (!background.isRecycled()) {
            background.recycle();
        }
    }

    @Override
    public void drawSelf() {
        try {
            canvas = lockSurface();
            if (canvas == null) {
                return;
            }
            canvas.drawColor(Color.BLACK);
            beginWorld(canvas);

            // 背景：等比缩放 + 横向平铺（静止）
            drawBackgroundTiled(canvas, background, 0);

            float bw = button.getWidth() * UI_SCALE;
            float bh = button.getHeight() * UI_SCALE;

            // 标题
            canvas.drawBitmap(text, null, rText, paint);

            // 按钮（焦点高亮）
            canvas.drawBitmap(isBtChange ? button2 : button, null, rBtn1, paint);
            canvas.drawBitmap(isBtChange2 ? button2 : button, null, rBtn2, paint);

            paint.setColor(Color.BLACK);
            paint.setTextSize(40 * UI_SCALE);
            paint.setTextAlign(Paint.Align.CENTER);
            float baseline1 = button_y + bh / 2 + strhei / 2f;
            float baseline2 = button_y2 + bh / 2 + strhei / 2f;
            canvas.drawText(startGame, screen_width / 2, baseline1, paint);
            canvas.drawText(exitGame, screen_width / 2, baseline2, paint);

            // 版本信息
            paint.setColor(Color.rgb(235, 161, 1));
            paint.setTextSize(34);
            canvas.drawText(version, screen_width / 2, text_y - 26, paint);

            // 底部遥控器操作提示
            paint.setColor(Color.WHITE);
            paint.setTextSize(30);
            canvas.drawText(keyHint, screen_width / 2, screen_height - 40, paint);
            paint.setTextAlign(Paint.Align.LEFT);

            // 飞机飞行动画（currentFrame 由 run() 按固定节拍推进）
            canvas.save();
            canvas.clipRect(fly_x, fly_y, fly_x + planefly.getWidth() * UI_SCALE,
                    fly_y + fly_height);
            rFly.set(fly_x, fly_y - currentFrame * fly_height,
                    fly_x + planefly.getWidth() * UI_SCALE,
                    fly_y - currentFrame * fly_height + planefly.getHeight() * UI_SCALE);
            canvas.drawBitmap(planefly, null, rFly, paint);
            canvas.restore();

            endWorld(canvas);
        } catch (Exception err) {
            err.printStackTrace();
        } finally {
            if (canvas != null) {
                sfh.unlockCanvasAndPost(canvas);
            }
        }
    }

    @Override
    public void run() {
        long lastFrame = System.currentTimeMillis();
        while (threadFlag) {
            long now = System.currentTimeMillis();
            animTimer += now - lastFrame;
            lastFrame = now;
            // 飞行动画每 400ms 换一帧（与原版节奏一致），界面刷新则平滑到 50ms 一次
            if (animTimer >= 400) {
                animTimer -= 400;
                currentFrame++;
                if (currentFrame >= 3) {
                    currentFrame = 0;
                }
            }
            long startTime = System.currentTimeMillis();
            drawSelf();
            long endTime = System.currentTimeMillis();
            try {
                long cost = endTime - startTime;
                if (cost < 50) {
                    Thread.sleep(50 - cost);
                }
            } catch (InterruptedException err) {
                err.printStackTrace();
            }
        }
    }
}
