package in.theriders.identity.core.config;

import org.springframework.boot.context.properties.ConfigurationPropertiesBinding;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

/** Lets {@code theriders.identity.login-flow.variant} be given as 1/2 as well as by name. */
@Component
@ConfigurationPropertiesBinding
public class LoginFlowVariantConverter implements Converter<String, LoginFlowVariant> {

    @Override
    public LoginFlowVariant convert(String source) {
        return LoginFlowVariant.parse(source);
    }
}
