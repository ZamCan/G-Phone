package tz.zamcan.gphone;

final class CarrierMatch {
    static boolean accepts(String country, String network, String homeCountry, String homeNetwork) {
        if (!country.equals(homeCountry)) return false;
        if (network.equals("*")) return true;
        // TCRA assigns both networks to Vodacom Tanzania.
        if (country.equals("tz") && network.equals("64004") && homeNetwork.equals("64011")) return true;
        return network.equals(homeNetwork);
    }
}
