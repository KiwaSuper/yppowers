package com.yppowers.access;

/** Bridge allowing FreezeSystem to coordinate with ServerPlayNetworkHandler without teleport storms or flying kicks. */
public interface FreezeNetworkAccess {
    boolean yppowers$hasPendingTeleport();

    void yppowers$clearFloatingTicks();
}
