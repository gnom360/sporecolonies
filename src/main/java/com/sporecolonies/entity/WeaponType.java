package com.sporecolonies.entity;

public enum WeaponType {
    NONE(0, 0, 0.0F, 0.0F, 0),
    PISTOL(1, 22, 5.5F, 2.2F, 3),   // Survivors: accurate single shot, pierces wood
    RIFLE(2, 10, 7.5F, 3.0F, 5),    // Marauders: high penetration, fast rate
    SHOTGUN(5, 32, 4.5F, 1.8F, 2);  // Marauders: 5 pellets, heavy block wear

    public final int pellets;
    public final int cooldownTicks;
    public final float damage;
    public final float velocity;
    public final int penetrationPower;

    WeaponType(int pellets, int cooldownTicks, float damage, float velocity, int penetrationPower) {
        this.pellets = pellets;
        this.cooldownTicks = cooldownTicks;
        this.damage = damage;
        this.velocity = velocity;
        this.penetrationPower = penetrationPower;
    }
}
