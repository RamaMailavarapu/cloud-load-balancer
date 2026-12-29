package com.mycompany.javafxapplication1.mqtt;

import junit.framework.TestCase;

public class MqttMessageDTOTest extends TestCase {

    public MqttMessageDTOTest(String testName) {
        super(testName);
    }

    /**
     * Test toWire() returns the original payload
     */
    public void testToWire() {
        String payload = "HELLO_MQTT";

        MqttMessageDTO dto = new MqttMessageDTO(payload);
        String result = dto.toWire();

        assertEquals(payload, result);
    }

    /**
     * Test fromWire() creates DTO with correct payload
     */
    public void testFromWire() {
        String wire = "TEST_MESSAGE";

        MqttMessageDTO dto = MqttMessageDTO.fromWire(wire);

        assertNotNull(dto);
        assertEquals(wire, dto.payload);
    }

    /**
     * Test round-trip wire conversion
     */
    public void testRoundTripConversion() {
        String payload = "ROUND_TRIP";

        MqttMessageDTO original = new MqttMessageDTO(payload);
        String wire = original.toWire();

        MqttMessageDTO reconstructed = MqttMessageDTO.fromWire(wire);

        assertNotNull(reconstructed);
        assertEquals(original.payload, reconstructed.payload);
    }
}
