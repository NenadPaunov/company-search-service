package com.incode.companysearchservice.thirdparty.adapter.in;

import com.incode.companysearchservice.thirdparty.application.PremiumThirdPartyService;
import com.incode.companysearchservice.thirdparty.application.response.PremiumCompanyResponse;
import io.swagger.v3.oas.annotations.Hidden;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@Hidden
@RequestMapping("/premium-third-party")
@RequiredArgsConstructor
public class PremiumThirdPartyController {
  private final PremiumThirdPartyService premiumThirdPartyService;

  @GetMapping
  public List<PremiumCompanyResponse> search(@RequestParam String query) {
    log.info("Received request for premium third party search..");
    return premiumThirdPartyService.search(query);
  }
}
