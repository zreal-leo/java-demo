package dev.javademo.service;

public class RoadshowNotFoundException extends RuntimeException {
    public RoadshowNotFoundException(long id) {
        super("Roadshow " + id + " was not found");
    }
}
