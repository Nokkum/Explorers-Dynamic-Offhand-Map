package com.explorermap.waypoint;

import com.explorermap.banner.BannerLabels;

/** What a map shows of its waypoints. */
public final class WaypointVisibility {

    private WaypointVisibility() {}

    /**
     * A locked map is a fixed copy of the terrain as it was explored: it still shows the names of banners, which are
     * part of the map as in vanilla, but none of the player's own waypoints, their icons, or the icons of structures.
     * Any other map shows every waypoint.
     */
    public static boolean isShownOnMap(Waypoint waypoint, boolean mapLocked) {
        return !mapLocked || BannerLabels.isBannerLabel(waypoint);
    }
}
