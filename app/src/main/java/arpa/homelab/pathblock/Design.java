package arpa.homelab.pathblock;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

final class Design {
    final Context context;
    final int background = Color.rgb(15, 20, 23);
    final int surface = Color.rgb(25, 32, 36);
    final int raised = Color.rgb(37, 48, 52);
    final int foreground = Color.rgb(230, 238, 236);
    final int muted = Color.rgb(174, 190, 186);
    final int danger = Color.rgb(255, 180, 171);
    final int accent;

    Design(Context context) {
        this.context = context;
        accent = Build.VERSION.SDK_INT >= 31
                ? context.getColor(android.R.color.system_accent1_200)
                : Color.rgb(156, 230, 205);
    }

    int dp(int pixels) {
        return Math.round(pixels * context.getResources().getDisplayMetrics().density);
    }

    GradientDrawable shape(int fill, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    RippleDrawable ripple(int fill, int radius) {
        return new RippleDrawable(ColorStateList.valueOf(0x33ffffff),
                shape(fill, radius), shape(Color.WHITE, radius));
    }

    RippleDrawable outlinedButton() {
        GradientDrawable outline = shape(surface, 24);
        outline.setStroke(dp(1), muted);
        return new RippleDrawable(ColorStateList.valueOf(0x33ffffff),
                outline, shape(Color.WHITE, 24));
    }

    LinearLayout column() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    TextView text(String content, int size, int color, boolean strong) {
        TextView view = new TextView(context);
        view.setText(content);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create(strong ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return view;
    }

    Button button(String label, int fill, int color) {
        Button button = new Button(context);
        button.setAllCaps(false);
        button.setText(label);
        button.setTextColor(color);
        button.setTextSize(14);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(dp(48));
        button.setPadding(dp(12), dp(6), dp(12), dp(6));
        button.setBackground(ripple(fill, 24));
        return button;
    }

    ImageButton icon(int resource, int color, String description) {
        ImageButton button = new ImageButton(context);
        button.setImageResource(resource);
        button.setImageTintList(ColorStateList.valueOf(color));
        button.setScaleType(android.widget.ImageView.ScaleType.CENTER);
        button.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        button.setPadding(0, 0, 0, 0);
        button.setBackground(ripple(Color.TRANSPARENT, 24));
        button.setContentDescription(description);
        if (Build.VERSION.SDK_INT >= 26) button.setTooltipText(description);
        return button;
    }
    LinearLayout sheet(String title) {
        LinearLayout content = column();
        content.setPadding(dp(20), dp(12), dp(20), dp(14));
        content.setBackground(shape(surface, 28));
        android.view.View handle = new android.view.View(context);
        handle.setBackground(shape(muted, 2));
        handle.setAlpha(.55f);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(32), dp(4));
        params.gravity = Gravity.CENTER_HORIZONTAL;
        content.addView(handle, params);
        TextView heading = text(title, 24, foreground, true);
        heading.setAccessibilityHeading(true);
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(-1, -2);
        headingParams.topMargin = dp(16);
        content.addView(heading, headingParams);
        return content;
    }

    void showSheet(Dialog dialog, LinearLayout content) {
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView outer = new ScrollView(context);
        outer.setPadding(dp(10), 0, dp(10), dp(10));
        outer.addView(content);
        dialog.setContentView(outer);
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setDimAmount(.56f);
        window.setGravity(Gravity.BOTTOM);
        dialog.setCanceledOnTouchOutside(true);
        dialog.show();
        window.setLayout(-1, -2);
    }

    Switch settingSwitch(String label) {
        Switch toggle = new Switch(context);
        toggle.setText(label);
        toggle.setTextSize(16);
        toggle.setTextColor(foreground);
        toggle.setMinHeight(dp(56));
        toggle.setSwitchPadding(dp(12));
        toggle.setThumbTintList(new ColorStateList(new int[][]{
                {android.R.attr.state_checked}, {}}, new int[]{accent, muted}));
        return toggle;
    }
}
