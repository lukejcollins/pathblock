package arpa.homelab.pathblock;

import android.app.Activity;
import android.app.Instrumentation;
import android.os.Bundle;

public final class RuleChecks extends Instrumentation {
    @Override public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        start();
    }

    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            check("exact case-insensitive path", pathMatches("https://reddit.com/R/UnitedKingdom"));
            check("descendant", pathMatches("https://reddit.com/r/unitedkingdom/comments/123?sort=new"));
            check("encoded path", pathMatches("https://reddit.com/r/%75nitedkingdom"));
            check("dot segments", pathMatches("https://reddit.com/r/other/../unitedkingdom"));
            check("sibling", !pathMatches("https://reddit.com/r/unitedkingdom2"));
            check("unrelated subreddit", !pathMatches("https://reddit.com/r/android"));
            check("unrelated host", !pathMatches("https://notreddit.com/r/unitedkingdom"));
            check("whole domain", matches("reddit.com", "https://old.reddit.com/r/android"));
            check("false subdomain", !matches("reddit.com", "https://reddit.com.example.org/"));
            check("explicit port", !matches("example.org:8080/path", "https://example.org:8081/path"));
            check("unsupported scheme", Rule.parse("file:///tmp/page") == null);
            Rule paused = new Rule(Rule.parse("reddit.com"), 500);
            check("paused until deadline", !paused.matches(Rule.parse("reddit.com"), 499));
            check("resumes at deadline", paused.matches(Rule.parse("reddit.com"), 500));
            checkVisitSuggestions();
            result.putString("stream", "PASS: rule and visit suggestion checks\n");
            finish(Activity.RESULT_OK, result);
        } catch (AssertionError | RuntimeException failure) {
            result.putString("stream", "FAIL: " + failure + "\n");
            finish(Activity.RESULT_CANCELED, result);
        }
    }

    private void checkVisitSuggestions() {
        Rule.Address visited = Rule.parseVisit("https://user:secret@www.example.org/news/?key=secret#comments");
        check("visit strips credentials, query, fragment and scheme",
                visited.equals(Rule.parseVisit("http://example.org/news")));
        check("rule input still rejects credentials", Rule.parse("https://user:secret@example.org/news") == null);
        check("scheme-like text in the query does not affect a visit",
                Rule.parseVisit("example.org/news?next=https://example.com").equals(visited));
        check("non-web addresses have no suggestion", Rule.parseVisit("chrome://settings") == null);

        android.content.Context context = getTargetContext();
        VisitStore store = VisitStore.get(context);
        store.clear(context);
        long today = VisitStore.today();
        try {
            store.record(visited, true, today - 7);
            store.record(visited, false, today - 1);
            store.record(visited, true, today);
            store.record(visited, true, today);
            var domains = store.ranked(false, null, today);
            check("domain aggregation and expiry", domains.size() == 1
                    && domains.get(0).visits() == 3 && domains.get(0).days() == 2);
            var paths = store.ranked(true, "example.org", today);
            check("path aggregation and opt-in", paths.size() == 1
                    && paths.get(0).visits() == 2 && paths.get(0).days() == 1);
            check("suggestion reuses rule parser", Rule.parse(paths.get(0).ruleInput()).equals(visited));
            store.dismiss(paths.get(0), today);
            check("dismissal hides the path", store.ranked(true, null, today).isEmpty());
            check("dismissal leaves the domain", store.ranked(false, null, today).size() == 1);
        } finally {
            store.clear(context);
        }
        check("clear activity removes counts", store.ranked(false, null, today).isEmpty());
    }

    private static boolean pathMatches(String url) {
        return matches("https://www.reddit.com/r/unitedkingdom/", url);
    }

    private static boolean matches(String rule, String url) {
        return new Rule(Rule.parse(rule), 0).matches(Rule.parse(url), 0);
    }

    private static void check(String name, boolean condition) {
        if (!condition) throw new AssertionError(name);
    }
}
