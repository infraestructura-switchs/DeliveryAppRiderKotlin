package com.cscodetech.freshfastfooddeliveryboy.fregment;

import com.cscodetech.freshfastfooddeliveryboy.utils.AppFeedback;

import com.cscodetech.freshfastfooddeliveryboy.R;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.freshfastfooddeliveryboy.databinding.NotificationItemBinding;
import com.cscodetech.freshfastfooddeliveryboy.databinding.FragmentNotificationBinding;
import com.cscodetech.freshfastfooddeliveryboy.model.Noti;
import com.cscodetech.freshfastfooddeliveryboy.model.NotiItem;
import com.cscodetech.freshfastfooddeliveryboy.model.User;
import com.cscodetech.freshfastfooddeliveryboy.retrofit.APIClient;
import com.cscodetech.freshfastfooddeliveryboy.retrofit.GetResult;
import com.cscodetech.freshfastfooddeliveryboy.utils.CustPrograssbar;
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;

import retrofit2.Call;

public class NotificationFragment extends Fragment implements GetResult.MyListener {

    // Declaración del objeto de binding para el fragmento
    private FragmentNotificationBinding binding;

    private CustPrograssbar custPrograssbar;
    private SessionManager sessionManager;
    private User user;

    public NotificationFragment() {
        // Required empty public constructor
    }

    public static NotificationFragment newInstance() {
        NotificationFragment fragment = new NotificationFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inicializar View Binding
        binding = FragmentNotificationBinding.inflate(inflater, container, false);
        View view = binding.getRoot();

        // Configurar el RecyclerView
        LinearLayoutManager recyclerLayoutManager = new LinearLayoutManager(getActivity());
        binding.recycleDelivery.setLayoutManager(recyclerLayoutManager);
        binding.recycleDelivery.setHasFixedSize(true);

        // Inicializar CustPrograssbar y SessionManager
        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(getActivity());
        user = sessionManager.getUserDetails("");

        // Obtener las notificaciones
        getNotification();

        return view;
    }

    /**
     * Realiza una llamada a la API para obtener las notificaciones del usuario.
     */
    private void getNotification() {
        custPrograssbar.PrograssCreate(getActivity());
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
            // Si necesitas agregar más parámetros, hazlo aquí
        } catch (JSONException e) {
            e.printStackTrace();
            custPrograssbar.ClosePrograssBar();
            AppFeedback.show(this, getString(R.string.error_generic, e.getMessage()));
            return;
        }

        JsonParser jsonParser = new JsonParser();
        Call<JsonObject> call = APIClient.getInterface().getNoti((JsonObject) jsonParser.parse(jsonObject.toString()));
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    /**
     * Callback para manejar las respuestas de las llamadas a la API.
     *
     * @param result  Objeto JsonObject que contiene la respuesta de la API.
     * @param callNo Identificador de la llamada para diferenciar las respuestas.
     */
    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            custPrograssbar.ClosePrograssBar();
            if (callNo.equalsIgnoreCase("1")) {
                if (result == null) {
                    binding.txtNodata.setVisibility(View.VISIBLE);
                    binding.recycleDelivery.setVisibility(View.GONE);
                    String detail = GetResult.lastError != null
                            ? GetResult.lastError
                            : getString(R.string.error_no_server_response);
                    AppFeedback.showLong(this, detail);
                    return;
                }
                Gson gson = new Gson();
                Noti noti = gson.fromJson(result.toString(), Noti.class);
                if (noti.getResult().equalsIgnoreCase("true")) {
                    if (noti.getData().size() == 0) {
                        binding.txtNodata.setVisibility(View.VISIBLE);
                        binding.recycleDelivery.setVisibility(View.GONE);
                    } else {
                        binding.txtNodata.setVisibility(View.GONE);
                        binding.recycleDelivery.setVisibility(View.VISIBLE);
                        NotificationAdapter myOrderAdapter = new NotificationAdapter(noti.getData());
                        binding.recycleDelivery.setAdapter(myOrderAdapter);
                    }
                } else {
                    binding.txtNodata.setVisibility(View.VISIBLE);
                    binding.recycleDelivery.setVisibility(View.GONE);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            custPrograssbar.ClosePrograssBar();
            AppFeedback.show(this, getString(R.string.error_generic, e.getMessage()));
        }
    }

    /**
     * Clase interna para el adaptador del RecyclerView de notificaciones.
     */
    public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {

        private List<NotiItem> notificationList;

        public NotificationAdapter(List<NotiItem> notificationList) {
            this.notificationList = notificationList;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            // Inflar el layout utilizando View Binding
            NotificationItemBinding itemBinding = NotificationItemBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            NotiItem notification = notificationList.get(position);
            holder.binding.txtTitel.setText(notification.getMsg());
            holder.binding.txtDate.setText(notification.getDate());
        }

        @Override
        public int getItemCount() {
            return notificationList.size();
        }

        /**
         * Clase interna para el ViewHolder utilizando View Binding.
         */
        public class ViewHolder extends RecyclerView.ViewHolder {
            private NotificationItemBinding binding;

            public ViewHolder(NotificationItemBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Limpiar el binding para evitar fugas de memoria
        binding = null;
    }
}
