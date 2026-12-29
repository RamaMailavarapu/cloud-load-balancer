package com.mycompany.javafxapplication1.mqtt;

/**
 * Lightweight DTO without Gson (so you don't need extra dependencies).
 * If you want JSON later, add Gson dependency and switch back.
 */
public class MqttMessageDTO {
    public String payload;

    public MqttMessageDTO(String payload) {
        this.payload = payload;
    }

    public String toWire() {
        return payload;
    }

    public static MqttMessageDTO fromWire(String wire) {
        return new MqttMessageDTO(wire);
    }
}
