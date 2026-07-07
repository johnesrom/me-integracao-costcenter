package com.exemplo.mecostcenter.features.authentication.service;

public interface AuthenticationService {
    String getValidBearerToken();
    String refreshBearerToken();
}
