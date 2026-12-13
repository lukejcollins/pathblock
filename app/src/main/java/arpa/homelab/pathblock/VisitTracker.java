package arpa.homelab.pathblock;

import android.content.Context;

final class VisitTracker {
    private static final long STABILITY_MS = 1_000;
    private Rule.Address candidate;
    private Rule.Address counted;
    private long since;
    private long generation = -1;

    void observe(Context context, Rule.Address address, long uptime) {
        long settings = VisitStore.generation(context);
        if (settings != generation) {
            generation = settings;
            candidate = null;
            counted = null;
        }
        if (address == null || address.equals(counted)) {
            candidate = null;
            return;
        }
        if (!address.equals(candidate)) {
            candidate = address;
            since = uptime;
            return;
        }
        if (uptime - since >= STABILITY_MS) {
            counted = address;
            candidate = null;
            VisitStore.get(context).record(address, VisitStore.enabled(context, VisitStore.PATHS),
                    VisitStore.today());
        }
    }
}
