package org.openats.modules.notification.api;

public interface PortalMail {
    boolean deliver(String address, String action, String proof);
}
