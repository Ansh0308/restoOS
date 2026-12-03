package com.restoos.dining;

import com.restoos.dining.service.DiningProperties;
import com.restoos.dining.service.JoinCodeCryptoService;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JoinCodeCryptoServiceTest {

    @Test
    void bindsHmacToTableSessionPublicIdAndMatchesConstantTime() {
        DiningProperties props = new DiningProperties();
        props.setJoinCodePepper("test-pepper-256-bit-secret");
        JoinCodeCryptoService crypto = new JoinCodeCryptoService(props);

        UUID sessionA = UUID.randomUUID();
        UUID sessionB = UUID.randomUUID();
        String code = crypto.generateJoinCode();

        assertThat(code).hasSize(6).matches("[A-Z2-9]{6}");

        String hashA = crypto.hashJoinCode(sessionA, code);
        assertThat(crypto.matchesJoinCode(sessionA, code.toLowerCase(), hashA)).isTrue();
        assertThat(crypto.matchesJoinCode(sessionB, code, hashA)).isFalse();
        assertThat(crypto.matchesJoinCode(sessionA, "ZZZZZZ", hashA)).isFalse();
    }
}

