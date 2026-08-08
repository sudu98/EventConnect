package com.project.eventconnect.shared.resource;


import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private boolean success;

    @JsonProperty("data")
    @JsonAlias("payLoad")
    private T payLoad;

    private ErrorResponseDto error;

    public static <T> ApiResponse<T> success(T payLoad) {
        return ApiResponse.<T>builder()
                .success(true)
                .payLoad(payLoad)
                .error(null)
                .build();
    }

    public static <T> ApiResponse<T> failure(ErrorResponseDto error) {
        return ApiResponse.<T>builder()
                .success(false)
                .payLoad(null)
                .error(error)
                .build();
    }
}