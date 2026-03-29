package com.logsmith.shared.config;

import com.logsmith.shared.security.JwtTenantExtractor;
import com.logsmith.shared.security.PermissionChecker;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Import;

@AutoConfiguration
@Import({
    JwtTenantExtractor.class,
    PermissionChecker.class,
    OpenSearchAutoConfiguration.class
})
public class SharedAutoConfiguration {
}
