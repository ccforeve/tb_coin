package com.tbautoclicker;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AutoClickService extends AccessibilityService {

    private static final String TAG = "AutoClickService";
    private static final long CLICK_DELAY = 1000; // 1秒延迟
    private static final long PROCESS_DELAY = 2000; // 流程步骤间延迟
    private static final long RESET_DELAY = 10000; // 10秒后重置流程状态
    private Handler handler = new Handler(Looper.getMainLooper());
    private Runnable clickRunnable;
    private int currentStep = 0; // 当前流程步骤，0表示未开始，1-4表示四个步骤
    private boolean isProcessingSteps = false; // 是否正在执行四步流程
    private long lastProcessTime = 0; // 上次处理时间戳
    private boolean isAutoClickEnabled = true; // 自动点击功能的总开关，默认为开启

    
    // 将事件类型转换为可读的字符串
    private String getEventTypeString(int eventType) {
        switch (eventType) {
            case AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED: return "TYPE_WINDOW_STATE_CHANGED";
            case AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED: return "TYPE_WINDOW_CONTENT_CHANGED";
            case AccessibilityEvent.TYPE_VIEW_CLICKED: return "TYPE_VIEW_CLICKED";
            case AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED: return "TYPE_VIEW_TEXT_CHANGED";
            default: return "UNKNOWN_EVENT_TYPE(" + eventType + ")";
        }
    }
    
    // 检查并重置超时的流程
    private void checkAndResetProcessTimeout() {
        if (isProcessingSteps && System.currentTimeMillis() - lastProcessTime > RESET_DELAY) {
            Log.d(TAG, "流程执行超时，重置状态");
            resetProcessState();
            showToast("流程执行超时，已重置");
        }
    }
    
    // 重置流程状态
    private void resetProcessState() {
        isProcessingSteps = false;
        currentStep = 0;
        lastProcessTime = 0;
    }

    private void findAndClickOrangeButton(AccessibilityNodeInfo node) {
        if (node == null) return;

        Log.d(TAG, "执行通用点击逻辑");
        
        // 查找通用目标按钮
        List<String> targetKeywords = new ArrayList<>();
        targetKeywords.add("领取");
        targetKeywords.add("签到");
        targetKeywords.add("奖励");
        targetKeywords.add("任务");
        targetKeywords.add("赚");
        
        boolean foundTargetButton = false;
        for (String keyword : targetKeywords) {
            List<AccessibilityNodeInfo> targetNodes = findButtonByText(node, keyword);
            Log.d(TAG, "通用查找关键词'" + keyword + "'，找到" + targetNodes.size() + "个可点击节点");
            
            if (!targetNodes.isEmpty()) {
                String buttonText = targetNodes.get(0).getText() != null ? targetNodes.get(0).getText().toString() : "可点击按钮";
                performClick(targetNodes.get(0), "自动点击: " + buttonText);
                // 释放节点资源
                for (AccessibilityNodeInfo targetNode : targetNodes) {
                    targetNode.recycle();
                }
                foundTargetButton = true;
                break;
            }
        }

        if (!foundTargetButton) {
            Log.d(TAG, "未找到目标按钮，尝试查找通用可点击按钮");
            // 如果没有找到淘金币相关按钮，查找通用橙色按钮
            List<AccessibilityNodeInfo> allNodes = node.findAccessibilityNodeInfosByText(".*");
            Log.d(TAG, "找到所有文本节点数: " + allNodes.size());
            
            for (AccessibilityNodeInfo currentNode : allNodes) {
                if (currentNode.isClickable()) {
                    String nodeText = currentNode.getText() != null ? currentNode.getText().toString() : "无文本";
                    String nodeDesc = currentNode.getContentDescription() != null ? currentNode.getContentDescription().toString() : "无描述";
                    
                    if (isTargetButton(currentNode)) {
                        Log.d(TAG, "找到匹配的目标按钮: " + nodeText + " (描述: " + nodeDesc + ")");
                        performClick(currentNode);
                        currentNode.recycle();
                        return;
                    } else {
                        Log.v(TAG, "跳过非目标按钮: " + nodeText + " (描述: " + nodeDesc + ")");
                    }
                }
                currentNode.recycle();
            }
            
            Log.w(TAG, "未找到任何可点击的目标按钮");
        }
    }

    private boolean isTargetButton(AccessibilityNodeInfo node) {
        if (node == null || !node.isClickable()) return false;

        // 检查文本内容（通用目标按钮文本）
        CharSequence text = node.getText();
        CharSequence contentDescription = node.getContentDescription();
        
        // 通用目标按钮关键词集合
        Set<String> targetKeywords = new HashSet<>();
        targetKeywords.add("领取");
        targetKeywords.add("签到");
        targetKeywords.add("奖励");
        targetKeywords.add("任务");
        targetKeywords.add("赚");
        targetKeywords.add("去");
        targetKeywords.add("立即");
        
        if (text != null) {
            String textStr = text.toString().toLowerCase();
            for (String keyword : targetKeywords) {
                if (textStr.contains(keyword.toLowerCase())) {
                    return true;
                }
            }
            // 通用按钮关键词 - 增强识别能力
            if (textStr.contains("点击") || textStr.contains("立即") || 
                textStr.contains("去完成") || textStr.contains("去领取") || 
                textStr.contains("去逛逛") || textStr.contains("去查看")) {
                return true;
            }
        }
        
        if (contentDescription != null) {
            String descStr = contentDescription.toString().toLowerCase();
            for (String keyword : targetKeywords) {
                if (descStr.contains(keyword.toLowerCase())) {
                    return true;
                }
            }
            // 检查内容描述中的通用关键词
            if (descStr.contains("点击") || descStr.contains("立即")) {
                return true;
            }
        }

        // 如果文本和描述都没有匹配，但按钮是可点击的，尝试检查其资源ID
        // 这是一个最后的尝试，因为不同版本的资源ID可能不同
        try {
            // 获取节点的资源描述符
            String resourceName = node.getViewIdResourceName();
            if (resourceName != null) {
                // 检查资源名称是否包含常见的按钮标识符
                if (resourceName.contains("button") || 
                    resourceName.contains("btn") || 
                    resourceName.contains("click") || 
                    resourceName.contains("coin")) {
                    return true;
                }
            }
        } catch (Exception e) {
            // 忽略异常，这只是一个辅助检查
        }

        return false;
    }

    private void performClick(AccessibilityNodeInfo node, String toastMessage) {
        if (node != null && node.isClickable()) {
            node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            // 显示点击反馈
            showToast(toastMessage);
        }
    }

    // 开始自动点击流程
    private void startAutoClickProcess(AccessibilityNodeInfo rootNode) {
        Log.d(TAG, "尝试开始自动点击流程");
        
        // 使用通用关键词寻找目标按钮
        List<String> targetTexts = new ArrayList<>();
        targetTexts.add("领取");
        targetTexts.add("签到");
        targetTexts.add("任务");
        targetTexts.add("奖励");
        targetTexts.add("每日");
        targetTexts.add("赚");
        targetTexts.add("去");
        
        boolean foundAnyButton = false;
        for (String text : targetTexts) {
            List<AccessibilityNodeInfo> targetIcons = findButtonByText(rootNode, text);
            Log.d(TAG, "查找关键词'" + text + "'，找到" + targetIcons.size() + "个可点击节点");
            
            if (!targetIcons.isEmpty()) {
                performClick(targetIcons.get(0), "正在点击'" + text + "'按钮");
                isProcessingSteps = true;
                currentStep = 1; // 第一步已完成
                lastProcessTime = System.currentTimeMillis();
                Log.d(TAG, "成功点击" + text + "，进入流程第1步");
                // 释放节点资源
                for (AccessibilityNodeInfo node : targetIcons) {
                    node.recycle();
                }
                return;
            }
        }
        
        // 如果没有找到目标按钮，显示提示
        Log.d(TAG, "未找到目标按钮，执行通用点击");
        showToast("未找到目标按钮，请确保在正确的页面");
    }

    // 继续自动点击流程
    private void continueAutoClickProcess(AccessibilityNodeInfo rootNode) {
        Log.d(TAG, "继续自动点击流程，当前步骤: " + currentStep);
        
        switch (currentStep) {
            case 1:
                // 寻找并点击"点击领取"按钮，支持多种文本变体 - 针对淘宝10.53.12版本优化
                List<String> claimTexts = new ArrayList<>();
                claimTexts.add("点击领取");
                claimTexts.add("立即领取");
                claimTexts.add("领取金币");
                claimTexts.add("领金币");
                claimTexts.add("去领取");
                
                for (String text : claimTexts) {
                    List<AccessibilityNodeInfo> claimButtons = findButtonByText(rootNode, text);
                    Log.d(TAG, "查找关键词'" + text + "'，找到" + claimButtons.size() + "个可点击节点");
                    
                    if (!claimButtons.isEmpty()) {
                        performClick(claimButtons.get(0), "正在点击'" + text + "'按钮");
                        currentStep = 2; // 第二步已完成
                        lastProcessTime = System.currentTimeMillis();
                        Log.d(TAG, "成功点击" + text + "，进入流程第2步");
                        // 释放节点资源
                        for (AccessibilityNodeInfo node : claimButtons) {
                            node.recycle();
                        }
                        return;
                    }
                }
                Log.w(TAG, "未找到第1步对应的按钮，检查是否在正确的页面");
                break;
            case 2:
                // 寻找并点击"赚更多金币"按钮 - 针对淘宝10.53.12版本优化
                List<String> earnMoreTexts = new ArrayList<>();
                earnMoreTexts.add("赚更多金币");
                earnMoreTexts.add("去赚钱");
                earnMoreTexts.add("做任务赚金币");
                earnMoreTexts.add("赚金币任务");
                earnMoreTexts.add("金币任务");
                
                for (String text : earnMoreTexts) {
                    List<AccessibilityNodeInfo> earnMoreButtons = findButtonByText(rootNode, text);
                    Log.d(TAG, "查找关键词'" + text + "'，找到" + earnMoreButtons.size() + "个可点击节点");
                    
                    if (!earnMoreButtons.isEmpty()) {
                        performClick(earnMoreButtons.get(0), "正在点击'" + text + "'按钮");
                        currentStep = 3; // 第三步已完成
                        lastProcessTime = System.currentTimeMillis();
                        Log.d(TAG, "成功点击" + text + "，进入流程第3步");
                        // 释放节点资源
                        for (AccessibilityNodeInfo node : earnMoreButtons) {
                            node.recycle();
                        }
                        return;
                    }
                }
                Log.w(TAG, "未找到第2步对应的按钮，检查是否在正确的页面");
                break;
            case 3:
                // 在任务列表中寻找并点击"领取奖励"按钮 - 针对淘宝10.53.12版本优化
                List<String> rewardTexts = new ArrayList<>();
                rewardTexts.add("领取奖励");
                rewardTexts.add("领取金币");
                rewardTexts.add("立即领取");
                rewardTexts.add("领金币");
                rewardTexts.add("去领取");
                rewardTexts.add("领取成功");
                
                for (String text : rewardTexts) {
                    List<AccessibilityNodeInfo> rewardButtons = findButtonByText(rootNode, text);
                    Log.d(TAG, "查找关键词'" + text + "'，找到" + rewardButtons.size() + "个可点击节点");
                    
                    if (!rewardButtons.isEmpty()) {
                        performClick(rewardButtons.get(0), "正在点击'" + text + "'按钮");
                        currentStep = 4; // 第四步已完成
                        lastProcessTime = System.currentTimeMillis();
                        Log.d(TAG, "成功点击" + text + "，进入流程第4步");
                        
                        // 流程结束，重置状态
                        handler.postDelayed(() -> {
                            resetProcessState();
                            showToast("自动点击流程已完成");
                            Log.d(TAG, "流程已完成并重置状态");
                        }, PROCESS_DELAY);
                        
                        // 释放节点资源
                        for (AccessibilityNodeInfo node : rewardButtons) {
                            node.recycle();
                        }
                        return;
                    }
                }
                Log.w(TAG, "未找到第3步对应的按钮，检查是否在正确的页面");
                break;
        }
        
        // 如果当前步骤没有找到对应的按钮，尝试通用点击
        findAndClickOrangeButton(rootNode);
    }

    // 通过文本内容查找按钮节点
    private List<AccessibilityNodeInfo> findButtonByText(AccessibilityNodeInfo rootNode, String text) {
        List<AccessibilityNodeInfo> nodes = new ArrayList<>();
        
        if (rootNode == null || text == null || text.isEmpty()) {
            return nodes;
        }
        
        try {
            // 1. 首先尝试通过精确文本查找
            List<AccessibilityNodeInfo> exactNodes = rootNode.findAccessibilityNodeInfosByText(text);
            if (!exactNodes.isEmpty()) {
                for (AccessibilityNodeInfo node : exactNodes) {
                    if (node.isClickable()) {
                        nodes.add(node);
                    } else {
                        node.recycle(); // 释放不可点击的节点
                    }
                }
                if (!nodes.isEmpty()) {
                    return nodes;
                }
            }
            
            // 2. 尝试通过模糊匹配文本查找
            String lowerText = text.toLowerCase();
            List<AccessibilityNodeInfo> allClickableNodes = findAllClickableNodes(rootNode);
            
            for (AccessibilityNodeInfo node : allClickableNodes) {
                boolean foundMatch = false;
                
                // 检查文本
                if (node.getText() != null) {
                    String nodeText = node.getText().toString().toLowerCase();
                    if (nodeText.contains(lowerText)) {
                        foundMatch = true;
                    }
                }
                
                // 检查内容描述
                if (!foundMatch && node.getContentDescription() != null) {
                    String nodeDesc = node.getContentDescription().toString().toLowerCase();
                    if (nodeDesc.contains(lowerText)) {
                        foundMatch = true;
                    }
                }
                
                if (foundMatch) {
                    nodes.add(node);
                } else {
                    node.recycle(); // 释放不匹配的节点
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "查找按钮时出错: " + e.getMessage());
        }
        
        return nodes;
    }
    
    // 查找所有可点击的节点
    private List<AccessibilityNodeInfo> findAllClickableNodes(AccessibilityNodeInfo node) {
        List<AccessibilityNodeInfo> clickableNodes = new ArrayList<>();
        
        if (node == null) {
            return clickableNodes;
        }
        
        // 检查当前节点是否可点击
        if (node.isClickable()) {
            clickableNodes.add(node);
        } else {
            // 递归检查子节点
            for (int i = 0; i < node.getChildCount(); i++) {
                AccessibilityNodeInfo childNode = node.getChild(i);
                if (childNode != null) {
                    List<AccessibilityNodeInfo> childClickableNodes = findAllClickableNodes(childNode);
                    clickableNodes.addAll(childClickableNodes);
                }
            }
        }
        
        return clickableNodes;
    }

    // 保留原有方法，以便兼容通用点击场景
    private void performClick(AccessibilityNodeInfo node) {
        performClick(node, "已自动点击按钮");
    }

    private void showToast(String message) {
        handler.post(() -> {
            Toast.makeText(getApplicationContext(), message, Toast.LENGTH_SHORT).show();
            Log.d(TAG, "Toast提示: " + message);
        });
    }

    @Override
    public void onInterrupt() {
        if (clickRunnable != null) {
            handler.removeCallbacks(clickRunnable);
        }
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        
        // 在Android 8.0及以上版本，设置为前台服务以提高稳定性
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Log.d(TAG, "设置为前台服务以提高稳定性");
            Intent notificationIntent = new Intent(this, MainActivity.class);
            PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE);
            
            NotificationChannel channel = new NotificationChannel("auto_click_service", "自动点击辅助功能", 
                    NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("用于自动点击指定界面中的按钮");
            
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
            
            Notification notification = new Notification.Builder(this, "auto_click_service")
                    .setContentTitle("自动点击辅助功能")
                    .setContentText("服务正在运行中...")
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentIntent(pendingIntent)
                    .setOngoing(true)
                    .build();
            
            startForeground(1, notification);
        }
        
        AccessibilityServiceInfo info = new AccessibilityServiceInfo();
        // 添加更多事件类型以提高系统识别度
        info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED | 
                          AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED |
                          AccessibilityEvent.TYPE_VIEW_CLICKED |
                          AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED;
        
        // 使用包含声音的反馈类型组合，这有助于在HyperOS等系统上被识别为有实际功能的无障碍服务
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC | 
                           AccessibilityServiceInfo.FEEDBACK_SPOKEN;
        
        info.notificationTimeout = 100;
        
        // 使用更完整的标志组合
        info.flags = AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS |
                     AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS |
                     AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;
        
        // 不指定特定应用包名，让辅助功能适用于所有应用
        info.packageNames = null;
        
        // 确保可以执行手势操作（Android 8.0+）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_TOUCH_EXPLORATION_MODE;
        }
        
        // 允许访问所有窗口（Android 12+）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_ACCESSIBILITY_BUTTON;
        }
        
        // 针对MIUI/HyperOS系统的额外优化
        if (isMiuiOrHyperOS()) {
            // 在小米系统上添加特殊处理
            Log.d(TAG, "检测到MIUI/HyperOS系统，应用特殊优化");
            // 添加更多标准无障碍功能标志以提高识别度
            info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_ENHANCED_WEB_ACCESSIBILITY;
        }
        
        setServiceInfo(info);
        
        // 打印配置信息以便调试
        Log.d(TAG, "辅助功能配置完成，适用于所有应用");
        Log.d(TAG, "事件类型: WINDOW_STATE_CHANGED | WINDOW_CONTENT_CHANGED | VIEW_CLICKED | VIEW_TEXT_CHANGED");
        
        showToast("自动点击辅助功能已启动");
        
        // 通用模式：等待用户手动打开需要辅助的应用
        showToast("请手动打开需要辅助的应用");
        Log.d(TAG, "辅助功能已启动，请用户手动打开目标应用");
        
        // 移除特定于淘宝的检查和自动打开逻辑
    }
    
    // 移除特定于淘宝的方法，保留通用的应用检查方法
    
    // 检查应用是否已安装
    private boolean isAppInstalled(String packageName) {
        try {
            PackageManager pm = getPackageManager();
            pm.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            Log.d(TAG, "未安装应用: " + packageName);
            return false;
        }
    }
    
    // 检查应用是否在前台运行
    private boolean isAppInForeground(String packageName) {
        ActivityManager activityManager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        List<ActivityManager.RunningAppProcessInfo> appProcesses = activityManager.getRunningAppProcesses();
        
        if (appProcesses == null) {
            return false;
        }
        
        for (ActivityManager.RunningAppProcessInfo appProcess : appProcesses) {
            if (appProcess.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND &&
                appProcess.processName.equals(packageName)) {
                return true;
            }
        }
        
        // 对于Android 5.0以上版本，也可以使用getRunningTasks来检查
        try {
            List<ActivityManager.RunningTaskInfo> runningTasks = activityManager.getRunningTasks(1);
            if (runningTasks != null && !runningTasks.isEmpty()) {
                ComponentName topActivity = runningTasks.get(0).topActivity;
                if (topActivity != null && topActivity.getPackageName().equals(packageName)) {
                    return true;
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "检查前台应用时出错: " + e.getMessage());
        }
        
        return false;
    }

    // 检测是否为MIUI或HyperOS系统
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
                (brand != null && brand.toLowerCase().contains("redmi"))) {
                return true;
            }
        } catch (Exception e) {
            Log.e(TAG, "检测系统类型时出错: " + e.getMessage());
        }
        return false;
    }
    
    // 获取系统属性
    private String getSystemProperty(String key) {
        try {
            Class<?> systemProperties = Class.forName("android.os.SystemProperties");
            java.lang.reflect.Method get = systemProperties.getMethod("get", String.class);
            return (String) get.invoke(null, key);
        } catch (Exception e) {
            Log.e(TAG, "获取系统属性失败: " + key);
            return null;
        }
    }
    
    // 移除特定于淘宝的打开应用方法
    
    // 处理来自悬浮窗的命令
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getAction() != null) {
            String action = intent.getAction();
            Log.d(TAG, "接收到命令: " + action);
            
            switch (action) {
                case "com.tbautoclicker.action.START_CLICK":
                    // 启动自动点击
                    isAutoClickEnabled = true;
                    showToast("自动点击已启动");
                    break;
                case "com.tbautoclicker.action.STOP_CLICK":
                    // 停止自动点击
                    isAutoClickEnabled = false;
                    resetProcessState();
                    showToast("自动点击已停止");
                    break;
            }
        }
        
        return super.onStartCommand(intent, flags, startId);
    }
    
    // 修改onAccessibilityEvent方法，添加总开关控制
    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // 如果自动点击功能已被关闭，则不执行任何操作
        if (!isAutoClickEnabled) {
            return;
        }
        
        // 记录接收到的事件类型和来源包名
        String eventType = getEventTypeString(event.getEventType());
        String packageName = event.getPackageName() != null ? event.getPackageName().toString() : "Unknown";
        Log.d(TAG, "接收到事件: " + eventType + ", 来源: " + packageName);
        
        if (event.getEventType() == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ||
            event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            
            // 检查并重置超时的流程
            checkAndResetProcessTimeout();
            
            // 取消之前的点击任务
            if (clickRunnable != null) {
                handler.removeCallbacks(clickRunnable);
            }

            // 延迟执行点击操作，避免频繁点击
            clickRunnable = () -> {
                AccessibilityNodeInfo rootNode = getRootInActiveWindow();
                if (rootNode != null) {
                    Log.d(TAG, "开始处理窗口事件，当前步骤: " + currentStep + ", 是否在处理: " + isProcessingSteps);
                    Log.d(TAG, "根节点子节点数量: " + rootNode.getChildCount());
                    
                    // 先尝试执行四步流程
                    if (!isProcessingSteps && currentStep == 0) {
                        // 开始新的四步流程
                        startAutoClickProcess(rootNode);
                    } else if (isProcessingSteps) {
                        // 继续执行四步流程
                        continueAutoClickProcess(rootNode);
                    } else {
                        // 执行原有的通用点击逻辑
                        findAndClickOrangeButton(rootNode);
                    }
                    rootNode.recycle();
                } else {
                    Log.w(TAG, "无法获取窗口根节点，可能是因为权限问题或窗口尚未加载完成");
                }
            };
            handler.postDelayed(clickRunnable, CLICK_DELAY);
        }
    }
}