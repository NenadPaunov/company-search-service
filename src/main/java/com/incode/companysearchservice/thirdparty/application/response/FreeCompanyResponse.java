package com.incode.companysearchservice.thirdparty.application.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;

public record FreeCompanyResponse(
    String cin,
    String name,
    @JsonProperty("registration_date")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
        LocalDate registrationDate,
    String address,
    @JsonProperty("is_active") boolean isActive) {}
