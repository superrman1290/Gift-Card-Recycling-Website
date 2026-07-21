package com.shouka.enterprise.security;

public record EnterpriseApiPrincipal(Long enterpriseId, Long apiKeyId, String appKey) { }
