package com.valid.me.mounts.shop;

/** How a mount in the shop is unlocked. */
public enum PriceType {
    /** Vault economy currency. */
    VAULT,
    /** CoinsEngine coin type (uses PAPI %coinsengine_coins_<type>%). */
    COINS_ENGINE,
    /** Player must already have the given permission node. Free if they do. */
    PERMISSION,
    /** Free for anyone with mounts.shop.free or mounts.ride.<id>. */
    FREE
}
