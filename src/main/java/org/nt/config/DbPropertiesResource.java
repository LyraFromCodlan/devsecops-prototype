package org.nt.config;

import lombok.Getter;
import org.springframework.boot.context.config.ConfigDataResource;

import java.util.Objects;

@Getter
public final class DbPropertiesResource extends ConfigDataResource {
    private final String serviceName;
    private final boolean optional;

    public DbPropertiesResource(String serviceName, boolean optional) {
        this.serviceName = serviceName;
        this.optional = optional;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DbPropertiesResource that = (DbPropertiesResource) o;
        return optional == that.optional && Objects.equals(serviceName, that.serviceName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(serviceName, optional);
    }

    @Override
    public String toString() {
        return "DevSecOpsResource[serviceName=" + serviceName + ", optional=" + optional + "]";
    }
}