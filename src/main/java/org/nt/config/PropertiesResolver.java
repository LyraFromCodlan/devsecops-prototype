package org.nt.config;

import org.springframework.boot.context.config.ConfigDataLocation;
import org.springframework.boot.context.config.ConfigDataLocationResolver;
import org.springframework.boot.context.config.ConfigDataLocationResolverContext;
import org.springframework.boot.context.config.ConfigDataResourceNotFoundException;

import java.util.Collections;
import java.util.List;

public class PropertiesResolver implements ConfigDataLocationResolver<DbPropertiesResource> {

    private static final String PREFIX = "devsecops:";

    @Override
    public boolean isResolvable(ConfigDataLocationResolverContext context, ConfigDataLocation location) {
        return location.hasPrefix(PREFIX);
    }

    @Override
    public List<DbPropertiesResource> resolve(ConfigDataLocationResolverContext context, ConfigDataLocation location)
            throws ConfigDataResourceNotFoundException {
        return resolveProfileSpecific(context, location, null);
    }

    @Override
    public List<DbPropertiesResource> resolveProfileSpecific(ConfigDataLocationResolverContext context, ConfigDataLocation location, org.springframework.boot.context.config.Profiles profiles)
            throws ConfigDataResourceNotFoundException {
        String serviceName = location.getNonPrefixedValue(PREFIX);
        boolean optional = location.isOptional();
        return Collections.singletonList(new DbPropertiesResource(serviceName, optional));
    }
}
