package com.valid.me.mounts.core;

/**
 * Flight / ground gear-box states for a mounted player.
 *
 * IDLE        - stationary; land mounts wait, flying mounts hover
 * ACTIVE      - full steering response
 * TAKING_OFF  - flying mount climbing from ground to flight altitude
 * LANDING     - flying mount descending under controlled power toward ground
 * DISMOUNTING - double-shift detected; real dismount imminent
 */
public enum MountState {
    IDLE,
    ACTIVE,
    TAKING_OFF,
    LANDING,
    DISMOUNTING
}
