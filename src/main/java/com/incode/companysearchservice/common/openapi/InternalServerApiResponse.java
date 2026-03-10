package com.incode.companysearchservice.common.openapi;

import com.incode.companysearchservice.common.response.ErrorResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.http.MediaType;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD})
@ApiResponse(
    responseCode = OpenApiConstants.INTERNAL_SERVER_ERROR_CODE,
    description = OpenApiConstants.INTERNAL_SERVER_ERROR_MESSAGE,
    content =
        @Content(
            mediaType = MediaType.APPLICATION_JSON_VALUE,
            schema = @Schema(implementation = ErrorResponse.class),
            examples =
                @ExampleObject(
                    value =
                        "{\"errorCode\": \"INTERNAL_SERVER_ERROR\", \"status\": 500, \"message\": \"An unexpected error occurred\"}")))
public @interface InternalServerApiResponse {}
