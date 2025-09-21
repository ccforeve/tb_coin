package com.tbautoclicker;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.util.Log;
import android.view.WindowManager;
import android.widget.Toast;

public class FloatingWindowService extends Service {

    private WindowManager mWindowManager;
    private FloatingView mFloatingView;
    
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
    
    @Override
    public void onCreate() {
        super.onCreate();
        Log.d("FloatingWindowService", "服务已创建");
        
        // 创建悬浮窗
        mFloatingView = new FloatingView(this);
        
        // 设置悬浮窗参数
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? 
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : 
                        WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | 
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS |
                        WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT
        );
        
        // 设置悬浮窗初始位置
        params.gravity = android.view.Gravity.TOP | android.view.Gravity.START;
        params.x = 0;
        params.y = 100;
        
        // 获取WindowManager并添加悬浮窗
        mWindowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        mFloatingView.setWindowManager(mWindowManager);
        mFloatingView.setLayoutParams(params);
        
        try {
            mWindowManager.addView(mFloatingView, params);
            Log.d("FloatingWindowService", "悬浮窗已成功添加");
        } catch (Exception e) {
            Log.e("FloatingWindowService", "添加悬浮窗失败: " + e.getMessage());
            Toast.makeText(this, "添加悬浮窗失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            stopSelf();
        }
    }
    
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // 检查悬浮窗权限
        if (!hasOverlayPermission()) {
            requestOverlayPermission();
        }
        
        // 在Android 8.0及以上版本，设置为前台服务以提高稳定性
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Log.d("FloatingWindowService", "设置为前台服务以提高稳定性");
            Intent notificationIntent = new Intent(this, MainActivity.class);
            PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent, 
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0);
            
            NotificationChannel channel = new NotificationChannel("floating_window_service", "悬浮窗服务", 
                    NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("用于显示和管理自动点击的悬浮窗");
            
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
            
            Notification notification = new Notification.Builder(this, "floating_window_service")
                    .setContentTitle("悬浮窗服务")
                    .setContentText("服务正在运行中，可通过悬浮窗控制自动点击")
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentIntent(pendingIntent)
                    .setOngoing(true)
                    .build();
            
            startForeground(2, notification);
        }
        
        return START_STICKY;
    }
    
    @Override
    public void onDestroy() {
        super.onDestroy();
        // 移除悬浮窗
        if (mFloatingView != null && mWindowManager != null) {
            try {
                mWindowManager.removeView(mFloatingView);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        
        // 发送广播通知MainActivity悬浮窗已关闭
        Intent broadcastIntent = new Intent();
        broadcastIntent.setAction("com.tbautoclicker.FLOATING_WINDOW_CLOSED");
        sendBroadcast(broadcastIntent);
    }
    
    // 检查是否有悬浮窗权限
    private boolean hasOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return Settings.canDrawOverlays(this);
        }
        return true;
    }
    
    // 请求悬浮窗权限
    private void requestOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            Toast.makeText(this, "请授予悬浮窗权限以使用此功能", Toast.LENGTH_LONG).show();
        }
    }
}