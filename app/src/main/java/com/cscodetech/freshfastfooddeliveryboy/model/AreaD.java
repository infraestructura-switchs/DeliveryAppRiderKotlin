package com.cscodetech.freshfastfooddeliveryboy.model;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

/**
 * Clase que representa un área de entrega con sus respectivos detalles.
 */
public class AreaD {

    @SerializedName("id")
    @Expose
    private String id;  // Identificador único del área

    @SerializedName("name")
    @Expose
    private String name;  // Nombre del área

    @SerializedName("dcharge")
    @Expose
    private float dcharge;  // Cargo de entrega para esta área

    @SerializedName("status")
    @Expose
    private String status;  // Estado del área (activo/inactivo)

    @SerializedName("city_id")
    @Expose
    private String cityId;  // Identificador de la ciudad a la que pertenece el área

    // Métodos getter y setter para el campo 'id'
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    // Métodos getter y setter para el campo 'name'
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    // Métodos getter y setter para el campo 'dcharge'
    public float getDcharge() {
        return dcharge;
    }

    public void setDcharge(float dcharge) {
        this.dcharge = dcharge;
    }

    // Métodos getter y setter para el campo 'status'
    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    // Métodos getter y setter para el campo 'cityId'
    public String getCityId() {
        return cityId;
    }

    public void setCityId(String cityId) {
        this.cityId = cityId;
    }
}
