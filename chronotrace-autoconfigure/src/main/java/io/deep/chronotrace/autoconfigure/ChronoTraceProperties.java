package io.deep.chronotrace.autoconfigure;

import io.deep.chronotrace.core.model.TraceStorageType;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

@ConfigurationProperties(prefix = "chronotrace")
public class ChronoTraceProperties {
    private boolean enabled = true;
    private final Capture capture = new Capture();
    private DataSize maxBodySize = DataSize.ofMegabytes(5);
    private TraceStorageType storage = TraceStorageType.INMEMORY;
    private int inMemoryMaxEntries = 1000;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Capture getCapture() {
        return capture;
    }

    public DataSize getMaxBodySize() {
        return maxBodySize;
    }

    public void setMaxBodySize(DataSize maxBodySize) {
        this.maxBodySize = maxBodySize;
    }

    public TraceStorageType getStorage() {
        return storage;
    }

    public void setStorage(TraceStorageType storage) {
        this.storage = storage;
    }

    public int getInMemoryMaxEntries() {
        return inMemoryMaxEntries;
    }

    public void setInMemoryMaxEntries(int inMemoryMaxEntries) {
        this.inMemoryMaxEntries = inMemoryMaxEntries;
    }

    public static class Capture {
        private boolean request = true;
        private boolean response = true;
        private boolean headers = true;
        private boolean security = true;
        private boolean services = true;
        private boolean repositories = true;
        private boolean sql = true;
        private boolean external = true;

        public boolean isRequest() {
            return request;
        }

        public void setRequest(boolean request) {
            this.request = request;
        }

        public boolean isResponse() {
            return response;
        }

        public void setResponse(boolean response) {
            this.response = response;
        }

        public boolean isHeaders() {
            return headers;
        }

        public void setHeaders(boolean headers) {
            this.headers = headers;
        }

        public boolean isSecurity() {
            return security;
        }

        public void setSecurity(boolean security) {
            this.security = security;
        }

        public boolean isServices() {
            return services;
        }

        public void setServices(boolean services) {
            this.services = services;
        }

        public boolean isRepositories() {
            return repositories;
        }

        public void setRepositories(boolean repositories) {
            this.repositories = repositories;
        }

        public boolean isSql() {
            return sql;
        }

        public void setSql(boolean sql) {
            this.sql = sql;
        }

        public boolean isExternal() {
            return external;
        }

        public void setExternal(boolean external) {
            this.external = external;
        }
    }
}
