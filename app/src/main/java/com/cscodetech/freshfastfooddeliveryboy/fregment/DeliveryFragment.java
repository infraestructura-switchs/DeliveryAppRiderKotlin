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
import com.cscodetech.freshfastfooddeliveryboy.activity.OrderDeliverDetailsActivity;
import com.cscodetech.freshfastfooddeliveryboy.databinding.DeliveriItemBinding;
import com.cscodetech.freshfastfooddeliveryboy.databinding.FragmentDeliveryBinding;
import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrder;
import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrderItem;
import com.cscodetech.freshfastfooddeliveryboy.model.User;
import com.cscodetech.freshfastfooddeliveryboy.retrofit.APIClient;
import com.cscodetech.freshfastfooddeliveryboy.retrofit.AppGson;
import com.cscodetech.freshfastfooddeliveryboy.retrofit.GetResult;
import com.cscodetech.freshfastfooddeliveryboy.utils.CustPrograssbar;
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderListDates;
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderListFilterBar;
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderListRow;
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderStatusLocalizer;
import com.cscodetech.freshfastfooddeliveryboy.utils.PaymentStatusLocalizer;
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

public class DeliveryFragment extends Fragment implements GetResult.MyListener {

    private static final int PAGE_SIZE = 20;

    private FragmentDeliveryBinding binding;

    private CustPrograssbar custPrograssbar;
    private SessionManager sessionManager;
    private User user;
    private List<PendingOrderItem> pendingListMain = new ArrayList<>();
    private PendingAdapter myOrderAdapter;
    private OrderListFilterBar filterBar;
    private boolean hasMore = true;
    private int nextOffset;
    private boolean loading;
    private boolean loadingMore;

    public DeliveryFragment() {
    }

    public static DeliveryFragment newInstance() {
        DeliveryFragment fragment = new DeliveryFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentDeliveryBinding.inflate(inflater, container, false);
        View view = binding.getRoot();

        LinearLayoutManager recyclerLayoutManager = new LinearLayoutManager(getActivity());
        binding.recycleDelivery.setLayoutManager(recyclerLayoutManager);
        binding.recycleDelivery.setHasFixedSize(true);
        binding.recycleDelivery.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy <= 0 || loading || !hasMore) {
                    return;
                }
                int lastVisible = recyclerLayoutManager.findLastVisibleItemPosition();
                int shown = myOrderAdapter == null ? pendingListMain.size() : myOrderAdapter.getItemCount();
                if (lastVisible >= shown - 3) {
                    getCompleteOrders(false);
                }
            }
        });

        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(getActivity());
        user = sessionManager.getUserDetails("");

        filterBar = new OrderListFilterBar(binding.orderFilters.getRoot(), getActivity(), false, this::applyVisibleList);

        getCompleteOrders(true);

        return view;
    }

    private void getCompleteOrders(boolean reset) {
        if (loading) {
            return;
        }
        if (!reset && !hasMore) {
            return;
        }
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
        } catch (JSONException e) {
            e.printStackTrace();
            loading = false;
            loadingMore = false;
            custPrograssbar.ClosePrograssBar();
            return;
        }

        JsonParser jsonParser = new JsonParser();
        Call<JsonObject> call = APIClient.getInterface().getComplete((JsonObject) jsonParser.parse(jsonObject.toString()));
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    private void applyVisibleList() {
        if (binding == null) {
            return;
        }
        String day = filterBar == null ? null : filterBar.dayFilter();
        List<OrderListRow> rows = OrderListDates.rows(pendingListMain, day, null);
        int count = OrderListDates.filter(pendingListMain, day, null).size();
        binding.txtItmecount.setText(getString(R.string.orders_count, count));
        if (myOrderAdapter == null) {
            myOrderAdapter = new PendingAdapter(rows);
            binding.recycleDelivery.setAdapter(myOrderAdapter);
        } else {
            myOrderAdapter.setRows(rows);
        }
        if (rows.isEmpty()) {
            binding.recycleDelivery.setVisibility(View.GONE);
            binding.txtNodata.setVisibility(View.VISIBLE);
            if (pendingListMain.isEmpty()) {
                binding.txtEmptyMessage.setText(R.string.empty_delivered_orders);
            } else {
                binding.txtEmptyMessage.setText(R.string.orders_empty_date);
            }
        } else {
            binding.txtNodata.setVisibility(View.GONE);
            binding.recycleDelivery.setVisibility(View.VISIBLE);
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
                        pendingListMain = new ArrayList<>();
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
                        pendingListMain = new ArrayList<>(page);
                    } else if (!page.isEmpty()) {
                        pendingListMain.addAll(page);
                    }
                    hasMore = pendingOrder.hasMore();
                    nextOffset = pendingOrder.getNextOffset();
                    applyVisibleList();
                } else if (!loadingMore) {
                    pendingListMain = new ArrayList<>();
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
            AppFeedback.show(this, getString(R.string.error_generic, e.getMessage()));
        }
    }

    public class PendingAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private List<OrderListRow> rows;

        public PendingAdapter(List<OrderListRow> rows) {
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
            DeliveriItemBinding itemBinding = DeliveriItemBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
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

            if ("paid".equalsIgnoreCase(order.getPaymentStatus())) {
                orderHolder.binding.txtType.setBackgroundResource(R.drawable.pendingpay_green);
                orderHolder.binding.txtType.setTextColor(requireContext().getResources().getColor(R.color.colorWhite));
            } else {
                orderHolder.binding.txtType.setBackgroundResource(R.drawable.bg_chip_cod);
                orderHolder.binding.txtType.setTextColor(requireContext().getResources().getColor(R.color.colorperpul));
            }

            orderHolder.binding.lvlClick.setOnClickListener(v -> {
                Intent intent = new Intent(getActivity(), OrderDeliverDetailsActivity.class);
                intent.putExtra("MyClass", order);
                intent.putParcelableArrayListExtra("MyList", new ArrayList<>(order.getProductinfo()));
                startActivity(intent);
            });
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
            private DeliveriItemBinding binding;

            public ViewHolder(DeliveriItemBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
