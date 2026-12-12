package com.medichannel.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

class FrontendOriginsTest {

    @Test
    void configuredOriginsAreCombinedWithProductionOrigins() {
        List<String> origins = FrontendOrigins.resolve(
                "http://localhost:3000, https://medichannel-f.vercel.app"
        );

        assertThat(origins).containsExactly(
                "http://localhost:3000",
                "https://medichannel-f.vercel.app",
                "http://34.80.137.3:3000",
                "https://app.medichannel.dpdns.org",
                "https://medichannel-frontend-react.vercel.app",
                "https://medichannel-frontend-nxt-rct-4ybx-beta.vercel.app",
                "https://medichannel-frontend-nxt-rct-seven.vercel.app"
        );
    }

    @Test
    void trailingSlashesAreNormalisedSoBrowserOriginsMatch() {
        List<String> origins = FrontendOrigins.resolve(
                "https://medichannel-frontend-react.vercel.app/,"
                        + "  https://medichannel-frontend-nxt-rct-4ybx-beta.vercel.app/  "
        );

        assertThat(origins).contains(
                "https://medichannel-frontend-react.vercel.app",
                "https://medichannel-frontend-nxt-rct-4ybx-beta.vercel.app"
        ).doesNotContain(
                "https://medichannel-frontend-react.vercel.app/",
                "https://medichannel-frontend-nxt-rct-4ybx-beta.vercel.app/"
        );
    }

    @Test
    void blankConfigurationStillAllowsProductionOrigins() {
        assertThat(FrontendOrigins.resolve(" ")).containsExactly(
                "http://34.80.137.3:3000",
                "https://medichannel-f.vercel.app",
                "https://app.medichannel.dpdns.org",
                "https://medichannel-frontend-react.vercel.app",
                "https://medichannel-frontend-nxt-rct-4ybx-beta.vercel.app",
                "https://medichannel-frontend-nxt-rct-seven.vercel.app"
        );
    }

    @Test
    void wildcardConfigurationIsRejected() {
        assertThatThrownBy(() -> FrontendOrigins.resolve("*"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("explicit origins");
    }
}
