package com.incode.companysearchservice.common.util;

import com.incode.companysearchservice.common.exception.ThirdPartyUnavailableException;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;

@Component
public class RandomFailureSimulator {

  public void simulate(double failureRate, String serviceName) {
    if (ThreadLocalRandom.current().nextDouble() < failureRate) {
      throw new ThirdPartyUnavailableException(
          String.format(
              "%s service failed due to simulated error rate of %.0f%%",
              serviceName, failureRate * 100));
    }
  }
}
