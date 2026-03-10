package com.incode.companysearchservice.verification.adapter.out.client;

import com.incode.companysearchservice.thirdparty.application.response.FreeCompanyResponse;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "free-service", url = "${services.free-api.url}")
public interface FreeThirdPartyClient {

  @GetMapping("/free-third-party")
  List<FreeCompanyResponse> search(@RequestParam String query);
}
