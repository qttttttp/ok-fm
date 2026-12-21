package com.fongmi.android.tv;

import android.content.Context;
import android.graphics.Insets;
import android.os.Build;
import android.view.DisplayCutout;
import android.view.WindowInsets;
import android.view.WindowManager;

import com.fongmi.android.tv.bean.Style;
import com.fongmi.android.tv.setting.PlayerSetting;
import com.fongmi.android.tv.utils.ResUtil;

public class Product {

    public static int getDeviceType() {
        return 1;
    }

    public static int getColumn(Context context) {
        int count = ResUtil.isLand(context) ? 7 : 5;
        // 用入参 context 而不是 App.get()：强制改分辨率/密度后，Activity 的 configuration 与
        // Application 的可能是两套值，混用会让列数与实际可用宽度对不上。
        count = count + (ResUtil.isPad(context) ? 1 : 0);
        // |size - count| 在 size 取 0..3、count 取 5..8 时最小为 2，理论上到不了 0；
        // 但这里必须钳住，否则下游 base / column 会直接 ArithmeticException 崩掉。
        return Math.max(1, Math.abs(PlayerSetting.getSize() - count));
    }

    public static int getColumn(Context context, Style style) {
        // style.isLand() 时只减一列，如果 getColumn(context) 恰好等于 1 就会算出 0，
        // 下游 base / column 直接抛 ArithmeticException。
        return style.isLand() ? Math.max(1, getColumn(context) - 1) : getColumn(context);
    }

    public static int[] getSpec(Context context) {
        return getSpec(context, Style.rect());
    }

    public static int[] getSpec(Context context, Style style) {
        int column = getColumn(context, style);
        // space 必须用 getColumn 之后的最终列数来算：dp2px(...) 走的是 context 的密度，
        // 与 getScreenWidth(context) 的 px 单位在同一坐标系下，二者相减才有意义。
        int space = ResUtil.dp2px(context, 32) + ResUtil.dp2px(context, 16 * (column - 1)) + getCutout(context);
        if (style.isOval()) space += ResUtil.dp2px(context, column * 16);
        return getSpec(context, space, column, style);
    }

    /**
     * 横屏时把右侧导航栏占掉的宽度扣出来。
     * <p>{@link ResUtil#getScreenWidth} 在 API 30+ 走 {@code getCurrentWindowMetrics().getBounds()}，
     * 该口径按官方文档是"包含所有系统栏区域"的；而 API 28/29 走 {@code getMetrics().widthPixels}，
     * 该口径是"应用可用区"，已经扣掉了导航栏。两者差出一整个导航栏宽度（横屏约 126px）。
     * <p>列表是竖向排列、按宽度分列的，横屏多算 126px 会让每列偏宽、整行被推出屏幕右边。
     * 这里统一扣成"真正能摆放内容的宽度"，与 {@code getMetrics()} 口径对齐。
     */
    private static int getContentWidth(Context context) {
        int width = ResUtil.getScreenWidth(context);
        if (!ResUtil.isLand(context)) return width;
        // 横屏才需要扣：竖屏导航栏在底部，宽度方向本来就不受影响。
        // 全屏/沉浸模式下导航栏不可见，此时不扣，避免算出过窄的列表。
        WindowInsets insets;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
            if (wm == null) return width;
            insets = wm.getCurrentWindowMetrics().getWindowInsets();
            Insets bars = insets.getInsets(WindowInsets.Type.navigationBars());
            return Math.max(1, width - bars.left - bars.right);
        }
        return width;
    }

    private static int[] getSpec(Context context, int space, int column, Style style) {
        int base = getContentWidth(context) - space;
        // 屏幕宽度取不到（或窄到 space 都放不下）时 base 会 <= 0，除下去得到 0 或负数，
        // item 直接塌成 0 宽。这里给一个保底宽度，宁可略窄也不要让列表消失。
        if (base <= 0) base = Math.max(getContentWidth(context), ResUtil.dp2px(context, 96));
        int width = Math.max(1, base / column);
        int height = (int) (width / style.getRatio());
        return new int[]{width, height};
    }

    private static int getCutout(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return 0;
        // API 29 才有 getCutout()：低版本走上面的分支直接返回 0，不会进到这里。
        DisplayCutout cutout = ResUtil.getDisplay(context).getCutout();
        if (cutout == null) return 0;
        int left = cutout.getSafeInsetLeft();
        int right = cutout.getSafeInsetRight();
        // 左右安全区是"两侧加起来占掉的宽度"，必须相加。
        // 原来写 left | right 是按位或：0x21 | 0x42 得 0x63(99) 而实际应为 99 之外的 0x63 巧合相等，
        // 但 0x21 | 0x21 只得到 0x21(33)，两侧各 33px 的挖孔会被算成 33px 而不是 66px，
        // 于是 space 偏小、width 偏大，右侧一列被挤出屏幕。这是分辨率一变就露馅的直接原因之一。
        return left + right;
    }
}
