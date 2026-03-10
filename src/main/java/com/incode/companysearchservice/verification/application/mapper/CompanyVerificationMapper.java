package com.incode.companysearchservice.verification.application.mapper;

import com.incode.companysearchservice.thirdparty.application.response.FreeCompanyResponse;
import com.incode.companysearchservice.thirdparty.application.response.PremiumCompanyResponse;
import com.incode.companysearchservice.verification.application.response.CompanyDto;
import java.util.List;
import java.util.stream.Collectors;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CompanyVerificationMapper {

  @Mapping(target = "cin", source = "cin")
  @Mapping(target = "name", source = "name")
  @Mapping(target = "address", source = "address")
  @Mapping(target = "registrationDate", source = "registrationDate")
  CompanyDto toDto(FreeCompanyResponse response);

  @Mapping(target = "cin", source = "companyIdentificationNumber")
  @Mapping(target = "name", source = "companyName")
  @Mapping(target = "address", source = "companyFullAddress")
  @Mapping(target = "registrationDate", source = "registrationDate")
  CompanyDto toDto(PremiumCompanyResponse response);

  default List<CompanyDto> fromFreeResponse(List<FreeCompanyResponse> responses) {
    if (responses == null) return List.of();
    return responses.stream()
        .filter(FreeCompanyResponse::isActive)
        .map(this::toDto)
        .collect(Collectors.toList());
  }

  default List<CompanyDto> fromPremiumResponse(List<PremiumCompanyResponse> responses) {
    if (responses == null) return List.of();
    return responses.stream()
        .filter(PremiumCompanyResponse::isActive)
        .map(this::toDto)
        .collect(Collectors.toList());
  }
}
