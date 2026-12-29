package com.mycompany.javafxapplication1.mqtt;

import junit.framework.TestCase;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;

public class TopicsTest extends TestCase {

    public TopicsTest(String testName) {
        super(testName);
    }

    /**
     * Test topic values are correct
     */
    public void testTopicValues() {
        assertEquals("lb/requests", Topics.LB_REQUESTS);
        assertEquals("host/scale", Topics.HOST_SCALE);
        assertEquals("storage/health", Topics.STORAGE_HEALTH);
        assertEquals("storage/route", Topics.STORAGE_ROUTE);
    }

    /**
     * Test topics are not null
     */
    public void testTopicsNotNull() {
        assertNotNull(Topics.LB_REQUESTS);
        assertNotNull(Topics.HOST_SCALE);
        assertNotNull(Topics.STORAGE_HEALTH);
        assertNotNull(Topics.STORAGE_ROUTE);
    }

    /**
     * Test utility class has private constructor
     */
    public void testPrivateConstructor() throws Exception {
        Constructor<Topics> constructor = Topics.class.getDeclaredConstructor();

        assertTrue(Modifier.isPrivate(constructor.getModifiers()));

        constructor.setAccessible(true);
        constructor.newInstance(); // coverage only
    }
}
