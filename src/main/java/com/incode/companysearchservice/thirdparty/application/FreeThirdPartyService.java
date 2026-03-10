package com.incode.companysearchservice.thirdparty.application;

import com.incode.companysearchservice.common.util.RandomFailureSimulator;
import com.incode.companysearchservice.thirdparty.adapter.out.CompanyInMemoryRepository;
import com.incode.companysearchservice.thirdparty.application.mapper.FreeCompanyMapper;
import com.incode.companysearchservice.thirdparty.application.response.FreeCompanyResponse;
import com.incode.companysearchservice.thirdparty.domain.model.FreeCompany;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class FreeThirdPartyService {

  private final CompanyInMemoryRepository companyInMemoryRepository;
  private final RandomFailureSimulator randomFailureSimulator;
  private final FreeCompanyMapper freeCompanyMapper;

  @Value("${simulation.free-failure-rate}")
  private double failureRate;

  private static final String SERVICE_NAME = "Free";

  public List<FreeCompanyResponse> search(String query) {
    randomFailureSimulator.simulate(failureRate, SERVICE_NAME);
    List<FreeCompany> freeCompanies = companyInMemoryRepository.searchFreeCompanies(query);
    return freeCompanyMapper.toResponse(freeCompanies);
  }
}
