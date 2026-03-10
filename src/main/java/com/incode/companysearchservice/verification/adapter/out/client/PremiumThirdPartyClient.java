package com.incode.companysearchservice.verification.adapter.out.client;

import com.incode.companysearchservice.thirdparty.application.response.PremiumCompanyResponse;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "premium-service", url = "${services.premium-api.url}")
public interface PremiumThirdPartyClient {

  @GetMapping("/premium-third-party")
  List<PremiumCompanyResponse> search(@RequestParam String query);
}
