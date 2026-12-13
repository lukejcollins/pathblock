package arpa.homelab.pathblock;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;
import java.util.stream.Collectors;

public final class SuggestionsActivity extends Activity {
    static final String RULE_INPUT = "suggested_rule_input";
    private static final int PAGE_SIZE = 10;

    private Design design;
    private VisitStore store;
    private TextView title;
    private TextView subtitle;
    private Button domainsTab;
    private Button pathsTab;
    private LinearLayout tabs;
    private LinearLayout rows;
    private ScrollView scroll;
    private List<VisitStore.Result> results = List.of();
    private int visibleCount;
    private boolean paths;
    private String site;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false);
        if (state != null) {
            paths = state.getBoolean("paths");
            site = state.getString("site");
        }
        design = new Design(this);
        store = VisitStore.get(this);

        LinearLayout body = design.column();
        body.setBackgroundColor(design.background);
        body.setPadding(design.dp(20), design.dp(18), design.dp(20), design.dp(12));
        body.setOnApplyWindowInsetsListener((view, insets) -> {
            android.graphics.Insets safe = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout());
            view.setPadding(safe.left + design.dp(20), safe.top + design.dp(18),
                    safe.right + design.dp(20), safe.bottom + design.dp(12));
            return insets;
        });
        setContentView(body);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        body.addView(header);
        android.widget.ImageButton back = design.icon(R.drawable.ic_back, design.foreground, "Back");
        back.setOnClickListener(view -> onBackPressed());
        header.addView(back);
        title = design.text("Suggestions", 26, design.foreground, true);
        title.setAccessibilityHeading(true);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        android.widget.ImageButton settings = design.icon(R.drawable.ic_settings, design.foreground,
                "Suggestion settings");
        settings.setOnClickListener(view -> showSettings());
        header.addView(settings);
        subtitle = design.text("", 14, design.muted, false);
        body.addView(subtitle);

        tabs = new LinearLayout(this);
        tabs.setPadding(0, design.dp(12), 0, design.dp(8));
        body.addView(tabs);
        domainsTab = tab("Domains", false);
        pathsTab = tab("Paths", true);

        scroll = new ScrollView(this);
        body.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        rows = design.column();
        scroll.addView(rows);
        scroll.setOnScrollChangeListener((view, x, y, oldX, oldY) -> {
            if (y > oldY && rows.getBottom() - (y + scroll.getHeight()) < design.dp(160)) {
                appendPage();
            }
        });
    }

    @Override protected void onResume() {
        super.onResume();
        refresh();
    }

    private Button tab(String label, boolean showPaths) {
        Button button = design.button(label, design.surface, design.foreground);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
        if (showPaths) params.setMarginStart(design.dp(8));
        tabs.addView(button, params);
        button.setOnClickListener(view -> {
            paths = showPaths;
            refresh();
        });
        return button;
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putBoolean("paths", paths);
        state.putString("site", site);
        super.onSaveInstanceState(state);
    }

    @Override public void onBackPressed() {
        if (site == null) {
            super.onBackPressed();
        } else {
            site = null;
            refresh();
        }
    }

    private void refresh() {
        boolean pathView = paths || site != null;
        title.setText(site == null ? "Suggestions" : site);
        subtitle.setText("Observed Chrome visits · Last 7 days");
        tabs.setVisibility(site == null ? LinearLayout.VISIBLE : LinearLayout.GONE);
        styleTab(domainsTab, !pathView);
        styleTab(pathsTab, pathView);
        scroll.scrollTo(0, 0);
        rows.removeAllViews();
        visibleCount = 0;
        results = List.of();

        boolean enabled = VisitStore.enabled(this, pathView ? VisitStore.PATHS : VisitStore.DOMAINS);
        if (!enabled) {
            emptyState(pathView
                    ? "Turn on path suggestions to see individual pages you revisit."
                    : "Turn on suggestions to count visits observed by Pathblock while Chrome Guard is on.",
                    true);
            return;
        }

        List<Rule> rules = RuleStore.read(this);
        results = store.ranked(pathView, site, VisitStore.today()).stream().filter(result -> {
            Rule.Address address = Rule.parse(result.ruleInput());
            return address != null && rules.stream()
                    .noneMatch(rule -> new Rule(rule.address, 0).matches(address, 0));
        }).collect(Collectors.toList());
        if (results.isEmpty()) {
            emptyState("Suggestions will appear as you browse Chrome with Chrome Guard on.", false);
        } else {
            appendPage();
        }
    }

    private void styleTab(Button button, boolean selected) {
        button.setSelected(selected);
        button.setBackground(design.ripple(selected ? design.raised : design.surface, 24));
        button.setTextColor(selected ? design.accent : design.foreground);
    }

    private void emptyState(String message, boolean linkToSettings) {
        TextView text = design.text(message, 16, design.muted, false);
        text.setPadding(0, design.dp(16), 0, design.dp(12));
        rows.addView(text);
        if (linkToSettings) {
            Button settings = design.button("Suggestion settings", design.raised, design.accent);
            settings.setOnClickListener(view -> showSettings());
            rows.addView(settings);
        }
    }

    private void appendPage() {
        int end = Math.min(results.size(), visibleCount + PAGE_SIZE);
        while (visibleCount < end) addRow(results.get(visibleCount++));
    }

    private void addRow(VisitStore.Result result) {
        LinearLayout card = design.column();
        card.setBackground(design.shape(design.surface, 20));
        card.setPadding(design.dp(12), design.dp(8), design.dp(12), design.dp(8));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = design.dp(8);
        rows.addView(card, params);

        TextView address = design.text(result.label(), 17, design.foreground, true);
        LinearLayout label = design.column();
        label.setPadding(0, design.dp(4), 0, design.dp(4));
        label.addView(address);
        String visits = result.visits() == 1 ? "1 visit" : result.visits() + " visits";
        String days = result.days() == 1 ? "1 day" : result.days() + " days";
        label.addView(design.text(visits + " over " + days, 13, design.muted, false));
        card.addView(label);

        LinearLayout actions = new LinearLayout(this);
        card.addView(actions);
        if (result.path().isEmpty()) {
            Button details = design.button("View paths", design.surface, design.foreground);
            details.setOnClickListener(view -> {
                site = result.site();
                refresh();
            });
            actions.addView(details);
        }
        Button dismiss = design.button("Dismiss", design.surface, design.muted);
        dismiss.setOnClickListener(view -> {
            int position = scroll.getScrollY();
            int count = visibleCount;
            store.dismiss(result, VisitStore.today());
            refresh();
            while (visibleCount < Math.min(count, results.size())) appendPage();
            scroll.post(() -> scroll.scrollTo(0, position));
        });
        actions.addView(dismiss);
        Button block = design.button("Block", design.raised, design.accent);
        block.setContentDescription("Block " + result.label());
        block.setOnClickListener(view -> {
            setResult(RESULT_OK, new Intent().putExtra(RULE_INPUT, result.ruleInput()));
            finish();
        });
        actions.addView(block);
    }

    private void showSettings() {
        startActivity(new Intent(this, SuggestionSettings.class));
    }
}
