package com.harmoni.menu.dashboard.service.data.rest;

import com.harmoni.menu.dashboard.configuration.MenuProperties;
import com.harmoni.menu.dashboard.configuration.UrlProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AsyncRestClientMenuServiceTest {

    private static final String BASE_URL = "http://localhost:8082/api/v1/customization";

    private AsyncRestClientMenuService client;

    @BeforeEach
    void setUp() {
        UrlProperties urls = new UrlProperties();
        urls.setCustomization(BASE_URL);
        MenuProperties properties = new MenuProperties();
        properties.setUrl(urls);
        client = new AsyncRestClientMenuService(properties, null);
    }

    @Test
    void buildCustomizationUri_includesBrandPageSizeAndEncodesSearch() {
        String uri = client.buildCustomizationUri(7, 2, 25, "extra cheese & co");

        assertTrue(uri.startsWith(BASE_URL), uri);
        assertTrue(uri.contains("brandId=7"), uri);
        assertTrue(uri.contains("page=2"), uri);
        assertTrue(uri.contains("size=25"), uri);
        assertTrue(uri.contains("search=extra%20cheese%20%26%20co"), uri);
    }

    @Test
    void buildCustomizationUri_omitsNullBrandAndBlankSearch() {
        String uri = client.buildCustomizationUri(null, 1, 10, "  ");

        assertTrue(uri.startsWith(BASE_URL), uri);
        assertFalse(uri.contains("brandId="), uri);
        assertFalse(uri.contains("search="), uri);
    }

    @Test
    void getAllCategoryAsync_withZeroBrand_reportsErrorWithoutRequest() {
        AtomicBoolean succeeded = new AtomicBoolean(false);
        AtomicReference<Throwable> error = new AtomicReference<>();

        client.getAllCategoryAsync(result -> succeeded.set(true), error::set, 0);

        assertFalse(succeeded.get());
        assertNotNull(error.get());
    }

    @Test
    void getAllCategoryByBrandPageAsync_withZeroBrand_reportsErrorWithoutRequest() {
        AtomicBoolean succeeded = new AtomicBoolean(false);
        AtomicReference<Throwable> error = new AtomicReference<>();

        client.getAllCategoryByBrandPageAsync(result -> succeeded.set(true), error::set, 0, 1, 10);

        assertFalse(succeeded.get());
        assertNotNull(error.get());
    }

    @Test
    void getAllProductCategoryBrandAsync_withZeroBrand_reportsErrorWithoutRequest() {
        AtomicBoolean succeeded = new AtomicBoolean(false);
        AtomicReference<Throwable> error = new AtomicReference<>();

        client.getAllProductCategoryBrandAsync(result -> succeeded.set(true), error::set, -1, 0, 1, 10, "");

        assertFalse(succeeded.get());
        assertNotNull(error.get());
    }
}
