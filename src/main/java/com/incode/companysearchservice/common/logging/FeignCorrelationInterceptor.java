package com.incode.companysearchservice.common.logging;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

@Component
public class FeignCorrelationInterceptor implements RequestInterceptor {

  private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
  private static final String CORRELATION_ID_MDC = "correlationId";

  @Override
  public void apply(RequestTemplate template) {
    String correlationId = MDC.get(CORRELATION_ID_MDC);
    if (correlationId != null) {
      template.header(CORRELATION_ID_HEADER, correlationId);
    }
  }
}
