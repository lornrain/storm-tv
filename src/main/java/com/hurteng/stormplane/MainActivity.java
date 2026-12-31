package com.hurteng.stormplane;

/*
 * MODIFIED FILE - StormPlane TV port (https://github.com/lornrain/storm-tv)
 * Based on StormPlane by HurTeng (https://github.com/HurTeng/StormPlane),
 * Copyright 2016 HurTeng, licensed under the Apache License, Version 2.0.
 * Changes: Android TV adaptation - world-coordinate rescale, 60fps delta-time
 * loop, remote D-pad/OK key input, hardware canvas. See NOTICE for details.
 */

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.view.KeyEvent;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Toast;

import com.hurteng.stormplane.constant.ConstantUtil;
import com.hurteng.stormplane.constant.DebugConstant;
import com.hurteng.stormplane.sounds.GameSoundPool;
import com.hurteng.stormplane.view.BaseView;
import com.hurteng.stormplane.view.EndView;
import com.hurteng.stormplane.view.MainView;
import com.hurteng.stormplane.view.ReadyView;

/**
 * 游戏主 Activity（TV 版）。
 * 所有遥控器按键先转发给当前界面（BaseView.handleKeyDown/handleKeyUp），
 * 由界面自己决定怎么响应；界面不消费时再走默认逻辑（如返回键退出）。
 */
public class MainActivity extends Activity {
    private EndView endView;
    private MainView mainView;
    private ReadyView readyView;
    private GameSoundPool sounds;
    /** 当前显示的界面，用于转发遥控器按键 */
    private BaseView currentView;

    @SuppressLint("HandlerLeak")
    private Handler handler = new Handler() {
        @Override
        public void handleMessage(Message msg) {
            if (msg.what == ConstantUtil.TO_MAIN_VIEW) {
                toMainView();
            } else if (msg.what == ConstantUtil.TO_END_VIEW) {
                toEndView(msg.arg1);
            } else if (msg.what == ConstantUtil.END_GAME) {
                endGame();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.requestWindowFeature(Window.FEATURE_NO_TITLE);
        this.getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        // 电视上长时间不操作不要让屏幕休眠
        this.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        sounds = new GameSoundPool(this);
        sounds.initGameSound();

        readyView = new ReadyView(this, sounds);
        currentView = readyView;
        setContentView(readyView);
    }

    /**
     * 进入游戏界面
     */
    public void toMainView() {
        if (mainView == null) {
            mainView = new MainView(this, sounds);
        }
        currentView = mainView;
        setContentView(mainView);
        mainView.requestFocus();
        readyView = null;
        endView = null;
    }

    /**
     * 进入结束分数统计界面
     *
     * @param score 本局得分
     */
    public void toEndView(int score) {
        if (endView == null) {
            endView = new EndView(this, sounds);
        }
        endView.setScore(score);
        currentView = endView;
        setContentView(endView);
        endView.requestFocus();
        mainView = null;
    }

    /**
     * 结束游戏
     */
    public void endGame() {
        if (readyView != null) {
            readyView.setThreadFlag(false);
        } else if (mainView != null) {
            mainView.setThreadFlag(false);
        } else if (endView != null) {
            endView.setThreadFlag(false);
        }
        this.finish();
    }

    public Handler getHandler() {
        return handler;
    }

    public void setHandler(Handler handler) {
        this.handler = handler;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

    /**
     * 双击退出函数
     */
    private long firstTime = 0;

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        // 先交给当前界面处理（方向键、确认键、暂停等）
        if (currentView != null && currentView.handleKeyDown(keyCode, event)) {
            return true;
        }
        if (DebugConstant.DOUBLECLICK_EXIT) {
            if (keyCode == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_DOWN) {
                if (System.currentTimeMillis() - firstTime > 2000) {
                    Toast.makeText(MainActivity.this, "再按一次退出程序", Toast.LENGTH_SHORT).show();
                    firstTime = System.currentTimeMillis();
                } else {
                    finish();
                    System.exit(0);
                }
                return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (currentView != null && currentView.handleKeyUp(keyCode, event)) {
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }
}
