package com.incode.companysearchservice.thirdparty.domain.model;

import java.time.LocalDate;

public record PremiumCompany(
    String companyIdentificationNumber,
    String companyName,
    LocalDate registrationDate,
    String fullAddress,
    boolean isActive) {}
