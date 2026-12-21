package com.cscodetech.freshfastfooddeliveryboy.model;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

public class OrderTimeline {

    @SerializedName("status")
    private String status;
    @SerializedName("status_key")
    private String statusKey;
    @SerializedName("cancelled")
    private boolean cancelled;
    @SerializedName("current_step")
    private int currentStep;
    @SerializedName("reached_step")
    private int reachedStep;
    @SerializedName("steps")
    private List<Step> steps;
    @SerializedName("events")
    private List<Event> events;
    @SerializedName("payment")
    private Payment payment;

    public String getStatus() {
        return status;
    }

    public String getStatusKey() {
        return statusKey;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public int getCurrentStep() {
        return currentStep;
    }

    public int getReachedStep() {
        return reachedStep;
    }

    public List<Step> getSteps() {
        return steps == null ? new ArrayList<Step>() : steps;
    }

    public List<Event> getEvents() {
        return events == null ? new ArrayList<Event>() : events;
    }

    public Payment getPayment() {
        return payment;
    }

    public static class Payment {
        @SerializedName("status")
        private String status;
        @SerializedName("status_key")
        private String statusKey;
        @SerializedName("timing")
        private String timing;
        @SerializedName("failed")
        private boolean failed;
        @SerializedName("refunded")
        private boolean refunded;
        @SerializedName("current_step")
        private int currentStep;
        @SerializedName("reached_step")
        private int reachedStep;
        @SerializedName("steps")
        private List<Step> steps;
        @SerializedName("paid_at")
        private String paidAt;

        public String getStatus() {
            return status;
        }

        public String getStatusKey() {
            return statusKey;
        }

        public String getTiming() {
            return timing;
        }

        public boolean isFailed() {
            return failed;
        }

        public boolean isRefunded() {
            return refunded;
        }

        public int getCurrentStep() {
            return currentStep;
        }

        public int getReachedStep() {
            return reachedStep;
        }

        public List<Step> getSteps() {
            return steps == null ? new ArrayList<Step>() : steps;
        }

        public String getPaidAt() {
            return paidAt;
        }
    }

    public static class Step {
        @SerializedName("key")
        private String key;
        @SerializedName("index")
        private int index;
        @SerializedName("done")
        private boolean done;
        @SerializedName("current")
        private boolean current;
        @SerializedName("at")
        private String at;

        public String getKey() {
            return key;
        }

        public int getIndex() {
            return index;
        }

        public boolean isDone() {
            return done;
        }

        public boolean isCurrent() {
            return current;
        }

        public String getAt() {
            return at;
        }
    }

    public static class Event {
        @SerializedName("event")
        private String event;
        @SerializedName("status_key")
        private String statusKey;
        @SerializedName("from")
        private String from;
        @SerializedName("to")
        private String to;
        @SerializedName("actor_type")
        private String actorType;
        @SerializedName("actor_name")
        private String actorName;
        @SerializedName("payment_from")
        private String paymentFrom;
        @SerializedName("payment_to")
        private String paymentTo;
        @SerializedName("note")
        private String note;
        @SerializedName("at")
        private String at;

        public String getEvent() {
            return event;
        }

        public String getStatusKey() {
            return statusKey;
        }

        public String getFrom() {
            return from;
        }

        public String getTo() {
            return to;
        }

        public String getPaymentFrom() {
            return paymentFrom;
        }

        public String getPaymentTo() {
            return paymentTo;
        }

        public String getActorType() {
            return actorType;
        }

        public String getActorName() {
            return actorName;
        }

        public String getNote() {
            return note;
        }

        public String getAt() {
            return at;
        }
    }
}
