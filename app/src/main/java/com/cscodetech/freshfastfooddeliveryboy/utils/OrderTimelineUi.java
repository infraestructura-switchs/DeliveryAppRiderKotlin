package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import com.cscodetech.freshfastfooddeliveryboy.R;
import com.cscodetech.freshfastfooddeliveryboy.databinding.IncludeOrderTimelineBinding;
import com.cscodetech.freshfastfooddeliveryboy.databinding.ItemTimelineArrowBinding;
import com.cscodetech.freshfastfooddeliveryboy.databinding.ItemTimelineEventBinding;
import com.cscodetech.freshfastfooddeliveryboy.databinding.ItemTimelineStepBinding;
import com.cscodetech.freshfastfooddeliveryboy.model.OrderTimeline;

import java.util.List;

public final class OrderTimelineUi {

    private OrderTimelineUi() {
    }

    public static void bind(Context context, IncludeOrderTimelineBinding section, OrderTimeline timeline, String fallbackStatus) {
        bind(context, section, timeline, fallbackStatus, null);
    }

    public static void bind(Context context, IncludeOrderTimelineBinding section, OrderTimeline timeline,
                            String fallbackStatus, String fallbackPaymentStatus) {
        if (context == null || section == null) {
            return;
        }
        boolean cancelled = timeline != null && timeline.isCancelled();
        int current = 1;
        int reached = 1;
        if (timeline != null) {
            current = Math.max(0, timeline.getCurrentStep());
            reached = Math.max(1, timeline.getReachedStep());
            if (!cancelled && current > 0) {
                reached = Math.max(reached, current);
            }
        } else {
            String key = OrderStatusLocalizer.statusKey(fallbackStatus);
            cancelled = "cancelled".equals(key);
            current = cancelled ? 0 : OrderStatusLocalizer.timelineStep(fallbackStatus);
            reached = Math.max(1, current);
        }
        section.txtTimelineCancelled.setVisibility(cancelled ? View.VISIBLE : View.GONE);
        bindSteps(context, section, cancelled ? reached : Math.max(1, current), cancelled, timeline);
        bindPayment(context, section, timeline, fallbackPaymentStatus);
        bindEvents(context, section, timeline);
        bindHistoryToggle(section.btnTimelineHistory, section.lvlTimelineEvents);
    }

    private static void bindSteps(Context context, IncludeOrderTimelineBinding section, int activeStep, boolean cancelled, OrderTimeline timeline) {
        section.lvlTimelineSteps.removeAllViews();
        String[] labels = OrderStatusLocalizer.stepLabels(context);
        LayoutInflater inflater = LayoutInflater.from(context);
        boolean prevDone = false;
        for (int i = 0; i < labels.length; i++) {
            int index = i + 1;
            boolean done;
            boolean current;
            if (cancelled) {
                done = index <= activeStep;
                current = false;
            } else if (timeline != null && !timeline.getSteps().isEmpty() && i < timeline.getSteps().size()) {
                done = timeline.getSteps().get(i).isDone();
                current = timeline.getSteps().get(i).isCurrent();
            } else {
                current = index == activeStep;
                done = index < activeStep || (current && index == 4);
            }
            if (i > 0) {
                addArrow(inflater, section.lvlTimelineSteps, prevDone);
            }
            addStep(context, inflater, section.lvlTimelineSteps, labels[i], index, done, current);
            prevDone = done;
        }
    }

    private static void bindPayment(Context context, IncludeOrderTimelineBinding section, OrderTimeline timeline,
                                    String fallbackPaymentStatus) {
        OrderTimeline.Payment payment = timeline == null ? null : timeline.getPayment();
        String status = fallbackPaymentStatus;
        String timing = "";
        if (payment != null) {
            if (payment.getStatusKey() != null && !payment.getStatusKey().trim().isEmpty()) {
                status = payment.getStatusKey();
            } else if (payment.getStatus() != null && !payment.getStatus().trim().isEmpty()) {
                status = payment.getStatus();
            } else if (payment.isFailed()) {
                status = "failed";
            } else if (payment.isRefunded()) {
                status = "refunded";
            }
            timing = payment.getTiming();
        }

        String heading = context.getString(R.string.timeline_payment);
        if (timing != null && !timing.trim().isEmpty()) {
            heading = heading + " · " + PaymentStatusLocalizer.timingLabel(context, timing);
        }
        section.txtTimelinePayment.setText(heading);
        section.txtPaymentStatus.setText(PaymentStatusLocalizer.statusLabel(context, status));
        PaymentStatusLocalizer.applyTag(section.txtPaymentStatus, status);
    }

    private static void addStep(Context context, LayoutInflater inflater, android.view.ViewGroup parent,
                                String label, int index, boolean done, boolean current) {
        ItemTimelineStepBinding step = ItemTimelineStepBinding.inflate(inflater, parent, false);
        step.txtStepIndex.setText(done ? "✓" : String.valueOf(index));
        step.txtStepLabel.setText(label);
        if (done) {
            step.txtStepIndex.setBackgroundResource(R.drawable.bg_timeline_step_done);
            step.txtStepLabel.setTextColor(context.getResources().getColor(R.color.colorGreen));
        } else if (current) {
            step.txtStepIndex.setBackgroundResource(R.drawable.bg_timeline_step_current);
            step.txtStepLabel.setTextColor(context.getResources().getColor(R.color.colorAmber));
        } else {
            step.txtStepIndex.setBackgroundResource(R.drawable.bg_timeline_step_todo);
            step.txtStepLabel.setTextColor(context.getResources().getColor(R.color.colorTextSecondary));
        }
        parent.addView(step.getRoot());
    }

    private static void addArrow(LayoutInflater inflater, android.view.ViewGroup parent, boolean active) {
        ItemTimelineArrowBinding arrow = ItemTimelineArrowBinding.inflate(inflater, parent, false);
        int color = arrow.getRoot().getContext().getResources().getColor(
                active ? R.color.colorGreen : R.color.colorGrey);
        arrow.imgTimelineArrow.setColorFilter(color, android.graphics.PorterDuff.Mode.SRC_IN);
        parent.addView(arrow.getRoot());
    }

    public static void bindHistoryToggle(TextView toggle, View eventsContainer) {
        if (toggle == null || eventsContainer == null) {
            return;
        }
        boolean expanded = Boolean.TRUE.equals(toggle.getTag());
        eventsContainer.setVisibility(expanded ? View.VISIBLE : View.GONE);
        toggle.setText(expanded ? R.string.timeline_history_hide : R.string.timeline_history_show);
        toggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean open = !Boolean.TRUE.equals(toggle.getTag());
                toggle.setTag(open);
                eventsContainer.setVisibility(open ? View.VISIBLE : View.GONE);
                toggle.setText(open ? R.string.timeline_history_hide : R.string.timeline_history_show);
            }
        });
    }

    private static void bindEvents(Context context, IncludeOrderTimelineBinding section, OrderTimeline timeline) {
        section.lvlTimelineEvents.removeAllViews();
        List<OrderTimeline.Event> events = timeline == null ? null : timeline.getEvents();
        if (events == null || events.isEmpty()) {
            ItemTimelineEventBinding row = ItemTimelineEventBinding.inflate(LayoutInflater.from(context), section.lvlTimelineEvents, false);
            row.txtTimelineTitle.setText(OrderStatusLocalizer.eventName(context, "created"));
            row.txtTimelineSubtitle.setVisibility(View.GONE);
            row.txtTimelineAt.setText("");
            section.lvlTimelineEvents.addView(row.getRoot());
            return;
        }
        for (OrderTimeline.Event event : events) {
            ItemTimelineEventBinding row = ItemTimelineEventBinding.inflate(LayoutInflater.from(context), section.lvlTimelineEvents, false);
            row.txtTimelineTitle.setText(OrderStatusLocalizer.eventTitle(context, event.getEvent(), event.getFrom(), event.getTo(),
                    event.getPaymentFrom(), event.getPaymentTo()));
            String actor = OrderStatusLocalizer.actor(context, event.getActorType(), event.getActorName());
            String note = event.getNote() == null ? "" : event.getNote().trim();
            if (!note.isEmpty()) {
                actor = actor + " · " + note;
            }
            row.txtTimelineSubtitle.setText(actor);
            row.txtTimelineSubtitle.setVisibility(actor.isEmpty() ? View.GONE : View.VISIBLE);
            row.txtTimelineAt.setText(event.getAt() == null ? "" : event.getAt());
            section.lvlTimelineEvents.addView(row.getRoot());
        }
    }

    public static OrderTimeline fromResponse(com.google.gson.JsonObject result) {
        if (result == null) {
            return null;
        }
        com.google.gson.JsonElement timeline = result.get("timeline");
        if (timeline == null || timeline.isJsonNull()) {
            return null;
        }
        try {
            return new com.google.gson.Gson().fromJson(timeline, OrderTimeline.class);
        } catch (Exception e) {
            return null;
        }
    }
}
