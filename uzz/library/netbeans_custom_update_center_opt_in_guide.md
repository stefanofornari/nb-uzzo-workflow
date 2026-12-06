# Implementing a First-Run Opt-In for a Custom NetBeans Update Center

## Overview

In Apache NetBeans, declaring an Update Center statically inside `layer.xml` registers the external plugin repository automatically as soon as the `.nbm` module is installed. Furthermore, the standard NetBeans `.nbm` installation wizard does not support adding custom interactive steps during the installation flow itself.

To give users an explicit **opt-in choice**, omit the static `layer.xml` declaration and instead prompt the user on first UI startup using NetBeans' `@OnShowing` lifecycle hook. If—and only if—the user consents, register the `UpdateUnitProvider` programmatically via the NetBeans AutoUpdate Services API (`UpdateUnitProviderFactory`).

---

## Prerequisites & Module Dependencies

Add the following module dependencies to your NetBeans plugin (`pom.xml` for Maven-based plugins, or `project.xml` / Module Properties for Ant-based plugins):

| Module Display Name | Code Name Base (`codeNameBase`) | Purpose |
| :--- | :--- | :--- |
| **AutoUpdate Services** | `org.netbeans.modules.autoupdate.services` | `UpdateUnitProvider`, `UpdateUnitProviderFactory` |
| **Dialogs API** | `org.openide.dialogs` | `DialogDisplayer`, `NotifyDescriptor` |
| **Progress API** | `org.netbeans.api.progress` | `ProgressHandle` for background catalog refresh |
| **Utilities API** | `org.openide.util` | `NbPreferences`, `RequestProcessor` |
| **Lookup API** | `org.openide.util.lookup` | `@ServiceProvider` (if needed) |
| **Window System API** | `org.openide.windows` | `@OnShowing` annotation |

### Maven `pom.xml` Dependency Snippet

```xml
<dependencies>
    <dependency>
        <groupId>org.netbeans.api</groupId>
        <artifactId>org-netbeans-modules-autoupdate-services</artifactId>
        <version>${netbeans.version}</version>
    </dependency>
    <dependency>
        <groupId>org.netbeans.api</groupId>
        <artifactId>org-openide-dialogs</artifactId>
        <version>${netbeans.version}</version>
    </dependency>
    <dependency>
        <groupId>org.netbeans.api</groupId>
        <artifactId>org-netbeans-api-progress</artifactId>
        <version>${netbeans.version}</version>
    </dependency>
    <dependency>
        <groupId>org.netbeans.api</groupId>
        <artifactId>org-openide-util</artifactId>
        <version>${netbeans.version}</version>
    </dependency>
    <dependency>
        <groupId>org.netbeans.api</groupId>
        <artifactId>org-openide-windows</artifactId>
        <version>${netbeans.version}</version>
    </dependency>
</dependencies>
```

> **Note:** Ensure your `nbm-maven-plugin` configuration declares public package dependencies if NetBeans flags friend-package access for `autoupdate.services`. In standard NetBeans Platform versions, `org.netbeans.api.autoupdate` is a public API package.

---

## Architecture & Lifecycle Flow

1. **No Static Registration:** Leave `layer.xml` free of `Services/AutoupdateType/*.instance` entries so installing the base `.nbm` does not silently add your external update server.
2. **Deferred UI Execution (`@OnShowing`):** Classes annotated with `@OnShowing` execute on the Swing Event Dispatch Thread (EDT) once the NetBeans main window is initialized and visible. This avoids blocking module loading or showing dialogs before the IDE frame exists.
3. **One-Time Preference Guard (`NbPreferences`):** Store a boolean flag in module preferences (`prompted_for_update_center`) so the user is asked only once, regardless of whether they choose **Yes** or **No**.
4. **Programmatic Provider Registration:** If the user clicks **Yes**, create the provider via `UpdateUnitProviderFactory.getDefault().create(...)` and trigger an asynchronous `refresh(...)` using `RequestProcessor` and `ProgressHandle`.

---

## Complete Implementation (`UpdateCenterOptIn.java`)

Place the following class inside your NetBeans plugin module (e.g., `com.example.myplugin.autoupdate`):

```java
package com.example.myplugin.autoupdate;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.prefs.Preferences;
import org.netbeans.api.autoupdate.UpdateUnitProvider;
import org.netbeans.api.autoupdate.UpdateUnitProviderFactory;
import org.netbeans.api.progress.ProgressHandle;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.util.NbPreferences;
import org.openide.util.RequestProcessor;
import org.openide.windows.OnShowing;

/**
 * Prompts the user once on first IDE startup after plugin installation to opt in
 * to a custom NetBeans Update Center.
 */
@OnShowing
public final class UpdateCenterOptIn implements Runnable {

    private static final Logger LOG = Logger.getLogger(UpdateCenterOptIn.class.getName());

    // Preference keys
    private static final String PREF_PROMPTED = "update_center_prompted";
    private static final String PREF_ENABLED = "update_center_enabled";

    // Update Center metadata — customize these for your plugin
    private static final String PROVIDER_CODE_NAME = "com_example_myplugin_update_center";
    private static final String PROVIDER_DISPLAY_NAME = "Example Plugin Repository";
    private static final String CATALOG_URL = "https://plugins.example.com/netbeans/updates.xml";

    // Dedicated single-thread processor for background catalog refresh
    private static final RequestProcessor RP = new RequestProcessor(UpdateCenterOptIn.class);

    @Override
    public void run() {
        Preferences prefs = NbPreferences.forModule(UpdateCenterOptIn.class);

        // Exit immediately if we have already asked the user
        if (prefs.getBoolean(PREF_PROMPTED, false)) {
            return;
        }

        // Prevent duplicate registration if the user already added it manually
        if (isProviderAlreadyRegistered(PROVIDER_CODE_NAME)) {
            prefs.putBoolean(PREF_PROMPTED, true);
            prefs.putBoolean(PREF_ENABLED, true);
            return;
        }

        String message = "Would you like to add the \"" + PROVIDER_DISPLAY_NAME + "\" update center?\n\n"
                + "This allows NetBeans to check for updates and install additional plugins directly from:\n"
                + CATALOG_URL + "\n\n"
                + "You can enable, disable, or remove this repository at any time under Tools → Plugins → Settings.";

        NotifyDescriptor.Confirmation dialog = new NotifyDescriptor.Confirmation(
                message,
                "Enable " + PROVIDER_DISPLAY_NAME + "?",
                NotifyDescriptor.YES_NO_OPTION,
                NotifyDescriptor.QUESTION_MESSAGE
        );

        Object choice = DialogDisplayer.getDefault().notify(dialog);

        // Record that the prompt has been shown regardless of choice
        prefs.putBoolean(PREF_PROMPTED, true);

        if (NotifyDescriptor.YES_OPTION.equals(choice)) {
            prefs.putBoolean(PREF_ENABLED, true);
            registerAndRefreshProvider();
        } else {
            prefs.putBoolean(PREF_ENABLED, false);
        }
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
}
```

---

## Optional: Exposing a Manual Toggle in Settings or Menus

Users who decline on first launch may want to opt in later without hunting through **Tools → Plugins → Settings**. Because `registerAndRefreshProvider()` is `public static`, you can call it from any Swing action or Options panel checkbox:

```java
// Example helper method for a settings panel or menu action
public static void setUpdateCenterEnabled(boolean enable) {
    Preferences prefs = NbPreferences.forModule(UpdateCenterOptIn.class);
    prefs.putBoolean(PREF_PROMPTED, true);
    prefs.putBoolean(PREF_ENABLED, enable);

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
```

---

## Hosting the Custom Update Center (`updates.xml`)

For NetBeans to consume your `CATALOG_URL`, host a static HTTPS directory containing:

1. **`updates.xml` (or `updates.xml.gz`)**: The catalog descriptor listing your `.nbm` modules, versions, dependencies, and relative paths.
2. **`.nbm` files**: The signed or unsigned NetBeans module binaries referenced by `updates.xml`.

### Generating `updates.xml` with Maven

If you build your plugins with `nbm-maven-plugin`, generate the catalog automatically via:

```bash
mvn nbm:autoupdate
```

This creates an `updates.xml` file (and `.nbm` artifacts) inside `target/netbeans_site/`, ready to upload to any static web server, GitHub Pages, or S3 bucket.

---

## Verification & Testing Checklist

- **Clean Userdir Test:** Run your plugin against a fresh NetBeans `userdir` (`mvn nbm:run-ide` cleans or isolates the test `userdir` by default). Confirm the dialog appears once after the main window opens.
- **Accept Flow (`Yes`):** Open **Tools → Plugins → Settings** and verify that `"Example Plugin Repository"` appears in the list, is checked/active, and lists your hosted plugins under **Available Plugins**.
- **Decline Flow (`No`):** Restart the IDE and confirm the prompt does **not** reappear and no custom Update Center was added to **Tools → Plugins → Settings**.
- **Uninstall Behavior:** Note that `UpdateUnitProviderFactory.create(...)` persists the provider in the user's `config/Services/AutoupdateType/` directory. If you want the provider removed upon module uninstallation, implement a `ModuleInstall.uninstalled()` hook that calls `UpdateUnitProviderFactory.getDefault().remove(provider)`.