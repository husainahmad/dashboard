package com.harmoni.menu.dashboard.service.data.rest;

import com.harmoni.menu.dashboard.configuration.MenuProperties;
import com.harmoni.menu.dashboard.dto.InventoryAdjustRequest;
import com.harmoni.menu.dashboard.dto.InventoryPolicyRequest;
import com.harmoni.menu.dashboard.dto.InventoryTrackingRequest;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.io.Serializable;

/**
 * Blocking writes for inventory administration.
 */
@Service
public class RestClientInventoryService extends RestClientService implements Serializable {

    private final transient MenuProperties menuProperties;

    public RestClientInventoryService(MenuProperties menuProperties,
                                      TokenRefreshService tokenRefreshService) {
        super(tokenRefreshService);
        this.menuProperties = menuProperties;
    }

    public Mono<RestAPIResponse> adjust(InventoryAdjustRequest request) {
        return post(menuProperties.getUrl().getInventoryAdjust(), Mono.just(request),
                InventoryAdjustRequest.class);
    }

    public Mono<RestAPIResponse> updateTracking(InventoryTrackingRequest request) {
        return post(menuProperties.getUrl().getInventoryTracking(), Mono.just(request),
                InventoryTrackingRequest.class);
    }

    public Mono<RestAPIResponse> updatePolicy(InventoryPolicyRequest request) {
        return post(menuProperties.getUrl().getInventoryOversellPolicy(), Mono.just(request),
                InventoryPolicyRequest.class);
    }
}
