package com.harmoni.menu.dashboard.service.data.rest;

import com.harmoni.menu.dashboard.configuration.GrowthProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class AsyncRestClientGrowthServiceTest {

    @Test
    void derivesChatEndpointFromGatewayBaseUrl() {
        GrowthProperties properties = new GrowthProperties();
        properties.setUrl("http://gateway:8080");

        AsyncRestClientGrowthService service =
                new AsyncRestClientGrowthService(mock(TokenRefreshService.class), properties);

        assertThat(service.chatUrl()).isEqualTo("http://gateway:8080/api/v1/ai/chat");
    }
}
