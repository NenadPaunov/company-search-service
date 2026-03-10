package com.incode.companysearchservice.thirdparty.application.mapper;

import com.incode.companysearchservice.thirdparty.application.response.FreeCompanyResponse;
import com.incode.companysearchservice.thirdparty.domain.model.FreeCompany;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface FreeCompanyMapper {

  FreeCompanyResponse toResponse(FreeCompany freeCompany);

  List<FreeCompanyResponse> toResponse(List<FreeCompany> freeCompany);
}
