package arpa.homelab.pathblock;

import android.app.Activity;
import android.app.Dialog;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public final class SuggestionSettings extends Activity {
    private Design design;
    private VisitStore store;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false);
        getWindow().setDecorFitsSystemWindows(false);
        design = new Design(this);
        store = VisitStore.get(this);

        LinearLayout root = design.column();
        root.setBackgroundColor(design.background);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            android.graphics.Insets safe = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout());
            view.setPadding(safe.left + design.dp(20), safe.top + design.dp(8),
                    safe.right + design.dp(20), safe.bottom + design.dp(12));
            return insets;
        });
        setContentView(root);

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(bar);
        var back = design.icon(R.drawable.ic_back, design.foreground, "Back");
        back.setOnClickListener(view -> finish());
        bar.addView(back);
        TextView title = design.text("Suggestion settings", 28, design.foreground, true);
        title.setAccessibilityHeading(true);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));

        ScrollView scroll = new ScrollView(this);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout body = design.column();
        scroll.addView(body);

        LinearLayout counting = section(body, "Visit counting");
        Switch domains = design.settingSwitch("Count site visits");
        domains.setChecked(VisitStore.enabled(this, VisitStore.DOMAINS));
        counting.addView(domains);
        counting.addView(design.text("Keeps seven days of counts on this device while Chrome Guard is on.",
                14, design.muted, false));

        Switch paths = design.settingSwitch("Count individual paths");
        paths.setChecked(VisitStore.enabled(this, VisitStore.PATHS));
        paths.setEnabled(domains.isChecked());
        paths.setPadding(0, design.dp(8), 0, 0);
        counting.addView(paths);
        counting.addView(design.text("Page paths can include private identifiers.",
                14, design.muted, false));

        domains.setOnCheckedChangeListener((button, enabled) -> {
            store.setEnabled(this, VisitStore.DOMAINS, enabled);
            paths.setEnabled(enabled);
            if (!enabled) paths.setChecked(false);
        });
        paths.setOnCheckedChangeListener((button, enabled) -> {
            if (domains.isChecked()) store.setEnabled(this, VisitStore.PATHS, enabled);
        });

        LinearLayout activity = section(body, "Stored activity");
        Button clear = design.button("Clear activity", design.raised, design.danger);
        clear.setOnClickListener(view -> confirmClear());
        activity.addView(clear, new LinearLayout.LayoutParams(-1, -2));
    }

    private LinearLayout section(LinearLayout body, String label) {
        TextView heading = design.text(label, 14, design.accent, true);
        heading.setPadding(design.dp(16), design.dp(24), 0, design.dp(10));
        heading.setAccessibilityHeading(true);
        body.addView(heading);
        LinearLayout card = design.column();
        card.setPadding(design.dp(16), design.dp(8), design.dp(16), design.dp(16));
        card.setBackground(design.shape(design.surface, 24));
        body.addView(card, new LinearLayout.LayoutParams(-1, -2));
        return card;
    }

    private void confirmClear() {
        Dialog dialog = new Dialog(this);
        LinearLayout content = design.sheet("Clear visit activity?");
        TextView explanation = design.text("Remove the saved domain and path counts.",
                15, design.muted, false);
        explanation.setPadding(0, design.dp(8), 0, design.dp(16));
        content.addView(explanation);

        LinearLayout actions = new LinearLayout(this);
        content.addView(actions);
        Button cancel = design.button("Cancel", design.raised, design.foreground);
        cancel.setOnClickListener(view -> dialog.cancel());
        actions.addView(cancel, new LinearLayout.LayoutParams(0, -2, 1));
        Button clear = design.button("Clear", design.danger, design.background);
        clear.setOnClickListener(view -> {
            store.clear(this);
            dialog.dismiss();
            android.widget.Toast.makeText(this, "Visit activity cleared", android.widget.Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
        params.setMarginStart(design.dp(8));
        actions.addView(clear, params);
        design.showSheet(dialog, content);
    }
}
