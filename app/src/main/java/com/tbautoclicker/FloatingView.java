package com.tbautoclicker;

import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.util.List;

public class FloatingView extends LinearLayout {

    private Context mContext;
    private WindowManager mWindowManager;
    private WindowManager.LayoutParams mParams;
    private float mTouchX, mTouchY;
    private int mViewX, mViewY;
    private boolean isShowingControls = false;
    private boolean isDragging = false; // 标记是否正在拖动
    private static final int DRAG_THRESHOLD = 5; // 拖动阈值（像素）
    private LinearLayout mControlsLayout;

    public FloatingView(Context context) {
        super(context);
        this.mContext = context;
        initializeView();
    }

    private void initializeView() {
        // 加载悬浮窗布局
        LayoutInflater.from(mContext).inflate(R.layout.floating_window_layout, this);
        
        // 初始化控件
        Button toggleButton = findViewById(R.id.toggle_button);
        Button startButton = findViewById(R.id.start_button);
        Button stopButton = findViewById(R.id.stop_button);
        Button closeButton = findViewById(R.id.close_button);
        mControlsLayout = findViewById(R.id.controls_layout);
        
        // 默认隐藏控制面板
        mControlsLayout.setVisibility(GONE);
        
        // 设置按钮点击事件
        toggleButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleControls();
            }
        });
        
        startButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                // 首先检查无障碍服务是否已开启
                if (!isAccessibilityServiceEnabled()) {
                    // 无障碍服务未开启，提示用户并引导到设置页面
                    Toast.makeText(mContext, "请先开启无障碍服务功能", Toast.LENGTH_SHORT).show();
                    // 跳转到无障碍服务设置页面
                    Intent settingsIntent = new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS);
                    settingsIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    mContext.startActivity(settingsIntent);
                } else {
                    // 无障碍服务已开启，启动自动点击服务
                    Intent intent = new Intent(mContext, AutoClickService.class);
                    intent.setAction("com.tbautoclicker.action.START_CLICK");
                    mContext.startService(intent);
                    Toast.makeText(mContext, "已启动自动点击", Toast.LENGTH_SHORT).show();
                }
                toggleControls();
            }
        });
        
        stopButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                // 停止自动点击服务
                Intent intent = new Intent(mContext, AutoClickService.class);
                intent.setAction("com.tbautoclicker.action.STOP_CLICK");
                mContext.startService(intent);
                Toast.makeText(mContext, "已停止自动点击", Toast.LENGTH_SHORT).show();
                toggleControls();
            }
        });
        
        closeButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                // 关闭悬浮窗
                if (mContext instanceof FloatingWindowService) {
                    ((FloatingWindowService) mContext).stopSelf();
                }
            }
        });
        
        // 设置触摸事件实现拖动 - 只有粉色按钮可以拖动
        toggleButton.setOnTouchListener(new OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        // 记录初始触摸位置
                        mTouchX = event.getRawX();
                        mTouchY = event.getRawY();
                        mViewX = mParams.x;
                        mViewY = mParams.y;
                        isDragging = false; // 重置拖动标记
                        return false; // 不消费DOWN事件，让点击事件也能触发
                    case MotionEvent.ACTION_MOVE:
                        // 计算移动距离
                        float rawDeltaX = event.getRawX() - mTouchX;
                        float rawDeltaY = event.getRawY() - mTouchY;
                        
                        // 判断是否超过拖动阈值
                        if (Math.abs(rawDeltaX) > DRAG_THRESHOLD || Math.abs(rawDeltaY) > DRAG_THRESHOLD) {
                            isDragging = true;
                        }
                        
                        // 更新悬浮窗位置
                        mParams.x = (int) (mViewX + rawDeltaX);
                        mParams.y = (int) (mViewY + rawDeltaY);
                        mWindowManager.updateViewLayout(FloatingView.this, mParams);
                        return true; // 消费MOVE事件，实现拖动
                    case MotionEvent.ACTION_UP:
                        // 如果是拖动操作，则消费UP事件，防止触发点击
                        if (isDragging) {
                            isDragging = false;
                            return true;
                        }
                        return false; // 不消费UP事件，让点击事件也能触发
                }
                return false;
            }
        });
    }
    
    private void toggleControls() {
        if (isShowingControls) {
            mControlsLayout.setVisibility(GONE);
        } else {
            mControlsLayout.setVisibility(VISIBLE);
        }
        isShowingControls = !isShowingControls;
    }
    
    public void setWindowManager(WindowManager windowManager) {
        this.mWindowManager = windowManager;
    }
    
    public void setLayoutParams(WindowManager.LayoutParams params) {
        this.mParams = params;
    }
    
    // 检查触摸点是否在视图内
    private boolean isPointInView(float x, float y, View view) {
        if (view == null) return false;
        
        int[] location = new int[2];
        view.getLocationOnScreen(location);
        
        int viewX = location[0];
        int viewY = location[1];
        int viewWidth = view.getWidth();
        int viewHeight = view.getHeight();
        
        return x >= viewX && x <= viewX + viewWidth && 
               y >= viewY && y <= viewY + viewHeight;
    }
    
    // 检查无障碍服务是否已开启
    private boolean isAccessibilityServiceEnabled() {
        AccessibilityManager accessibilityManager = 
                (AccessibilityManager) mContext.getSystemService(Context.ACCESSIBILITY_SERVICE);
        
        List<AccessibilityServiceInfo> enabledServices = 
                accessibilityManager.getEnabledAccessibilityServiceList(
                        AccessibilityServiceInfo.FEEDBACK_ALL_MASK);
        
        for (AccessibilityServiceInfo service : enabledServices) {
            if ("com.tbautoclicker/.AutoClickService".equals(service.getId())) {
                return true;
            }
        }
        
        return false;
    }
}