package com.harmoni.menu.dashboard.service.data.rest;

import com.fasterxml.jackson.core.type.TypeReference;
import com.harmoni.menu.dashboard.configuration.MenuProperties;
import com.harmoni.menu.dashboard.dto.InventoryListDto;
import com.harmoni.menu.dashboard.dto.StockMovementDto;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.Serializable;
import java.util.List;

/**
 * Read requests for the inventory screen.
 */
@Service
public class AsyncRestClientInventoryService extends AsyncRestClientBase implements Serializable {

    private final transient MenuProperties menuProperties;

    public AsyncRestClientInventoryService(TokenRefreshService tokenRefreshService,
                                           MenuProperties menuProperties) {
        super(tokenRefreshService);
        this.menuProperties = menuProperties;
    }

    public void getInventoryAsync(AsyncRestCallback<InventoryListDto> callback,
                                  AsyncRestCallback<Throwable> errorCallback,
                                  Integer storeId, String itemType, String search, String status,
                                  String afterType, Integer afterId, Integer limit) {
        UriComponentsBuilder builder = UriComponentsBuilder
                .fromUriString(menuProperties.getUrl().getInventory())
                .queryParam("storeId", storeId);
        if (itemType != null) {
            builder.queryParam("itemType", itemType);
        }
        if (search != null && !search.isBlank()) {
            builder.queryParam("search", search);
        }
        if (status != null && !status.isBlank()) {
            builder.queryParam("status", status);
        }
        if (afterType != null && !afterType.isBlank()) {
            builder.queryParam("afterType", afterType);
        }
        if (afterId != null) {
            builder.queryParam("afterId", afterId);
        }
        if (limit != null) {
            builder.queryParam("limit", limit);
        }
        makeAsyncRequest(builder.toUriString(), new TypeReference<InventoryListDto>() {
        }, callback, errorCallback);
    }

    public void getMovementsAsync(AsyncRestCallback<List<StockMovementDto>> callback,
                                  AsyncRestCallback<Throwable> errorCallback,
                                  Integer storeId, String itemType, Integer itemId, Integer limit) {
        UriComponentsBuilder builder = UriComponentsBuilder
                .fromUriString(menuProperties.getUrl().getInventoryMovements())
                .queryParam("storeId", storeId);
        if (itemType != null) {
            builder.queryParam("itemType", itemType);
        }
        if (itemId != null) {
            builder.queryParam("itemId", itemId);
        }
        if (limit != null) {
            builder.queryParam("limit", limit);
        }
        makeAsyncRequest(builder.toUriString(), new TypeReference<List<StockMovementDto>>() {
        }, callback, errorCallback);
    }
}
