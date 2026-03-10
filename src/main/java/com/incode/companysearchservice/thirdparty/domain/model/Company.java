package com.incode.companysearchservice.thirdparty.domain.model;

import com.incode.companysearchservice.thirdparty.domain.enums.CompanySource;
import java.time.LocalDate;

public record Company(
    String cin,
    String name,
    LocalDate registrationDate,
    String address,
    boolean active,
    CompanySource source) {}
