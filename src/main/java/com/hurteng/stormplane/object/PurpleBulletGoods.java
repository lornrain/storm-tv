package com.hurteng.stormplane.object;

/*
 * MODIFIED FILE - StormPlane TV port (https://github.com/lornrain/storm-tv)
 * Based on StormPlane by HurTeng (https://github.com/HurTeng/StormPlane),
 * Copyright 2016 HurTeng, licensed under the Apache License, Version 2.0.
 * Changes: Android TV adaptation - world-coordinate rescale, 60fps delta-time
 * loop, remote D-pad/OK key input, hardware canvas. See NOTICE for details.
 */


import android.content.res.Resources;
import android.graphics.BitmapFactory;

import com.hurteng.stormplane.myplane.R;

/**
 * 紫色弹药物品
 */
public class PurpleBulletGoods extends GameGoods{
	public PurpleBulletGoods(Resources resources) {
		super(resources);
	}
	@Override
	protected void initBitmap() {
		bmp = BitmapFactory.decodeResource(resources, R.drawable.bullet_goods1);
		object_width = bmp.getWidth();			
		object_height = bmp.getHeight();	
	}
}

