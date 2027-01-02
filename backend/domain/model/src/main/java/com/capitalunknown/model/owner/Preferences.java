package com.capitalunknown.model.owner;

public record Preferences(Theme theme, Size textSize, boolean contrast, boolean reducedMotion, boolean privacy,
                          long version) {
    public enum Theme { SYSTEM, LIGHT, DARK }
    public enum Size { NORMAL, LARGE, EXTRA_LARGE }

    public static Preferences defaults() {
        return new Preferences(Theme.SYSTEM, Size.NORMAL, false, false, false, 1);
    }

    public Preferences next() {
        return new Preferences(theme, textSize, contrast, reducedMotion, privacy, version + 1);
    }

    public static class Conflict extends RuntimeException {
        public enum Reason { STALE_VERSION, IDEMPOTENCY_CONFLICT }

        private final Reason reason;

        public Conflict(boolean stale) {
            this.reason = stale ? Reason.STALE_VERSION : Reason.IDEMPOTENCY_CONFLICT;
        }

        public Reason reason() {
            return reason;
        }
    }
}
