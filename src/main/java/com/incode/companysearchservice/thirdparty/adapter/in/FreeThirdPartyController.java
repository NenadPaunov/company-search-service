package com.incode.companysearchservice.thirdparty.adapter.in;

import com.incode.companysearchservice.thirdparty.application.FreeThirdPartyService;
import com.incode.companysearchservice.thirdparty.application.response.FreeCompanyResponse;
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
@RequestMapping("/free-third-party")
@RequiredArgsConstructor
public class FreeThirdPartyController {
  private final FreeThirdPartyService freeThirdPartyService;

  @GetMapping
  public List<FreeCompanyResponse> search(@RequestParam String query) {
    log.info("Received request for free third party search..");
    return freeThirdPartyService.search(query);
  }
}
