package net.alshanex.magic_realms.util.humans.profiles;

public final class MercenaryProfileCatalogHolder {

    private static volatile MercenaryProfileCatalog serverCatalog = MercenaryProfileCatalog.EMPTY;
    private static volatile MercenaryProfileCatalog clientCatalog = MercenaryProfileCatalog.EMPTY;

    private MercenaryProfileCatalogHolder() {}

    public static MercenaryProfileCatalog server() { return serverCatalog; }
    public static MercenaryProfileCatalog client() { return clientCatalog; }

    public static MercenaryProfileCatalog get(boolean isClientSide) {
        return isClientSide ? clientCatalog : serverCatalog;
    }

    public static void setServer(MercenaryProfileCatalog catalog) {
        serverCatalog = catalog != null ? catalog : MercenaryProfileCatalog.EMPTY;
    }

    public static void setClient(MercenaryProfileCatalog catalog) {
        clientCatalog = catalog != null ? catalog : MercenaryProfileCatalog.EMPTY;
    }
}
