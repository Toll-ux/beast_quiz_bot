package config;

import client.api.AdminBackendRestClient;

public class AdminClientConfig {
    public static AdminBackendRestClient createBackendRestClient(String baseUrl) {
        return new AdminBackendRestClient(baseUrl);
    }
}
