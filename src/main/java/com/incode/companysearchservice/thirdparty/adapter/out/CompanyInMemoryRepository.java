package com.incode.companysearchservice.thirdparty.adapter.out;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.incode.companysearchservice.common.exception.MockDataInitializationException;
import com.incode.companysearchservice.thirdparty.domain.model.FreeCompany;
import com.incode.companysearchservice.thirdparty.domain.model.PremiumCompany;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Repository;

@Slf4j
@Repository
@RequiredArgsConstructor
public class CompanyInMemoryRepository {

  private final ObjectMapper objectMapper;
  private List<FreeCompany> freeCompanies;
  private List<PremiumCompany> premiumCompanies;

  @PostConstruct
  public void loadCompanies() {
    try {
      freeCompanies = loadJson("mock/free_service_companies-1.json", FreeCompany.class);
      premiumCompanies = loadJson("mock/premium_service_companies-1.json", PremiumCompany.class);
      log.info(
          "Loaded {} free and {} premium companies", freeCompanies.size(), premiumCompanies.size());
    } catch (IOException e) {
      log.error("Failed to load mock company data from JSON files!", e);
      throw new MockDataInitializationException(
          "Failed to load mock company data from JSON files!", e);
    }
  }

  private <T> List<T> loadJson(String path, Class<T> clazz) throws IOException {
    try (InputStream is = new ClassPathResource(path).getInputStream()) {
      JavaType type = objectMapper.getTypeFactory().constructCollectionType(List.class, clazz);
      return objectMapper.readValue(is, type);
    }
  }

  public List<FreeCompany> searchFreeCompanies(String query) {
    String lowerQuery = query.toLowerCase();
    return freeCompanies.stream().filter(c -> c.cin().toLowerCase().contains(lowerQuery)).toList();
  }

  public List<PremiumCompany> searchPremiumCompanies(String query) {
    String lowerQuery = query.toLowerCase();
    return premiumCompanies.stream()
        .filter(c -> c.companyIdentificationNumber().toLowerCase().contains(lowerQuery))
        .toList();
  }
}
