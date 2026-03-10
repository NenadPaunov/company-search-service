package com.incode.companysearchservice.thirdparty.application;

import com.incode.companysearchservice.common.util.RandomFailureSimulator;
import com.incode.companysearchservice.thirdparty.adapter.out.CompanyInMemoryRepository;
import com.incode.companysearchservice.thirdparty.application.mapper.PremiumCompanyMapper;
import com.incode.companysearchservice.thirdparty.application.response.PremiumCompanyResponse;
import com.incode.companysearchservice.thirdparty.domain.model.PremiumCompany;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PremiumThirdPartyService {

  private final CompanyInMemoryRepository companyInMemoryRepository;
  private final RandomFailureSimulator randomFailureSimulator;
  private final PremiumCompanyMapper premiumCompanyMapper;

  @Value("${simulation.premium-failure-rate}")
  private double failureRate;

  private static final String SERVICE_NAME = "Premium";

  public List<PremiumCompanyResponse> search(String query) {
    randomFailureSimulator.simulate(failureRate, SERVICE_NAME);

    List<PremiumCompany> premiumCompanies = companyInMemoryRepository.searchPremiumCompanies(query);
    return premiumCompanyMapper.toResponse(premiumCompanies);
  }
}
