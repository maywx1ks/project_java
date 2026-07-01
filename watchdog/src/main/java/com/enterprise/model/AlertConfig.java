package com.enterprise.model;


// Konfiguracja alertow dla jednego zasobu: kanal, adres docelowy, opoznienie i wyciszenie.
public class AlertConfig {
    private AlertChannel channel;
    private String destination;
    private int delaySeconds;
    private int suppressionSeconds;

    public AlertConfig() {
    }

    public AlertConfig(AlertChannel channel, int delaySeconds, int suppressionSeconds) {
        this(channel, "", delaySeconds, suppressionSeconds);
    }

    public AlertConfig(AlertChannel channel, String destination, int delaySeconds, int suppressionSeconds) {
        this.channel = channel;
        this.destination = destination;
        this.delaySeconds = delaySeconds;
        this.suppressionSeconds = suppressionSeconds;
    }

    public AlertChannel getChannel() {
        return channel;
    }

    public void setChannel(AlertChannel channel) {
        this.channel = channel;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public int getDelaySeconds() {
        return delaySeconds;
    }

    public void setDelaySeconds(int delaySeconds) {
        this.delaySeconds = delaySeconds;
    }

    public int getSuppressionSeconds() {
        return suppressionSeconds;
    }

    public void setSuppressionSeconds(int suppressionSeconds) {
        this.suppressionSeconds = suppressionSeconds;
    }

    @Override
    public String toString() {
        return channel + ", destination=" + destination + ", delay=" + delaySeconds + "s, suppression=" + suppressionSeconds + "s";
    }
}

