package com.incode.companysearchservice.thirdparty.application.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;

public record PremiumCompanyResponse(
    @JsonProperty("company_identification_number") String companyIdentificationNumber,
    @JsonProperty("company_name") String companyName,
    @JsonProperty("registration_date")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
        LocalDate registrationDate,
    @JsonProperty("company_full_address") String companyFullAddress,
    @JsonProperty("is_active") boolean isActive) {}
