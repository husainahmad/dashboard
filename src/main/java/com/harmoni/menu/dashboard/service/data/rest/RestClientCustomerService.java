package com.harmoni.menu.dashboard.service.data.rest;

import com.harmoni.menu.dashboard.configuration.CustomerProperties;
import com.harmoni.menu.dashboard.dto.LoyaltyCampaignDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.io.Serializable;

/** Blocking writes for the customer service's loyalty campaign admin endpoints. */
@Service
@Slf4j
public class RestClientCustomerService extends RestClientService implements Serializable {

    private final transient CustomerProperties customerProperties;

    public RestClientCustomerService(CustomerProperties customerProperties,
                                     TokenRefreshService tokenRefreshService) {
        super(tokenRefreshService);
        this.customerProperties = customerProperties;
    }

    public Mono<LoyaltyCampaignDto> createLoyaltyCampaign(LoyaltyCampaignDto campaign) {
        return post(customerProperties.getUrl().getLoyaltyCampaigns(), Mono.just(campaign),
                LoyaltyCampaignDto.class, LoyaltyCampaignDto.class);
    }

    public Mono<Object> activateLoyaltyCampaign(Long id) {
        String uri = String.format(customerProperties.getUrl().getLoyaltyCampaignActivate(), id);
        return post(uri, Mono.empty(), Object.class, Object.class);
    }
}
