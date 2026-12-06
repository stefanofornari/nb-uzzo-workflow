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

import java.awt.Component;
import java.awt.Dimension;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.prefs.Preferences;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import org.netbeans.api.autoupdate.UpdateUnitProvider;
import org.netbeans.api.autoupdate.UpdateUnitProviderFactory;
import org.netbeans.api.progress.ProgressHandle;
import org.openide.DialogDescriptor;
import org.openide.DialogDisplayer;
import org.openide.util.NbPreferences;
import org.openide.util.RequestProcessor;
import org.openide.windows.OnShowing;

/**
 * Prompts the user on IDE startup to opt in to the Ste Plugin Repository
 * update center. The prompt is shown again when a new version of the plugin
 * is installed, but only if the user has not already opted in.
 */
@OnShowing
public final class UpdateCenterOptIn implements Runnable {

    private static final Logger LOG = Logger.getLogger(UpdateCenterOptIn.class.getName());

    // Preference keys
    static final String PREF_ASK = "update_center_ask";
    static final String PREF_ENABLED = "update_center_enabled";

    // Update Center metadata — customize these for your plugin
    static final String PROVIDER_CODE_NAME = "ste.nb.plugins";
    static final String PROVIDER_DISPLAY_NAME = "Ste Plugin Repository";
    static final String CATALOG_URL = "https://stefanofornari.github.io/nb-ste-plugins/updates.xml";

    // Dedicated single-thread processor for background catalog refresh
    private static final RequestProcessor RP = new RequestProcessor(UpdateCenterOptIn.class);

    @Override
    public void run() {
        Preferences prefs = NbPreferences.forModule(UpdateCenterOptIn.class);

        // If user has already opted in (enabled), never prompt again
        if (prefs.getBoolean(PREF_ENABLED, false)) {
            return;
        }

        // If user was already asked for this version and declined, skip
        String currentVersion = getModuleVersion();
        String askKey = PREF_ASK + "." + currentVersion;
        if (prefs.getBoolean(askKey, false)) {
            return;
        }

        // Prevent duplicate registration if the user already added it manually
        if (isProviderAlreadyRegistered(PROVIDER_CODE_NAME)) {
            prefs.putBoolean(PREF_ENABLED, true);
            return;
        }

        Component messagePanel = createMessagePanel();

        String version = getModuleVersion();
        String dialogTitle = "Uzzo Workflow for Netbeans v" + version;

        DialogDescriptor dialog = new DialogDescriptor(
                messagePanel,
                dialogTitle,
                true,
                DialogDescriptor.YES_NO_OPTION,
                DialogDescriptor.YES_OPTION,
                null
        );

        // Create and configure dialog to be non-resizable BEFORE showing
        java.awt.Dialog createdDialog = DialogDisplayer.getDefault().createDialog(dialog);
        createdDialog.setResizable(false);
        createdDialog.pack();
        createdDialog.setLocationRelativeTo(null);
        createdDialog.setVisible(true);

        Object choice = dialog.getValue();

        // Record that we asked for this version
        prefs.putBoolean(askKey, true);

        if (DialogDescriptor.YES_OPTION.equals(choice)) {
            prefs.putBoolean(PREF_ENABLED, true);
            registerAndRefreshProvider();
        }
    }

    /**
     * Gets the current module's specification version from the manifest.
     */
    private static String getModuleVersion() {
        try {
            java.net.URL manifestUrl = UpdateCenterOptIn.class.getResource("/META-INF/MANIFEST.MF");
            if (manifestUrl != null) {
                try (java.io.InputStream is = manifestUrl.openStream()) {
                    java.util.jar.Manifest manifest = new java.util.jar.Manifest(is);
                    java.util.jar.Attributes attrs = manifest.getMainAttributes();
                    // NetBeans modules use OpenIDE-Module-Specification-Version
                    String version = attrs.getValue("OpenIDE-Module-Specification-Version");
                    if (version != null) {
                        return version;
                    }
                    // Fallback to standard attribute
                    return attrs.getValue("Specification-Version");
                }
            }
        } catch (IOException ex) {
            LOG.log(Level.WARNING, "Could not read module version", ex);
        }
        return "0.0.1";
    }

    /**
     * Checks whether a provider with the given code name is already registered in NetBeans.
     */
    private static boolean isProviderAlreadyRegistered(String codeName) {
        for (UpdateUnitProvider provider : UpdateUnitProviderFactory.getDefault().getUpdateUnitProviders(false)) {
            if (codeName.equals(provider.getName())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Registers the custom UpdateUnitProvider and refreshes its catalog off the EDT.
     */
    public static void registerAndRefreshProvider() {
        try {
            URL catalogUrl = URI.create(CATALOG_URL).toURL();
            UpdateUnitProviderFactory factory = UpdateUnitProviderFactory.getDefault();

            // Creates and persists the Update Center in NetBeans userdir configuration
            UpdateUnitProvider provider = factory.create(
                    PROVIDER_CODE_NAME,
                    PROVIDER_DISPLAY_NAME,
                    catalogUrl
            );
            provider.setEnable(true);

            // Refresh the catalog asynchronously so the UI remains responsive
            RP.post(() -> {
                ProgressHandle handle = ProgressHandle.createHandle("Refreshing " + PROVIDER_DISPLAY_NAME + "...");
                handle.start();
                try {
                    provider.refresh(handle, true);
                    LOG.log(Level.INFO, "Successfully registered and refreshed update center: {0}", CATALOG_URL);
                } catch (IOException ex) {
                    LOG.log(Level.WARNING, "Failed to refresh custom update center: " + CATALOG_URL, ex);
                } finally {
                    handle.finish();
                }
            });
        } catch (MalformedURLException ex) {
            LOG.log(Level.SEVERE, "Invalid Update Center URL: " + CATALOG_URL, ex);
        }
    }

    /**
     * Allows enabling or disabling the update center programmatically (e.g., from a settings panel).
     */
    public static void setUpdateCenterEnabled(boolean enable) {
        Preferences prefs = NbPreferences.forModule(UpdateCenterOptIn.class);
        prefs.putBoolean(PREF_ENABLED, enable);
        if (enable) {
            String currentVersion = getModuleVersion();
            if (currentVersion != null) {
                prefs.putBoolean(PREF_ASK + "." + currentVersion, true);
            }
        }

        UpdateUnitProviderFactory factory = UpdateUnitProviderFactory.getDefault();
        for (UpdateUnitProvider provider : factory.getUpdateUnitProviders(false)) {
            if (PROVIDER_CODE_NAME.equals(provider.getName())) {
                provider.setEnable(enable);
                return;
            }
        }

        if (enable) {
            registerAndRefreshProvider();
        }
    }

    /**
     * Creates a custom message panel with the plugin icon and formatted text.
     */
    private static Component createMessagePanel() {
        // Use GridBagLayout for precise control
        JPanel panel = new JPanel(new java.awt.GridBagLayout());
        panel.setBackground(java.awt.Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        panel.setPreferredSize(new Dimension(520, 220));

        java.awt.GridBagConstraints gbc = new java.awt.GridBagConstraints();
        gbc.insets = new java.awt.Insets(4, 4, 4, 4);
        gbc.anchor = java.awt.GridBagConstraints.NORTHWEST;

        // Icon on the top left (lamp-128x64)
        ImageIcon icon = new ImageIcon(UpdateCenterOptIn.class.getResource("/ste/uzzo/nb/lamp-128x64.png"));
        JLabel iconLabel = new JLabel(icon);
        iconLabel.setOpaque(false);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridheight = 2; // span 2 rows
        gbc.weightx = 0;
        gbc.weighty = 0;
        gbc.fill = java.awt.GridBagConstraints.NONE;
        // Add 5px right margin to icon
        gbc.insets = new java.awt.Insets(4, 4, 4, 8);
        panel.add(iconLabel, gbc);

        // Reset insets for text
        gbc.insets = new java.awt.Insets(4, 4, 4, 4);

        // Main text on the same line as icon (row 0)
        JLabel mainText = new JLabel("<html><b>Add \"" + PROVIDER_DISPLAY_NAME + "\" update center?</b></html>");
        mainText.setFont(mainText.getFont().deriveFont(16f)); // 2pt bigger than body (14pt)
        mainText.setOpaque(false);
        gbc.gridx = 1;
        gbc.gridy = 0;
        gbc.gridheight = 1;
        gbc.weightx = 1.0;
        gbc.weighty = 0;
        gbc.fill = java.awt.GridBagConstraints.HORIZONTAL;
        panel.add(mainText, gbc);

        // Detail text below the main text (row 1)
        JTextArea detailText = new JTextArea(
                "This allows NetBeans to check for updates and install additional plugins directly from the "
                        + PROVIDER_DISPLAY_NAME + ".\n\n"
                        + "You can enable, disable, or remove this repository at any time under "
                        + "Tools \u2192 Plugins \u2192 Settings."
        );
        detailText.setEditable(false);
        detailText.setOpaque(false);
        detailText.setBackground(java.awt.Color.WHITE);
        detailText.setLineWrap(true);
        detailText.setWrapStyleWord(true);
        detailText.setFont(detailText.getFont().deriveFont(14f)); // larger, more readable
        detailText.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        gbc.gridx = 1;
        gbc.gridy = 1;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = java.awt.GridBagConstraints.BOTH;
        panel.add(detailText, gbc);

        return panel;
    }
}