package com.cscodetech.freshfastfooddeliveryboy.fregment;

import com.cscodetech.freshfastfooddeliveryboy.utils.AppFeedback;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.freshfastfooddeliveryboy.R;
import com.cscodetech.freshfastfooddeliveryboy.activity.OrderPendingDetailsActivity;
import com.cscodetech.freshfastfooddeliveryboy.activity.OrderTrackActivity;
import com.cscodetech.freshfastfooddeliveryboy.databinding.FragmentPenddingBinding;
import com.cscodetech.freshfastfooddeliveryboy.databinding.PendingItemBinding;
import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrder;
import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrderItem;
import com.cscodetech.freshfastfooddeliveryboy.model.User;
import com.cscodetech.freshfastfooddeliveryboy.retrofit.APIClient;
import com.cscodetech.freshfastfooddeliveryboy.retrofit.AppGson;
import com.cscodetech.freshfastfooddeliveryboy.retrofit.GetResult;
import com.cscodetech.freshfastfooddeliveryboy.utils.CustPrograssbar;
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderCoords;
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderListDates;
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderListFilterBar;
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderListRow;
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderStatusLocalizer;
import com.cscodetech.freshfastfooddeliveryboy.utils.PaymentStatusLocalizer;
import com.cscodetech.freshfastfooddeliveryboy.utils.RiderLiveTracking;
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

public class PendingFragment extends Fragment implements GetResult.MyListener, OrderPendingDetailsActivity.PenddingFragment {

    private static final int PAGE_SIZE = 20;

    private FragmentPenddingBinding binding;

    private CustPrograssbar custPrograssbar;
    private SessionManager sessionManager;
    private User user;
    private List<PendingOrderItem> pendinglistMain = new ArrayList<>();
    private PendingAdepter myOrderAdepter;
    private OrderListFilterBar filterBar;
    private boolean hasMore;
    private int nextOffset;
    private boolean loading;
    private boolean loadingMore;

    public PendingFragment() {
    }

    public static PendingFragment newInstance(String param1, String param2) {
        PendingFragment fragment = new PendingFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentPenddingBinding.inflate(inflater, container, false);
        View view = binding.getRoot();

        LinearLayoutManager recyclerLayoutManager = new LinearLayoutManager(getActivity());
        binding.recyclePending.setLayoutManager(recyclerLayoutManager);
        binding.recyclePending.setHasFixedSize(true);
        binding.recyclePending.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy <= 0 || loading || !hasMore) {
                    return;
                }
                int lastVisible = recyclerLayoutManager.findLastVisibleItemPosition();
                int shown = myOrderAdepter == null ? pendinglistMain.size() : myOrderAdepter.getItemCount();
                if (lastVisible >= shown - 3) {
                    getPendingOrder(false);
                }
            }
        });

        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(getActivity());
        user = sessionManager.getUserDetails("");

        filterBar = new OrderListFilterBar(binding.orderFilters.getRoot(), getActivity(), true, this::applyVisibleList);

        OrderPendingDetailsActivity.listener = this;

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        OrderPendingDetailsActivity.listener = this;
        if (user == null || sessionManager == null) {
            return;
        }
        if (!sessionManager.getBooleanData("status")) {
            showInactiveState();
            return;
        }
        getPendingOrder(true);
    }

    private void showInactiveState() {
        if (binding == null) {
            return;
        }
        pendinglistMain = new ArrayList<>();
        hasMore = false;
        nextOffset = 0;
        applyVisibleList();
        RiderLiveTracking.stop(getActivity());
        binding.txtEmptyMessage.setText(R.string.rider_inactive_pending_blocked);
    }

    private void restoreEmptyMessageIfNeeded() {
        if (binding != null) {
            binding.txtEmptyMessage.setText(R.string.empty_pending_orders);
        }
    }

    private void applyVisibleList() {
        if (binding == null) {
            return;
        }
        String day = filterBar == null ? null : filterBar.dayFilter();
        String status = filterBar == null ? null : filterBar.statusFilter();
        List<OrderListRow> rows = OrderListDates.rows(pendinglistMain, day, status);
        int count = OrderListDates.filter(pendinglistMain, day, status).size();
        binding.txtItmecount.setText(getString(R.string.orders_count, count));
        if (myOrderAdepter == null) {
            myOrderAdepter = new PendingAdepter(rows);
            binding.recyclePending.setAdapter(myOrderAdepter);
        } else {
            myOrderAdepter.setRows(rows);
        }
        if (getActivity() != null) {
            RiderLiveTracking.syncFromOrders(getActivity(), pendinglistMain);
        }
        if (rows.isEmpty()) {
            binding.recyclePending.setVisibility(View.GONE);
            binding.txtNodata.setVisibility(View.VISIBLE);
            if (pendinglistMain.isEmpty()) {
                restoreEmptyMessageIfNeeded();
            } else if (status != null) {
                binding.txtEmptyMessage.setText(R.string.orders_empty_filter);
            } else {
                binding.txtEmptyMessage.setText(R.string.orders_empty_date);
            }
        } else {
            binding.txtNodata.setVisibility(View.GONE);
            binding.recyclePending.setVisibility(View.VISIBLE);
        }
    }

    private void getPendingOrder(boolean reset) {
        if (sessionManager == null || !sessionManager.getBooleanData("status")) {
            showInactiveState();
            return;
        }
        if (loading) {
            return;
        }
        if (!reset && !hasMore) {
            return;
        }
        restoreEmptyMessageIfNeeded();
        loading = true;
        loadingMore = !reset;
        if (reset) {
            nextOffset = 0;
            hasMore = true;
            custPrograssbar.PrograssCreate(getActivity());
        }
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("rid", user.getId());
            jsonObject.put("limit", PAGE_SIZE);
            jsonObject.put("offset", reset ? 0 : nextOffset);
            JsonParser jsonParser = new JsonParser();
            Call<JsonObject> call = APIClient.getInterface().getOlist((JsonObject) jsonParser.parse(jsonObject.toString()));
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "1");
        } catch (JSONException e) {
            e.printStackTrace();
            loading = false;
            loadingMore = false;
            custPrograssbar.ClosePrograssBar();
            AppFeedback.show(this, getString(R.string.error_generic, e.getMessage()));
        }
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            if (!loadingMore) {
                custPrograssbar.ClosePrograssBar();
            }
            loading = false;
            if (callNo.equalsIgnoreCase("1")) {
                if (result == null) {
                    if (!loadingMore) {
                        pendinglistMain = new ArrayList<>();
                        hasMore = false;
                        nextOffset = 0;
                        applyVisibleList();
                    }
                    loadingMore = false;
                    String detail = GetResult.lastError != null
                            ? GetResult.lastError
                            : getString(R.string.error_no_server_response);
                    AppFeedback.showLong(this, detail);
                    return;
                }
                Gson gson = AppGson.get();
                PendingOrder pendingOrder = gson.fromJson(result.toString(), PendingOrder.class);
                if (pendingOrder.getResult().equalsIgnoreCase("true")) {
                    List<PendingOrderItem> page = pendingOrder.getOrderData();
                    if (page == null) {
                        page = new ArrayList<>();
                    }
                    if (!loadingMore) {
                        pendinglistMain = new ArrayList<>(page);
                    } else if (!page.isEmpty()) {
                        pendinglistMain.addAll(page);
                    }
                    hasMore = pendingOrder.hasMore();
                    nextOffset = pendingOrder.getNextOffset();
                    applyVisibleList();
                } else if (!loadingMore) {
                    pendinglistMain = new ArrayList<>();
                    hasMore = false;
                    nextOffset = 0;
                    applyVisibleList();
                }
            }
            loadingMore = false;
        } catch (Exception e) {
            e.printStackTrace();
            loading = false;
            loadingMore = false;
            custPrograssbar.ClosePrograssBar();
            AppFeedback.show(this, getString(R.string.error_generic, e.getMessage()));
        }
    }

    @Override
    public void onClickItem(String s, PendingOrderItem orderItem) {
        if (s.equalsIgnoreCase("processing") || s.equalsIgnoreCase("reject")) {
            getPendingOrder(true);
            return;
        }
        for (int i = 0; i < pendinglistMain.size(); i++) {
            if (pendinglistMain.get(i).getOrderid().equalsIgnoreCase(orderItem.getOrderid())) {
                orderItem.setStatus(s);
                pendinglistMain.set(i, orderItem);
                applyVisibleList();
                break;
            }
        }
    }

    public class PendingAdepter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private List<OrderListRow> rows;

        public PendingAdepter(List<OrderListRow> rows) {
            this.rows = rows;
        }

        public void setRows(List<OrderListRow> rows) {
            this.rows = rows;
            notifyDataSetChanged();
        }

        @Override
        public int getItemViewType(int position) {
            return rows.get(position).type;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == OrderListRow.TYPE_HEADER) {
                TextView header = (TextView) LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.item_order_date_header, parent, false);
                return new HeaderHolder(header);
            }
            PendingItemBinding itemBinding = PendingItemBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            OrderListRow row = rows.get(position);
            if (holder instanceof HeaderHolder) {
                ((HeaderHolder) holder).title.setText(OrderListDates.headerLabel(requireContext(), row.dayKey));
                return;
            }
            PendingOrderItem order = row.order;
            ViewHolder orderHolder = (ViewHolder) holder;
            orderHolder.binding.txtOrderid.setText(getString(R.string.order_id_format, order.getOrderid()));
            orderHolder.binding.txtDateandstatus.setText(getString(
                    R.string.order_status_on_date,
                    OrderStatusLocalizer.localize(requireContext(), order.getStatus()),
                    order.getOdate()));
            orderHolder.binding.txtType.setText(PaymentStatusLocalizer.chipLabel(requireContext(), order));
            orderHolder.binding.txtPricetotal.setText(sessionManager.formatMoney(order.getTotal()));

            if (order.shouldCollectPayment()) {
                orderHolder.binding.txtType.setBackgroundResource(R.drawable.pendingpay_round);
                orderHolder.binding.txtType.setTextColor(requireContext().getResources().getColor(R.color.colorWhite));
            } else {
                orderHolder.binding.txtType.setBackgroundResource(R.drawable.bg_chip_cod);
                orderHolder.binding.txtType.setTextColor(requireContext().getResources().getColor(R.color.colorperpul));
            }

            orderHolder.binding.lvlClick.setOnClickListener(v -> {
                if (sessionManager == null || !sessionManager.getBooleanData("status")) {
                    AppFeedback.showLong(PendingFragment.this, R.string.rider_inactive_pending_blocked);
                    return;
                }
                Intent intent = new Intent(getActivity(), OrderPendingDetailsActivity.class);
                intent.putExtra("MyClass", order);
                intent.putParcelableArrayListExtra("MyList", new ArrayList<>(order.getProductinfo()));
                startActivity(intent);
            });
            if (OrderCoords.canTrack(order.getStatusRaw())) {
                orderHolder.binding.txtTrack.setVisibility(View.VISIBLE);
                orderHolder.binding.txtTrack.setOnClickListener(v -> {
                    if (sessionManager == null || !sessionManager.getBooleanData("status")) {
                        AppFeedback.showLong(PendingFragment.this, R.string.rider_inactive_pending_blocked);
                        return;
                    }
                    OrderTrackActivity.open(getActivity(), order, new ArrayList<>(order.getProductinfo()));
                });
            } else {
                orderHolder.binding.txtTrack.setVisibility(View.GONE);
                orderHolder.binding.txtTrack.setOnClickListener(null);
            }
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }

        public class HeaderHolder extends RecyclerView.ViewHolder {
            private final TextView title;

            public HeaderHolder(TextView title) {
                super(title);
                this.title = title;
            }
        }

        public class ViewHolder extends RecyclerView.ViewHolder {
            private PendingItemBinding binding;

            public ViewHolder(PendingItemBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (OrderPendingDetailsActivity.listener == this) {
            OrderPendingDetailsActivity.listener = null;
        }
        binding = null;
    }
}
