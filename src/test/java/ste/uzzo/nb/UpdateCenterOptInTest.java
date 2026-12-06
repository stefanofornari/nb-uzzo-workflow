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

import java.util.prefs.Preferences;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openide.util.NbPreferences;

import static org.assertj.core.api.BDDAssertions.then;

class UpdateCenterOptInTest {

    @BeforeEach
    void clearPreferences() {
        Preferences prefs = NbPreferences.forModule(UpdateCenterOptIn.class);
        try {
            prefs.clear();
        } catch (Exception ignored) {
        }
    }

    @Test
    void preference_keys_are_correct() {
        then(UpdateCenterOptIn.PREF_ASK).isEqualTo("update_center_ask");
        then(UpdateCenterOptIn.PREF_ENABLED).isEqualTo("update_center_enabled");
    }

    @Test
    void provider_metadata_is_correct() {
        then(UpdateCenterOptIn.PROVIDER_CODE_NAME).isEqualTo("ste.nb.plugins");
        then(UpdateCenterOptIn.PROVIDER_DISPLAY_NAME).isEqualTo("Ste Plugin Repository");
        then(UpdateCenterOptIn.CATALOG_URL).isEqualTo("https://stefanofornari.github.io/nb-ste-plugins/updates.xml");
    }

    @Test
    void setUpdateCenterEnabled_sets_preferences() {
        UpdateCenterOptIn.setUpdateCenterEnabled(true);

        Preferences prefs = NbPreferences.forModule(UpdateCenterOptIn.class);
        then(prefs.getBoolean("update_center_enabled", false)).isTrue();
    }

    @Test
    void setUpdateCenterEnabled_false_clears_enabled() {
        UpdateCenterOptIn.setUpdateCenterEnabled(true);
        UpdateCenterOptIn.setUpdateCenterEnabled(false);

        Preferences prefs = NbPreferences.forModule(UpdateCenterOptIn.class);
        then(prefs.getBoolean("update_center_enabled", true)).isFalse();
    }
}