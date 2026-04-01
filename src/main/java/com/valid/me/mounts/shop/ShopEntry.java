package com.valid.me.mounts.shop;

/**
 * Immutable price definition attached to a MountDefinition.
 *
 * One of:
 *   VAULT         — deducts `amount` from the player's Vault balance
 *   COINS_ENGINE  — deducts `amount` of `coinType` via CoinsEngine API
 *   PERMISSION    — mount is unlocked iff player has `permissionNode`
 *   FREE          — no cost; anyone can buy/equip
 */
public class ShopEntry {

    private final PriceType type;
    private final double    amount;      // VAULT / COINS_ENGINE
    private final String    coinType;    // COINS_ENGINE coin type id
    private final String    permissionNode; // PERMISSION

    private ShopEntry(Builder b) {
        this.type           = b.type;
        this.amount         = b.amount;
        this.coinType       = b.coinType;
        this.permissionNode = b.permissionNode;
    }

    public PriceType getType()          { return type; }
    public double getAmount()           { return amount; }
    public String getCoinType()         { return coinType; }
    public String getPermissionNode()   { return permissionNode; }

    // --- Factories -----------------------------------------------------------

    public static ShopEntry vault(double amount) {
        return new Builder(PriceType.VAULT).amount(amount).build();
    }

    public static ShopEntry coinsEngine(double amount, String coinType) {
        return new Builder(PriceType.COINS_ENGINE).amount(amount).coinType(coinType).build();
    }

    public static ShopEntry permission(String node) {
        return new Builder(PriceType.PERMISSION).permissionNode(node).build();
    }

    public static ShopEntry free() {
        return new Builder(PriceType.FREE).build();
    }

    // -------------------------------------------------------------------------
    public static class Builder {
        private final PriceType type;
        private double amount       = 0;
        private String coinType     = "coins";
        private String permissionNode = "";

        public Builder(PriceType type) { this.type = type; }
        public Builder amount(double v)          { amount = v;          return this; }
        public Builder coinType(String v)        { coinType = v;        return this; }
        public Builder permissionNode(String v)  { permissionNode = v;  return this; }
        public ShopEntry build() { return new ShopEntry(this); }
    }

    /** Human-readable price label for the shop GUI lore. */
    public String displayLabel() {
        return switch (type) {
            case VAULT        -> String.format("§6%.0f Coins", amount);
            case COINS_ENGINE -> String.format("§b%.0f %s", amount, coinType);
            case PERMISSION   -> "§dRequires: " + permissionNode;
            case FREE         -> "§aFree";
        };
    }
}
