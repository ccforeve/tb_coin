package com.tbautoclicker;

import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.BroadcastReceiver;
import android.content.ServiceConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.provider.Settings;
import android.util.Log;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private TextView statusText;
    private Button enableButton;
    private Button openTaobaoButton;
    private Button showFloatingWindowButton;
    private BroadcastReceiver floatingWindowClosedReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        enableButton = findViewById(R.id.enableButton);
        openTaobaoButton = findViewById(R.id.openTaobaoButton);
        showFloatingWindowButton = findViewById(R.id.showFloatingWindowButton);

        enableButton.setOnClickListener(v -> {
            // 打开无障碍服务设置页面
            Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            
            // 处理MIUI系统特殊情况
            handleMiuiSettings();
            
            // 添加更详细的用户指导，特别针对小米设备（包括HyperOS系统）
            String detailedGuide;
            
            // 根据系统类型显示不同的指引
            if (isHyperOS()) {
                // HyperOS系统专属指引
                detailedGuide = "HyperOS系统辅助功能设置指引：\n" +
                               "\n=== 第一步：安装应用并授予基础权限 ===\n" +
                               "1. 确保应用已成功安装\n" +
                               "2. 首次打开时会弹出权限请求，全部点击'允许'\n" +
                               "\n=== 第二步：进入辅助功能设置 ===\n" +
                               "1. 打开手机'设置'应用\n" +
                               "2. 向下滑动找到'辅助功能'选项并点击\n" +
                               "   (注意：HyperOS系统中'辅助功能'通常直接显示在设置主页)\n" +
                               "\n=== 第三步：查找并启用服务 ===\n" +
                               "1. 在辅助功能页面中，直接查找'已下载的服务'或'安装的服务'\n" +
                               "2. 点击进入'已下载的服务'\n" +
                               "3. 在列表中找到'自动点击辅助功能'\n" +
                               "4. 点击右侧开关开启服务\n" +
                               "5. 如果弹出确认对话框，点击'确定'\n" +
                               "\n=== 特殊权限处理 ===\n" +
                               "- HyperOS系统中，辅助功能通常不需要通过'特殊权限管理'来设置\n" +
                               "- 直接在辅助功能设置中找到并开启即可\n" +
                               "\n=== 找不到服务的解决方案 ===\n" +
                               "- 如果在'已下载的服务'中找不到：\n" +
                               "  1. 重启手机后再次查找\n" +
                               "  2. 在设置顶部搜索框直接输入'辅助功能'或'服务'\n" +
                               "  3. 确认应用已正确安装：设置 → 应用设置 → 应用管理 → 查看是否有'自动点击辅助功能'\n" +
                               "  4. 尝试卸载后重新安装应用\n" +
                               "\n=== HyperOS系统特别说明 ===\n" +
                               "- HyperOS系统对辅助功能有更严格的安全检查\n" +
                               "- 请确保应用已授予所有必要权限\n" +
                               "- 若服务开启后消失，请检查：设置 → 应用设置 → 应用管理 → 自动点击辅助功能 → 权限管理 → 确保所有权限已开启\n" +
                               "- 建议在开启服务后，将应用添加到电池优化白名单中"; 
            } else {
                // 小米设备通用指引
                detailedGuide = "小米设备辅助功能设置指引：\n" +
                               "\n=== 第一步：安装应用并授予基础权限 ===\n" +
                               "1. 确保应用已成功安装\n" +
                               "2. 首次打开时会弹出权限请求，全部点击'允许'\n" +
                               "\n=== 第二步：进入辅助功能设置 ===\n" +
                               "1. 打开手机'设置'应用\n" +
                               "2. 向下滑动找到'更多设置'选项并点击\n" +
                               "3. 点击进入'辅助功能'选项\n" +
                               "\n=== 第三步：查找并启用服务 ===\n" +
                               "1. 在辅助功能页面中，直接查找'已下载的服务'或'安装的服务'\n" +
                               "2. 点击进入'已下载的服务'\n" +
                               "3. 在列表中找到'自动点击辅助功能'\n" +
                               "4. 点击右侧开关开启服务\n" +
                               "5. 如果弹出确认对话框，点击'确定'\n" +
                               "\n=== 特殊权限处理 ===\n" +
                               "- MIUI系统中，辅助功能通常不需要通过'特殊权限管理'来设置\n" +
                               "- 直接在辅助功能设置中找到并开启即可\n" +
                               "\n=== 找不到服务的解决方案 ===\n" +
                               "- 如果在'已下载的服务'中找不到：\n" +
                               "  1. 重启手机后再次查找\n" +
                               "  2. 在设置顶部搜索框直接输入'辅助功能'\n" +
                               "  3. 确认应用已正确安装：设置 → 应用设置 → 应用管理 → 查看是否有'自动点击辅助功能'\n" +
                               "  4. 尝试卸载后重新安装应用\n" +
                               "\n=== 重要说明 ===\n" +
                               "- MIUI系统的设置界面与原生Android有所不同\n" +
                               "- 无需寻找'特殊权限管理'路径，直接在辅助功能设置中操作\n" +
                               "- 若服务开启后消失，请检查应用是否被电池优化限制"; 
            }
            
            Toast.makeText(this, detailedGuide, Toast.LENGTH_LONG).show();
            
            startActivity(intent);
        });

        openTaobaoButton.setOnClickListener(v -> {
            // 先启动悬浮窗服务
            startFloatingWindowService();
            
            // 然后尝试打开淘宝应用
            String taobaoPackageName = "com.taobao.taobao";
            if (isAppInstalled(taobaoPackageName)) {
                try {
                    Intent taobaoIntent = getPackageManager().getLaunchIntentForPackage(taobaoPackageName);
                    if (taobaoIntent != null) {
                        startActivity(taobaoIntent);
                        Toast.makeText(this, "正在打开淘宝应用...", Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception e) {
                    Toast.makeText(this, "打开淘宝应用失败", Toast.LENGTH_SHORT).show();
                    Log.e("MainActivity", "打开淘宝应用失败: " + e.getMessage());
                }
            } else {
                Toast.makeText(this, "未检测到已安装的淘宝应用", Toast.LENGTH_SHORT).show();
            }
        });

        showFloatingWindowButton.setOnClickListener(v -> {
            // 显示悬浮窗
            startFloatingWindowService();
        });

        // 检查服务状态
        checkServiceStatus();
        
        // 应用启动时自动启动悬浮窗服务
        startFloatingWindowService();
        
        // 初始化广播接收器，用于监听悬浮窗关闭事件
        floatingWindowClosedReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (intent != null && "com.tbautoclicker.FLOATING_WINDOW_CLOSED".equals(intent.getAction())) {
                    // 悬浮窗已关闭，更新按钮可见性
                    updateFloatingWindowButtonVisibility();
                }
            }
        };
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkServiceStatus();
        updateFloatingWindowButtonVisibility();
        
        // 注册广播接收器
        IntentFilter filter = new IntentFilter();
        filter.addAction("com.tbautoclicker.FLOATING_WINDOW_CLOSED");
        registerReceiver(floatingWindowClosedReceiver, filter);
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        
        // 取消注册广播接收器
        try {
            unregisterReceiver(floatingWindowClosedReceiver);
        } catch (Exception e) {
            // 如果接收器未注册，忽略异常
        }
    }

    // 更新悬浮窗按钮的可见性
    private void updateFloatingWindowButtonVisibility() {
        if (isFloatingWindowServiceRunning()) {
            showFloatingWindowButton.setVisibility(Button.GONE);
        } else {
            showFloatingWindowButton.setVisibility(Button.VISIBLE);
        }
    }

    // 检查悬浮窗服务是否正在运行
    private boolean isFloatingWindowServiceRunning() {
        try {
            // 使用ActivityManager检查服务是否运行
            ActivityManager activityManager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            for (ActivityManager.RunningServiceInfo service : activityManager.getRunningServices(Integer.MAX_VALUE)) {
                if (FloatingWindowService.class.getName().equals(service.service.getClassName())) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private void checkServiceStatus() {
        AccessibilityManager accessibilityManager = (AccessibilityManager) 
                getSystemService(ACCESSIBILITY_SERVICE);
        
        boolean isServiceEnabled = accessibilityManager.getEnabledAccessibilityServiceList(
                android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                .stream()
                .anyMatch(service -> service.getId().contains("com.tbautoclicker"));

        if (isServiceEnabled) {
            statusText.setText(getString(R.string.service_status) + ": " + getString(R.string.service_enabled));
            enableButton.setEnabled(false);
            enableButton.setText("服务已开启");
        } else {
            statusText.setText(getString(R.string.service_status) + ": " + getString(R.string.service_disabled));
            enableButton.setEnabled(true);
            enableButton.setText(getString(R.string.enable_service));
        }
    }

    // 处理MIUI和HyperOS系统特殊设置，特别优化小米10设备
    private void handleMiuiSettings() {
        try {
            // 对于小米设备（包括小米10），先尝试直接打开无障碍服务列表
            if (isMiuiOrHyperOS()) {
                // 尝试多种MIUI和HyperOS的特定设置路径
                String[][] miuiPaths = {
                    {"com.miui.securitycenter", "com.miui.permcenter.access.AccessibilitySettings"}, // 标准MIUI路径
                    {"com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity"}, // 权限编辑器
                    {"com.android.settings", "com.android.settings.Settings$AccessibilitySettingsActivity"}, // Android标准路径
                    {"com.xiaomi.misettings", "com.xiaomi.misettings.accessibility.AccessibilitySettings"}, // HyperOS可能的路径
                    {"com.xiaomi.misettings", "com.xiaomi.misettings.security.PermissionsEditorActivity"} // 小米10可能的权限编辑路径
                };
                
                boolean found = false;
                for (String[] path : miuiPaths) {
                    try {
                        Intent intent = new Intent();
                        intent.setClassName(path[0], path[1]);
                        intent.putExtra("package_name", getPackageName()); // 传递包名以直接定位服务
                        startActivity(intent);
                        found = true;
                        break;
                    } catch (Exception e) {
                        // 尝试下一个路径
                    }
                }
                
                // 如果所有特定路径都失败，尝试通用无障碍设置
                if (!found) {
                    try {
                        Intent miuiIntent = new Intent();
                        miuiIntent.setAction("android.settings.ACCESSIBILITY_SETTINGS");
                        miuiIntent.putExtra("show_all_apps", true);
                        miuiIntent.putExtra("filter_type", "all");
                        startActivity(miuiIntent);
                    } catch (Exception e) {
                        // 继续使用通用设置
                    }
                }
            }
        } catch (Exception e) {
            // 如果MIUI特有设置不存在，继续使用通用设置
        }
    }
    
    // 检测是否为小米设备（MIUI或HyperOS系统）
    private boolean isMiuiOrHyperOS() {
        try {
            // 尝试通过系统属性判断
            String miuiVersion = getSystemProperty("ro.miui.ui.version.name");
            if (miuiVersion != null && !miuiVersion.isEmpty()) {
                // MIUI系统会有MIUI版本号
                return true;
            }
            
            // 尝试检测HyperOS特有属性
            String hyperOSVersion = getSystemProperty("ro.hyperos.version");
            if (hyperOSVersion != null && !hyperOSVersion.isEmpty()) {
                return true;
            }
            
            // 尝试检查小米特定制造商信息
            String manufacturer = Build.MANUFACTURER;
            String brand = Build.BRAND;
            if ((manufacturer != null && manufacturer.toLowerCase().contains("xiaomi")) ||
                (brand != null && brand.toLowerCase().contains("redmi")) ||
                (brand != null && brand.toLowerCase().contains("blackshark"))) {
                return true;
            }
        } catch (Exception e) {
            Log.e("MainActivity", "检测系统类型时出错: " + e.getMessage());
        }
        return false;
    }
    
    // 兼容旧代码的方法，会被isMiuiOrHyperOS()替代
    private boolean isHyperOS() {
        return isMiuiOrHyperOS();
    }
    
    // 获取系统属性
    private String getSystemProperty(String key) {
        try {
            Class<?> systemPropertyClass = Class.forName("android.os.SystemProperties");
            java.lang.reflect.Method getMethod = systemPropertyClass.getMethod("get", String.class);
            return (String) getMethod.invoke(null, key);
        } catch (Exception e) {
            return null;
        }
    }
    

    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1001) {
            // 重新检查无障碍服务状态
            checkServiceStatus();
        } else if (requestCode == 1002) {
            // 悬浮窗权限请求返回
            if (hasOverlayPermission()) {
                // 权限已授予，启动悬浮窗服务
                startFloatingWindowServiceInternal();
            }
        }
    }
    
    // 启动悬浮窗服务
    private void startFloatingWindowService() {
        // 检查悬浮窗权限
        if (hasOverlayPermission()) {
            startFloatingWindowServiceInternal();
        } else {
            Toast.makeText(this, "需要悬浮窗权限才能显示悬浮窗", Toast.LENGTH_SHORT).show();
            requestOverlayPermission();
        }
    }
    
    // 内部启动悬浮窗服务的方法
    private void startFloatingWindowServiceInternal() {
        // 启动悬浮窗服务
        Intent intent = new Intent(this, FloatingWindowService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
        
        Toast.makeText(this, "悬浮窗已显示，您可以通过悬浮窗控制自动点击", Toast.LENGTH_SHORT).show();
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
            startActivityForResult(intent, 1002);
        }
    }
    
    // 检查应用是否已安装
    private boolean isAppInstalled(String packageName) {
        try {
            getPackageManager().getPackageInfo(packageName, 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}