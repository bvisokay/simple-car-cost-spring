package com.simplecarcost.cost.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPublicKeySpec;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.simplecarcost.cost.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

@Configuration
class JwtKeys {
    private static final Logger log = LoggerFactory.getLogger(JwtKeys.class);

    @Bean
    RSAKey signingKey(AppProperties properties, Environment environment) throws Exception {
        var path = properties.jwtPrivateKeyPath();
        RSAPrivateCrtKey privateKey;
        if (path != null && !path.isBlank()) {
            privateKey = read(Path.of(path));
        } else if (environment.acceptsProfiles(Profiles.of("prod"))) {
            throw new IllegalStateException("JWT_PRIVATE_KEY_PATH is required in production");
        } else {
            log.warn("No JWT_PRIVATE_KEY_PATH: using a temporary key. Everyone is signed out when this service restarts.");
            var generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            privateKey = (RSAPrivateCrtKey) generator.generateKeyPair().getPrivate();
        }
        var publicKey = (RSAPublicKey) KeyFactory.getInstance("RSA")
                .generatePublic(new RSAPublicKeySpec(privateKey.getModulus(), privateKey.getPublicExponent()));
        return new RSAKey.Builder(publicKey)
                .privateKey(privateKey)
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.RS256)
                .keyIDFromThumbprint()
                .build();
    }

    private static RSAPrivateCrtKey read(Path path) throws IOException {
        try (var in = Files.newInputStream(path)) {
            return (RSAPrivateCrtKey) RsaKeyConverters.pkcs8().convert(in);
        }
    }

    @Bean
    JwtEncoder jwtEncoder(RSAKey key) {
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
    }

    @Bean
    JwtDecoder jwtDecoder(RSAKey key) throws Exception {
        var decoder = NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey()).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(SessionCookie.ISSUER));
        return decoder;
    }
}
