package com.incode.companysearchservice.thirdparty.application.mapper;

import com.incode.companysearchservice.thirdparty.application.response.PremiumCompanyResponse;
import com.incode.companysearchservice.thirdparty.domain.model.PremiumCompany;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PremiumCompanyMapper {

  @Mapping(target = "companyFullAddress", source = "fullAddress")
  PremiumCompanyResponse toResponse(PremiumCompany premiumCompany);

  @Mapping(target = "companyFullAddress", source = "fullAddress")
  List<PremiumCompanyResponse> toResponse(List<PremiumCompany> premiumCompany);
}
