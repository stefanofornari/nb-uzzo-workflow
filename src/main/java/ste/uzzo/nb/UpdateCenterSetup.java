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

import javafx.scene.image.Image;
import org.openide.windows.OnShowing;
import ste.netbeans.javafx.UpdateCenterOptIn;

/**
 * Prompts the user on IDE startup to opt in to the Ste Plugin Repository
 * update center. The opt-in dialog and registration are provided by the
 * JavaFX Toolkit, which shares the update center and the user's answer with
 * other plugins using the same catalog URL.
 */
@OnShowing
public final class UpdateCenterSetup implements Runnable {

    static final String CATALOG_URL = "https://nb-ste-plugins.stefanofornari.workers.dev/updates";
    static final String PROVIDER_DISPLAY_NAME = "Ste Plugin Update Center";
    static final String LOGO_RESOURCE = "lamp-128x64.png";

    @Override
    public void run() {
        new UpdateCenterOptIn(CATALOG_URL, PROVIDER_DISPLAY_NAME, lampLogo())
                .ask(UpdateCenterSetup.class);
    }

    private static Image lampLogo() {
        return new Image(UpdateCenterSetup.class.getResource(LOGO_RESOURCE).toExternalForm());
    }

    /**
     * Enables or disables the update center programmatically (e.g., from a
     * settings panel), registering it first if needed.
     *
     * @param enable true to enable, false to disable
     */
    public static void setUpdateCenterEnabled(final boolean enable) {
        new UpdateCenterOptIn(CATALOG_URL, PROVIDER_DISPLAY_NAME).setEnabled(enable);
    }
}
