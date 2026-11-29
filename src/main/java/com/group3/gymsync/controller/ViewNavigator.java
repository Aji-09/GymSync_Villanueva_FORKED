package com.group3.gymsync.controller;

/**
 * Navigation callback used by controllers to transition between application views.
 */
@FunctionalInterface
public interface ViewNavigator {
    void navigateTo(ViewRoute route);
}
