package com.incode.companysearchservice.verification.application.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.incode.companysearchservice.verification.application.event.VerificationCompletedEvent;
import com.incode.companysearchservice.verification.application.response.CompanyDto;
import com.incode.companysearchservice.verification.application.response.StoredVerificationResponse;
import com.incode.companysearchservice.verification.domain.model.Verification;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;

@Slf4j
@Mapper(componentModel = "spring")
public abstract class VerificationMapper {

  @Autowired protected ObjectMapper objectMapper;

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "result", source = "resultJson")
  @Mapping(target = "timestamp", ignore = true)
  public abstract Verification toEntity(VerificationCompletedEvent event);

  @Mapping(target = "timestamp", expression = "java(entity.getTimestamp().toInstant())")
  @Mapping(target = "result", expression = "java(parsePrimary(entity.getResult()))")
  @Mapping(target = "otherResults", expression = "java(parseOthers(entity.getResult()))")
  public abstract StoredVerificationResponse toStoredResponse(Verification entity);

  protected CompanyDto parsePrimary(String json) {
    List<CompanyDto> list = parseList(json);
    return list.isEmpty() ? null : list.get(0);
  }

  protected List<CompanyDto> parseOthers(String json) {
    List<CompanyDto> list = parseList(json);
    return list.size() > 1 ? list.subList(1, list.size()) : List.of();
  }

  private List<CompanyDto> parseList(String json) {
    try {
      if (json == null || json.isBlank()) return List.of();
      return objectMapper.readValue(json, new TypeReference<List<CompanyDto>>() {});
    } catch (JsonProcessingException e) {
      log.warn(
          "Failed to parse companies from stored JSON: {}",
          json != null ? json.substring(0, Math.min(100, json.length())) : "null",
          e);
      return List.of();
    }
  }
}
