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
import android.media.MediaPlayer;
import android.os.Message;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;

import com.hurteng.stormplane.constant.ConstantUtil;
import com.hurteng.stormplane.constant.DebugConstant;
import com.hurteng.stormplane.constant.GameConstant;
import com.hurteng.stormplane.factory.GameObjectFactory;
import com.hurteng.stormplane.myplane.R;
import com.hurteng.stormplane.object.RedBulletGoods;
import com.hurteng.stormplane.object.GameObject;
import com.hurteng.stormplane.object.LifeGoods;
import com.hurteng.stormplane.object.MissileGoods;
import com.hurteng.stormplane.object.PurpleBulletGoods;
import com.hurteng.stormplane.plane.BigPlane;
import com.hurteng.stormplane.plane.BossPlane;
import com.hurteng.stormplane.plane.EnemyPlane;
import com.hurteng.stormplane.plane.MiddlePlane;
import com.hurteng.stormplane.plane.MyPlane;
import com.hurteng.stormplane.plane.SmallPlane;
import com.hurteng.stormplane.sounds.GameSoundPool;

import java.util.ArrayList;
import java.util.List;

/**
 * 游戏进行的主界面
 */
@SuppressLint("ViewConstructor")
public class MainView extends BaseView {
	private int missileCount; // 导弹的数量
	private int middlePlaneScore; // 中型敌机的积分
	private int bigPlaneScore; // 大型敌机的积分
	private int bossPlaneScore; // boss型敌机的积分
	private int missileScore; // 导弹的积分
	private int lifeScore; // 生命的积分
	private int bulletScore; // 子弹的积分
	private int bulletScore2; // 子弹2的积分
	private int sumScore; // 游戏总得分
	private static int speedTime; // 游戏速度的倍数
	private float bg_y; // 图片的坐标
	private float bg_y2;
	private float bgScale; // 背景图等比缩放倍数（按世界高度）
	private float bgH; // 缩放后单张背景的世界高度
	private float play_bt_w;
	private float play_bt_h;
	private float missile_bt_y;
	private boolean isPlay; // 标记游戏运行状态
	private boolean isTouchPlane; // 判断玩家是否按下屏幕

	private Bitmap background; // 背景图片
	private Bitmap background2; // 背景图片
	private Bitmap playButton; // 开始/暂停游戏的按钮图片
	private Bitmap missile_bt; // 导弹按钮图标
	private Bitmap life_amount;// 生命总数图标
	private Bitmap boom;// 爆炸效果图
	private Bitmap plane_shield;// 防护盾效果图

	private MyPlane myPlane; // 玩家的飞机
	private BossPlane bossPlane; // boss飞机
	private List<EnemyPlane> enemyPlanes;
	private MissileGoods missileGoods;
	private LifeGoods lifeGoods; // 生命物品
	private PurpleBulletGoods purpleBulletGoods;
	private RedBulletGoods redBulletGoods; // 子弹2

	private int mLifeAmount;// 生命总数
	private GameObjectFactory factory;
	private MediaPlayer mMediaPlayer; // 用来实现背景音乐播放

	private List<BigPlane> bigPlanes;// 大型机集合,用于实现子弹的遍历
	
	private int bossAppearAgain_score;//boss重新出现需要的积分
	
	public MainView(Context context, GameSoundPool sounds) {
		super(context, sounds);
		isPlay = true;
		
		speedTime = GameConstant.GAMESPEED;
		mLifeAmount = GameConstant.LIFEAMOUNT;// 初始生命值
		missileCount = GameConstant.MISSILECOUNT;// 初始导弹数

		// 背景音乐
		mMediaPlayer = MediaPlayer.create(mainActivity, R.raw.game);
		mMediaPlayer.setLooping(true);
		if (!mMediaPlayer.isPlaying()) {
			mMediaPlayer.start();
		}

		factory = new GameObjectFactory(); // 工厂类
		bigPlanes = new ArrayList<BigPlane>(); // 大型机集合
		enemyPlanes = new ArrayList<EnemyPlane>();// 敌机集合
		myPlane = (MyPlane) factory.createMyPlane(getResources());// 生产玩家的飞机
		myPlane.setMainView(this);

		for (int i = 0; i < SmallPlane.sumCount; i++) {
			// 生产小型敌机
			SmallPlane smallPlane = (SmallPlane) factory
					.createSmallPlane(getResources());
			enemyPlanes.add(smallPlane);
		}
		for (int i = 0; i < MiddlePlane.sumCount; i++) {
			// 生产中型敌机
			MiddlePlane middlePlane = (MiddlePlane) factory
					.createMiddlePlane(getResources());
			enemyPlanes.add(middlePlane);
		}
		for (int i = 0; i < BigPlane.sumCount; i++) {
			BigPlane bigPlane = (BigPlane) factory
					.createBigPlane(getResources());
			enemyPlanes.add(bigPlane);
			bigPlane.setMyPlane(myPlane);

			bigPlanes.add(bigPlane);
		}
		// 生产BOSS敌机
		bossPlane = (BossPlane) factory.createBossPlane(getResources());
		bossPlane.setMyPlane(myPlane);
		enemyPlanes.add(bossPlane);
		// 生产导弹物品
		missileGoods = (MissileGoods) factory
				.createMissileGoods(getResources());
		// 生产生命物品
		lifeGoods = (LifeGoods) factory.createLifeGoods(getResources());
		// 生产子弹物品
		purpleBulletGoods = (PurpleBulletGoods) factory
				.createPurpleBulletGoods(getResources());
		redBulletGoods = (RedBulletGoods) factory
				.createRedBulletGoods(getResources());
		thread = new Thread(this);
	}

	// 视图改变的方法
	@Override
	public void surfaceChanged(SurfaceHolder arg0, int arg1, int arg2, int arg3) {
		super.surfaceChanged(arg0, arg1, arg2, arg3);
	}

	// 视图创建的方法
	@Override
	public void surfaceCreated(SurfaceHolder arg0) {
		super.surfaceCreated(arg0);
		initBitmap(); // 初始化图片资源
		for (GameObject obj : enemyPlanes) {
			obj.setScreenWH(screen_width, screen_height);
		}
		missileGoods.setScreenWH(screen_width, screen_height);
		lifeGoods.setScreenWH(screen_width, screen_height);

		purpleBulletGoods.setScreenWH(screen_width, screen_height);
		redBulletGoods.setScreenWH(screen_width, screen_height);

		myPlane.setScreenWH(screen_width, screen_height);
		myPlane.setAlive(true);
		if (thread.isAlive()) {
			thread.start();
		} else {
			thread = new Thread(this);
			thread.start();
		}
	}

	// 视图销毁的方法
	@Override
	public void surfaceDestroyed(SurfaceHolder arg0) {
		super.surfaceDestroyed(arg0);
		release();// 释放资源
		mMediaPlayer.stop();
	}

	// 响应触屏事件的方法（保留手机兼容，坐标统一换算到世界坐标）
	@Override
	public boolean onTouchEvent(MotionEvent event) {
		if (event.getAction() == MotionEvent.ACTION_UP) {
			isTouchPlane = false;
			return true;
		} else if (event.getAction() == MotionEvent.ACTION_DOWN) {
			float x = toWorldX(event);
			float y = toWorldY(event);
			// 暂停按钮
			if (x > 10 && x < 10 + play_bt_w && y > 10 && y < 10 + play_bt_h) {
				togglePause();
				return true;
			}
			// 判断玩家飞机是否被按下
			else if (x > myPlane.getObject_x()
					&& x < myPlane.getObject_x() + myPlane.getObject_width()
					&& y > myPlane.getObject_y()
					&& y < myPlane.getObject_y() + myPlane.getObject_height()) {
				if (isPlay) {
					isTouchPlane = true;
				}
				return true;
			}
			// 判断导弹按钮是否被按下
			else if (x > 10 && x < 10 + missile_bt.getWidth()
					&& y > missile_bt_y
					&& y < missile_bt_y + missile_bt.getHeight()) {
				fireMissile();
				return true;
			}
		}
		// 响应手指在屏幕移动的事件
		else if (event.getAction() == MotionEvent.ACTION_MOVE
				&& event.getPointerCount() == 1) {
			if (isTouchPlane) {
				movePlaneTo(toWorldX(event), toWorldY(event));
				return true;
			}
		}
		return false;
	}

	/* ------------------------- 遥控器按键处理 ------------------------- */

	@Override
	public boolean handleKeyDown(int keyCode, KeyEvent event) {
		switch (keyCode) {
			case KeyEvent.KEYCODE_DPAD_UP:
			case KeyEvent.KEYCODE_DPAD_DOWN:
			case KeyEvent.KEYCODE_DPAD_LEFT:
			case KeyEvent.KEYCODE_DPAD_RIGHT:
				// 记录按住状态，由游戏线程每帧推进飞机位置（遥控器不会像触屏那样连续产生事件）
				pressedKeys.add(keyCode);
				return true;
			case KeyEvent.KEYCODE_DPAD_CENTER:
			case KeyEvent.KEYCODE_ENTER:
			case KeyEvent.KEYCODE_NUMPAD_ENTER:
				// OK 键发射导弹（对应手机版点击导弹按钮）
				if (event.getRepeatCount() == 0) {
					fireMissile();
				}
				return true;
			case KeyEvent.KEYCODE_BACK:
			case KeyEvent.KEYCODE_MENU:
			case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
				// 返回 / 菜单 键暂停与继续
				if (event.getRepeatCount() == 0) {
					togglePause();
				}
				return true;
			default:
				return false;
		}
	}

	@Override
	public boolean handleKeyUp(int keyCode, KeyEvent event) {
		switch (keyCode) {
			case KeyEvent.KEYCODE_DPAD_UP:
			case KeyEvent.KEYCODE_DPAD_DOWN:
			case KeyEvent.KEYCODE_DPAD_LEFT:
			case KeyEvent.KEYCODE_DPAD_RIGHT:
				pressedKeys.remove(keyCode);
				return true;
			default:
				return false;
		}
	}

	/** 遥控器方向键推动玩家飞机（每帧执行一次，位移按真实时间缩放） */
	private void movePlaneByKeys() {
		// 世界单位/帧：乘 1.6f 保证手感，乘 timeScale 保证不同帧率下速度一致
		float speed = myPlane.getSpeed() * 1.6f * timeScale;
		float x = myPlane.getMiddle_x();
		float y = myPlane.getMiddle_y();
		if (isPressed(KeyEvent.KEYCODE_DPAD_LEFT)) {
			x -= speed;
		}
		if (isPressed(KeyEvent.KEYCODE_DPAD_RIGHT)) {
			x += speed;
		}
		if (isPressed(KeyEvent.KEYCODE_DPAD_UP)) {
			y -= speed;
		}
		if (isPressed(KeyEvent.KEYCODE_DPAD_DOWN)) {
			y += speed;
		}
		if (x != myPlane.getMiddle_x() || y != myPlane.getMiddle_y()) {
			myPlane.setMiddle_x(x);
			myPlane.setMiddle_y(y);
			clampPlane();
		}
	}

	/** 触屏拖动：朝触点方向平滑靠拢 */
	private void movePlaneTo(float x, float y) {
		float speed = myPlane.getSpeed() * timeScale;
		if (x > myPlane.getMiddle_x() + 20) {
			myPlane.setMiddle_x(myPlane.getMiddle_x() + speed);
		} else if (x < myPlane.getMiddle_x() - 20) {
			myPlane.setMiddle_x(myPlane.getMiddle_x() - speed);
		}
		if (y > myPlane.getMiddle_y() + 20) {
			myPlane.setMiddle_y(myPlane.getMiddle_y() + speed);
		} else if (y < myPlane.getMiddle_y() - 20) {
			myPlane.setMiddle_y(myPlane.getMiddle_y() - speed);
		}
		clampPlane();
	}

	/** 把玩家飞机限制在屏幕范围内（整机可见） */
	private void clampPlane() {
		float hw = myPlane.getObject_width() / 2;
		float hh = myPlane.getObject_height() / 2;
		float x = Math.max(hw, Math.min(screen_width - hw, myPlane.getMiddle_x()));
		float y = Math.max(hh, Math.min(screen_height - hh, myPlane.getMiddle_y()));
		myPlane.setMiddle_x(x);
		myPlane.setMiddle_y(y);
	}

	/** 发射导弹（手机版点击导弹按钮 / TV 版按 OK 键） */
	private void fireMissile() {
		if (!isPlay || missileCount <= 0) {
			return;
		}
		missileCount--;
		myPlane.setMissileState(true);
		sounds.playSound(5, 0);

		for (EnemyPlane pobj : enemyPlanes) {
			if (pobj.isCanCollide()) {
				pobj.attacked(GameConstant.MISSILE_HARM); // 敌机增加伤害
				if (pobj.isExplosion()) {
					addGameScore(pobj.getScore()); // 获得分数
				}
			}
		}

		// 此线程不能放在绘图函数中，否则当处于无敌状态或者导弹连续按下时，爆炸效果无法显现
		new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					Thread.sleep(GameConstant.MISSILEBOOM_TIME);
				} catch (InterruptedException e) {
					e.printStackTrace();
				} finally {
					myPlane.setMissileState(false);
				}
			}
		}).start();
	}

	/** 暂停 / 继续（手机版点击左上角按钮 / TV 版按返回键） */
	private void togglePause() {
		if (isPlay) {
			isPlay = false;
			pressedKeys.clear();
		} else {
			isPlay = true;
			synchronized (thread) {
				thread.notify();
			}
		}
		// 不在这里直接绘制：绘制统一由游戏线程完成，避免两个线程同时锁画布导致卡住
	}

	// 初始化图片资源方法
	@Override
	public void initBitmap() {
		playButton = BitmapFactory.decodeResource(getResources(),
				R.drawable.play);
		background = BitmapFactory.decodeResource(getResources(),
				R.drawable.bg_01);
		background2 = BitmapFactory.decodeResource(getResources(),
				R.drawable.bg_02);
		missile_bt = BitmapFactory.decodeResource(getResources(),
				R.drawable.missile_bt);

		life_amount = BitmapFactory.decodeResource(getResources(),
				R.drawable.life_amount);

		boom = BitmapFactory.decodeResource(getResources(), R.drawable.boom);
		plane_shield = BitmapFactory.decodeResource(getResources(), R.drawable.plane_shield);

		// TV：背景按屏幕高度等比缩放后横向平铺，不做整张拉伸
		bgScale = screen_height / background.getHeight();
		bgH = background.getHeight() * bgScale;
		play_bt_w = playButton.getWidth();
		play_bt_h = playButton.getHeight() / 2;
		bg_y = 0;
		bg_y2 = bg_y - bgH;
		missile_bt_y = screen_height - 10 - missile_bt.getHeight();

	}

	// 初始化游戏对象
	public void initObject() {
		for (EnemyPlane obj : enemyPlanes) {
			// 初始化小型敌机
			if (obj instanceof SmallPlane) {
				if (!obj.isAlive()) {
					obj.initial(speedTime, 0, 0);
					break;
				}
			}
			// 初始化中型敌机
			else if (obj instanceof MiddlePlane) {
				if (middlePlaneScore >= GameConstant.MIDDLEPLANE_APPEARSCORE) {
					if (!obj.isAlive()) {
						obj.initial(speedTime, 0, 0);
						break;
					}
				}
			}
			// 初始化大型敌机
			else if (obj instanceof BigPlane) {
				if (bigPlaneScore >= GameConstant.BIGPLANE_APPEARSCORE) {
					if (!obj.isAlive()) {
					obj.initial(speedTime, 0, 0);
						break;
					}
				}
			}
			// 初始化BOSS敌机
			else {
				if (bossPlaneScore >= GameConstant.BOSSPLANE_APPEARSCORE) {
					if (!obj.isAlive()) {
						obj.initial(speedTime, 0, 0);
						bossPlaneScore = 0;
						break;
					}
				}
			}
		}

		// 初始化导弹物品
		if (missileScore >= GameConstant.MISSILE_APPEARSCORE) {
			if (!missileGoods.isAlive()) {
				missileScore = 0;
				if (DebugConstant.MISSILEGOODS_APPEAR) {
					missileGoods.initial(0, 0, 0);
				}
			}
		}

		// 初始化生命物品
		if (lifeScore >= GameConstant.LIFE_APPEARSCORE) {
			if (!lifeGoods.isAlive()) {
				lifeScore = 0;
				if (DebugConstant.LIFEGOODS_APPEAR) {
					lifeGoods.initial(0, 0, 0);
				}
			}
		}
		// 初始化子弹1物品
		if (bulletScore >= GameConstant.BULLET1_APPEARSCORE) {
			if (!purpleBulletGoods.isAlive()) {
				bulletScore = 0;
				if (DebugConstant.BULLETGOODS1_APPEAR) {
					purpleBulletGoods.initial(0, 0, 0);
				}
			}
		}
		// 初始化子弹2物品
		if (bulletScore2 >= GameConstant.BULLET2_APPEARSCORE) {
			if (!redBulletGoods.isAlive()) {
				bulletScore2 = 0;
				if (DebugConstant.BULLETGOODS2_APPEAR) {
					redBulletGoods.initial(0, 0, 0);
				}
			}
		}

		// 初始化BOSS飞机的子弹
		if (bossPlane.isAlive()) {
			if (!myPlane.getMissileState()) {
				bossPlane.initBullet();
			}
		}

		// 初始化bigPlane的子弹，遍历所有大型机
		for (BigPlane big_plane : bigPlanes) {
			if (big_plane.isAlive()) {
				if (!myPlane.getMissileState()) {
					big_plane.initBullet();
				}
			}
		}

		myPlane.isBulletOverTime();
		myPlane.initBullet(); // 初始化玩家飞机的子弹
		// 提升等级
		if (sumScore >= speedTime * GameConstant.LEVELUP_SCORE && speedTime < GameConstant.MAXGRADE) {
			speedTime++;
		}
	}

	// 释放图片资源的方法
	@Override
	public void release() {
		for (GameObject obj : enemyPlanes) {
			obj.release();
		}

		myPlane.release();
		missileGoods.release();
		lifeGoods.release();
		purpleBulletGoods.release();
		redBulletGoods.release();

		if (!playButton.isRecycled()) {
			playButton.recycle();
		}
		if (!background.isRecycled()) {
			background.recycle();
		}
		if (!background2.isRecycled()) {
			background2.recycle();
		}
		if (!missile_bt.isRecycled()) {
			missile_bt.recycle();
		}
		if (!life_amount.isRecycled()) {
			life_amount.recycle();
		}
		if (!boom.isRecycled()) {
			boom.recycle();
		}
		if (!plane_shield.isRecycled()) {
			plane_shield.recycle();
		}
	}

	// 绘图方法
	@Override
	public void drawSelf() {
		try {
			canvas = lockSurface();
			if (canvas == null) {
				return;
			}
			canvas.drawColor(Color.BLACK); // 绘制背景色
			// 切换到世界坐标：整体按屏幕高度等比放大，16:9 下世界尺寸恒为约 1280x720
			beginWorld(canvas);
			drawBackgroundTiled(canvas, background, bg_y); // 绘制背景图（横向平铺）
			drawBackgroundTiled(canvas, background2, bg_y2); // 绘制背景图（横向平铺）
			// 绘制按钮
			canvas.save();
			canvas.clipRect(10, 10, 10 + play_bt_w, 10 + play_bt_h);
			if (isPlay) {
				canvas.drawBitmap(playButton, 10, 10, paint);
			} else {
				canvas.drawBitmap(playButton, 10, 10 - play_bt_h, paint);
			}
			canvas.restore();

			// 绘制积分文字
			paint.setTextSize(40);
			paint.setColor(Color.rgb(235, 161, 1));
			canvas.drawText("积分:" + String.valueOf(sumScore), 30 + play_bt_w,
					50, paint);
			// 绘制等级
			canvas.drawText("等级 X " + String.valueOf(speedTime),
					screen_width - 160, 50, paint);
			// 绘制生命数值
			if (mLifeAmount > 0) {
				paint.setColor(Color.BLACK);
				canvas.drawBitmap(life_amount, screen_width - 150,
						screen_height - life_amount.getHeight() - 10, paint);
				canvas.drawText("X " + String.valueOf(mLifeAmount),
						screen_width - life_amount.getWidth(),
						screen_height - 25, paint);
			}

			// 绘制爆炸效果图
			if (myPlane.getMissileState()) {
				float boom_x = myPlane.getMiddle_x() - boom.getWidth() / 2;
				float boom_y = myPlane.getMiddle_y() - boom.getHeight() / 2;

				canvas.drawBitmap(boom, boom_x, boom_y, paint);

			}

			// 绘制无敌防护效果图
			if (myPlane.isInvincible() && !myPlane.getDamaged()) {
				float plane_shield_x = myPlane.getMiddle_x() - plane_shield.getWidth() / 2;
				float plane_shield_y = myPlane.getMiddle_y() - plane_shield.getHeight() / 2;

				canvas.drawBitmap(plane_shield, plane_shield_x, plane_shield_y, paint);

			}

			// 绘制导弹按钮
			if (missileCount > 0) {
				paint.setTextSize(40);
				paint.setColor(Color.BLACK);
				canvas.drawBitmap(missile_bt, 10, missile_bt_y, paint);
				canvas.drawText("X " + String.valueOf(missileCount),
						10 + missile_bt.getWidth(), screen_height - 25, paint);// 绘制文字
			}

			// 绘制导弹物品
			if (missileGoods.isAlive()) {
				if (missileGoods.isCollide(myPlane)) {
					if (missileCount < GameConstant.MISSILE_MAXCOUNT) {
						missileCount++;
					}
					missileGoods.setAlive(false);
					sounds.playSound(6, 0);
				} else
					missileGoods.drawSelf(canvas);
			}
			// 绘制生命物品
			if (lifeGoods.isAlive()) {
				if (lifeGoods.isCollide(myPlane)) {
					if (mLifeAmount < GameConstant.LIFE_MAXCOUNT) {
						mLifeAmount++;
					}
					lifeGoods.setAlive(false);
					sounds.playSound(6, 0);
				} else
					lifeGoods.drawSelf(canvas);
			}
			// 绘制子弹物品
			if (purpleBulletGoods.isAlive()) {
				if (purpleBulletGoods.isCollide(myPlane)) {
					purpleBulletGoods.setAlive(false);
					sounds.playSound(6, 0);

					myPlane.setChangeBullet(true);
					myPlane.changeBullet(ConstantUtil.MYBULLET1);
					myPlane.setStartTime(System.currentTimeMillis());

				} else
					purpleBulletGoods.drawSelf(canvas);
			}
			// 绘制子弹2物品
			if (redBulletGoods.isAlive()) {
				if (redBulletGoods.isCollide(myPlane)) {
					redBulletGoods.setAlive(false);
					sounds.playSound(6, 0);

					myPlane.setChangeBullet(true);
					myPlane.changeBullet(ConstantUtil.MYBULLET2);
					myPlane.setStartTime(System.currentTimeMillis());

				} else
					redBulletGoods.drawSelf(canvas);
			}

			// 绘制敌机
			for (EnemyPlane obj : enemyPlanes) {
				if (obj.isAlive()) {
					obj.drawSelf(canvas);
					// 检测敌机是否与玩家的飞机碰撞
					if (obj.isCanCollide() && myPlane.isAlive()) {
						// 检测我方是否处于无敌状态或者导弹爆炸状态
						if (obj.isCollide(myPlane) && !myPlane.isInvincible()
								&& !myPlane.getMissileState()) {
							myPlane.setAlive(false);
						}
					}
				}
			}
			if (!myPlane.isAlive()) {
				sounds.playSound(4, 0); // 飞机炸毁的音效

				// 判断生命总数，数值大于零则-1，直到生命总数小于零，Gameover
				if (mLifeAmount > 0) {
					mLifeAmount--;
					myPlane.setAlive(true);
					new Thread(new Runnable() {

						@Override
						public void run() {
							myPlane.setDamaged(true);
							myPlane.setInvincibleTime(GameConstant.BOOM_TIME);
							myPlane.setDamaged(false);
							myPlane.setInvincibleTime(GameConstant.INVINCIBLE_TIME);
						}
					}).start();

				} else {
					if (DebugConstant.ETERNAL) {
						// 设置不死亡，供游戏测试使用
						threadFlag = true;
						myPlane.setAlive(true);

						// 继续实现机体受损及闪光效果
						new Thread(new Runnable() {

							@Override
							public void run() {
								myPlane.setDamaged(true);
								myPlane.setInvincibleTime(GameConstant.BOOM_TIME);
								myPlane.setDamaged(false);
								myPlane.setInvincibleTime(GameConstant.INVINCIBLE_TIME);
							}
						}).start();

					} else {
						// 正常情况，游戏结束,并停止音乐
						threadFlag = false;
						if (mMediaPlayer.isPlaying()) {
							mMediaPlayer.stop();
						}
					}

				}

			}
			myPlane.drawSelf(canvas); // 绘制玩家的飞机
			myPlane.shoot(canvas, enemyPlanes);
			if (animDue) {
				// 音效保持原始 10 次/秒节奏，否则音轨会被瞬间耗尽造成卡顿
				sounds.playSound(1, 0); // 子弹音效
			}

		} catch (Exception err) {
			err.printStackTrace();
		} finally {
			if (canvas != null) {
				endWorld(canvas);
				sfh.unlockCanvasAndPost(canvas);
			}
		}
	}

	// 背景移动的逻辑函数
	public void viewLogic() {
		// 60fps 下每帧位移按时间缩放，每秒滚动距离与原版一致
		float step = 10 * timeScale;
		bg_y += step;
		bg_y2 += step;
		// 任一张滚出屏幕底部后，把它接到另一张上方，形成无缝循环
		if (bg_y >= bgH) {
			bg_y = bg_y2 - bgH;
		}
		if (bg_y2 >= bgH) {
			bg_y2 = bg_y - bgH;
		}
	}

	// 增加游戏分数的方法
	public void addGameScore(int score) {
		middlePlaneScore += score; // 中型敌机的积分
		bigPlaneScore += score; // 大型敌机的积分
		bossPlaneScore += score; // boss型敌机的积分
		missileScore += score; // 导弹的积分
		lifeScore += score;// 生命的积分
		bulletScore += score; // 子弹的积分
		bulletScore2 += score; // 子弹的积分
		sumScore += score; // 游戏总得分
		
	}

	// 播放音效
	public void playSound(int key) {
		sounds.playSound(key, 0);
	}

	// 线程运行的方法
	@Override
	public void run() {
		long lastFrame = System.currentTimeMillis();
		while (threadFlag) {
			long startTime = System.currentTimeMillis();
			beginFrame(startTime - lastFrame); // 按真实耗时算出本帧时间比例
			lastFrame = startTime;
			if (isPlay) {
				movePlaneByKeys(); // 遥控器方向键推动战机（每帧都动，画面才顺滑）
			}
			if (animDue) {
				// 敌机、子弹、道具的生成节奏保持原版 10 次/秒，否则射速与难度会翻好几倍
				initObject();
			}
			drawSelf();
			viewLogic(); // 背景移动的逻辑
			long endTime = System.currentTimeMillis();

			if (!isPlay) {
				drawSelf(); // 再画一帧，让暂停图标立即显示
				mMediaPlayer.pause();// 音乐暂停

				synchronized (thread) {
					try {
						thread.wait();
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
				}
				// 暂停期间的时间不计入下一帧，避免继续后瞬移
				lastFrame = System.currentTimeMillis();
			} else {
				if (!mMediaPlayer.isPlaying()) {
					mMediaPlayer.start();
				}
			}

			try {
				long cost = endTime - startTime;
				if (cost < 16) {
					Thread.sleep(16 - cost); // 目标 60fps
				}
			} catch (InterruptedException err) {
				err.printStackTrace();
			}
		}
		try {
			Thread.sleep(1000);
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
		Message message = new Message();
		message.what = ConstantUtil.TO_END_VIEW;
		message.arg1 = Integer.valueOf(sumScore);
		mainActivity.getHandler().sendMessage(message);
	}
}
