package com.incode.companysearchservice.thirdparty.domain.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;

public record FreeCompany(
    @JsonProperty("cin") String cin,
    @JsonProperty("name") String name,
    @JsonProperty("registration_date") LocalDate registrationDate,
    @JsonProperty("address") String address,
    @JsonProperty("is_active") boolean isActive) {}
