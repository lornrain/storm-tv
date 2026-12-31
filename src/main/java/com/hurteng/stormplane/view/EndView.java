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

import com.hurteng.stormplane.MainActivity;
import com.hurteng.stormplane.constant.ConstantUtil;
import com.hurteng.stormplane.myplane.R;
import com.hurteng.stormplane.sounds.GameSoundPool;

/**
 * 游戏结束界面（TV 版）。
 * 支持遥控器：上下（左右）切换按钮焦点，OK 键确认。
 */
@SuppressLint("ViewConstructor")
public class EndView extends BaseView {
    private int score;
    private float button_x;
    private float button_y;
    private float button_y2;
    private float strwid;
    private float strhei;
    private boolean isBtChange;
    private boolean isBtChange2;
    private String startGame = "重新开始";
    private String exitGame = "退出游戏";
    private String keyHint = "遥控器：方向键 选择　　OK 确认";
    private Bitmap button;
    private Bitmap button2;
    private Bitmap background;
    private Rect rect;
    private MainActivity mainActivity;

    /** TV 上 UI 整体放大倍数 */
    private static final float UI_SCALE = 1.8f;

    /** 焦点：0 = 重新开始，1 = 退出游戏 */
    private int focusIndex = 0;

    public EndView(Context context, GameSoundPool sounds) {
        super(context, sounds);
        this.mainActivity = (MainActivity) context;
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
            threadFlag = false;
            mainActivity.getHandler().sendEmptyMessage(ConstantUtil.END_GAME);
        }
    }

    /* ------------------------- 触屏（兼容手机） ------------------------- */

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN && event.getPointerCount() == 1) {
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
        button = BitmapFactory.decodeResource(getResources(), R.drawable.button);
        button2 = BitmapFactory.decodeResource(getResources(), R.drawable.button2);

        float bw = button.getWidth() * UI_SCALE;
        float bh = button.getHeight() * UI_SCALE;
        button_x = screen_width / 2 - bw / 2;
        button_y = screen_height * 0.58f;
        button_y2 = button_y + bh + 30;

        paint.setTextSize(40 * UI_SCALE);
        paint.getTextBounds(startGame, 0, startGame.length(), rect);
        strwid = rect.width();
        strhei = rect.height();

        isBtChange = (focusIndex == 0);
        isBtChange2 = (focusIndex == 1);
    }

    @Override
    public void release() {
        if (!button.isRecycled()) {
            button.recycle();
        }
        if (!button2.isRecycled()) {
            button2.recycle();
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

            drawBackgroundTiled(canvas, background, 0);

            float bw = button.getWidth() * UI_SCALE;
            float bh = button.getHeight() * UI_SCALE;

            canvas.drawBitmap(isBtChange ? button2 : button, null,
                    new RectF(button_x, button_y, button_x + bw, button_y + bh), paint);
            canvas.drawBitmap(isBtChange2 ? button2 : button, null,
                    new RectF(button_x, button_y2, button_x + bw, button_y2 + bh), paint);

            paint.setColor(Color.BLACK);
            paint.setTextSize(40 * UI_SCALE);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(startGame, screen_width / 2, button_y + bh / 2 + strhei / 2f, paint);
            canvas.drawText(exitGame, screen_width / 2, button_y2 + bh / 2 + strhei / 2f, paint);

            // 总分
            paint.setColor(Color.rgb(235, 161, 1));
            paint.setTextSize(90);
            canvas.drawText("总分: " + score, screen_width / 2, screen_height * 0.32f, paint);
            paint.setTextSize(44);
            paint.setColor(Color.WHITE);
            canvas.drawText("本局战绩", screen_width / 2, screen_height * 0.32f - 90, paint);

            // 底部遥控器提示
            paint.setTextSize(30);
            canvas.drawText(keyHint, screen_width / 2, screen_height - 40, paint);
            paint.setTextAlign(Paint.Align.LEFT);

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
        while (threadFlag) {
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

    public void setScore(int score) {
        this.score = score;
    }
}
