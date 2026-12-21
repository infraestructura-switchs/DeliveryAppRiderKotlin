package com.cscodetech.freshfastfooddeliveryboy.fregment;

import com.cscodetech.freshfastfooddeliveryboy.utils.AppFeedback;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CompoundButton;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;

import com.cscodetech.freshfastfooddeliveryboy.R;
import com.cscodetech.freshfastfooddeliveryboy.activity.BaseAmountActivity;
import com.cscodetech.freshfastfooddeliveryboy.activity.CashRegisterActivity;
import com.cscodetech.freshfastfooddeliveryboy.activity.ChangePasswordActivity;
import com.cscodetech.freshfastfooddeliveryboy.activity.InfoActivity;
import com.cscodetech.freshfastfooddeliveryboy.activity.ProfileActivity;
import com.cscodetech.freshfastfooddeliveryboy.activity.RechargeActivity;
import com.cscodetech.freshfastfooddeliveryboy.activity.RiderComplianceActivity;
import com.cscodetech.freshfastfooddeliveryboy.activity.WhatsAppActivity;
import com.cscodetech.freshfastfooddeliveryboy.databinding.BottomSheetDutyBinding;
import com.cscodetech.freshfastfooddeliveryboy.databinding.FragmentProfileBinding;
import com.cscodetech.freshfastfooddeliveryboy.model.City;
import com.cscodetech.freshfastfooddeliveryboy.model.CityD;
import com.cscodetech.freshfastfooddeliveryboy.model.Neighborhood;
import com.cscodetech.freshfastfooddeliveryboy.model.Ostatus;
import com.cscodetech.freshfastfooddeliveryboy.model.RestResponse;
import com.cscodetech.freshfastfooddeliveryboy.model.RiderComplianceProfile;
import com.cscodetech.freshfastfooddeliveryboy.model.User;
import com.cscodetech.freshfastfooddeliveryboy.retrofit.APIClient;
import com.cscodetech.freshfastfooddeliveryboy.retrofit.GetResult;
import com.cscodetech.freshfastfooddeliveryboy.utils.ApiMessageLocalizer;
import com.cscodetech.freshfastfooddeliveryboy.utils.AppSheets;
import com.cscodetech.freshfastfooddeliveryboy.utils.AppSounds;
import com.cscodetech.freshfastfooddeliveryboy.utils.CustPrograssbar;
import com.cscodetech.freshfastfooddeliveryboy.utils.RiderLiveTracking;
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

public class ProfileFragment extends Fragment implements GetResult.MyListener {

    private FragmentProfileBinding binding;
    private BottomSheetDutyBinding dutyBinding;
    private BottomSheetDialog dutySheet;
    private CustPrograssbar custPrograssbar;
    private SessionManager sessionManager;
    private User user;

    private List<CityD> cityList = new ArrayList<>();
    private String citySelect = "";
    private boolean suppressCityCallback;
    private List<Neighborhood> neighborhoodList = new ArrayList<>();
    private Neighborhood selectedNeighborhood;
    private Neighborhood pendingCheckInNeighborhood;
    private ArrayAdapter<String> neighborhoodAdapter;

    private FusedLocationProviderClient fusedLocationClient;
    private String pendingStatusValue;
    private final CompoundButton.OnCheckedChangeListener statusSwitchListener = (buttonView, isChecked) -> {
        if (!buttonView.isPressed()) {
            return;
        }
        if (isChecked) {
            AppSheets.confirm(requireContext(),
                    R.string.profile_activate_title,
                    R.string.profile_activate_message,
                    R.string.action_yes,
                    new AppSheets.ConfirmListener() {
                        @Override
                        public void onConfirm() {
                            status("1");
                        }

                        @Override
                        public void onCancel() {
                            setSwitchQuietly(false);
                        }
                    });
        } else {
            AppSheets.confirm(requireContext(),
                    R.string.profile_deactivate_title,
                    R.string.profile_deactivate_message,
                    R.string.action_yes,
                    new AppSheets.ConfirmListener() {
                        @Override
                        public void onConfirm() {
                            status("0");
                        }

                        @Override
                        public void onCancel() {
                            setSwitchQuietly(true);
                        }
                    });
        }
    };

    public ProfileFragment() {}

    public static ProfileFragment newInstance(String param1, String param2) {
        ProfileFragment fragment = new ProfileFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        View view = binding.getRoot();

        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(getActivity());
        user = sessionManager.getUserDetails("");

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(getActivity());

        if (user == null) {
            return view;
        }

        binding.edUsername.setText(user.getName() != null ? user.getName() : "");
        binding.edEmail.setText(user.getEmail() != null ? user.getEmail() : "");
        binding.edPhone.setText(user.getMobile() != null ? user.getMobile() : "");
        binding.txtComplet.setText("0");
        binding.txtAccept.setText("0");
        binding.txtCencel.setText("0");
        binding.txtSale.setText(sessionManager.formatMoney("0"));

        setupDutyBottomSheet(inflater);

        if (user.getCityId() != null) {
            citySelect = user.getCityId().trim();
        }
        getCities();

        boolean online = sessionManager.getBooleanData("status");
        setSwitchQuietly(online);
        applyAvailabilityLabel(online);

        View.OnClickListener openEdit = view1 -> {
            ProfileActivity.listener = ProfileFragment.this;
            startActivity(new Intent(getActivity(), ProfileActivity.class));
        };
        View.OnClickListener openRecharge = view1 ->
                startActivity(new Intent(getActivity(), RechargeActivity.class));
        View.OnClickListener openCash = view1 ->
                startActivity(new Intent(getActivity(), CashRegisterActivity.class));
        View.OnClickListener openCompliance = v ->
                startActivity(new Intent(getActivity(), RiderComplianceActivity.class));
        View.OnClickListener openWhatsapp = view1 ->
                startActivity(new Intent(getActivity(), WhatsAppActivity.class));

        binding.imgEdit.setOnClickListener(openEdit);
        binding.rowEdit.setOnClickListener(openEdit);
        binding.imgRecharge.setOnClickListener(openRecharge);
        binding.rowRecharge.setOnClickListener(openRecharge);
        binding.imgCash.setOnClickListener(openCash);
        binding.rowCash.setOnClickListener(openCash);
        binding.btnCompliance.setOnClickListener(openCompliance);
        binding.rowCompliance.setOnClickListener(openCompliance);
        binding.imgWhatsapp.setOnClickListener(openWhatsapp);
        binding.rowWhatsapp.setOnClickListener(openWhatsapp);
        binding.rowChangePassword.setOnClickListener(v ->
                startActivity(new Intent(getActivity(), ChangePasswordActivity.class)));
        binding.rowDuty.setOnClickListener(v -> showDutySheet());

        View.OnClickListener doLogout = view12 -> AppSheets.confirm(requireContext(),
                R.string.profile_logout_title,
                R.string.profile_logout_message,
                R.string.profile_logout_confirm,
                () -> {
                    sessionManager.logoutUser();
                    status("0");
                    applyAvailabilityLabel(false);
                    Intent intent = new Intent(getActivity(), InfoActivity.class);
                    startActivity(intent);
                    getActivity().finish();
                });
        binding.imgLogout.setOnClickListener(doLogout);
        binding.rowLogout.setOnClickListener(doLogout);

        updateComplianceBanner();

        return view;
    }

    private void setupDutyBottomSheet(LayoutInflater inflater) {
        dutyBinding = BottomSheetDutyBinding.inflate(inflater, null, false);
        dutySheet = new BottomSheetDialog(requireContext());
        if (dutySheet.getWindow() != null) {
            dutySheet.getWindow().setSoftInputMode(
                    android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dutySheet.setContentView(dutyBinding.getRoot());
        dutySheet.setOnShowListener(dialog -> {
            View bottom = dutySheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottom == null) {
                return;
            }
            com.google.android.material.bottomsheet.BottomSheetBehavior<View> behavior =
                    com.google.android.material.bottomsheet.BottomSheetBehavior.from(bottom);
            behavior.setSkipCollapsed(true);
            behavior.setState(com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED);
            int max = Math.round(requireContext().getResources().getDisplayMetrics().heightPixels * 0.9f);
            behavior.setMaxHeight(max);
        });

        dutyBinding.spinnerCity.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (suppressCityCallback || position < 0 || position >= cityList.size()) {
                    return;
                }
                String nextCity = cityList.get(position).getCityId();
                if (nextCity != null && nextCity.equals(citySelect) && !neighborhoodList.isEmpty()) {
                    return;
                }
                citySelect = nextCity != null ? nextCity : "";
                selectedNeighborhood = null;
                if (dutyBinding != null) {
                    dutyBinding.autoCompleteBarrio.setText("");
                }
                getNeighborhoods(citySelect);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        dutyBinding.autoCompleteBarrio.setOnItemClickListener((parent, view1, position, id) -> {
            String selectedNeighborhoodName = (String) parent.getItemAtPosition(position);
            selectedNeighborhood = findNeighborhoodByName(selectedNeighborhoodName);
        });

        dutyBinding.btnEnviarUbicacion.setOnClickListener(v -> {
            if (!sessionManager.getBooleanData("status")) {
                AppFeedback.show(this, R.string.profile_checkin_locked);
                return;
            }
            if (citySelect == null || citySelect.trim().isEmpty()) {
                AppFeedback.show(this, R.string.error_select_city);
                return;
            }
            if (selectedNeighborhood == null) {
                // Allow typing + IME without clicking the dropdown item.
                CharSequence typed = dutyBinding.autoCompleteBarrio.getText();
                if (typed != null && typed.length() > 0) {
                    selectedNeighborhood = findNeighborhoodByName(typed.toString().trim());
                }
            }
            if (selectedNeighborhood != null) {
                pendingCheckInNeighborhood = selectedNeighborhood;
                obtenerUbicacionYActualizar(selectedNeighborhood.getNeighborhoodId());
            } else {
                AppFeedback.show(this, R.string.profile_select_neighborhood);
            }
        });

        dutyBinding.switch1.setOnCheckedChangeListener(statusSwitchListener);
    }

    private void showDutySheet() {
        if (dutySheet == null) {
            return;
        }
        applyAvailabilityLabel(sessionManager.getBooleanData("status"));
        String lastBarrio = sessionManager.getCheckInNeighborhood();
        if (lastBarrio != null && !lastBarrio.trim().isEmpty()
                && dutyBinding.autoCompleteBarrio.getText().length() == 0) {
            dutyBinding.autoCompleteBarrio.setText(lastBarrio, false);
            selectedNeighborhood = findNeighborhoodByName(lastBarrio);
        }
        dutySheet.show();
    }

    private void dismissDutySheet() {
        if (dutySheet != null && dutySheet.isShowing()) {
            dutySheet.dismiss();
        }
    }

    private void updateCheckInEnabled(boolean available) {
        if (dutyBinding == null) {
            return;
        }
        dutyBinding.txtCheckinLocked.setVisibility(available ? View.GONE : View.VISIBLE);
        dutyBinding.layoutLocationPanel.setAlpha(1f);
        dutyBinding.spinnerCity.setEnabled(available);
        dutyBinding.autoCompleteBarrio.setEnabled(available);
        dutyBinding.btnEnviarUbicacion.setEnabled(available);
        dutyBinding.btnEnviarUbicacion.setClickable(available);
        dutyBinding.btnEnviarUbicacion.setAlpha(available ? 1f : 0.55f);
    }

    private void updateComplianceBanner() {
        binding.btnCompliance.setVisibility(View.VISIBLE);
        binding.btnCompliance.setText(R.string.compliance_open_profile);
        if (sessionManager.canActivateCompliance()) {
            binding.layoutComplianceBanner.setVisibility(View.GONE);
            binding.layoutComplianceBanner.setOnClickListener(null);
            return;
        }
        binding.layoutComplianceBanner.setVisibility(View.VISIBLE);
        binding.layoutComplianceBanner.setOnClickListener(v ->
                startActivity(new Intent(getActivity(), RiderComplianceActivity.class)));
        String status = sessionManager.getComplianceStatus();
        if ("submitted".equalsIgnoreCase(status)) {
            binding.txtComplianceBanner.setText(R.string.compliance_banner_pending);
        } else if ("rejected".equalsIgnoreCase(status)) {
            RiderComplianceProfile profile = sessionManager.getComplianceProfile();
            if (profile != null && profile.getReviewNote() != null && !profile.getReviewNote().trim().isEmpty()) {
                binding.txtComplianceBanner.setText(getString(R.string.compliance_banner_rejected, profile.getReviewNote()));
            } else {
                binding.txtComplianceBanner.setText(R.string.compliance_banner_rejected_short);
            }
        } else {
            binding.txtComplianceBanner.setText(R.string.compliance_banner_required);
        }
    }

    private Neighborhood findNeighborhoodByName(String name) {
        if (name == null) {
            return null;
        }
        String needle = name.trim();
        for (Neighborhood neighborhood : neighborhoodList) {
            if (neighborhood.getDescription() != null
                    && neighborhood.getDescription().trim().equalsIgnoreCase(needle)) {
                return neighborhood;
            }
        }
        return null;
    }

    private void obtenerUbicacionYActualizar(Long neighborhoodId) {
        if (ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(getActivity(), new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1);
        } else {
            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(getActivity(), new OnSuccessListener<Location>() {
                        @Override
                        public void onSuccess(Location location) {
                            if (location != null) {
                                double latitud = location.getLatitude();
                                double longitud = location.getLongitude();
                                updateRiderLocation(neighborhoodId, latitud, longitud);
                            } else {
                                pendingCheckInNeighborhood = null;
                                AppFeedback.show(ProfileFragment.this, R.string.error_location);
                            }
                        }
                    });
        }
    }

    private void updateRiderLocation(Long neighborhoodId, double latitud, double longitud) {
        custPrograssbar.PrograssCreate(getActivity());
        JsonObject request = new JsonObject();
        request.addProperty("rider_id", user.getId());
        request.addProperty("neighborhood_id", neighborhoodId);
        request.addProperty("latitude", latitud);
        request.addProperty("longitude", longitud);

        Call<JsonObject> call = APIClient.getInterface().updateRiderLocation(request);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "4");
    }

    private void getCities() {
        JsonObject request = new JsonObject();
        Call<JsonObject> call = APIClient.getInterface().getCities(request);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "5");
    }

    private void getNeighborhoods(String cityId) {
        if (cityId == null || cityId.trim().isEmpty()) {
            neighborhoodList.clear();
            if (dutyBinding != null) {
                neighborhoodAdapter = new ArrayAdapter<>(requireContext(),
                        android.R.layout.simple_dropdown_item_1line, new ArrayList<>());
                dutyBinding.autoCompleteBarrio.setAdapter(neighborhoodAdapter);
            }
            return;
        }
        JsonObject request = new JsonObject();
        request.addProperty("search", "");
        try {
            request.addProperty("city_id", Integer.parseInt(cityId.trim()));
        } catch (NumberFormatException e) {
            request.addProperty("city_id", cityId.trim());
        }

        Call<JsonObject> call = APIClient.getInterface().getNeighborhoods(request);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "3");
    }

    private void status(String key) {
        pendingStatusValue = key;
        custPrograssbar.PrograssCreate(getActivity());
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
            jsonObject.put("status", key);
            JsonParser jsonParser = new JsonParser();

            Call<JsonObject> call = APIClient.getInterface().getStatus((JsonObject) jsonParser.parse(jsonObject.toString()));
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "1");

        } catch (JSONException e) {
            e.printStackTrace();
            custPrograssbar.ClosePrograssBar();
            AppFeedback.show(this, getString(R.string.error_generic, e.getMessage()));
        }
    }

    private void orderStatus() {
        custPrograssbar.PrograssCreate(getActivity());
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("rid", user.getId());

            JsonParser jsonParser = new JsonParser();

            Call<JsonObject> call = APIClient.getInterface().orderStatus((JsonObject) jsonParser.parse(jsonObject.toString()));
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "2");

        } catch (JSONException e) {
            e.printStackTrace();
            custPrograssbar.ClosePrograssBar();
            AppFeedback.show(this, getString(R.string.error_generic, e.getMessage()));
        }
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            custPrograssbar.ClosePrograssBar();
            if (binding == null) {
                return;
            }
            if (result == null) {
                if (callNo.equalsIgnoreCase("1")) {
                    applyStatusChange(false, GetResult.lastError);
                    return;
                }
                // Stats/cities/neighborhoods: fail quiet — don't block the Profile screen.
                if (callNo.equalsIgnoreCase("2")
                        || callNo.equalsIgnoreCase("3")
                        || callNo.equalsIgnoreCase("5")) {
                    return;
                }
                String detail = GetResult.lastError != null
                        ? GetResult.lastError
                        : getString(R.string.error_no_server_response);
                AppFeedback.showLong(this, detail);
                return;
            }
            if (callNo.equalsIgnoreCase("1")) {
                RestResponse response = new Gson().fromJson(result.toString(), RestResponse.class);
                boolean ok = response != null && response.getResult() != null
                        && response.getResult().equalsIgnoreCase("true");
                String msg = response != null ? response.getResponseMsg() : "";
                applyStatusChange(ok, msg);
            } else if (callNo.equalsIgnoreCase("2")) {
                Gson gson = new Gson();
                Ostatus ostatus = gson.fromJson(result.toString(), Ostatus.class);
                if (ostatus == null || ostatus.getOrderData() == null) {
                    return;
                }
                binding.txtComplet.setText(safeCount(ostatus.getOrderData().getTotalCompleteOrder()));
                binding.txtAccept.setText(safeCount(ostatus.getOrderData().getTotalAcceptOrder()));
                binding.txtCencel.setText(safeCount(ostatus.getOrderData().getTotalRejectOrder()));
                binding.txtSale.setText(sessionManager.formatMoney(ostatus.getOrderData().getTotalSale()));
                boolean onlineNow = ostatus.getOrderData().getRiderStatus() != null
                        && "1".equals(String.valueOf(ostatus.getOrderData().getRiderStatus()).trim());
                setSwitchQuietly(onlineNow);
                sessionManager.setBooleanData("status", onlineNow);
                applyAvailabilityLabel(onlineNow);
                RiderLiveTracking.syncAvailability(getActivity(), onlineNow);
            } else if (callNo.equalsIgnoreCase("3")) {
                if (!result.has("data") || !result.get("data").isJsonArray()) {
                    return;
                }
                JsonArray neighborhoodsArray = result.getAsJsonArray("data");
                neighborhoodList.clear();

                for (int i = 0; i < neighborhoodsArray.size(); i++) {
                    JsonObject neighborhoodObj = neighborhoodsArray.get(i).getAsJsonObject();
                    Long id = neighborhoodObj.get("neighborhood_id").getAsLong();
                    String description = neighborhoodObj.get("description").getAsString();
                    neighborhoodList.add(new Neighborhood(id, description));
                }

                neighborhoodAdapter = new ArrayAdapter<>(getActivity(),
                        android.R.layout.simple_dropdown_item_1line,
                        extractDescriptions(neighborhoodList));
                if (dutyBinding != null) {
                    dutyBinding.autoCompleteBarrio.setAdapter(neighborhoodAdapter);
                }

            } else if (callNo.equalsIgnoreCase("5")) {
                bindCities(result);
            } else if (callNo.equalsIgnoreCase("4")) {
                RestResponse response = new Gson().fromJson(result, RestResponse.class);
                if (response == null) {
                    pendingCheckInNeighborhood = null;
                    return;
                }
                boolean ok = response.getResult() != null
                        && response.getResult().equalsIgnoreCase("true");
                String msg = ApiMessageLocalizer.localize(requireContext(), response.getResponseMsg());
                if (ok && pendingCheckInNeighborhood != null) {
                    sessionManager.saveCheckInNeighborhood(
                            pendingCheckInNeighborhood.getNeighborhoodId(),
                            pendingCheckInNeighborhood.getDescription());
                    if (dutyBinding != null) {
                        dutyBinding.autoCompleteBarrio.setText("");
                    }
                    selectedNeighborhood = null;
                    applyAvailabilityLabel(sessionManager.getBooleanData("status"));
                    dismissDutySheet();
                    if (msg == null || msg.trim().isEmpty()) {
                        msg = getString(R.string.profile_checkin_saved,
                                pendingCheckInNeighborhood.getDescription());
                    }
                }
                pendingCheckInNeighborhood = null;
                AppFeedback.show(this, msg);
            }

        } catch (Exception e) {
            e.printStackTrace();
            custPrograssbar.ClosePrograssBar();
            AppFeedback.show(this, getString(R.string.error_generic, e.getMessage()));
        }
    }

    private void applyStatusChange(boolean ok, String rawMsg) {
        boolean wantOnline = "1".equals(pendingStatusValue);
        if (!ok) {
            setSwitchQuietly(!wantOnline);
            applyAvailabilityLabel(!wantOnline);
            String msg = ApiMessageLocalizer.localize(requireContext(), rawMsg);
            if (msg == null || msg.trim().isEmpty()) {
                msg = wantOnline ? getString(R.string.compliance_block_generic) : getString(R.string.error_unknown);
            }
            AppFeedback.showLong(this, msg);
            return;
        }
        setSwitchQuietly(wantOnline);
        sessionManager.setBooleanData("status", wantOnline);
        applyAvailabilityLabel(wantOnline);
        dismissDutySheet();
        if (!isAdded()) {
            return;
        }
        RiderLiveTracking.syncAvailability(getActivity(), wantOnline);
        if (wantOnline) {
            if (!RiderLiveTracking.hasLocationPermission(requireContext())) {
                RiderLiveTracking.requestPermissions(requireActivity(), 41);
            }
            AppSounds.playAvailable(requireContext());
            if (getActivity() != null) {
                startActivity(new Intent(getActivity(), BaseAmountActivity.class));
            }
        } else {
            AppSounds.playUnavailable(requireContext());
        }
    }

    private void applyAvailabilityLabel(boolean available) {
        String barrio = sessionManager != null ? sessionManager.getCheckInNeighborhood() : "";
        boolean hasBarrio = barrio != null && !barrio.trim().isEmpty();
        if (binding != null) {
            if (available && hasBarrio) {
                binding.txtDutySummary.setText(getString(R.string.profile_available_at, barrio.trim()));
            } else {
                binding.txtDutySummary.setText(available
                        ? R.string.profile_available
                        : R.string.profile_not_available);
            }
            binding.txtDutySummary.setTextColor(requireContext().getResources().getColor(
                    available ? R.color.colorGreen : R.color.colorTextSecondary));
        }
        if (dutyBinding != null) {
            if (available) {
                dutyBinding.txtStatus.setText(hasBarrio
                        ? getString(R.string.profile_available_at, barrio.trim())
                        : getString(R.string.profile_available));
                dutyBinding.txtStatus.setTextColor(requireContext().getResources().getColor(R.color.colorGreen));
                dutyBinding.txtStatus.setBackgroundResource(R.drawable.bg_status_chip);
            } else {
                dutyBinding.txtStatus.setText(R.string.profile_not_available);
                dutyBinding.txtStatus.setTextColor(requireContext().getResources().getColor(R.color.colorTextSecondary));
                dutyBinding.txtStatus.setBackgroundResource(R.drawable.bg_status_chip_off);
            }
        }
        updateCheckInEnabled(available);
    }

    private void setSwitchQuietly(boolean checked) {
        if (dutyBinding == null) {
            return;
        }
        dutyBinding.switch1.setOnCheckedChangeListener(null);
        dutyBinding.switch1.setChecked(checked);
        dutyBinding.switch1.setOnCheckedChangeListener(statusSwitchListener);
    }

    private String safeCount(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "0";
        }
        return value.trim();
    }

    private List<String> extractDescriptions(List<Neighborhood> neighborhoods) {
        List<String> descriptions = new ArrayList<>();
        for (Neighborhood n : neighborhoods) {
            descriptions.add(n.getDescription());
        }
        return descriptions;
    }

    private void bindCities(JsonObject result) {
        if (dutyBinding == null || getActivity() == null) {
            return;
        }
        City city = new Gson().fromJson(result.toString(), City.class);
        cityList = new ArrayList<>();
        if (city != null && city.getData() != null) {
            for (CityD item : city.getData()) {
                if (item != null && item.getCityId() != null && item.getCityName() != null
                        && !item.getCityName().trim().isEmpty()) {
                    cityList.add(item);
                }
            }
        }

        List<String> labels = new ArrayList<>();
        for (CityD item : cityList) {
            labels.add(item.getCityName());
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        suppressCityCallback = true;
        dutyBinding.spinnerCity.setAdapter(adapter);
        int selected = 0;
        if (citySelect != null && !citySelect.isEmpty()) {
            for (int i = 0; i < cityList.size(); i++) {
                if (citySelect.equals(cityList.get(i).getCityId())) {
                    selected = i;
                    break;
                }
            }
        }
        if (!cityList.isEmpty()) {
            dutyBinding.spinnerCity.setSelection(selected);
            citySelect = cityList.get(selected).getCityId();
        }
        suppressCityCallback = false;

        if (citySelect != null && !citySelect.isEmpty()) {
            getNeighborhoods(citySelect);
        }
    }

    public void onrefaress() {
        refreshHeaderFromSession();
    }

    private void refreshHeaderFromSession() {
        if (sessionManager == null || binding == null) {
            return;
        }
        user = sessionManager.getUserDetails("");
        if (user == null) {
            return;
        }
        binding.edUsername.setText(user.getName() != null ? user.getName() : "");
        binding.edEmail.setText(user.getEmail() != null ? user.getEmail() : "");
        binding.edPhone.setText(user.getMobile() != null ? user.getMobile() : "");
        if (user.getCityId() != null && !user.getCityId().trim().isEmpty()
                && !user.getCityId().equals(citySelect)) {
            citySelect = user.getCityId().trim();
            getCities();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshHeaderFromSession();
        if (user != null) {
            orderStatus();
            updateComplianceBanner();
            applyAvailabilityLabel(sessionManager.getBooleanData("status"));
        }
    }

    @Override
    public void onDestroyView() {
        if (ProfileActivity.listener == this) {
            ProfileActivity.listener = null;
        }
        if (dutySheet != null && dutySheet.isShowing()) {
            dutySheet.dismiss();
        }
        dutySheet = null;
        dutyBinding = null;
        binding = null;
        super.onDestroyView();
    }
}
