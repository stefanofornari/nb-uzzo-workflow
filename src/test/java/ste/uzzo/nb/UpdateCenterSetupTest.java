/*
 * Copyright 2026 the original author or authors from the Uzzo and Uzzo Workflow project
 * (https://stefanofornari.github.io/uzzo-workflow).
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package ste.uzzo.nb;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.netbeans.api.autoupdate.UpdateUnitProvider;
import org.netbeans.api.autoupdate.UpdateUnitProviderFactory;

import static org.assertj.core.api.BDDAssertions.then;

class UpdateCenterSetupTest {

    @BeforeEach
    void clearProviders() {
        providers().forEach(UpdateUnitProviderFactory.getDefault()::remove);
    }

    @AfterEach
    void removeProviders() {
        providers().forEach(UpdateUnitProviderFactory.getDefault()::remove);
    }

    @Test
    void update_center_metadata_is_correct() {
        then(UpdateCenterSetup.CATALOG_URL)
                .isEqualTo("https://nb-ste-plugins.stefanofornari.workers.dev/updates");
        then(UpdateCenterSetup.PROVIDER_DISPLAY_NAME).isEqualTo("Ste Plugin Update Center");
    }

    @Test
    void lamp_logo_is_available_for_the_opt_in_dialog() throws IOException {
        then(UpdateCenterSetup.LOGO_RESOURCE).isEqualTo("lamp-128x64.png");

        try (InputStream in = UpdateCenterSetup.class.getResourceAsStream(UpdateCenterSetup.LOGO_RESOURCE)) {
            then(in).as("missing lamp logo resource").isNotNull();
            BufferedImage logo = ImageIO.read(in);
            then(logo).isNotNull();
            then(logo.getWidth()).isEqualTo(128);
            then(logo.getHeight()).isEqualTo(64);
        }
    }

    @Test
    void setup_is_registered_as_a_ui_ready_runnable() throws IOException {
        then(Runnable.class).isAssignableFrom(UpdateCenterSetup.class);
        try (InputStream in = UpdateCenterSetup.class.getClassLoader()
                .getResourceAsStream("META-INF/namedservices/Modules/UIReady/java.lang.Runnable")) {
            then(in).as("missing UIReady service registration").isNotNull();
            then(new String(in.readAllBytes(), StandardCharsets.UTF_8))
                    .contains(UpdateCenterSetup.class.getName());
        }
    }

    @Test
    void setUpdateCenterEnabled_toggles_the_registered_center() throws Exception {
        UpdateUnitProvider provider = UpdateUnitProviderFactory.getDefault().create(
                "ste.nb.plugins",
                UpdateCenterSetup.PROVIDER_DISPLAY_NAME,
                java.net.URI.create(UpdateCenterSetup.CATALOG_URL).toURL()
        );

        UpdateCenterSetup.setUpdateCenterEnabled(false);
        then(provider.isEnabled()).isFalse();

        UpdateCenterSetup.setUpdateCenterEnabled(true);
        then(provider.isEnabled()).isTrue();
    }

    private static List<UpdateUnitProvider> providers() {
        return UpdateUnitProviderFactory.getDefault().getUpdateUnitProviders(false);
    }
}
