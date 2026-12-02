package com.zaeem707.radar;

public class DeviceItem {
    public String ip, name, type, ports;
    public int ping;
    public boolean hasWeb;

    public DeviceItem(String ip, String name, String type, String ports, int ping, boolean hasWeb) {
        this.ip = ip;
        this.name = name;
        this.type = type;
        this.ports = ports;
        this.ping = ping;
        this.hasWeb = hasWeb;
    }
}
