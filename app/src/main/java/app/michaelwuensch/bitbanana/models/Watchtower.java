package app.michaelwuensch.bitbanana.models;

import androidx.annotation.NonNull;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Watchtower implements Serializable {

    private final String PubKey;
    private final List<String> Addresses;
    private final boolean IsActive;
    private final List<WatchtowerSession> Sessions;

    // Optional TEOS (Core Lightning watchtower-plugin) fields
    private final boolean IsTeos;
    private final String TeosStatus;
    private final long AvailableSlots;
    private final long SubscriptionStart;
    private final long SubscriptionExpiry;
    private final int AppointmentsCount;
    private final int PendingAppointmentsCount;
    private final int InvalidAppointmentsCount;
    private final boolean HasMisbehavingProof;


    public static Builder newBuilder() {
        return new Builder();
    }

    private Watchtower(Builder builder) {
        PubKey = builder.PubKey;
        Addresses = builder.Addresses != null ? new ArrayList<>(builder.Addresses) : new ArrayList<>();
        IsActive = builder.IsActive;
        Sessions = builder.Sessions;
        IsTeos = builder.IsTeos;
        TeosStatus = builder.TeosStatus;
        AvailableSlots = builder.AvailableSlots;
        SubscriptionStart = builder.SubscriptionStart;
        SubscriptionExpiry = builder.SubscriptionExpiry;
        AppointmentsCount = builder.AppointmentsCount;
        PendingAppointmentsCount = builder.PendingAppointmentsCount;
        InvalidAppointmentsCount = builder.InvalidAppointmentsCount;
        HasMisbehavingProof = builder.HasMisbehavingProof;
    }

    @NonNull
    public String getPubKey() {
        return PubKey;
    }

    public List<String> getAddress() {
        return Addresses;
    }

    public boolean getIsActive() {
        return IsActive;
    }

    public List<WatchtowerSession> getSessions() {
        return Sessions;
    }

    public boolean isTeos() {
        return IsTeos;
    }

    public String getTeosStatus() {
        return TeosStatus;
    }

    public long getAvailableSlots() {
        return AvailableSlots;
    }

    public long getSubscriptionStart() {
        return SubscriptionStart;
    }

    public long getSubscriptionExpiry() {
        return SubscriptionExpiry;
    }

    public int getAppointmentsCount() {
        return AppointmentsCount;
    }

    public int getPendingAppointmentsCount() {
        return PendingAppointmentsCount;
    }

    public int getInvalidAppointmentsCount() {
        return InvalidAppointmentsCount;
    }

    public boolean hasMisbehavingProof() {
        return HasMisbehavingProof;
    }

    public boolean isTeosRetryable() {
        return IsTeos && ("unreachable".equals(TeosStatus) || "subscription_error".equals(TeosStatus));
    }

    public boolean hasNonExhaustedSessions() {
        if (Sessions == null) {
            return false;
        }
        boolean hasNonExhaustedSessions = false;
        for (WatchtowerSession s : Sessions) {
            if (!s.getIsExhausted()) {
                hasNonExhaustedSessions = true;
                break;
            }
        }
        return hasNonExhaustedSessions;
    }

    public static class Builder {
        private String PubKey;
        private List<String> Addresses;
        private boolean IsActive;
        private List<WatchtowerSession> Sessions;
        private boolean IsTeos = false;
        private String TeosStatus;
        private long AvailableSlots;
        private long SubscriptionStart;
        private long SubscriptionExpiry;
        private int AppointmentsCount = -1;
        private int PendingAppointmentsCount;
        private int InvalidAppointmentsCount;
        private boolean HasMisbehavingProof;

        public Watchtower build() {
            return new Watchtower(this);
        }

        public Builder setPubKey(@NonNull String pubKey) {
            this.PubKey = pubKey;
            return this;
        }

        public Builder setAddresses(List<String> addresses) {
            this.Addresses = addresses;
            return this;
        }

        public Builder setIsActive(boolean isActive) {
            this.IsActive = isActive;
            return this;
        }

        public Builder setSessions(List<WatchtowerSession> sessions) {
            this.Sessions = sessions;
            return this;
        }

        public Builder setIsTeos(boolean isTeos) {
            this.IsTeos = isTeos;
            return this;
        }

        public Builder setTeosStatus(String teosStatus) {
            this.TeosStatus = teosStatus;
            return this;
        }

        public Builder setAvailableSlots(long availableSlots) {
            this.AvailableSlots = availableSlots;
            return this;
        }

        public Builder setSubscriptionStart(long subscriptionStart) {
            this.SubscriptionStart = subscriptionStart;
            return this;
        }

        public Builder setSubscriptionExpiry(long subscriptionExpiry) {
            this.SubscriptionExpiry = subscriptionExpiry;
            return this;
        }

        public Builder setAppointmentsCount(int appointmentsCount) {
            this.AppointmentsCount = appointmentsCount;
            return this;
        }

        public Builder setPendingAppointmentsCount(int pendingAppointmentsCount) {
            this.PendingAppointmentsCount = pendingAppointmentsCount;
            return this;
        }

        public Builder setInvalidAppointmentsCount(int invalidAppointmentsCount) {
            this.InvalidAppointmentsCount = invalidAppointmentsCount;
            return this;
        }

        public Builder setHasMisbehavingProof(boolean hasMisbehavingProof) {
            this.HasMisbehavingProof = hasMisbehavingProof;
            return this;
        }
    }
}
